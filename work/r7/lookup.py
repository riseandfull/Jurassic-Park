import re,sys
from pathlib import Path
names={}
for line in (Path(__file__).resolve().parents[1]/'aa/map.tsv').read_text(encoding='utf-8').splitlines():
 info=line.split('\t')
 if len(info)<3:continue
 n=info[0].split('/')[-1]
 names.setdefault((n,info[2]),[]).append((info[1],info[3] if len(info)>3 else ''))
for a in sys.argv[1].split(';'):
 words=a.strip().split()
 if not words:continue
 cls,*key=words
 for k in key:
  r=names.get((cls,k),[])
  if len(r)==1:print(cls+'.'+k,r[0][0])
  elif len(r)>1:
   print(cls+'.'+k,' '.join(n+re.sub(r'L([a-z0-9_]+/)+([A-Za-z0-9_$]+);',r'\2',sig) for n,sig in r)[:500])
  else:print('?',cls,k)

