"""只把与本机 1.16.5 模组资源名和占位符匹配的缺失译名交给补丁包。"""
from lang_fetch_audit import *
from collections import defaultdict
def read(raw):
 s=raw.decode('utf-8-sig')
 return json.loads(re.sub(r'^\s*//.*','',s,flags=re.M))
def checkformat(t):
 return sorted((int(k or i+1),v)for i,(k,v) in enumerate(re.findall(r'%(?:([0-9]+)\$)?([sdif])',t)))
def scans():
 en,zh=defaultdict(dict),defaultdict(dict)
 for f in [*sorted((W/'rig7/mods').glob('*.jar')),*sorted((W/'rig7/resourcepacks').glob('*.zip'))]:
  with zipfile.ZipFile(f)as z:
   for k in z.namelist():
    if not(k.startswith('assets/') and re.search('/lang/(zh_cn|en_us)\\.json$',k)):continue
    (en if '/en_us.' in k else zh)[k.split('/')[1]].update(read(z.read(k)))
 return en,zh
def merge():
 en,zh=scans()
 audit={};translated={};todo={}
 for n,v in sorted(en.items()):
  missing=set(v)-set(zh[n])
  if not missing:continue
  source=folder/(n+'.json')
  old=read(source.read_bytes())if source.exists()else{}
  add={k:old[k]for k in sorted(missing)if k in old and checkformat(v[k])==checkformat(old[k])}
  pending={k:v[k] for k in sorted(missing) if k not in add}
  if add:
   translated[n]=add
   audit[n]={'源':'https://github.com/CFPAOrg/Minecraft-Mod-Language-Package/tree/'+rev+'/projects/assets/'+names[n]+'/1.16/'+n,
     '版本':rev,'原件SHA256':hashlib.sha256(source.read_bytes()).hexdigest(),'补入':len(add)}
  if pending:todo[n]=pending
  print(n,len(v),len(missing),len(add),len(pending),list(pending)[:2])
 for n,obj in [('extra',translated),('credit',audit),('pending',todo)]:
  (R/('lang_audit-'+n+'.json')).write_text(json.dumps(obj,ensure_ascii=False,indent=2),'utf-8')
if __name__=='__main__':merge()
