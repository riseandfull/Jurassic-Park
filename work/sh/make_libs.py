from pathlib import Path
import hashlib,json
paths=[]
root=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic-1.16.5\.minecraft\libraries')
for name in Path('../compilecp.txt').read_text('utf8').strip().split(';'):
    f=root/name.split('libraries')[-1].lstrip(chr(92))
    if not f.is_file():continue
    if f not in paths:paths.append(f)
for f in root.rglob('log4j-*-2.17.2.jar'):
    if f not in paths:paths.append(f)
Path('ports/libraries.json').write_text(json.dumps({f.relative_to(root).as_posix():hashlib.sha256(f.read_bytes()).hexdigest() for f in paths},indent=2),encoding='utf8')
print(len(paths))
