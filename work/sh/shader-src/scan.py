import os,zipfile,pathlib,collections,re,hashlib,json
p=pathlib.Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\shaderpacks')
def read_original(f):
 if f.is_dir(): return {x.relative_to(f).as_posix():x.read_bytes() for x in f.rglob('*') if x.is_file()}
 if f.suffix=='.rar':
  import subprocess
  names=subprocess.check_output(['tar.exe','tf',str(f)]).decode().splitlines()
  return {name.split('/',1)[1]:subprocess.check_output(['tar.exe','xOf',str(f),name]) for name in names if name.endswith(('vsh','fsh'))}
 with zipfile.ZipFile(f) as z: return {n:z.read(n) for n in z.namelist() if not n.endswith('/')}
def fingerprint(d):
 return hashlib.sha256(b''.join(k.encode()+v for k,v in sorted(d.items()))).hexdigest()
if __name__=='__main__':
 alltxt=set(); seen={}
 for f in sorted(p.iterdir()):
  d=read_original(f); h=fingerprint(d); alt=p.parent.parent/'光影包'/f.name
  listing=[n for n in d if not n.endswith(('.vsh','.fsh'))]
  text='\n'.join(x.decode('latin1') for n,x in d.items() if n.endswith(('.vsh','.fsh')))
  alltxt.update(l.strip() for l in text.splitlines() if any(k in l for k in ('mc_Entity','heldItemId','entityId','blockEntityId','heldItemId2')))
  print(f.name, '===', h[:7],len(d),str(listing)[:90], sorted(set(re.findall(r'#version\s*(\d+)',text))), '与'+seen[h]+'一致' if h in seen else '', '与备用目录有差异' if not alt.exists() or fingerprint(read_original(alt))!=h else '')
  seen[h]=f.name
 print(len(seen))
 pathlib.Path('mc.txt').write_text('\n'.join(sorted(alltxt)),encoding='utf-8')
 print('其他', [i.name for i in (p.parent.parent/'光影包').iterdir() if not (p/i.name).exists()])
