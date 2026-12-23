from base import *
g=W/'trial'
import subprocess,time
def deploy():
 for f in ['a','b','sh','jc','extra']:
  for d in ['mods','shaderpacks','resourcepacks']:
   for a in (W/f/d).glob('*'):
    if a.is_file() and a.suffix in ['.jar','.zip'] and not (g/d/a.name).exists():cp(a,g/d/a.name)
def run():
 java=Path(r'E:\All_Java\jre1.8.0_ 513\bin\java.exe')
 j=load(g/(nm+'.json'))
 args=[str(java),'-Xmx6144m','-Xms1024m','-XX:+UseG1GC','-Dlog4j2.formatMsgNoLookups=true','-Djava.library.path='+str(W/'natives'),'-Duser.language=zh','-Duser.country=CN','-Dfile.encoding=UTF-8','-Dfml.earlyprogresswindow=false','-cp',(W/'runcp.txt').read_text('utf8'),j['mainClass'],'--username','LocalPackTest','--version',nm,'--gameDir',str(g),'--assetsDir',str(mc/'assets'),'--assetIndex',j['assets'],'--uuid','bb46eb9ab0c94ef18a62cfaad2242d28','--accessToken','0','--userType','legacy','--versionType','release','--width','854','--height','480']
 v=j['arguments']['game'];args+=v[v.index('--launchTarget'):]
 if 'test' in sys.argv:args.insert(1,'-Djurassic.test=true')
 no=str(time.time_ns())[-15:];log=W/('run'+no+'.log')
 with open(log,'wb') as f:
  p=subprocess.Popen(args,stdout=f,stderr=subprocess.STDOUT,cwd=g,creationflags=subprocess.CREATE_NO_WINDOW)
  print(log,p.pid,flush=True)
  dump(W/'pid.json',{'pid':p.pid,'log':str(log)})
  print('exit',p.wait())
if __name__=='__main__':
 if 'deploy' in sys.argv:deploy()
 if 'start' in sys.argv:run()
