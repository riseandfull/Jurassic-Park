import sys
from pathlib import Path
sys.path[:0]=['work','work/deps'];import nbtlib
from base import src
d=src/'.minecraft/saves/tianqi~/simplycaterpillar'
for f in d.glob('*.dat'):
 data=nbtlib.load(f);print(f.name,list(data.keys()))
 t=next(iter(data.values()))
 if 'Default' in f.name: print(t.snbt()[:310],t.snbt()[-175:])
 else:
  print(list(t.keys())[:5])
  for k,v in list(t.items())[:7]:
   if not isinstance(v,dict): print(k,str(v)[:60]);continue
   print(k,len(v),[a for a in v.keys() if not a.endswith("Item")][:12])
   print([f"{x}:{y.get('id','')} {y.get('Count')}" for x,y in v.items() if x.endswith('Item') and y.get('Count',0)>0][:5])
