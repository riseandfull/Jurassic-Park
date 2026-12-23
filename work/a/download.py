import requests,hashlib,pathlib,json,zipfile,concurrent.futures,urllib.parse,re
def download(slug):
 d=json.loads(pathlib.Path('cf',slug+'.json').read_text('utf-8'))
 f=next((a for a in d['files'] if (slug!='customskinloader' or a['id']==7822526) and '1.16.5' in a['versions'] and 'abric' not in a['name'] and ('Fabric' not in a['versions'] or 'Forge' in a['versions'])),None)
 if not f:return
 out=pathlib.Path('mods',f['name'])
 for base in ['mediafilez.forgecdn.net','edge.forgecdn.net','media.forgecdn.net']:
  u='https://'+base+'/files/'+str(f['id']//1000)+'/'+str(f['id']%1000)+'/'+urllib.parse.quote(f['name'])
  if out.exists():break
  try:
   r=requests.get(u,timeout=40)
   if r.status_code==200 and len(r.content)==f['filesize'] and r.content.startswith(b'PK'):
    out.write_bytes(r.content);break
   else:print('error',slug,u,r.status_code,len(r.content),f['filesize'],flush=True)
  except Exception as e:print('error',slug,repr(e),flush=True)
 if not out.is_file():print('FAILED',slug);return
 with zipfile.ZipFile(out) as z:
  assert z.testzip()==None
  metadata=z.read('META-INF/mods.toml').decode(errors='ignore') if 'META-INF/mods.toml' in z.namelist() else 'NO MODS.TOML'
  pathlib.Path('meta',slug+'.txt').write_text(metadata,'utf-8')
  print('OK',slug,out.name,f['type'],re.findall(r'modId\s*=\s*"([^"]+)"',metadata),flush=True)
if __name__=='__main__':
 import sys
 pathlib.Path('meta').mkdir(exist_ok=True)
 with concurrent.futures.ThreadPoolExecutor(8) as e:list(e.map(download,sys.argv[1:]))
