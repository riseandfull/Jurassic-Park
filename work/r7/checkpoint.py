"""手动保存开发检查点。两个位置保留同一份源码快照和按内容去重的本地成品。"""
from pathlib import Path
import io,os,zipfile,json,hashlib,sys,shutil,datetime,re
W=Path(__file__).resolve().parents[1]
ROOT=W.parent
DEST=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic-1.16.5')
LOCAL=ROOT/'outputs'/'开发检查点'
MIRROR=DEST/'升级记录'/'开发检查点'
def sha(data):return hashlib.sha256(data).hexdigest()
def digest(p):
 h=hashlib.sha256()
 with p.open('rb') as f:
  for chunk in iter(lambda:f.read(1024*1024),b''):h.update(chunk)
 return h.hexdigest()
def safeput(path,data):
 path.parent.mkdir(exist_ok=True,parents=True)
 tmp=path.with_name(path.name+'.writing-'+str(os.getpid()))
 with tmp.open('wb') as f:f.write(data);f.flush();os.fsync(f.fileno())
 assert digest(tmp)==sha(data)
 tmp.replace(path)
def enc(obj):return json.dumps(obj,ensure_ascii=False,indent=2).encode('utf8')
def sources():
 for d in ['a/ports','b/ports','jc/src','sh/ports','sh/shader-src','local/src','aa/ports','r7/swarm/forest/src','r7/swarm/skin/src','r7/swarm/tconstruct/src','r7/swarm/classic/src','r7/swarm/classic/staging/config','r7/swarm/tools/staging/config','r7/swarm/tools/src','r7/swarm/flight/src','r7/swarm/survival/src','r7/swarm/survival/config','r7/swarm/menu/placecompat','r7/swarm/lights/src','r7/swarm/lights/staging/config','rig7/config/sereneseasons','rig7/config/waterstrainer','r7/记忆','qa/classes/META-INF']:
  for p in (W/d).rglob('*'):
   if p.is_file() and p.suffix in {'.java','.py','.js','.json','.md','.txt','.toml','.csv','.cfg','.xml','.glsl','.obj','.mcmeta','.properties'} and '__pycache__' not in p.parts:yield p
 for mask in ['*.py','*.md','a/report.json','b/report.json','sh/mods-report.json','registry.json','tests.json','compilecp.txt','jc/*.py','local/*.py','aa/*.py','aa/*.java','qa/*.java','qa/*.md','sourcerelease/rebuild.py','sourcerelease/README.md','qa/classes/pack.mcmeta','r7/*.md','r7/inventory.json','r7/env.txt','r7/builds/*.json','r7/last_game_build.json','r7/jc_recipes110.txt','r7/latest_source_snapshot.zip','r7/skin_stage.ps1','r7/skin_versions.json','r7/lookup.py','r7/checkpoint.py','r7/stage7.py','r7/inspect_mod.py','r7/game_batch.py','r7/build_audit.py','r7/mergeenv.py','r7/keydefaults.json','rig7/options.txt','r7/swarm/menu/staging/journeymap/config/6.0/*.config','r7/*release*.py','r7/*release*.cjs','r7/*release*.ps1','r7/*proof*.py','r7/*Proof.java','r7/paired/*.java','r7/qa-frozen/*.java','r7/swarm/*/release/manifest.json','r7/shader-stage/manifest.json','r7/shader-stage/gl-test.json','r7/*audit*.py','r7/*report*.py','r7/*state*.json','r7/*proof*.json','r7/*audit*.json','r7/*report*.json','r7/*release*.json','r7/*state*.py','r7/*release*.md','r7/*report*.md','r7/swarm/*/*.md','r7/swarm/*/*.json','r7/swarm/*/*.py','r7/swarm/*/*.java','r7/swarm/*/*.txt','r7/swarm/lights/light-log.xml','r7/swarm/*/*.ps1','b/ports/zh16/*.zip','b/resourcepacks/Jurassic-Fixes*.zip','r7/forestry-work.json','r7/forestry-work.txt']:
  for p in W.glob(mask):
   if p.is_file() and p.stat().st_size<2_000_000:yield p
def capture(p,cache):
 # 一次性读取并验证。并行组下一次构建即使改写文件，也不会改变本批的快照。
 data=p.read_bytes()
 with zipfile.ZipFile(io.BytesIO(data)) as z:
  assert z.testzip() is None,p
 value=sha(data);cache[value]=data
 return value
def store_jars(where,records,cache):
 for file,expected in records.items():
  target=where/'模块'/f'{expected}.jar.part'
  if target.exists() and digest(target)==expected:continue
  data=cache[expected]
  assert sha(data)==expected,file
  safeput(target,data)
def verify(where,name):
 path=where/name
 keys=json.loads((where/(name+'.json')).read_text('utf8'))
 assert sha(path.read_bytes())==keys['源码校验']
 with zipfile.ZipFile(path) as z:
  assert z.testzip() is None
  for file,expected in keys['源码'].items():assert sha(z.read(file))==expected,file
 for file,expected in {**keys['隔离实例模块'],**keys.get('待联测模块',{})}.items():
  assert digest(where/'模块'/f'{expected}.jar.part')==expected,file
 return len(keys['源码']),len(keys['隔离实例模块']),len(keys.get('待联测模块',{}))
def main():
 if len(sys.argv)>1 and sys.argv[1]=='--verify':
  for where in [LOCAL,MIRROR]:
   name=(where/'最新.txt').read_text('utf8').strip()
   print(str(where),name,verify(where,name))
  return
 import memory_report
 memory_report.make()
 build=W/'r7/last_game_build.json'
 if build.exists():
  stamp=json.loads(build.read_text(encoding='utf-8-sig'))['编号']
  src=W/'r7/builds'/(stamp+'-src.zip')
  if src.exists():safeput(W/'r7/latest_source_snapshot.zip',src.read_bytes())
 cache={}
 stage=' '.join(sys.argv[1:]) or '开发中'
 assert DEST.exists() and (DEST/'升级记录').is_dir()
 name=datetime.datetime.now().strftime('%Y%m%d-%H%M%S')+'-源码.zip'
 LOCAL.mkdir(exist_ok=True,parents=True)
 assert not (LOCAL/name).exists()
 rec={'说明':stage,'当前源码目录':str(W),'源码':{},'隔离实例模块':{},'注意':'此处为开发快照，不会自动部署。源码可能领先模块。原始游戏、个人存档、账号、测试插件及第三方成品不在快照中。'}
 with zipfile.ZipFile(LOCAL/(name+'.writing'),'w',zipfile.ZIP_DEFLATED,compresslevel=6) as z:
  for p in sorted(set(sources())):
   file=p.relative_to(W).as_posix()
   data=p.read_bytes();z.writestr(file,data);rec['源码'][file]=sha(data)
  for p in sorted((W/'rig7'/'mods').glob('*.jar')):
   if 'local' in p.name.lower() or p.name.lower().startswith(('jurassic-','jurassic_')):
    rec['隔离实例模块'][p.relative_to(W).as_posix()]=capture(p,cache)
  rec['待联测模块']={}
  for path in (W/'jc/mods').glob('*0.7.0.jar'):
   if digest(path) not in rec['隔离实例模块'].values():rec['待联测模块'][path.relative_to(W).as_posix()]=capture(path,cache)
  for group in ['aa','flight','survival','items','world','food','menu/placecompat','lights','classic','tconstruct','tools','forest','skin']:
   folder=W/'r7'/'swarm'/group
   if group!='food':folder=folder/'mods'
   for p in sorted(folder.glob('*.jar')):
    if not ('local' in p.name.lower() or p.name.lower().startswith(('jurassic-','jurassic_'))):continue
    try:value=capture(p,cache)
    except (OSError,AssertionError,zipfile.BadZipFile) as err:
     rec.setdefault('仍在构建的模块',[]).append(p.relative_to(W).as_posix())
     print('待联测 JAR 正在写入，保留源码及先前快照，下次重存',p.name)
     continue
    if value not in rec['隔离实例模块'].values():rec['待联测模块'][p.relative_to(W).as_posix()]=value
  z.writestr('开发清单.json',enc(rec))
 (LOCAL/(name+'.writing')).replace(LOCAL/name)
 rec['源码校验']=digest(LOCAL/name)
 for where in [LOCAL,MIRROR]:
  where.mkdir(parents=True,exist_ok=True)
  if where!=LOCAL:safeput(where/name,(LOCAL/name).read_bytes())
  safeput(where/(name+'.json'),enc(rec))
  store_jars(where,{**rec['隔离实例模块'],**rec['待联测模块']},cache)
  stats=verify(where,name)
 for where in [LOCAL,MIRROR]:
  safeput(where/'接续说明.md',f"""# Jurassic 1.16.5 开发接续

本地快照 {name}，{stage}。先打开 [开发记忆](../开发记忆/00%20从这里继续.md)。

当前工作目录为 §{W}§。继续工作时优先保留工作目录中比快照更新的文件，阅读 §r7/进度.md§ 与 §r7/swarm§ 内各模块记录，再核对 §r7/inventory.json§。主实例不含测试插件，开发联调只在 §rig7§ 内运行。

## 校验与恢复

在工作目录上一级运行 §python -X utf8 work/r7/checkpoint.py --verify§，逐文件核对两个保存位置的最新版本。每个 ZIP 有同名 JSON，含 SHA-256 和相对路径。

如工作区发生损坏，请把 ZIP 解压到单独目录后按清单对比，按需恢复。§模块§ 子目录存放已经构建的本地移植模块，文件名采用 SHA-256 和 §.jar.part§，对应文件名见 JSON 的“隔离实例模块”和“待联测模块”。这些文件用于恢复开发测试环境。测试中途源码可能领先于已编译模块，正式发布前须重新编译、联测和验收。

此处没有原整合包、账号密钥、玩家存档、依赖库和外部模组成品。1.10.2 原包与 1.16.5 已交付实例都保留在原位置。聊天或额度中断不影响已经落盘的文件。
""".replace('§',chr(96)).encode('utf8'))
  safeput(where/'最新.txt',(name+'\n').encode('utf8'))
  print(where,name,stats)
 memory_report.publish()
if __name__=='__main__':main()

