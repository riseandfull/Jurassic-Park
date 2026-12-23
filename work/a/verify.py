import json,pathlib,zipfile,hashlib,tomllib,re,sys
data=json.loads(pathlib.Path('report.json').read_text('utf8'));shas={}
for row in data:
 for f in row['files']:
  file=pathlib.Path('mods')/f['file']
  assert file.exists() and hashlib.sha256(file.read_bytes()).hexdigest()==f['sha256']
  shas[file.name]=f['sha256']
print('hashes',len(shas),set(p.name for p in pathlib.Path('mods').glob('*.jar'))-set(shas))
for f in pathlib.Path('mods').glob('Jurassic-*.jar'):
 with zipfile.ZipFile(f) as z:
  ns=tomllib.loads(z.read('META-INF/mods.toml').decode())['mods'][0]['modId']
  assert json.loads(z.read('pack.mcmeta'))['pack']['pack_format']==6
  names=set(z.namelist())
  assert all(n.lower()==n for n in names if n.startswith(('data/','assets/')))
  errors=[]
  keys=set()
  for k in names:
   if k.endswith('.class'):assert int.from_bytes(z.read(k)[6:8])==52
   if k.startswith('assets/'+ns+'/models/item/'):keys.add(ns+':'+k.rsplit('/',1)[-1][:-5])
  for k in names:
   if k.startswith('data/') and '/recipes/' in k:
    raw=json.loads(z.read(k))
    for ref in re.findall('"item":\\s*"('+ns+':[^"]+)"',z.read(k).decode()):
     if ref not in keys:errors.append(('recipe',k,ref))
   if '/models/' in k and k.endswith('json'):
    obj=json.loads(z.read(k))
    for path in obj.get('textures',{}).values():
     if path.startswith(ns+':') and 'assets/'+ns+'/textures/'+path.split(':')[1]+'.png' not in names:errors.append(('texture',k,path))
    if obj.get('parent','').startswith(ns+':') and 'assets/'+ns+'/models/'+obj['parent'].split(':')[1]+'.json' not in names:errors.append(('parent',k))
  en=json.loads(z.read('assets/'+ns+'/lang/en_us.json'));zh=json.loads(z.read('assets/'+ns+'/lang/zh_cn.json'))
  if sorted(en)!=sorted(zh):errors.append(('lang',sorted(set(en)^set(zh))))
  for k in keys:
   if 'item.'+k.replace(':','.') not in zh and 'block.'+k.replace(':','.') not in zh:errors.append(('lang',k))
  print(f.name,len(keys),'items',len([k for k in names if '/recipes/' in k]),'recipes',len(en),'strings',errors)
  if ns=='cyberware':print('parts',len([k for k in zh if k.startswith('cyberware.effect.')]))
