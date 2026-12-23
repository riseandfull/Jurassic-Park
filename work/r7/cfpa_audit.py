"""仅获取 CFPA 1.16 已安装模组的语言资料，离线复建不依赖网络。"""
import json,urllib.request,sys,zipfile,hashlib
from pathlib import Path
R=Path(__file__).resolve().parent
W=R.parent
LIB=W/'b/ports/zh16'
LIB.mkdir(exist_ok=True)
def get(url):
 req=urllib.request.Request(url,headers={'User-Agent':'JurassicPack/1.16.5'})
 return urllib.request.urlopen(req,timeout=26).read()
def gh(url):return json.loads(get('https://api.github.com/repos/CFPAOrg/Minecraft-Mod-Language-Package/'+url))
if __name__=='__main__':
 path='projects/assets/tinkers-construct/1.16/tconstruct'
 data=gh('contents/'+path)
 info=gh('commits?path='+path+'&per_page=1')[0]['sha']
 print(info,flush=True)
 z=zipfile.ZipFile(next((W/'rig7/mods').glob('TConstruct*.jar')))
 for sub in data:
  items=gh('git/trees/'+sub['sha']+'?recursive=1')['tree']
  valid=[i['path'] for i in items if i['type']=='blob' and i['path'].endswith('.json') and 'zh_cn' in i['path']]
  print(sub['name'],len(valid),valid[:4],flush=True)
  print([k for k in z.namelist() if k.startswith('assets/tconstruct/'+sub['name']+'/')][:4])
  (R/('cfpa-'+sub['name']+'.json')).write_text(json.dumps(dict(commit=info,files=items),indent=2),encoding='utf8')

