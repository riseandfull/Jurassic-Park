from scan import *
r=json.loads(pathlib.Path('gl-test.json').read_bytes())['包']
for n,row in r.items():
 if not n.startswith('Continuum'):continue
 print(n,len(row['errors']))
 seen=set()
 for k,v in row['errors'].items():
  key=re.sub(r'\b\d+:\d+:','',v.strip())[:100]
  if key in seen:continue
  print(' ',k,repr(v[:650]))
  s=(pathlib.Path('failed')/n/k).read_text(encoding='latin1').splitlines()
  print(s[0]);print([s[int(i)-1] for i in re.findall(r'0:(\d+):',v)][:8]);seen.add(key)
 d=read_original(pathlib.Path('upstream')/n)
 print('版本分布',collections.Counter(re.findall(r'#version\s*\d+',b.decode('latin1'))[0] for b in d.values() if re.match(br'#version',b)))
 print([k for k in d if k.endswith('properties')])
