from scan import *
r=json.loads(pathlib.Path('gl-test.json').read_bytes())['包']
print(len(r),'个测试')
seen=set()
for n,row in r.items():
 if not row['errors']:continue
 print(n,len(row['errors']))
 for k,v in row['errors'].items():
  key=re.sub(r'\b\d+:\d+:','',v.strip())[:110]
  if key in seen: continue
  print(' ',k,repr(v[:185]));seen.add(key)
