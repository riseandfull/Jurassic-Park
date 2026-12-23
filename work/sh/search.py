from scan import *
alltxt=set()
for f in sorted(p.iterdir()):
 if f.name.startswith(('Sildurs','Chocapic','RRe36','BSL','Tril','Octacapic')):continue
 d=read_original(f); text='\n'.join(x.decode('latin1') for n,x in d.items() if n.startswith('shaders/') and n.endswith(('.vsh','.fsh')))
 alltxt.update(l.strip() for l in text.splitlines() if any(k in l for k in ('#define ENTITY_', 'mc_midTexCoord','gl_MultiTexCoord3','gl_MultiTexCoord2','gl_MultiTexCoord4')))
print('\n'.join(sorted(alltxt))[:3500])
for f in [pathlib.Path(r'D:\Minecraft\Hello Minecraft Launcher\冰与火冒险科技\shaderpacks\SEUS-v11.0.zip'),*pathlib.Path('upstream').glob('RR*')]:
 d=read_original(f);print(f.name,list(d)[:6],len(d));print([i for i in d if i.endswith('properties')]);print(d.get('shaders/block.properties',b'').decode('latin1')[:400])
for n in ['Chocapic13_V9_High.zip','BSL_v10.1.9.zip']:
 d=read_original(pathlib.Path('upstream')/n)
 print(n,[f for f in d if f.endswith('shaders.properties')])
 print([l for l in d['shaders/shaders.properties'].decode('latin1').splitlines() if 'WAV' in l or 'profile.' in l][:6])
 for k,v in d.items():
  if k.endswith('terrain.vsh') and not 'world' in k:print([l for l in v.decode('latin1').splitlines() if 'WAV' in l or 'wav' in l][:9])
