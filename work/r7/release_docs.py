"""由受测的 1.16.5 归档生成交付清单、中文说明及可搜索手册。默认仅输出到独立候选目录。"""
from pathlib import Path
from release7 import W,R,B,G,V,SUB,DEST,OLD,PROD,CONFIG,MAPS,ROOT,read,sha,digest,enc,safeput,inpath
import sys,zipfile,json,datetime,collections,re,hashlib,os,argparse,subprocess
from functools import lru_cache
OUT=R/'交付候选'
SOURCE=V+'-本地移植源码与复建工具.zip'
MANIFEST=V+'-迁移清单.json'
GUIDE=V+'-升级总结.md'
HTML=V+'-升级手册.html'
PROOF=V+'-实测记录.json'
FILES=[MANIFEST,PROOF,GUIDE,HTML,'校验整合包.py',SOURCE]
OLDINFO=read(B/'outputs'/MANIFEST)
def meta(p):return {'SHA256':digest(p),'字节':p.stat().st_size}
def sha1(p):
    with p.open('rb')as f:return hashlib.file_digest(f,'sha1').hexdigest()
def getregistry(scene):
    sys.path.insert(0,str(W/'deps'))
    import nbtlib
    assert re.fullmatch('[a-z0-9_-]+',scene)
    save=G/'saves'/('QA_Jurassic_1165_07_'+scene)/'level.dat'
    level=nbtlib.load(save)
    d=level['fml']
    known={str(r['ModId']):str(r['ModVersion'])for r in d['LoadingModList']if str(r['ModId'])!='jctest'}
    assert known.get('jurassicraft')=='0.7.0' and int(level['Data']['DataVersion'])==2586
    ids={k:{str(i['K'])for i in v['ids']} for k,v in d['Registries'].items()if k in ['minecraft:block','minecraft:entity_type','minecraft:item','minecraft:block_entity_type']}
    assert all(any(s.startswith('jurassicraft:') for s in ids[k])for k in ['minecraft:block','minecraft:item','minecraft:entity_type'])
    groups={k:sorted(s for s in v if s.split(':')[0]not in ['minecraft','jctest'])for k,v in ids.items()}
    blocks=read(W/'metabase.json')
    byspace={}
    for row in blocks:
        name=row['原名']
        match=name in ids['minecraft:block']
        row['目标发现同名']=match
        where=byspace.setdefault(name.split(':')[0],{'原名数':0,'目标同名数':0,'缺同名方块总量':0,'缺同名示例':[]})
        where['原名数']+=1
        if match:where['目标同名数']+=1
        else:
            where['缺同名方块总量']+=sum(row['各metadata数量'].values())
            if len(where['缺同名示例'])<5:where['缺同名示例'].append(name)
    registry={'目标DataVersion':2586,'来源场景':scene,'测试levelSHA256':digest(save),'测试存档记录的模组版本':dict(sorted(known.items())),
        '目标非原版注册名':groups,'输入方块按命名空间汇总':byspace,'旧方块数字ID及变体':blocks,
        '解读':'按原方块名统计交集。1.10.2 用数字 ID 和四位元数据记录变体。同名也要核对方块状态、机器物品栏、实体和 NBT。未对个人存档作任何替换。',
        '旧恐龙编号':OLDINFO['原存档及目标注册表比对']['旧恐龙编号']}
    safeput(R/'registry_report.json',enc(registry))
    return registry

def build_table():
    orig=OLD/'.minecraft/mods'
    base={x['原文件']:x for x in OLDINFO['原始模组迁移表']}
    assert set(base)=={p.relative_to(orig).as_posix()for p in orig.rglob('*.jar')}
    records=[]
    for i,m in enumerate(read(R/'inventory.json'),1):
        name=m['原文件']
        row=base[name].copy()
        assert row['原文件SHA256']==digest(inpath(orig,name)),name
        assert m['新说明'] and isinstance(m['验收'],list) and m['验收'],name
        row.update(序号=i,说明=m['新说明'],部署文件=m['部署文件'],去向=m['去向'],核验记录=m['验收'])
        if i==21:row['源码线索']='https://github.com/xfl03/MCCustomSkinLoader/releases/tag/v15.2'
        records.append(row)
    assert len(records)==len({x['原文件']for x in records})==62
    return records

def modmeta(folder,table,ref):
    groups={name:k for k,row in ref.items()for name in row if name.endswith('.jar')}
    dest={q.name:q for q in (folder/'mods').glob('*.jar')if q.name!='JC-QA.jar'}
    assert len(dest)==74
    known={m for x in table for m in x['部署文件']}
    assert known==set(dest),known^set(dest)
    details={}
    urls={'CustomSkinLoader_Universal-15.2.jar':'https://modrinth.com/mod/customskinloader/version/MIqTJrm5',
          'SereneSeasons-1.16.5-4.0.1.130-universal.jar':'https://www.curseforge.com/minecraft/mc-mods/serene-seasons/files/4537666'}
    for name,p in sorted(dest.items()):
        info=meta(p)
        old=OLDINFO['部署模组'].get(name,{})
        group=groups.get(name)
        if group:
            assert info['SHA256']==ref[group][name]['sha256'],name
            info['复建组']='fixes' if group=='fixes_extra' else group
            info['构建']='上游开发分支加本机补丁'if group=='aa' else '上游版附本机修正' if group=='fixes_extra' else '本机源码移植或兼容层'
        else:
            assert name in urls or info['SHA256']==old['SHA256'],name
            info['构建']='上游成品'
        for field in ['下载或发布页','修正前SHA256','本机修正']:
            if field in old:info[field]=old[field]
        if name in urls:info['下载或发布页']=urls[name]
        if name.startswith('OptiFine'):info['下载或发布页']='https://optifine.net/downloads'
        with zipfile.ZipFile(p)as z:
            names=z.namelist()
            assert not any(x.startswith('local/test/')for x in names)
            if 'META-INF/mods.toml'in names:
                info['声明ID']=re.findall(r'(?m)^\s*modId\s*=\s*["\x27]([^"\x27]+)["\x27]',z.read('META-INF/mods.toml').decode('utf8',errors='replace').split('[[dependencies')[0])
            if group:
                info['类文件']=sum(k.endswith('.class')for k in names)
                info['配方文件']=sum('/recipes/'in k and k.endswith('.json')and '/advancements/'not in k for k in names)
        details[name]=info
    return details

def lock(folder,strict):
    old=OLDINFO['锁定文件']
    locks={}
    for key,info in old.items():
        if any(key.startswith(SUB+'/'+k+'/')for k in ['mods','shaderpacks','resourcepacks']):continue
        path=inpath(DEST,key)
        assert meta(path)==info,'通用依赖或版本已变更 '+key
        locks[key]=info
    for key,mask in [('mods','*.jar'),('shaderpacks','*.zip'),('resourcepacks','*.zip')]:
        for p in sorted((folder/key).glob(mask)):
            if p.name=='JC-QA.jar':
                assert not strict
                continue
            locks[SUB+'/'+key+'/'+p.name]=meta(p)
    for p in sorted((PROD/'resourcepacks/AmbienceSounds').rglob('*')):
        if p.is_file():locks[p.relative_to(DEST).as_posix()]=meta(p)
    assert len(locks)==len(old)+9,len(locks)
    version=read(PROD/(V+'.json'))
    assert sha1(PROD/(V+'.jar'))==version['downloads']['client']['sha1']
    assert sha1(DEST/'.minecraft/assets/indexes'/(version['assets']+'.json'))==version['assetIndex']['sha1']
    for dep in version['libraries']:
        entry=dep.get('downloads',{}).get('artifact',{})
        if entry.get('sha1'):assert sha1(DEST/'.minecraft/libraries'/entry['path'])==entry['sha1']
    return dict(sorted(locks.items()))



def verify_sources(folder):
    receipt=read(R/'verified_release.json')
    src=OUT/SOURCE
    assert digest(src)==receipt['源码SHA256']
    result=Path(receipt['复建目录'])/'checks.json'
    assert digest(result)==receipt['检查记录SHA256']
    checks=read(result)
    with zipfile.ZipFile(src)as z:
        assert z.testzip()is None
        index=json.loads(z.read('候选版本.json'))
        assert index['候选摘要']==receipt['候选摘要']
        for line in z.read('sources.sha256').decode().splitlines():
            h,key=line.split('  ',1)
            assert sha(z.read(key))==h,key
        ref=json.loads(z.read('reference.json'))
        assert set(checks)=={s for group in ref.values()for s in group}
    assert not set(x['比对'] for x in checks.values())-{'整包一致','内部文件一致'}
    for group,t in ref.items():
        subdir='resourcepacks'if group=='fixes'else 'shaderpacks'if group=='shaders'else 'mods'
        for n,r in t.items():
            assert digest(folder/subdir/n)==r['sha256'],n
            assert r['entries']==checks[n]['entries'],n
    return ref,{'文件':SOURCE,'SHA256':receipt['源码SHA256'],'受测版本':index,'独立复建项数':len(checks),
        '比对':dict(collections.Counter(r['比对']for r in checks.values())),'结果':checks}
def report_shaders(folder,strict):
    before=OLDINFO['光影']
    deck=read(R/'shader-stage/manifest.json')
    assert len(deck['原包'])==84 and len(set(v['原包内容指纹']for v in deck['原包']))==83 and len(deck['部署包'])==75
    assert {v['原文件']for v in deck['原包']}=={p.name for p in (OLD/'.minecraft/shaderpacks').iterdir()}
    assert all(v['升级文件'] in deck['部署包'] for v in deck['原包'])
    gl=read(R/'shader-stage/gl-test.json')
    assert set(gl['包'])==set(deck['部署包'])
    tests=read(R/'shader_report.json')
    pending=[]
    for n,info in deck['部署包'].items():
        h=digest(folder/'shaderpacks'/n)
        op=gl['包'][n]
        assert op['SHA256']==info['部署SHA256'] and not op['errors'] and op['programs']>0,n
        cases=[row for row in tests['实测']if row['文件']==n and row['SHA256']==h and row['通过']]
        info['游戏内通过场景']=[r['场景']for r in cases] if h==info['部署SHA256'] else []
        if set(info['游戏内通过场景'])!={'DAY','NETHER','END'}:pending.append(n)
        if strict:assert h==info['部署SHA256'],n
    if strict:assert not pending,pending
    info={'设备':gl['设备'],'阶段':sum(x['stages']for x in gl['包'].values()),'程序':sum(x['programs']for x in gl['包'].values()),'错误':0}
    deck.update(游戏='Minecraft 1.16.5',光影加载器=before['光影加载器'],迁移说明=[
      '原目录 84 项含 83 种着色器内容。质量档位相同或在新光影内可调的条目归并为 75 包。保留 14 个上游版本、1 个关闭草木摇摆的派生档及 60 个旧代码适配包。',
      'G8 通过 ZIP 目录项识别维度。构建时显式保留 world0、world-1 和 world1 等实际存在的目录。用真实 G8 对比压缩包的目录识别。',
      '原包选择的 Ultra 档对应 Chocapic13 V9 Ultra。补齐 6 档低分辨率光晕采样边界，避免重用上一帧残留的颜色。',
      'RRe36 v10.1 复用无日照的管线，接入作者在 lib/end 提供的末地参数。Sildur 在 G8 不使用 VOXY，保留金属、抛光和雨水反射。Edi V3 清理了停用视差项的常量除零。',
      'Continuum 采用支持 OptiFine 的 2.0.5，统一相关着色入口的兼容配置并修正预设继承。SEUS 使用本机已有原件。'
    ],编译测试=info,游戏内三维度通过=75-len(pending),待验收=pending)
    return deck,{'光影离线检查':gl,'光晕边缘复现':read(R/'bloom_proof.json'),'光影实拍':tests}
def config_snapshot(folder,strict):
    if strict:
        opts=[l for l in (PROD/'options.txt').read_text('utf-8-sig').splitlines() if l.split(':',1)[0]in {'version','lang','renderDistance','maxFps','fullscreen','resourcePacks',*read(R/'keydefaults.json')}]
        pack=next(l for l in (PROD/'optionsshaders.txt').read_text('utf-8-sig').splitlines()if l.startswith('shaderPack='))
        assert pack=='shaderPack=Chocapic13_V9_Ultra.zip'
        assert 'lang:zh_cn'in opts and any('file/Jurassic-Fixes-1.16.5.zip'in s for s in opts)
        assert all(not (PROD/f).exists()for f in ['mods/JC-QA.jar','mods/CustomSkinLoader_ForgeV1-14.28.jar','mods/JurassiCraft-LocalPort-1.16.5-0.6.0.jar'])
        assert not list((PROD/'saves').glob('QA_Jurassic*'))
    else:
        opts=OLDINFO['部署配置快照']['options.txt']+[k+':'+v for k,v in read(R/'keydefaults.json').items()]
        pack='shaderPack=Chocapic13_V9_Ultra.zip'
    return {'options.txt':opts,'optionsshaders.txt':[pack],'配置初始指纹':{n:digest(folder/n)for n in [*CONFIG,*MAPS]if (folder/n).is_file()},
            '说明':'配置随游戏和个人设置变化。只收录语言、画面、整合包键位与配置哈希，校验器不会复写这些文件。'}
def material(folder):
    filename='Jurassic-Fixes-1.16.5.zip'
    with zipfile.ZipFile(folder/'resourcepacks'/filename)as z:
        assert json.loads(z.read('pack.mcmeta'))['pack']['pack_format']==6
        languages=sorted(n.split('/')[1]for n in z.namelist()if n.endswith('/lang/zh_cn.json'))
    assert read(PROD/'resourcepacks/AmbienceSounds/pack.mcmeta')['pack']['pack_format']==6
    lang=read(R/'lang_verify_audit-rig.json')
    assert not lang['缺项'] and not lang['格式不一致']
    return {'原包外置材质':OLDINFO['资源包']['原包外置材质'],'使用':filename,'格式':6,
      '环境音':'保留关闭状态与格式 6 的 AmbienceSounds 空资源目录。原包没有配置自选音轨。','简中修补域':languages,
      '中文键核对':sum(x['英语键数']for x in lang['覆盖'].values()),'核对域数':len(lang['覆盖']),
      '说明':'以有英文 JSON 的语言键为范围校验简中覆盖及占位符。自定义界面、图片内文字和第三方硬编码内容不都在语言表中。'}



def prepare(scene,strict):
    folder=PROD if strict else G
    table=build_table()
    registry=getregistry(scene)
    src,receipt=verify_sources(folder)
    mods=modmeta(folder,table,src)
    locks=lock(folder,strict)
    pack=material(folder)
    shaders,proof=report_shaders(folder,strict)
    config=config_snapshot(folder,strict)
    runs=read(R/'test_release.json')
    build=read(R/'last_game_build.json')
    current=build['编号']
    assert current==runs['候选摘要']==receipt['受测版本']['候选摘要']
    assert all(digest(inpath(folder,path))==value for path,value in build['游戏文件'].items() if path!='mods/JC-QA.jar'),current
    first=OLDINFO['旧存档只读盘点']
    assert sha1(Path(first['只读来源'])/'level.dat')==first['levelSHA1']
    backup=read(R/'backup_release.json')
    launch=None
    if strict:
        launch=read(R/'production_release.json')
        assert launch['候选摘要']==current and launch['退出码']==0 and launch['通过']
        assert digest(W/launch['日志'])==launch['日志SHA256']
        assert not runs['本次待复核'] and runs['本次连续重读'] and runs['各组最后检查']['parkui']['场景']==scene
        assert all(row['本次通过'] for row in runs['各组最后检查'].values())
        for root in (ROOT/'outputs',DEST/'升级记录'):
            assert digest(root/backup['名称'])==backup['SHA256']
            info=read(root/'回退到0.6.0/变更清单.json')
            assert info['备份']==backup and info['计划']['用途']=='封存'
            for key,h in info['计划']['游戏文件'].items():assert digest(inpath(PROD,key))==h,key
    path=DEST/'.minecraft/assets/indexes'/('1.16.json')
    total=len(set(x['hash']for x in read(path)['objects'].values()))
    stats={'原始JAR':len(table),'按原件分类':dict(collections.Counter(m['去向']for m in table)),
        '部署JAR':len(mods),'按成品分类':dict(collections.Counter(v['构建']for v in mods.values())),
        '原光影项数':len(shaders['原包']),'部署光影ZIP':len(shaders['部署包']),'主资源包':1,
        '原方块名数':len(registry['旧方块数字ID及变体']),'存在同名键':sum(x['目标发现同名']for x in registry['旧方块数字ID及变体']),
        '锁定文件数':len(locks),'唯一游戏资源':total}
    status='已安装并验证启动'if strict else '候选预览，尚未发布'
    tests={'状态':status,'候选摘要':current,'同版专项通过':runs['本次通过组数'],'专项总数':runs['专项总组数'],
        '成功标记种类':runs['本次不同成功标记数'],'重读':runs['本次连续重读'],'光影三场景均通过':shaders['游戏内三维度通过'],
        '交付包启动':launch,'独立复建项数':receipt['独立复建项数'],'复建结论':receipt['比对'],'源码SHA256':receipt['SHA256'],'详表':PROOF}
    report={'本机版本':'0.7.0','生成日期':datetime.date.today().isoformat(),'实例根目录':str(DEST),'原包根目录':str(OLD),'游戏目录':str(PROD),
        '用途':'原 1.10.2 整合包在 1.16.5 上的单人玩法移植。单独运行，个人世界未导入。','环境':OLDINFO['环境'],'统计':stats,
        '原始模组迁移表':table,'部署模组':mods,'光影':shaders,'资源包':pack,'旧存档只读盘点':first,
        '原存档及目标注册表比对':registry,'核验':tests,'部署配置快照':config,'锁定文件':locks,'回退':backup}
    proof={'版本':'0.7.0','核验':tests,'本次实测文件':build,'模组与材质专项':runs,
        '中文键':read(R/'lang_verify_audit-rig.json'),'独立复建':receipt,**proof}
    return report,proof

def sections(d):
    stats=d['统计']
    old=d['旧存档只读盘点']
    pack=d['资源包']
    checks=d['核验']
    env=d['环境']
    g=d['光影']['编译测试']
    counts=stats['按成品分类']
    backup=d['回退']
    tested=checks['同版专项通过']
    allscenes=checks['专项总数']
    groups='、'.join(str(v)+' 个'+k for k,v in counts.items())
    val='、'.join(str(v)+' 项'+k for k,v in checks['复建结论'].items())
    return [
     ('开始游戏',[
        f"使用“启动 Jurassic 1.16.5”快捷方式，或从 {DEST} 打开 HMCL-3.18.0.370.exe。选中 Jurassic-1.16.5，使用自己的账号启动。先新建普通生存世界。开发用的账号、试验世界和验收插件不随升级安装。",
        f"Minecraft {env['Minecraft']} 搭配 Forge {env['Forge']}、OptiFine {env['OptiFine']} 和 64 位 Java 8。HMCL 实例分配 {env['分配内存MiB']} MiB。游戏文件在 {PROD}。如遇启动问题，先保留 logs 下的 latest.log 和 crash-reports 中最新一份报告。",
        f"这次逐项对照 {stats['原始JAR']} 个原模组。新版装入 {stats['部署JAR']} 个 JAR，含{groups}。多个旧模组可以共用一个新库，Pam 的作物、树木和食物也拆成了多个组件。文件名中保留作者的版本字符串，详见迁移表的处理方式和兼容记录。"
     ]),
     ('旧世界请单独保留',[
        f"原包位于 {OLD}。旧存档 tianqi~ 的只读记录包含 {old['区块']:,} 个区块。使用的 {stats['原方块名数']} 个方块名中，当前注册表找到 {stats['存在同名键']} 个同名键。这个数字不能推算存档兼容率。",
        "1.10.2 到 1.16.5 的世界数据版本从 512 变到 2586。旧方块数字 ID 与变体、物品栏、基因、恐龙、机器队列和维度都需要转换。直接载入会有丢失风险。原世界仍用原包打开，本次未把个人存档、皮肤、坐标或测试世界复制到新版。",
        "若后续研究转档，先离线复制整个旧存档并验证备份可读。按清单中的原 ID、变体、出现次数和注册名建转换表，从少量区块验证方块朝向、实体、容器与库存守恒，再扩大到各维度。"
     ]),
     ('侏罗纪实验室',[
        "从 Y 38–59 附近寻找侏罗纪和白垩纪化石，先用石膏绷带包裹再挖。清洗站一桶水洗八份。研磨骨骼等材料可取软组织，普通化石也可能只产燧石或骨粉。新鲜骨骼的组织产出稳定。",
        "向测序仪放入软组织和空白光盘。琥珀与鲜肉改走提取机，蚜虫琥珀提供植物样本。用组合机合并同种光盘，达到 100% 后加入空试管和 DNA 基础材料，在合成仪制成 DNA，默认留出两格空位收取产物和母盘。点合成仪下方的母盘按钮，可把自动合成的母盘送回原料槽，连续制造同种 DNA。目标槽满时暂停。",
        "把恐龙 DNA、培养皿和空注射器送入胚胎机，以鸡蛋钙化，再加泥煤苔孵化。孵化槽温度高于 50 时为雄性。测序仪支持三路，孵化器支持五路，各槽可分别调温。设备上方接原料、侧面接耗材、下方取成品。空手右键取出，潜行空手右键查看队列。",
        "恢复植物时熔炼江蓠制作琼脂培养皿，用空注射器采植物细胞。培养后配合植物 DNA 和空注射器，经胚胎机得到愈伤组织，再种入耕地。",
        "在开阔地放生幼体。潜行放生可保持野性，霸王龙和腕龙不会认主。空手右键给已认主的恐龙下指令，成年后潜行右键看驮包。喂食机上排放肉、下排放植物，留出可走到的浅水岸。持手册右键查看状态。原 2.0.2 没有启用主动交配逻辑，繁育流程以实验室为主。"
     ]),
     ('常用操作',[
        "J 打开地图，B 建航点，Alt+B 查看饰品。Ctrl+] 切换小地图类型。Ctrl+H 打开耐久设置。M 进入冲突配方设置，Alt+V 建造所选结构。若已有个人改键，以游戏内“选项 → 控制”为准。",
        "鼠标放在物品上按分号查看 JEI 配方，U 查看用途。按住 R 打开十槽轮盘，点空槽添加动作，Shift 加点击编辑。若飞艇货舱同键，驾驶时优先打开货舱。分开绑定后两者均可用。",
        "望远镜右键观察，滚轮变焦，K 锁定，N 夜视，Alt+I 查看信息，Shift+P 标记，O 管理标记。沉浸式制作使用 P 放置，左右方括号切换。饰物摆放默认使用左 Shift 配合右键。",
        "按包内旧配置保留 11 格巨型箱上限、16 和 64 格建造杖、每小季节 5 天等设置。环境音包没有自选音轨，初始关闭。建议在新世界先试验口渴、温度与食物衰减，再规划农场和远行。"
     ]),
     ('光影与材质',[
        f"默认开启 Chocapic13 V9 Ultra。可在“选项 → 视频设置 → 光影”切换或关闭。切换会重建渲染资源，等画面恢复再切换下一项。老机器可先尝试同系列较低档位，遇到黑屏可在退出游戏后备份 optionsshaders.txt，将 shaderPack 设成 OFF。",
        f"原有 84 项中有 83 种不同源码，现有 75 个可选 ZIP。原名称和新文件的对应关系见光影表。在 {g['设备']['GPU']} 上离线检查 {g['阶段']} 个着色阶段、{g['程序']} 个程序，错误 {g['错误']}。当前已有 {checks['光影三场景均通过']} 包通过主世界白天、下界和末地实拍。测试采用固定视角，不能覆盖所有显卡、选项和天气。",
        f"旧包原本没有独立选中的外置材质。新版开启格式 6 的 {pack['使用']}，补中文、模型和资源兼容。核对了 {pack['核对域数']} 个域的 {pack['中文键核对']:,} 个英文键，简中无缺键或格式占位符差异。图片中的文字、硬编码内容和译文质量需要另看实际界面。"
     ]),
     ('验收与适用范围',[
        f"本版状态为{checks['状态']}。同一组模组和材质通过 {tested}/{allscenes} 组专项，记录 {checks['成功标记种类']} 种不同成功标记。游戏测试覆盖单人集成服务端、客户端操作、同世界重读和正常退出。部分步骤直接调用接口或加速加工。离线测试不验证公网认证、他人服务器、长期平衡或所有组合。",
        f"原包已登记的物品和玩法优先保留。旧版未启用的分支不作为默认新功能。重写部分按新版图形、物品标签、FE 能量和能力接口实现，无法据此保证上游之外的旧附属可直接运行。菜单布局、动画、AI 的长期行为与原包可能有差异。每项沿革和过往问题见 {MANIFEST}，本批实测以 {PROOF} 中的专项结论和哈希为准。",
        f"校验时在本目录运行 python -X utf8 .\\校验整合包.py。程序只读比对 {stats['锁定文件数']} 个锁定文件和 {stats['唯一游戏资源']:,} 个唯一资源，也会报告新增 JAR 和 ZIP。个人配置与存档可变，不纳入锁定。建议使用 Python 3.12。"
     ]),
     ('回到先前的本地版本',[
        f"回退只适用于本机 1.16.5 的 0.7.0 和 0.6.0 间变更。先完全退出游戏，单独备份要保留的世界。保留同目录的 {backup['名称']} 和“回退到0.6.0”文件夹。备份含上一版的 {backup['原件数']} 个原件，包括旧文档。",
        "在“回退到0.6.0”目录用 PowerShell 运行 .\\回退.ps1 预览。如确认要恢复，运行 .\\回退.ps1 -Apply。脚本会校验原件和路径，保留被换下的文件。若报告冲突，先对比个人修改，保留冲突文件和备份。回退后使用压缩包中“记录”目录的旧版校验器、迁移清单和说明。",
        "回退脚本不转换存档。在较新版本中保存的世界不要直接交给较旧版本打开。"
     ]),
     ('复建和后续升级',[
        f"将 {SOURCE} 解压到游戏目录以外的短路径，先看 README.md。保留两版整合包及所列上游原件。复建时使用 Python 3.12、JDK 8 和 JDK 21，运行 python -B .\\rebuild.py --help 查看路径选项。本轮独立复建 {checks['独立复建项数']} 项，{val}。单独比对归档内每个文件可区分时间戳或压缩方式变化。",
        "升级前为每个原模组锁定文件哈希、依赖、真实注册表、已用配置和可观察行为。先取同项目在目标 Forge 上的成品，核对作者拆分、合并及依赖变化。缺版时先确认旧入口已注册并实际可达，保留样本和素材来源，分开移植存档结构、服务端计算与客户端界面。",
        "先在隔离目录装最小组合，再逐组加入配方、能源、机器、地图、键位和材质。对每条链同时测空槽、满槽、取消、权限、重载和自动化。按真实输入检验有无配方遮挡。检查一次操作前后原料、容器、耐久和能量总量。把失败用例保留为以后每版的回归项。",
        "新版本注册名和标签可能改变，界面、网络、数据生成、模型与光影宏都要重新核对。对光影检查 ZIP 中的真实目录项、各维度是否加载非空程序、低分辨率边缘和切换后的稳定帧。语言校验同时核对参数顺序，再看截图上的遮挡与截断。",
        "冻结源码、测试代码、运行文件和配置的同一批哈希。游戏测试只接受相同成品的结果。独立复建后再逐文件部署，排除测试插件、临时配置和世界。最后用干净启动、回退演练和原包校验形成下一次升级的基准。"
     ])
    ]



def md(d):
    h=d['核验']
    lines=['# Jurassic 1.16.5 升级总结','',f"本地版 0.7.0 · {h['状态']} · {d['生成日期']} · 测试编号 {h['候选摘要']}",'',
        f'[打开离线手册]({HTML}) · [迁移清单]({MANIFEST}) · [实测记录]({PROOF}) · [本地移植源码与复建工具]({SOURCE})','']
    for heading,paras in sections(d):
        lines+=['## '+heading,'']
        for p in paras:lines+=[p,'']
    lines+=['## 逐项迁移','', '项目地址、源文件 SHA-256、逐项测试记录和成品哈希都在迁移清单中。表格中的历史记录仅说明历次验证范围。','',
        '|序号|原模组|处理方式|本版内容和差异|','|---:|---|---|---|']
    for m in d['原始模组迁移表']:
        lines.append('| '+' | '.join(str(m[key]).replace('|',r'\|').replace('\n',' ') for key in ['序号','项目','去向','说明'])+' |')
    lines+=['','## 光影名称对照','', '|原条目|1.16.5 文件|实测场景|','|---|---|---|']
    for m in d['光影']['原包']:
        n=m['升级文件']
        done='、'.join(d['光影']['部署包'][n]['游戏内通过场景']) or '待核验'
        lines.append(f"| {m['原文件']} | {n} | {done} |")
    return '\n'.join(lines)+'\n'

def handbook(d):
    from html import escape as e
    t=d['核验']
    def link(url,text):
        if not url or not url.startswith('https://'):return ''
        return f'<a href="{e(url)}" target="_blank" rel="noopener noreferrer">{text} ↗</a>'
    html=[]
    def add(part):html.append(part)
    add('<!doctype html><html lang="zh-CN"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Jurassic 1.16.5 · 升级手册</title>')
    add("""<style>
*{box-sizing:border-box}
:root{--ink:#173b31;--green:#125945;--note:#52645c;--line:#cbd8ca;--light:#e4ebd9;--sand:#f8f7f0;--warm:#96502c;color-scheme:light}
html{scroll-padding-top:5rem}
body{margin:0;background:var(--sand);color:var(--ink);font:16px/1.82 "Microsoft YaHei UI","PingFang SC",sans-serif;overflow-wrap:anywhere}
.wrap{max-width:1160px;width:92%;margin:auto}
header{background:#123e33;color:#f5f7eb;padding:46px 0 38px}
header .wrap{display:flex;align-items:center;justify-content:space-between;gap:30px}
header p{margin:5px 0;color:#d5e4d5}
header b{letter-spacing:.2em;font-size:.82rem;color:#f6cc97}
header h1{margin:12px 0 2px;line-height:1.22;font-size:clamp(2rem,5.2vw,4rem);font-family:Georgia,"Microsoft YaHei",sans-serif}
header span{font-family:"Microsoft YaHei",sans-serif;font-size:.49em;font-weight:500;white-space:nowrap}
header svg{max-width:32%;min-width:185px}
a{color:var(--green);text-decoration-thickness:1px;text-underline-offset:4px}
a:focus-visible,button:focus-visible,summary:focus-visible,input:focus-visible,select:focus-visible{outline:3px solid #df8a33;outline-offset:3px}
nav{position:sticky;top:0;z-index:2;background:#fffef8;border-bottom:1px solid var(--line)}
nav .wrap{display:flex;gap:26px;overflow:auto;padding:14px 2px;white-space:nowrap}
nav a{text-decoration:none;font-weight:600}
nav a:hover,nav a:focus{text-decoration:underline}
main{padding-bottom:64px}
.meter{display:grid;grid-template-columns:repeat(4,1fr);border-bottom:1px solid var(--line);padding:24px 0;gap:16px;color:var(--note)}
.meter strong{display:block;font:600 2.1rem/1.3 Georgia,serif;color:var(--ink)}
article{max-width:80ch}
h2{margin:42px 0 10px;line-height:1.5;font-size:1.6rem}
article h2{border-left:5px solid var(--green);padding-left:14px}
article p{margin:14px 0}
.warn{border-left:5px solid #b97441;background:#f5e9d8;padding:14px 24px;margin-top:28px}
.warn h2{margin:6px 0;border:none;padding:0;color:#743a21}
.quick{display:flex;flex-wrap:wrap;gap:6px 20px;padding:15px 0}
aside,.note,small{color:var(--note);font-size:.9rem}
.find{display:flex;align-items:center;flex-wrap:wrap;gap:10px;padding:16px 0}
input,select,button{border:1px solid #799787;border-radius:5px;background:#fff;color:var(--ink);padding:10px 15px;font:inherit;line-height:1.45;min-height:48px}
input{flex:1;min-width:190px}
select,button,summary{cursor:pointer}
button:hover{background:var(--light)}
details{border-top:1px solid var(--line)}
summary{padding:16px 8px;color:var(--green);font-weight:bold}
summary:hover,details[open] summary{background:#eef2e6}
summary span{display:inline-block;min-width:45px;font:normal 1.08rem Georgia,serif;color:var(--note)}
summary em{font-weight:normal;font-style:normal;font-size:.86rem;margin-left:12px;color:var(--warm)}
.body{padding:1px 20px 24px;border-left:3px solid #a8bead}
.body a{margin-right:20px}
code{font: .92em/1.5 Consolas,monospace;color:var(--green)}
ol,ul{padding-left:1.5em}
li{margin:5px 0}
table{border-collapse:collapse;width:100%;font-size:.95rem;table-layout:fixed}
th,td{text-align:left;padding:13px 14px;border-bottom:1px solid var(--line);vertical-align:top}
th{background:var(--light)}
th:last-child{width:21%}
tbody tr:hover{background:#f0f3e7}
footer{margin-top:36px;padding-top:24px;border-top:2px solid var(--ink)}
[hidden]{display:none!important}
@media(max-width:660px){header{padding:26px 0}header svg{display:none}.meter{grid-template-columns:1fr 1fr}.meter strong{font-size:1.7rem}nav .wrap{gap:18px}h2{font-size:1.38rem}input{width:100%;flex:1 1 100%}.warn{padding:12px 16px}td,th{padding:8px 6px}th:last-child{width:25%}.body{padding:1px 12px 18px}table{font-size:.82rem}summary span{min-width:30px}}
@media print{body{font-size:10pt;background:white}header,header p,header b{color:black;background:none}nav,.find,svg{display:none}#mods,#shaders{break-before:page}.meter,details,tr{break-inside:avoid}details>div{display:block!important}}
</style><body><header id="top"><div class="wrap"><div><b>整合包升级记录　 /　 本地版 0.7.0</b>
<h1>Jurassic 1.16.5 <span>升级手册</span></h1>""")
    add(f"<p>{t['状态']}　 ·　 {d['生成日期']}　 ·　 Forge 36.2.42</p></div>")
    add("""<svg viewBox="0 0 340 172" aria-hidden="true" fill="none" stroke="#a2c6a7" stroke-width="2">
<g opacity=".32"><path d="M8 39H331M8 84H331M8 129H331M62 9V162M116 9V162M170 9V162M224 9V162M278 9V162" stroke-dasharray="3 7"/></g>
<g stroke-linejoin="round" stroke-linecap="round"><path d="M14 69Q55 92 102 59T202 65Q222 66 242 31L260 19 299 21 322 38 315 45 276 45 299 55 312 55 303 62 274 61 250 86 214 97 185 95 168 111 184 145 200 148 205 153 171 153 139 116 121 124 112 146 123 154 96 154 100 138 101 115 114 95Q92 89 61 90T14 69Z" stroke-width="3" fill="#184936"/>
<path d="M20 73Q68 88 105 70T198 74Q230 79 257 38L270 34M119 98Q150 110 180 87M143 107Q135 76 160 70M185 74Q187 84 179 89M189 94L203 112 213 105 222 111M208 97L217 100 224 96M262 45L272 54M293 35L302 33M95 79L93 88M105 74L102 86M116 69L114 88M127 67L125 90M138 65L135 91M151 64L149 76M160 63L160 70M171 65L171 79M179 67L179 81M199 77L196 91M208 77L204 88M215 73L214 85M224 68L230 79M233 61L242 69M240 52L248 58M249 45L255 50"/>
<circle cx="270" cy="32" r="5" fill="#f3c486" stroke="none"/></g></svg></div></header>
<nav aria-label="章节"><div class="wrap"><a href="#go">开始游戏</a><a href="#lab">实验室</a><a href="#keys">按键</a><a href="#mods">模组查询</a><a href="#shaders">光影对照</a><a href="#check">验收</a><a href="#undo">回退</a><a href="#next">复建</a></div></nav>
<main class="wrap"><div class="meter">""")
    for number,name in [('62 → 74','原模组 → 新版 JAR'),(f"{t['同版专项通过']}/{t['专项总数']}",'游戏专项通过'),(f"{t['光影三场景均通过']}/75",'光影三维度通过'),(str(t['独立复建项数']),'独立复建通过')]:
        add(f'<div><strong>{number}</strong>{name}</div>')
    add('</div><div class="quick">')
    for fname,title in [(GUIDE,'文字版总结'),(MANIFEST,'完整清单'),(PROOF,'实测记录'),(SOURCE,'源码和复建工具')]:
        add(f'<a href="{e(fname)}">{title}</a>')
    add('</div>')
    chapters=sections(d)
    def chapter(i):
        key=['go','world','lab','keys','picture','check','undo','next'][i]
        name,paras=chapters[i]
        style='warn' if i==1 else 'normal'
        add(f'<article id="{key}" class="{style}"><h2>{e(name)}</h2>')
        for p in paras:add('<p>'+e(p)+'</p>')
        add('</article>')
    for i in range(4):chapter(i)
    add("""<section id="mods"><h2>模组查询</h2><aside>展开项目可看迁移说明、成品文件和历次测试记录。历史问题按先后保留，当前结果见验收。</aside>
<div class="find"><input type="search" aria-label="查找模组" id="mq" placeholder="输入名称、功能或 JAR 文件名"><select aria-label="处理方式" id="kind"><option value="">全部方式</option>""")
    for k,v in d['统计']['按原件分类'].items():add(f'<option value="{e(k)}">{e(k)} · {v}</option>')
    add('</select><button id="clear" type="button">重置</button><output id="count" aria-live="polite">62 项</output></div>')
    for m in d['原始模组迁移表']:
        add(f'<details data-kind="{e(m["去向"])}"><summary><span>{m["序号"]:02d}</span>{e(m["项目"])}<em>{e(m["去向"])}</em></summary><div class="body">')
        add(f'<p>{e(m["说明"])}</p><small>原始文件</small><br><code>{e(m["原文件"])}</code><p>')
        add(link(m['项目地址'],'项目页')+link(m['源码线索'],'源码线索')+'</p>')
        if m['部署文件']:
            add('<b>安装文件</b><ul>')
            for n in m['部署文件']:
                info=d['部署模组'][n]
                add(f'<li><code>{e(n)}</code>　<small>{e(info["构建"])}</small></li>')
            add('</ul>')
        add('<b>历次核验</b><ol class="note">')
        for v in m['核验记录']:add('<li>'+e(v)+'</li>')
        add('</ol></div></details>')
    add('</section>')
    chapter(4)
    add("""<section id="shaders"><h2>光影对照</h2><aside>按原目录逐项保留名称。多个旧档位可指向同一个新包。实拍分为主世界白天、下界和末地。</aside>
<div class="find"><input type="search" aria-label="查找光影" id="sq" placeholder="输入原包名或新的 ZIP 文件名"><button type="button" id="sclear">重置</button><output aria-live="polite" id="scount">84 项</output></div><table>
<thead><tr><th>原条目</th><th>1.16.5 光影</th><th>实测通过</th></tr></thead><tbody>""")
    for x in d['光影']['原包']:
        k=x['升级文件']
        r=d['光影']['部署包'][k]
        good=[name for code,name in [('DAY','白天'),('NETHER','下界'),('END','末地')]if code in r['游戏内通过场景']]
        add(f'<tr><td>{e(x["原文件"])}</td><td>{e(k)}</td><td>{"、".join(good) or "待核验"}</td></tr>')
    add('</tbody></table></section>')
    for i in range(5,len(chapters)):chapter(i)
    add(f'<footer><a href="#top">返回顶部 ↑</a>　 ·　 实测编号 <code>{t["候选摘要"]}</code><p class="note">本地离线文档。仅在主动点击项目页或源码线索后才会访问外部网站。</p></footer></main>')
    add("""<script>
const byId = id => document.getElementById(id)
function initSearch(inputId,selector,labelId,clearId,filterId){
 const input=byId(inputId), label=byId(labelId), filter=filterId && byId(filterId)
 const rows=Array.from(document.querySelectorAll(selector),el=>[el,el.textContent.toLowerCase()])
 function update(){
   const terms=input.value.trim().toLowerCase().split(/\\s+/)
   let count=0
   for(const [row,txt] of rows){
     row.hidden=!!((filter && filter.value && row.dataset.kind!==filter.value)||terms.some(t=>!txt.includes(t)))
     if(!row.hidden)count++
   }
   label.textContent=count?count+' / '+rows.length+' 项':'没有匹配项，请换一个关键词'
 }
 input.addEventListener('input',update)
 if(filter)filter.addEventListener('change',update)
 byId(clearId).addEventListener('click',()=>{input.value='';if(filter)filter.value='';update();input.focus()})
 update()
}
initSearch('mq','#mods details','count','clear','kind')
initSearch('sq','#shaders tbody tr','scount','sclear')
</script></body></html>""")
    return '\n'.join(html)



def publish(d,proof,installed):
    out=OUT
    safeput(out/MANIFEST,enc(d))
    safeput(out/PROOF,enc(proof))
    safeput(out/GUIDE,md(d).encode('utf8'))
    html=handbook(d)
    assert html.count('<details ')==62 and html.count('<tr>')==85 and html.count('<section ')==2
    assert '<script src='not in html and not any('/qa/'in x for x in d['锁定文件'])
    safeput(out/HTML,html.encode('utf8'))
    safeput(out/'校验整合包.py',(W/'check.py').read_bytes())
    hashes={p:meta(out/p) for p in FILES}
    if installed:
        subprocess.run([sys.executable,'-X','utf8',out/'校验整合包.py',DEST],check=True)
        targets=[DEST/'升级记录',ROOT/'outputs']
        for folder in targets:
            for n,info in hashes.items():
                dst=folder/n
                if dst.exists()and meta(dst)!=info:
                    base=B/'outputs'/n
                    saved=R/'已交付'/digest(dst)[:16]/n
                    if not base.is_file()or digest(base)!=digest(dst):safeput(saved,dst.read_bytes())
        for folder in targets:
            for n in FILES:safeput(folder/n,(out/n).read_bytes())
            assert {p:meta(folder/p)for p in FILES}==hashes
        safeput(R/'published_release.json',enc({'候选摘要':d['核验']['候选摘要'],'双盘文件':hashes}))
    print(out)
    print(d['核验']['状态'],d['核验']['候选摘要'],d['核验']['同版专项通过'],'个专项',d['核验']['光影三场景均通过'],'个光影')
    for name,info in hashes.items():print(name,info['字节'],info['SHA256'][:16])
if __name__=='__main__':
    arg=argparse.ArgumentParser(description=__doc__)
    arg.add_argument('--installed',action='store_true',help='正式版已安装并通过启动验收之后，校验并写入两个交付目录')
    arg.add_argument('--scene',help='读取已在独立实例保存的 parkui 测试场景注册表')
    args=arg.parse_args()
    scene=args.scene or read(R/'test_release.json')['各组最后检查']['parkui']['场景']
    publish(*prepare(scene,args.installed),args.installed)

