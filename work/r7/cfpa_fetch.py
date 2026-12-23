"""从特定提交获取已安装版本对应的汉化，并按代码仓库清单验证。"""
from cfpa_audit import *
import concurrent.futures as futures,threading,time
import requests
cache=R/'zh-cache'
cache.mkdir(exist_ok=True)
z=zipfile.ZipFile(next((W/'rig7/mods').glob('TConstruct*.jar')))
tasks={}
for d in ('lang','book'):
 cfg=json.loads((R/('cfpa-'+d+'.json')).read_text(encoding='utf8'))
 rev=cfg['commit']
 for f in cfg['files']:
  k=d+'/'+f['path']
  if f['type']!='blob' or 'zh_cn' not in k:continue
  if 'assets/tconstruct/'+k.replace('zh_cn','en_us') not in z.namelist():
   print('非本版资料',k);continue
  tasks[k]=f
tls=threading.local()
def fetch(item):
 k,meta=item
 def valid(b):return len(b)==meta['size'] and hashlib.sha1(b'blob '+str(len(b)).encode('ascii')+b'\0'+b).hexdigest()==meta['sha']
 dest=cache/k
 if dest.is_file() and valid(dest.read_bytes()):return True
 if not hasattr(tls,'web'):tls.web=requests.Session()
 for i in range(3):
  try:
   r=tls.web.get('https://raw.githubusercontent.com/CFPAOrg/Minecraft-Mod-Language-Package/'+rev+'/projects/assets/tinkers-construct/1.16/tconstruct/'+k,timeout=15)
   if r.status_code==429:time.sleep(12)
   r.raise_for_status()
   if not valid(r.content):raise ValueError(k)
   dest.parent.mkdir(parents=True,exist_ok=True)
   dest.write_bytes(r.content)
   return True
  except Exception as e:
   if i==2:print('失败',k,str(e)[:110],flush=True)
   else:time.sleep(1+i)
 return False
print('目标',len(tasks),flush=True)
assert fetch(('lang/zh_cn.json',tasks['lang/zh_cn.json']))
with futures.ThreadPoolExecutor(max_workers=5)as pool:
 results=[]
 for i,r in enumerate(pool.map(fetch,tasks.items()),1):
  results.append(r)
  if i%30==0:print('成功',sum(results),'/',i,flush=True)
print('共',sum(results),len(results))
out=LIB/'tconstruct.zip'
with zipfile.ZipFile(out.with_suffix('.tmp'),'w') as outz:
 for k in sorted(tasks):
  f=cache/k
  if not f.exists():continue
  outz.writestr(zipfile.ZipInfo('assets/tconstruct/'+k,(2026,12,19,0,0,0)),f.read_bytes(),compress_type=zipfile.ZIP_DEFLATED)
out.with_suffix('.tmp').replace(out)
print('打包',out.name,hashlib.sha256(out.read_bytes()).hexdigest())

