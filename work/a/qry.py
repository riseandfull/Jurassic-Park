import requests,concurrent.futures,json,pathlib,re
target=pathlib.Path('cf');target.mkdir(exist_ok=True)
def get(slug):
 f=target/(slug+'.json')
 try:
  if not f.exists():
   p=slug if slug.isdigit() else 'minecraft/mc-mods/'+slug
   r=requests.get('https://api.cfwidget.com/'+p,timeout=24)
   if r.status_code!=200:print(slug,r.status_code);return
   d=r.json();f.write_text(json.dumps(d,ensure_ascii=False),'utf-8')
  d=json.loads(f.read_text('utf-8'))
  files=[a for a in d['files'] if any('1.16' in v for v in a['versions']) and 'abric' not in a['name']]
  print(slug,d['id'],d['title'],d['members'][0]['username'] if d['members'] else '?',[(a['id'],a['name'],a['versions']) for a in files[:3]] or (d['files'][0]['name'] if d['files'] else 'none'),flush=True)
 except Exception as e:print(slug,repr(e))
if __name__=='__main__':
 import sys
 with concurrent.futures.ThreadPoolExecutor(10) as e:list(e.map(get,sys.argv[1:]))
