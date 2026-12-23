from base import *
from collections import Counter
import re
dest=W.parent/'outputs'
dest.mkdir(exist_ok=True)
mods=g/'mods'
orig=src/'.minecraft/mods'
def h(f):return hashlib.sha256(f.read_bytes()).hexdigest()
def record(f):return {'SHA256':h(f),'字节':f.stat().st_size}
def label(p):return p.relative_to(out).as_posix()
def info(f):return load(W/(f+'.json'))
shader=info('sh/report')
world=info('world')
opt=shader['光影加载器']
source=info('a/report')+info('b/report')
cases={x['original']:x for x in info('sh/mods-report')}
changes={
'ActuallyAdditions':('作者开发分支编译','ActuallyAdditions-1.16.5-1.1.52-local.jar','取自作者 1.16 分支的开发快照。移除失效装饰请求，修复客户端存储、同步和模型。未发布的功能仍有缺口。'),
'Immersive-Craft':('本地移植','ImmersiveCraft-LocalPort-1.16.5-0.2.0.jar','世界内工作台分九格存取，潜行空手右键合成。炉子从西向东依次为输入、燃料、产物。含箱、柜、架和放置台。补回地表和洞穴石块、投石、树下枯枝、拾取与按根燃烧。多方块交互和火焰蔓延尚有差异。'),
'Totemic':('本地移植','Totemic-LocalPort-1.16.5-0.2.0.jar','7 种图腾效果、笛、摇铃、鼓、风铃、手册及原版 7 种仪式。已实现野牛、Baykok、灵弓和双格帐篷。帐篷结构、动画、战斗和仪式节奏与原版有差异。'),
'Sonar-Core':('本地移植','SonarCore-LocalPort-1.16.5-0.2.0.jar','保留 66 个建筑方块，包括强化材料及楼梯、栅栏、门，16 色稳定石和两类玻璃。未复刻所有 API 或动态连接材质。'),
'MalisisCore':('无依赖退役',None,'旧包除自身外未发现直接引用，现有模组未要求该库。未提供供其他附属复用的 MalisisCore API。'),
'h3ntlibs':('依赖内置','jurassic_ribbons-1.16.5-1.0.0.jar','原 TwinTails 所需逻辑已在发圈移植中实现，不提供独立 h3nt 库。'),
'JurassiCraft':('本地移植','JurassiCraft-LocalPort-1.16.5-0.6.0.jar','7 种恐龙、古植物、矿石、清洗和 DNA 实验线、同种光盘合并、孵化、喂食机和园区标牌。加入自动槽位与漏斗、序列继承、饮水、规则及四座吉普。实验界面、性状、AI 和装饰仍有差异。原版未注册实际杂交物种。'),
'llibrary':('依赖内置','JurassiCraft-LocalPort-1.16.5-0.6.0.jar','本地模型转换、姿态插值和 Forge 渲染替代该包使用的功能，未提供兼容其他模组的 LLibrary。'),
'OptiFine':('同项目',opt['文件'],'使用 1.16.5 HD U G8，沿用单独 JAR 加载。与 Forge 36.2.42 联测。')
}
for name,title,project in [('JurassiCraft-2.0.2-1.10.2.jar','JurassiCraft','https://www.curseforge.com/minecraft/mc-mods/jurassicraft'),('llibrary-1.5.1-1.10.2.jar','LLibrary','https://www.curseforge.com/minecraft/mc-mods/llibrary'),('OptiFine_1.10.2_HD_U_C2.jar','OptiFine',opt['版本页'])]:
 source.append(dict(original=name,title=title,project=project))
patches={'pamhc2foodextended':'修正棉花糖所在命名空间和三明治原料类型','corail_recycler':'替换无法解析的简中 JSON','Immersive-Vehicles':'钥匙配方使用 minecraft:clay_ball，避免空标签 forge:clay','CyclopsCore':'去除访问转换配置中的孤立反引号','MTS-Official':'将发动机模型被误判为履带的 roller 组改为 pulley','WaterStrainer':'蠕虫箱模型替换无效的 #missing 引用','Ambience':'陶笛模型替换无效的 #missing 引用'}
actual={x.name:x for x in mods.glob('*.jar') if x.name!='JC-QA.jar'}
table=[]; links={}; local=set()
for row in sorted(source,key=lambda r:r['original'].casefold()):
 n=row['original'];f=orig/n
 stage=row.get('status');stage={'local_port':'本地移植','downloaded':'同项目'}.get(stage,stage)
 notes=row.get('note') or row.get('notes') or ''
 title=(row.get('title') or row['project']).strip().replace(' [1.12 only]','')
 project=row.get('projectURL') or row.get('project')
 files=[d['file'] for d in row.get('files',[])]
 for d in row.get('files',[]):
  if d.get('url'):links[d['file']]=d['url']
 upstream=row.get('source')
 if n in cases:
  a=cases[n]; stage='本地移植';files=[a['file']];notes=a['实现']+a['差异']
 for k,(typ,file,note) in changes.items():
  if n.startswith(k):stage=typ;files=[file] if file else [];notes=note
 if n.startswith('ActuallyAdditions'):upstream='https://github.com/Ellpeck/ActuallyAdditions/tree/69c362c41e7cd797a051fed185065e68939e96f4'
 if n.startswith('OptiFine'):links[opt['文件']]=opt['下载入口']
 if n.startswith('Forestry'):stage='作者开发版'
 if stage=='本地移植':local.update(files)
 assert stage not in ['pending','待移植',None],n
 oldh=h(f);assert oldh==(row.get('originalSHA256') or row.get('original_sha256') or oldh),n
 for prefix,detail in {
  "Binocular-":"右键观察，滚轮变焦，L 锁定，N 夜视，I 测距，P 记录目标，O 查看、删除和按权限传送。记录保存到望远镜，限当前维度六处。",
  "Custom-Drones":"四级无人机及 42 种模块，加入最多 32 点的巡航路径、染料及 RGB 涂装。仍使用同级部件、简化的机体与工作台，精细姿态、独立模块面板和旧机体存档未恢复。",
  "cyberware-":"40 种义体、供电及排异、机械僵尸、经验胶囊、抑制药。手术台可按部件回收，拆机械眼前先拆附属。原生器官、人体模型和跨模组接口尚有缺口。",
  "Durability Show":"装备与双手耐久度，H 显隐，Shift+H 调整位置和颜色，支持渐入滑动与配置保存。",
  "VeinMiner":"按住重音键挖掘，Ctrl 加重音键配置模式。/veinminer 提供模式、范围、数量、名单及读写命令。类别使用新版标签和注册名，设置文件格式有变化。",
  "ViesCraft":"潜行投出飞艇，右键登艇，WASD、空格、X 操纵。可载一名驾驶员和一只牵绳小动物，支持九格货舱。损毁爆炸不破坏地形。"
 }.items():
  if n.startswith(prefix):notes=detail
 table.append(dict(项目=title,原文件=n,原文件SHA256=oldh,去向=stage,部署文件=files,说明=notes,项目地址=project if project and project.startswith('http') else None,源码线索=upstream if upstream and upstream.startswith('http') else None))
assert len(table)==len(set(i['原文件'] for i in table))==62
assert {x.relative_to(orig).as_posix() for x in orig.rglob('*.jar')}=={i['原文件'] for i in table}
expected=set(f for i in table for f in i['部署文件'])
assert expected==set(actual),(expected-set(actual),set(actual)-expected)
assert h(mods/opt['文件'])==opt['SHA256']
modsinfo={}
for name,f in sorted(actual.items()):
 a=record(f)
 patch=next((s for p,s in patches.items() if name.startswith(p)),None)
 if patch:
  inp=next(W/x/'mods'/name for x in ('a','b') if (W/x/'mods'/name).is_file())
  a.update(本机修正=patch,修正前SHA256=h(inp))
 if name in links:a.update(下载或发布页=links[name])
 if name in local:a.update(构建='本机源码移植')
 elif name.startswith('ActuallyAdditions'):a.update(构建='上游开发分支加本机补丁')
 elif '下载或发布页' not in a:print('无独立下载链接',name)
 with zipfile.ZipFile(f) as z:
  assert 'META-INF/mods.toml' in z.namelist() or name.startswith(('OptiFine','MTS-Official','CustomSkinLoader','baublesinterface')),name
  if 'META-INF/mods.toml' in z.namelist():
   a['声明ID']=re.findall(r'(?m)^\s*modId\s*=\s*["\']([^"\']+)["\']',z.read('META-INF/mods.toml').decode('utf8',errors='replace').split('[[dependencies')[0])
  if name in local:
   a.update(类文件=sum(fn.endswith('.class') for fn in z.namelist()),配方=sum('/recipes/' in fn and fn.endswith('.json') and not '/advancements/' in fn for fn in z.namelist()))
 modsinfo[name]=a
for p in (g/'shaderpacks').glob('*.zip'):assert h(p)==shader['部署包'][p.name]['部署SHA256'],p
assert set(p.name for p in (g/'shaderpacks').glob('*.zip'))==set(shader['部署包'])
assert len(shader['原包'])==84 and all(x['升级文件'] in shader['部署包'] for x in shader['原包'])
j=load(g/(nm+'.json'))
assert sha(g/(nm+'.jar'))==j['downloads']['client']['sha1']
idx=mc/'assets/indexes'/(j['assets']+'.json')
assert sha(idx)==j['assetIndex']['sha1']
for item in j['libraries']:
 meta=item['downloads'].get('artifact')
 if meta and meta.get('sha1'):assert sha(lib/meta['path'])==meta['sha1']
locked=[*actual.values(),*g.glob('*.jar'),g/(nm+'.json'),*out.glob('HMCL-*.exe'),idx,*lib.rglob('*'),*(mc/'assets/log_configs').glob('*'),*(out/'.hmcl/dependencies').rglob('*.jar'),*(g/'resourcepacks').rglob('*'),*(g/'shaderpacks').glob('*.zip')]
locks={label(f):record(f) for f in sorted(locked) if f.is_file()}
print('原件',len(table),Counter(i['去向'] for i in table),'部署',len(actual),'本地构建',len(local),'光影',len(shader['部署包']),'锁定',len(locks))
print(modsinfo['JurassiCraft-LocalPort-1.16.5-0.6.0.jar'])

reg=info('registry')
ns=reg['输入方块按命名空间汇总']; metadata=reg['旧方块数字ID及变体']
matching=sum(int(x['目标发现同名']) for x in metadata)
assert reg['测试存档记录的模组版本'].get('jurassicraft')=='0.6.0'
records={}
for title,log in info('tests').items():
 f=W/log
 lines=f.read_text('utf8',errors='replace').splitlines()
 subset=[line.strip()[:500] for line in lines if any(word in line for word in ['Loaded shaderpack:','Forge mod loading,','MC_VERSION','Reloading ResourceManager: Default, Mod Resources,','All chunks are saved','JC_QA ','Stopping!','Set ForgeConfig.CLIENT.forgeLightPipelineEnabled','/ERROR]','/FATAL]'])]
 assert any('Stopping!' in l for l in lines) and not any('/FATAL]' in l for l in lines)
 if title.startswith('世界'):
  for word in ['JC_QA HIVE OK','JC_QA RUBBLE OK','JC_QA SURGERY OK','JC_QA DRONE OK','JC_QA VEIN OK','JC_QA AIRSHIP cargo OK','JC_QA TOTEMIC OK','JC_QA GENETICS OK','JC_QA QUEUE OK','JC_QA JEEP 4 seats OK','JC_QA CLEAN OK','JC_QA FEED OK wheat=8->','JC_QA FIGURES states=56','JC_QA LAB 7x7','JC_QA WORLD OK','JC_QA RETURN OK','JC_QA spawned=7']:
   assert any(word in l for l in lines),(title,word)
  assert not any('JC_QA' in l and ('MISSING' in l or 'missing' in l) for l in lines)
  assert len({l.split('JC_QA DNA ')[-1].split(' ')[0] for l in lines if 'JC_QA DNA ' in l})==7
 elif title=='交付包启动':
  assert not any('JC_QA' in l for l in lines) and any('forgeLightPipelineEnabled' in l for l in lines)
 records[title]={'日志SHA256':h(f),'关键日志':subset}
assert not (mods/'JC-QA.jar').exists()
assert not (g/'saves/QA_Jurassic_1165').exists()
note=out/'升级记录'
note.mkdir(exist_ok=True)
def export(name):
 f=dest/name
 shutil.copyfile(f,note/name)
summary={'本轮修订':info('round6'),'生成日期':'2026-12-18','实例根目录':str(out),'原包根目录':str(src),'游戏目录':str(g),'用途':'本机可启动的玩法移植版。旧包需单独保留，不用于覆盖旧存档。','环境':{'Minecraft':'1.16.5','Forge':'36.2.42','Java':'1.8.0_513 64 位','HMCL':'3.18.0.370','OptiFine':'HD U G8','语言':'zh_cn','分配内存MiB':6144,'原DataVersion':512,'新DataVersion':2586},'统计':{'原始JAR':len(table),'按原件分类':dict(Counter(i['去向'] for i in table)),'部署JAR':len(actual),'源码重写JAR':len(local),'作者分支本机编译':1,'原光影项数':len(shader['原包']),'部署光影ZIP':len(shader['部署包']),'主资源包':1,'原方块名数':len(metadata),'存在同名键':matching},'原始模组迁移表':table,'部署模组':modsinfo,'光影':shader,'资源包':{'原包外置材质':'原 resourcepacks 目录为空，旧设置未选用资源包','使用':'Jurassic-Fixes-1.16.5.zip','格式':6,'内容':'林业中文补充、Corail 中文修正、Dynamic Lights 和 Placeable Items 模型修正','环境音':'AmbienceSounds 为空接口，enabled=false'},'旧存档只读盘点':world,'原存档及目标注册表比对':reg,'核验':records,'部署配置快照':{p.name:p.read_text('utf-8-sig').splitlines() for p in [g/'options.txt',g/'optionsshaders.txt',g/'ambience_music/ambience.properties']},'锁定文件':locks}
dump(dest/'Jurassic-1.16.5-迁移清单.json',summary)
shutil.copyfile(W/'check.py',dest/'校验整合包.py')
def esc(x):return x.replace('|','\\|').replace('\n',' ')
def cell(i):
 label=esc(i['项目'])
 if i['项目地址']:label='['+label+']('+i['项目地址']+')'
 files='<br>'.join('§'+f+'§' for f in i['部署文件']) or '—'
 return '| '+label+' | '+i['去向']+' | '+files+' | '+esc(i['说明'] or '沿用目标版本实现。')+' |'
attachment='\n'.join(cell(i) for i in table)
prt='\n'.join('| §'+p+'§ | '+a['本机修正']+' |' for p,a in modsinfo.items() if '本机修正' in a)
worlddata='\n'.join(f"| {k} | {world['各命名空间方块数'].get(k,0):,} | {v['原名数']} | {v['目标同名数']} | {v['缺同名方块总量']:,} |" for k,v in sorted(ns.items(),key=lambda pair:-world['各命名空间方块数'].get(pair[0],0)))
assets=len({i['hash'] for i in load(idx)['objects'].values()})
md=(W/'guide.md').read_text('utf-8-sig')
for key,val in {'TABLE':attachment,'FIX':prt,'WORLD':worlddata,'MATCH':matching,'MISSING':len(metadata)-matching,'LOCK':len(locks),'ASSETS':f'{assets:,}','ROOT':str(out),'OLD':str(src),'GAME':str(g),'JCKEYS':ns['jurassicraft']['原名数'],'JCMATCH':ns['jurassicraft']['目标同名数'],'JCRECIPES':modsinfo['JurassiCraft-LocalPort-1.16.5-0.6.0.jar']['配方']}.items():md=md.replace('@@'+key+'@@',str(val))
assert '@@' not in md
(dest/'Jurassic-1.16.5-升级总结.md').write_text(md.replace('§',chr(96)),encoding='utf8')
for name in ['Jurassic-1.16.5-升级总结.md','Jurassic-1.16.5-迁移清单.json','校验整合包.py','Jurassic-1.16.5-本地移植源码与复建工具.zip']:export(name)

