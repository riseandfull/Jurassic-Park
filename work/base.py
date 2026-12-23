from pathlib import Path
import shutil,json,os,sys,zipfile,hashlib,requests,concurrent.futures as futures
W=Path(__file__).resolve().parent
src=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic')
pcl=Path(r'D:\Minecraft\Plain Craft Launcher 2\.minecraft')
old='1.16.5-Forge_36.2.42'
nm='Jurassic-1.16.5'
out=src.with_name(nm)
mc=out/'.minecraft'
g=mc/'versions'/nm
pv=pcl/'versions'/old
lib=mc/'libraries'
def load(f):return json.loads(f.read_text(encoding='utf-8-sig'))
def dump(f,d):
 f.parent.mkdir(parents=True,exist_ok=True)
 f.write_text(json.dumps(d,ensure_ascii=False,indent=2),encoding='utf8')
def sha(p):return hashlib.sha1(p.read_bytes()).hexdigest()
def cp(src,dst):
 if not dst.exists() or dst.stat().st_size!=src.stat().st_size:
  dst.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(src,dst)
def getfile(info,frm,to):
 if to.exists() and sha(to)==info['sha1']:return
 if frm.is_file() and sha(frm)==info['sha1']:cp(frm,to)
 else:
  r=requests.get(info['url'],timeout=25);r.raise_for_status()
  assert hashlib.sha1(r.content).hexdigest()==info['sha1'],info['url']
  to.parent.mkdir(parents=True,exist_ok=True);to.write_bytes(r.content)
 assert sha(to)==info['sha1'],to
def install():
 j=load(pv/(old+'.json'));j['id']=nm
 g.mkdir(exist_ok=True,parents=True)
 for a in ['mods','resourcepacks','shaderpacks','saves','config']:(g/a).mkdir(exist_ok=True)
 getfile(j['downloads']['client'],pv/(old+'.jar'),g/(nm+'.jar'))
 launcher=next(src.glob('HMCL-3*.exe'));cp(launcher,out/launcher.name)
 c=out/'.hmcl/config'
 dr=load(src/'.hmcl/config/game-directories.json')
 settings=load(src/'.hmcl/config/game-settings.json')
 preset=settings['presets'][0]
 preset.update(width=1100,height=700,maxMemory=6144,autoMemory=False,defaultIsolationType='ALWAYS')
 dump(c/'game-directories.json',dr);dump(c/'game-settings.json',settings)
 dump(g/'.hmcl/config/instance-game-settings.json',{"$schema":"https://schemas.glavo.site/hmcl/instance-game-settings/1.0.1","parent":preset['id'],"overrideProperties":["runningDirectory"],"runningDirectory":""})
 (g/'options.txt').write_text('version:2586\nlang:zh_cn\nrenderDistance:6\nmaxFps:90\nfullscreen:false\nresourcePacks:[]\n',encoding='utf8')
 (g/'optionsshaders.txt').write_text('shaderPack=Chocapic13_V9_Ultra.zip\n',encoding='utf8')
 libs={};cpfiles=[];natives=[]
 for x in j['libraries']:
  allow='rules' not in x
  for ru in x.get('rules',[]):
   if ru.get('os',{}).get('name','windows')=='windows':allow=ru['action']=='allow'
  if not allow:continue
  if 'natives' in x:
   if 'windows' in x['natives']:natives.append(x['downloads']['classifiers'][x['natives']['windows']])
  libs[':'.join(x['name'].split(':')[:2])+(':native' if 'natives'in x else '')]=x
 # 沿用 Forge 同代接口并统一日志库版本。
 for key,x in libs.items():
  if key.startswith('org.apache.logging.log4j:'):
   name=key.split(':')[1]
   path='org/apache/logging/log4j/'+name+'/2.17.2/'+name+'-2.17.2.jar'
   url='https://repo.maven.apache.org/maven2/'+path
   if not (lib/path).exists():
    sig=requests.get(url+'.sha1',timeout=20);sig.raise_for_status();h=sig.text.strip()
    getfile({'sha1':h,'url':url},pcl/'libraries'/path,lib/path)
   x['name']=key+':2.17.2';x['downloads']['artifact']={'path':path,'sha1':sha(lib/path),'size':(lib/path).stat().st_size,'url':url}
  if 'artifact' not in x['downloads']:continue
  a=x['downloads']['artifact'];p=a['path']
  getfile(a,pcl/'libraries'/p,lib/p)
  if 'natives' not in x:cpfiles.append(lib/p)
 for a in natives:
  p=a['path'];getfile(a,pcl/'libraries'/p,lib/p)
  with zipfile.ZipFile(lib/p) as z:
   for f in z.namelist():
    if f.endswith('.dll') and '/' not in f:z.extract(f,W/'natives')
 for key in ['net/minecraftforge/forge/1.16.5-36.2.42','net/minecraft/client/1.16.5-20210115.111550','de/oceanlabs/mcp/mcp_config/1.16.5-20210115.111550']:
  for a in (pcl/'libraries'/key).iterdir():
   if a.is_file():cp(a,lib/key/a.name)
 j['libraries']=list(libs.values())
 dump(g/(nm+'.json'),j)
 (W/'runcp.txt').write_text(';'.join(map(str,cpfiles+[g/(nm+'.jar')])),encoding='utf8')
 info=j['logging']['client']['file'];rel='assets/log_configs/'+info['id']
 try:getfile(info,pcl/rel,mc/rel)
 except Exception as e:print('log_config',e)
 rel='assets/indexes/'+j['assets']+'.json'; getfile(j['assetIndex'],pcl/rel,mc/rel)
 def asset(a):
  h=a['hash'];rel='assets/objects/'+h[:2]+'/'+h
  getfile({'sha1':h,'url':'https://resources.download.minecraft.net/'+h[:2]+'/'+h},pcl/rel,mc/rel)
 assets=load(mc/rel)['objects']
 with futures.ThreadPoolExecutor(10) as pool:list(pool.map(asset,{i['hash']:i for i in assets.values()}.values()))
 print("assets",len(assets),"libraries",len(cpfiles))
if __name__=='__main__':install()

