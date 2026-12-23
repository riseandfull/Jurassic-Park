from scan import *
mc=pathlib.Path('mc.txt').read_text(encoding='utf8')
print('ids',sorted(set(int(n) for n in re.findall(r'mc_Entity.x\s*[<>=!]+\s*(\d+)',mc))))
for f in list(pathlib.Path("shaderpacks").glob('*.zip'))+[p/'Robobo1221s Shaders V6.1 High.zip',p/'Life Nexus v7 Preview.zip',p/'[动词大慈]Jelly World (Ver. 4.0).zip']:
 d=read_original(f)
 txt='\n'.join(b.decode('latin1') for n,b in d.items() if n.endswith(('.glsl','.vsh','.fsh','.gsh')))
 print(f.name,[n for n in d if 'block.prop' in n or 'item.prop' in n],len(d),sorted(set(re.findall('#version [^\n\r]*',txt)))[:5],sorted(set(re.findall('MC_[A-Za-z0-9_]+',txt))))
 if f.name.startswith(('Robo','Life','[')):print(list(d.keys()))
for f in [p/'SEUS v10.1 Ultra DOF.zip',p/'SEUS v10.1cjtztjy.zip']:
 print(f,read_original(f)['LICENSE.txt'].decode('latin1')[:1200])
print('jar', [n for n in zipfile.ZipFile(next(pathlib.Path('mods').glob('*.jar'))).namelist() if n.endswith('.txt') and not n.startswith('doc/')])
