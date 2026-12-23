from base import *
g=W/'rig7'
import subprocess,time
def deploy():
 for f in ['a','b','sh','jc','extra']:
  for d in ['mods','shaderpacks','resourcepacks']:
   for a in (W/f/d).glob('*'):
    if a.is_file() and a.suffix in ['.jar','.zip'] and not (g/d/a.name).exists():cp(a,g/d/a.name)
def run():
 if 'test' in sys.argv:
  from r7.shader_layout_audit import layout
  layout(g,os.environ.get('JP_CASE','default'))
 java=Path(r'E:\All_Java\jre1.8.0_ 513\bin\java.exe')
 j=load(g/(nm+'.json'))
 # 隔离联测降低堆占用，独立启动器用户配置仍为 6144 MiB。
 args=[str(java),'-Xmx'+os.environ.get('JP_TEST_HEAP','4096')+'m','-Xms1024m','-XX:+UseG1GC','-Dlog4j2.formatMsgNoLookups=true','-Djava.library.path='+str(W/'natives'),'-Duser.language=zh','-Duser.country=CN','-Dfile.encoding=UTF-8','-Dfml.earlyprogresswindow=false','-cp',(W/'runcp.txt').read_text('utf8'),j['mainClass'],'--username','LocalPackTest','--version',nm,'--gameDir',str(g),'--assetsDir',str(mc/'assets'),'--assetIndex',j['assets'],'--uuid','bb46eb9ab0c94ef18a62cfaad2242d28','--accessToken','0','--userType','legacy','--versionType','release','--width','854','--height','480']
 v=j['arguments']['game'];args+=v[v.index('--launchTarget'):]
 if 'test' in sys.argv:args[1:1]=['-Djurassic.test=true','-Djurassic.scenario='+os.environ.get('JP_CASE','default')]
 no=str(time.time_ns())[-15:];log=W/('run'+no+'.log')
 with open(log,'wb') as f:
  p=subprocess.Popen(args,stdout=f,stderr=subprocess.STDOUT,cwd=g,creationflags=subprocess.CREATE_NO_WINDOW)
  print(log,p.pid,flush=True)
  dump(W/'pid.json',{'pid':p.pid,'log':str(log)})
  index=W/'r7'/'run_state.json'
  import json as json_state
  state=json_state.loads(index.read_text('utf-8-sig')) if index.is_file() else {}
  state[log.name]={'场景':os.environ.get('JP_CASE','default'),'进程':p.pid,'结束码':None,'堆上限':args[3] if 'test' in sys.argv else args[1]}
  proof=W/'r7'/'last_game_build.json'
  if proof.exists():state[log.name]['候选摘要']=json_state.loads(proof.read_text(encoding='utf8'))['编号']
  def keep():
   part=index.with_suffix('.json.writing')
   part.write_text(json_state.dumps(state,ensure_ascii=False,indent=2),encoding='utf8')
   part.replace(index)
  keep()
  result=p.wait()
  state[log.name]['结束码']=result
  keep()
  print('exit',result,flush=True)
  # 每次手动联测结束，即使场景失败也更新磁盘记忆。正式目录的成品不参与写入。
  try:
   sys.path.insert(0,str(W/'r7'))
   import memory_report
   memory_report.make()
   memory_report.publish()
  except Exception as err:
   print('记忆未刷新，请重新运行 checkpoint.py',str(err)[:160])
if __name__=='__main__':
 if 'deploy' in sys.argv:deploy()
 if 'start' in sys.argv:run()
