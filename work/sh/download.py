from net import *
import hashlib,zipfile,io
source={}
def modrinth(v):
 assert 'optifine' in v['loaders'] and '1.16.5' in v['game_versions']
 f=v['files'][0]
 r=requests.get(f['url'],timeout=60);r.raise_for_status()
 b=r.content
 assert hashlib.sha512(b).hexdigest()==f['hashes']['sha512']
 record(f['filename'],b,'https://modrinth.com/shader/'+v['project_id']+'/version/'+v['id'],f['url'],'Modrinth SHA-512、ZIP CRC 均通过')
def record(name,b,page,url,verif):
 z=zipfile.ZipFile(io.BytesIO(b));assert z.testzip()==None and any(i.startswith('shaders/') and i.endswith('vsh') for i in z.namelist())
 assert pathlib.Path(name).name==name
 pathlib.Path("shaderpacks",name).write_bytes(b)
 source[name]=dict(发布页=page,下载=url,校验=verif,sha256=hashlib.sha256(b).hexdigest())
 print(name,len(b),flush=True)
def cf(id,slug,name):
 page=f'https://www.curseforge.com/minecraft/shaders/{slug}/files/{id}'
 for host in ['mediafilez','edge','mediafiles']:
  url=f'https://{host}.forgecdn.net/files/{id//1000}/{id%1000}/'+urllib.parse.quote(name)
  try:
   r=requests.get(url,timeout=50)
   if r.status_code!=200:print(host,name,r.status_code);continue
   z=zipfile.ZipFile(io.BytesIO(r.content))
   assert z.testzip()==None
   if slug.startswith('chocapic'):
    print(z.namelist())
    for n in z.namelist():
     if n.endswith('.zip'):record(pathlib.Path(n).name,z.read(n),page,url,'外层 ZIP 与内层 ZIP CRC 均通过')
   else:record("Trilitons V8.zip",r.content,page,url,'ZIP CRC 通过，文件名去除颜色控制符')
   return
  except Exception as e: print(host,name,str(e)[:110])
if __name__=='__main__':
 with pool.ThreadPoolExecutor(max_workers=10) as e:
  tasks=[e.submit(cf,3059792,'chocapic13-shaders','Chocapic13_V9.zip'),e.submit(cf,3320707,'trilitons-shaders','§e§lTriliton`s §4§lV8 §e§lShaders§f.zip')]
  for k,num in [('sildur',6),('bsl',1)]:
   for v in json.loads((P/k).read_bytes())[:num]:
    if 'Extreme-VL' not in v['files'][0]['filename']: tasks.append(e.submit(modrinth,v))
  for t in tasks:
   try:t.result()
   except Exception as ex:print(ex)
 pathlib.Path('sources.json').write_text(json.dumps(source,ensure_ascii=False,indent=2),encoding='utf8')
