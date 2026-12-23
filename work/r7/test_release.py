"""在运行日志中按场景核对测试记录、退出码与实测文件。历史结果单列，不作为新成品的证明。"""
from pathlib import Path
import re,json,collections,datetime,sys,os
from release7 import R,W,PROD,G,read,enc,safeput,digest,sha,V
from functools import lru_cache
FAMILIES={
 'labui':'LAB_JEI_INDEX LAB_UI LAB_JEI_SCREEN_263','parkui':'CLIENT_ZH_CN PARK_KEEPER PARK_UI_244','forestportui':'FORESTPORT_UI_243',
 'tinkerui':'TINKER_UI_350','aaui':'AA_UI_710','aaextra':'AA_EXTRA_UI_','aamachines':'AA_MACHINES_UI_','aajei':'AA_JEI_UI_380',
 'menuui':'MENU_UI_202 MENU_UI_243','utilityui':'UTILITY_UI_','survivalui':'SURVIVAL_UI_','lightui':'LIGHT_UI_',
 'storageui':'SKIN_LOCAL','mfsuikey':'MFS_UI_','forestui':'FOREST_UI_','placeui':'PLACE_UI_','binoui':'BINO_UI_',
 'guideui':'GUIDEVIEW_','worldui':'WORLD_UI_','sortui':'SORT_UI_','drillui':'DRILL_UI_','droneui':'DRONE_UI_',
 'clinicui':'CLINIC_UI_','geneui':'GEND_UI_','graveui':'GRAVE_UI_','bookui':'BOOK_UI_ ARROW_UI_','switchui':'CONFLICT_UI_',
 'foodui':'FOOD_UI_','shearui':'SHEAR_UI_','shieldui':'SHIELD_UI_','durui':'DUR_UI_','itemui':'ITEM_UI_','fieldui':'ITEM_UI_',
 'shaderui':'SHADER_DAY SHADER_SUNSET SHADER_RAIN SHADER_NETHER SHADER_END SHADER_RETURN'}
FAMILIES.update(labui='LAB_JEI_INDEX LAB_UI LAB_JEI_SCREEN_263 LAB_RECOVERY LAB_DISPATCH LAB_SYNTH_UI_317 LAB_SYNTH_UI_341',
    parkui='CLIENT_ZH_CN PARK_KEEPER PARK_DANGER PARK_SERUM PARK_UI_244',
    forestportui='FORESTPORT_BEEKEEPER FORESTPORT_ARBORIST FORESTPORT_JOB_SITES FORESTPORT_SHROOM FORESTPORT_SHROOM_MODELS FORESTPORT_UI_243',
    tinkerui='TINKER_UI_350 TINKER_FURNACE TINKER_FURNACE_VIEW',
    worldui='WORLDPORT_TOTEMIC_HERD WORLDPORT_TOTEMIC_HERD_VIEW WORLD_UI_98 WORLD_UI_104 WORLD_UI_218',
    aaui='AA_UI_710 AA_WRENCH_SYNC AA_BOOK_ALIASES AA_ENERGY_BUS AA_ITEM_PRIORITY',
    aamachines='AA_MACHINES_UI_783',aaextra='AA_EXTRA_UI_450',menuui='MENU_UI_202 MENU_UI_243 MENU_BINDINGS',
    utilityui='UTILITY_UI_243',survivalui='SURVIVAL_UI_168',lightui='LIGHT_UI_243',mfsuikey='MFS_UI_243',forestui='FOREST_UI_207',
    placeui='PLACE_UI_243',binoui='BINO_UI_274',guideui='GUIDEVIEW_155',sortui='SORT_UI_191',drillui='DRILL_UI_150',droneui='DRONE_UI_258',
    clinicui='CLINIC_UI_235',geneui='GEND_UI_269 GEND_JEI_336',graveui='GRAVE_UI_184',bookui='BOOK_UI_224 ARROW_UI_271',switchui='CONFLICT_UI_170',
    foodui='FOOD_UI_238',shearui='SHEAR_UI_195',shieldui='SHIELD_UI_229',durui='DUR_UI_285',itemui='ITEM_UI_243',fieldui='ITEM_UI_243')
BASE=['GENETICS','QUEUE','DINO_LIFE','PARK_KEEPER','AA_FEEDER','TINKER_WORKSHOP_RECIPES','SURVIVAL_PANTRY','WORLD','RETURN']
def classify(line):
    if 'MTSERROR: Welcome to MTS VERSION:' in line:return '载具版本横幅'
    if '[minecraft/DownloadingTexture]' in line and "Couldn't download http texture:" in line and 's.optifine.net' in line:return 'OptiFine 披风服务器不可达'
    if '[minecraft/Minecraft]' in line and 'Failed to verify authentication' in line:return '离线测试账号未通过联网认证'
    return None
@lru_cache(maxsize=None)
def build(no):
    p=R/'builds'/(str(no)+'.json')
    return read(p) if no and p.is_file() else {}
def gameplay(item):
    return {k:v for k,v in item.get('游戏文件',{}).items()if k.startswith(('mods/','resourcepacks/')) and k!='mods/JC-QA.jar'}
def readruns():
    index=read(R/'run_state.json')
    current=read(R/'last_game_build.json')
    reference=gameplay(current)
    rows=[]
    for name,record in index.items():
        p=W/name
        if not p.is_file() or record['结束码']is None:continue
        content=p.read_text('utf8',errors='replace')
        aid=record.get('候选摘要')
        actual=build(aid)
        marks=[(i,m.split('JC_QA ',1)[1].strip())for i,m in enumerate(content.splitlines())if 'JC_QA 'in m]
        start=[(i,t[6:].strip())for i,t in marks if t.startswith('SCENE ')]
        if not start:continue
        network=collections.Counter()
        errors=[]
        for line in content.splitlines():
            if '/ERROR]'not in line and '/FATAL]'not in line and 'MISSING'not in line:continue
            kind=classify(line)
            if kind:network[kind]+=1
            elif '/ERROR]'in line or '/FATAL]'in line or ('JC_QA renderer' in line and 'MISSING' in line):
                errors.append(line.split(']: ')[-1][:210])
        stopping='Stopping!' in content
        ended=record['结束码']==0 and stopping and [s for i,s in start]==record['场景'].split('+')
        stamp=digest(p)
        for j,(begin,scene) in enumerate(start):
            end=start[j+1][0]if j+1<len(start)else 10**9
            ms=[t for i,t in marks if begin<=i<end]
            family=re.sub('[0-9]+$','',scene)
            if family.startswith('shaderui-s'):continue
            tests=sorted(set(t.split()[0]for t in ms if re.fullmatch(r'[A-Z0-9_]+(?: .+)? OK',t)))
            bad=sorted(set(t[:200]for t in ms if ' FAILURE'in t))
            needs=FAMILIES.get(family,'').split()+(['WORLD','RETURN']if family=='shaderui'else BASE)
            if family=='droneui' and re.fullmatch('droneui[0-9]+',scene) and int(scene[7:])>=6:needs+=['DRONE_FIELD','DRONE_FREIGHT','DRONE_SURVEY','DRONE_UI_280','DRONE_UI_301','DRONE_MENU_313']
            if family=='clinicui' and re.fullmatch('clinicui[0-9]+',scene) and int(scene[8:])>=5:needs+=['CYBER_PHYSIOLOGY']
            if family=='utilityui' and re.fullmatch('utilityui[0-9]+',scene) and int(scene[9:])>=7:needs+=['BAUBLES_DEATH','BAUBLES_UI_300','BAUBLES_UI_354']
            if family=='survivalui' and re.fullmatch('survivalui[0-9]+',scene) and int(scene[10:])>=10:needs+=['SURVIVAL_UI_64','SURVIVAL_UI_77','SURVIVAL_MENU_69']
            absent=[key for key in needs if not any(t==key or key.endswith('_')and t.startswith(key)for t in tests)]
            currentfiles=reference==gameplay(actual)
            same=actual.get('测试源码')==current['测试源码']
            shader='shaderpacks/Chocapic13_V9_Ultra.zip'
            if family=='shaderui' and actual.get('游戏文件',{}).get(shader)!=current['游戏文件'][shader]:currentfiles=False
            passed=ended and 'RETURN OK'in ms and not bad and not errors and not absent
            extra=[t[:162]for t in ms if t.startswith(('LANG_TOTAL ','LAB_INDEX ','LAB_LOOKUPS ','MENU_EDITOR ','SHADER_VIEW ','SKIN_VERSION '))]
            rows.append({'场景':scene,'组':family,'段':j+1,'候选摘要':aid,'日志':name,'日志SHA256':stamp,
                '时间':datetime.datetime.fromtimestamp(p.stat().st_mtime).astimezone().isoformat(timespec='seconds'),
                '退出码':record['结束码'],'返回':'RETURN OK'in ms,'停止':stopping,'与候选模组和材质相同':currentfiles,
                '与候选测试代码相同':same,'本次通过':bool(currentfiles and passed),'成功标记':tests,
                '检查失败':bad,'缺少标记':absent,'运行错误':errors[:10],'其他日志':dict(network),'结果摘录':extra})
    return sorted(rows,key=lambda x:(x['时间'],x['段']))
def audit():
    rows=readruns()
    current=read(R/'last_game_build.json')
    latest={}
    for row in rows:
        if row['与候选模组和材质相同'] and row['组'] in FAMILIES:latest[row['组']]=row
    valid=[x for x in latest.values() if x['本次通过']]
    missing=[k for k in FAMILIES if not latest.get(k,{}).get('本次通过')]
    repeats=[]
    for i,row in enumerate(rows):
        if row['本次通过']and i and rows[i-1]['本次通过']and rows[i-1]['场景']==row['场景']and rows[i-1]['日志']==row['日志']:
            repeats.append(row['场景'])
    summary={'候选摘要':current['编号'],'核验范围':'仅比较模组和材质 SHA-256。默认光影另比较 Ultra 文件。每场检查分段、返回主菜单、进程正常停止、退出码、各专项和基本标记。试验会使用加速时间与直接调用，不能替代通关或公网联机。每个场景保留配套测试代码是否一致的标志。',
        '本次通过组数':len(valid),'专项总组数':len(FAMILIES),'本次不同成功标记数':len({m for x in valid for m in x['成功标记']}),
        '本次连续重读':repeats,'本次待复核':missing,'各组最后检查':latest,
        '历史索引':[{k:v for k,v in x.items() if k not in {'结果摘录','成功标记','其他日志','运行错误'}}|{'成功标记数':len(x['成功标记'])}for x in rows]}
    safeput(R/'test_release.json',enc(summary))
    print('候选',current['编号'],'同版通过',len(valid),'/',len(FAMILIES),'不同标记',summary['本次不同成功标记数'],'连续重进',repeats)
    print('待复核',' '.join(missing))
    for key,v in latest.items():
        if not v['本次通过']:print(key,(v['检查失败']+v['缺少标记']+v['运行错误'])[:6])
    if '--strict'in sys.argv and (missing or not repeats):raise SystemExit('待补核验')
    return summary
if __name__=='__main__':audit()

