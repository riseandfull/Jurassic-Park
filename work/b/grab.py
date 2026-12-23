from cf import *
import tomllib, hashlib, io, urllib.parse
def fetch(f,location='mods'):
 fid=str(f['id']);name=f['name'];sg=fid[:-3]+'/'+str(int(fid[-3:]))+'/'+urllib.parse.quote(name,safe='')
 loc=Path(location)/name
 if loc.exists():raw=loc.read_bytes()
 else:
  for base in ['https://edge.forgecdn.net/files/','https://mediafilez.forgecdn.net/files/','https://media.forgecdn.net/files/']:
   try:
    req=requests.get(f.get('direct',base+sg),timeout=35)
    assert req.status_code==200,(base,name,req.status_code)
    raw=req.content
    assert len(raw)==f['filesize'],(base,name,len(raw))
    break
   except Exception as e:print("失败",str(e),flush=True)
  else:raise RuntimeError(f['name'])
 assert len(raw)==f['filesize']
 if 'sha512' in f: assert f['sha512']==hashlib.sha512(raw).hexdigest()
 z=zipfile.ZipFile(io.BytesIO(raw));assert z.testzip()==None
 toml=tomllib.loads(z.read('META-INF/mods.toml').decode('utf-8-sig'))
 mods=[m['modId'] for m in toml.get('mods',[])]
 deps=[d['modId']+' '+d['versionRange'] for m in mods for d in toml.get('dependencies',{}).get(m,[]) if d['mandatory']]
 if not loc.exists():loc.write_bytes(raw)
 report=dict(file=name,url=f['url'],track=f['type'],size=len(raw),sha256=hashlib.sha256(raw).hexdigest(),modIds=mods,dependencies=deps,loader=toml["loaderVersion"],date=f['uploaded_at'])
 print(report,flush=True)
 p=Path('meta');p.mkdir(exist_ok=True)
 (p/(name+'.json')).write_text(json.dumps(report,indent=2,ensure_ascii=False),encoding='utf8')
 return report
def matching(slug):
 return [x for x in widget(slug)['files'] if '1.16.5' in x['versions'] and ('Forge' in x['versions'] or 'Fabric' not in x['versions'])]
def fetchslug(slug):
 try:
  if not Path('widget/'+slug+'.json').exists():return
  f=matching(slug)
  if not f:return
  f=f[0]
  fetch(f)
 except Exception as e: print(slug,type(e),e,flush=True)
if __name__=='__main__':
 with cf.ThreadPoolExecutor(5) as pool:list(pool.map(fetchslug,sys.argv[1:] or slugs))
