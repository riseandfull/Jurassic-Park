"""手动运行若干指定的 1.16.5 验收世界。每次启动完成后记录结果，禁止部署测试插件。"""
from pathlib import Path
import json,sys,subprocess,os,re,zipfile,tempfile,hashlib,datetime,argparse
from checkpoint import W,ROOT,digest,safeput
R=W/'r7'
GAME=W/'rig7'
QA=W/'qa'
JDK=Path(r'E:\All_Java\jdk1.8.0_261\bin')
def read(p):return json.loads(p.read_text(encoding='utf-8-sig'))
def ensure_closed():
 info=read(W/'pid.json')
 old=read(R/'run_state.json').get(Path(info['log']).name)
 if old and old['结束码'] is None and not old.get('已中断'):raise SystemExit('前次游戏未确认关闭，先核对退出码和进程。')
def compileqa():
 cp=(W/'compilecp.txt').read_text('utf-8-sig').strip()+';'+str(GAME/'mods/*')
 with tempfile.TemporaryDirectory(dir=R,prefix='qa-')as d:
  classes=Path(d)
  from pair_release import paired_qa
  snapshot={k:p.read_bytes()for k,p in paired_qa().items()}
  java=[]
  for name,data in snapshot.items():
   file=classes/name
   file.write_bytes(data)
   java.append(file)
  subprocess.run([JDK/'javac.exe','-J-Duser.language=en','-encoding','UTF-8','-proc:none','-cp',cp,'-d',classes,*java],cwd=ROOT,check=True)
  dest=classes/'JC-QA.jar'
  with zipfile.ZipFile(dest,'w',zipfile.ZIP_DEFLATED)as z:
   for fp in sorted(classes.rglob('*.class')):z.write(fp,fp.relative_to(classes).as_posix())
   for k in ['META-INF/mods.toml','pack.mcmeta']:z.write(QA/'classes'/k,k)
  with zipfile.ZipFile(dest) as z:
   assert not z.testzip() and 'local/test/Smoke.class'in z.namelist()
  safeput(GAME/'mods/JC-QA.jar',dest.read_bytes())
  for name,data in snapshot.items():safeput(R/'qa-frozen'/name,data)
  return {k:hashlib.sha256(v).hexdigest()for k,v in snapshot.items()}
def manifest(data):
 # 批量测试内的每次启动共用同一组冻结的成品。原始账号、服务器和世界都不进清单。
 table={p.relative_to(GAME).as_posix():digest(p) for directory,mask in [('mods','*.jar'),('resourcepacks','*.zip'),('shaderpacks','*.zip')] for p in sorted((GAME/directory).glob(mask))}
 # 额外记录这次联测实际读取的配置。账号和客户端唯一 ID 不做扫描。
 from release7 import CONFIG,MAPS
 settings={key:digest(GAME/key)for key in [*CONFIG,*MAPS,'options.txt','optionsshaders.txt'] if (GAME/key).is_file()}
 pack=hashlib.sha256(json.dumps([table,data,settings],sort_keys=True).encode()).hexdigest()[:20]
 current={'编号':pack,'游戏文件':table,'测试源码':data,'测试配置':settings}
 payload=json.dumps(current,ensure_ascii=False,indent=2).encode('utf8')
 safeput(R/'builds'/(pack+'.json'),payload)
 safeput(R/'last_game_build.json',payload)
 print('候选摘要',pack,flush=True)
def run(case):
 ensure_closed()
 print('开始',case,flush=True)
 env=os.environ.copy()
 env['JP_CASE']=case
 shadercfg=GAME/'optionsshaders.txt'
 old=shadercfg.read_bytes()
 if case.startswith('shaderui'):
  pack='Chocapic13_V9_Ultra.zip'
  assert (GAME/'shaderpacks'/pack).is_file()
  safeput(shadercfg,('shaderPack='+pack+'\n').encode('ascii'))
 try:
  subprocess.run([sys.executable,'-X','utf8',W/'run7.py','start','test'],env=env,cwd=ROOT,check=True)
 finally:
  if case.startswith('shaderui'):safeput(shadercfg,old)
 log=Path(read(W/'pid.json')['log'])
 rec=read(R/'run_state.json')[log.name]
 assert rec['场景']==case
 text=log.read_text(encoding='utf8',errors='replace')
 marks=[s.split('JC_QA ',1)[1]for s in text.splitlines()if 'JC_QA 'in s]
 errors=[s[:210]for s in text.splitlines()if '/FATAL]'in s or ('/ERROR]'in s and 'MTSERROR: Welcome to MTS VERSION:'not in s)]
 fail=[s[:200]for s in marks if ' FAILURE' in s]
 returned=marks.count('RETURN OK')==len(case.split('+'))
 issues=rec['结束码']!=0 or not returned or 'Stopping!' not in text or errors or fail
 print(case,log.name,rec['结束码'],'通过标记',sum(bool(re.match(r'^[A-Z0-9_]+ OK\b',m))for m in marks),'异常',len(fail),len(errors),flush=True)
 for line in (fail+errors)[:8]:print(line,flush=True)
 if rec['结束码']!=0 or not returned:raise SystemExit('启动或退出失败，请核对 '+log.name)
 return not issues
if __name__=='__main__':
 p=argparse.ArgumentParser(description=__doc__)
 p.add_argument('scenes',nargs='+')
 p.add_argument('--stage',action='store_true',help='从已完成的各组复制候选成品到测试实例')
 a=p.parse_args()
 assert all(re.fullmatch(r'[a-z0-9_-]+(?:[+][a-z0-9_-]+)*',s)for s in a.scenes)
 assert all('shaderui' not in s or '+' not in s for s in a.scenes),'光影须单独启动'
 ensure_closed()
 if a.stage:subprocess.run([sys.executable,'-X','utf8',R/'stage7.py'],check=True,cwd=ROOT)
 manifest(compileqa())
 subprocess.run([sys.executable,'-X','utf8',W/'source_release.py','--snapshot'],check=True,cwd=ROOT)
 result=[run(c) for c in a.scenes]
 sys.exit(0 if all(result) else 1)

