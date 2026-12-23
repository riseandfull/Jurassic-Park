from pathlib import Path
import zipfile,json,collections,re
p=Path(__file__).resolve().parent
z=zipfile.ZipFile(next((p.parent/'rig7/mods').glob('forestry-*.jar')))
def load(lang):
 return dict(line.split('=',1) for line in z.read('assets/forestry/lang/'+lang+'.lang').decode('utf-8-sig').splitlines() if '=' in line and line[0]!='#')
en,cn=load('en_us'),load('zh_cn')
source=json.loads(z.read('assets/forestry/lang/en_us.json'))
def norm(t):return re.sub(r'[^a-z0-9%]','',re.sub(r'\$\([^)]*\)','',t.lower()))
vocab={}
for k,v in en.items():
 if k in cn:vocab.setdefault(norm(v),cn[k])
def extend(x,y):
 if isinstance(x,str) and isinstance(y,str):
  if x!=y and re.search('[\u3400-\u9fff]',y):vocab[norm(x)]=y
 elif isinstance(x,list) and isinstance(y,list):
  if len(x)==len(y):
   for u,v in zip(x,y):extend(u,v)
 elif isinstance(x,dict) and isinstance(y,dict):
  for k in x:
   if k in y:extend(x[k],y[k])
for path in z.namelist():
 if '/manual/en_us/' not in path or not path.endswith('.json'):continue
 try:extend(json.loads(z.read(path)),json.loads(z.read(path.replace('/en_us/','/zh_cn/'))))
 except Exception:pass
rows=[(k,v,cn.get(k,vocab.get(norm(v),'')))for k,v in source.items() if k!='_comment']
todo=[r for r in rows if not r[2] or not re.search('[\u3400-\u9fff]',r[2])]
def short(k):
 return k.replace('for.gui.book.patchouli.','@').replace('block.forestry.','b:').replace('item.forestry.','i:').replace('for.description.','d:')
(p/'forestry-work.txt').write_text('\n'.join(f'{i} {short(k)} {v}' for i,(k,v,c)in enumerate(todo)),encoding='utf8')
(p/'forestry-work.json').write_text(json.dumps(todo,ensure_ascii=False),encoding='utf8')
print(len(rows),len(todo),len([k for k,v,c in todo if 'patchouli' in k]))
print('/'.join(f'{i} {short(t[0])}'for i,t in enumerate(todo) if i%25==0))

