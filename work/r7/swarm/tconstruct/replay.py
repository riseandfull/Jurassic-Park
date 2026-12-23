"""从 release 旁置源码在独立目录复建，不接触共用 QA 或联测实例。"""
from pathlib import Path
import hashlib,json,os,subprocess,tempfile,zipfile,sys
root=Path(__file__).resolve().parents[1]
work=root.parents[1]
def digest(path):return hashlib.sha256(path.read_bytes()).hexdigest()
def entries(path):
 with zipfile.ZipFile(path) as z:
  assert not z.testzip()
  return {k:hashlib.sha256(z.read(k)).hexdigest() for k in z.namelist()}
def replay(area):
 assert area in ('survival','tconstruct','world')
 folder=root/area/'release'
 data=json.loads((folder/('candidate.json' if '--candidate' in sys.argv else 'manifest.json')).read_text(encoding='utf-8'))
 pinned=folder/data['directory']
 for key,sha in data['sha256'].items():assert digest(pinned/key)==sha
 archive=pinned/'source.zip'
 assert digest(archive)==(pinned/'source.zip.sha256').read_text(encoding='ascii').split()[0]
 with tempfile.TemporaryDirectory(dir=Path(__file__).resolve().parent,prefix='_') as tmp:
  local=Path(tmp)
  with zipfile.ZipFile(archive) as z:
   for info in z.infolist():
    assert local in (local/info.filename).resolve().parents
   z.extractall(local)
  env=os.environ.copy()
  cp=work/'compilecp.txt'
  if area=='world':
   output=local/'out'
   env['LOCAL_PORT_OUT']=str(output)
   args=[local/'local/build.py',Path(r'D:/Minecraft/Hello Minecraft Launcher/Jurassic/.minecraft/mods'),cp]
  else:
   base=local/'r7/swarm'/area
   output=base/'reference/stage'
   args=[base/'build.py','--stage','--official',work/'rig7/mods','--classpath',cp]
  subprocess.run([sys.executable,'-X','utf8',*map(str,args)],env=env,check=True,cwd=local)
  for path in data['jars']:
   old=pinned/path
   new=output/path
   if digest(old)==digest(new):
    print(area,path,'文件哈希一致',digest(new)[:16],flush=True)
    continue
   a=entries(old)
   b=entries(new)
   diff=sorted(k for k in a.keys()|b.keys() if a.get(k)!=b.get(k))
   if diff:raise RuntimeError('归档存在差异 '+str(diff[:12]))
   print(area,path,'内部',len(a),'项逐条相同，仅归档元数据不同',flush=True)
if __name__=='__main__':
 for area in ([s for s in sys.argv[1:] if s!='--candidate'] or ['tconstruct','survival','world']):replay(area)
