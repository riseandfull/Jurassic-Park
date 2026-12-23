"""记录原包和隔离实例中官方模组的实际注册资料、配方、语言和自带模型。"""
from pathlib import Path
from collections import Counter
import zipfile,json,re,sys
W=Path(__file__).resolve().parents[1]
src=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\mods')
dest=W/'r7'/'official'
dest.mkdir(exist_ok=True)
inv=json.loads((W/'r7/inventory.json').read_text(encoding='utf-8-sig'))
def describe(f):
 with zipfile.ZipFile(f) as z:
  files=z.namelist()
  langs={}
  for name in files:
   if not re.search(r'/lang/(en_us|zh_cn)\.(lang|json)$',name,re.I):continue
   lang=Path(name).stem.lower()
   raw=z.read(name).decode('utf-8-sig','replace')
   try:data=json.loads(raw)
   except ValueError:data=dict(r.split('=',1)for r in raw.splitlines()if '='in r and not r.startswith('#'))
   if isinstance(data,dict):langs.setdefault(lang,{}).update(data)
  def paths(cond,ex,trim=lambda a:a):return [trim(a) for a in files if cond in a and a.endswith(ex)]
  res={'文件':f.name,'类':paths('','.class',lambda a:a[:-6].replace('/','.')),'语言':langs,'物品模型':paths('/models/item/','.json'),'方块状态':paths('/blockstates/','.json'),'配方':paths('/recipes/','.json'),'掉落':paths('/loot_tables/','.json'),'数据标识':sorted({s.split('/')[1] for s in files if s.startswith('data/')and s.count('/')>1})}
  return res
def part(x):
 if not x.is_file():return {'文件':x.name,'缺失':True}
 return describe(x)
for n,r in enumerate(inv,1):
 if len(sys.argv)>1 and n not in map(int,sys.argv[1:]):continue
 rec=[part(src/r['原文件'])]+[part(W/'rig7/mods'/v)for v in r['部署文件']]
 (dest/f'{n}.json').write_text(json.dumps(rec,ensure_ascii=False,indent=1),encoding='utf8')
 print(n,r['项目'],*[('/'.join(str(len(g[k])) for k in ['类','物品模型','方块状态','配方'])+' 简中'+str(len(g['语言'].get('zh_cn',{})))+'/'+str(len(g['语言'].get('en_us',{})))) if '类'in g else g['文件']+' 缺' for g in rec])
