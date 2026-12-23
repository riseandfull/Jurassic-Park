from pathlib import Path
import json,subprocess,zipfile,tomllib,hashlib
cp=Path('../compilecp.txt').read_text(encoding='utf8').strip()
mods=json.loads(Path('mods-report.json').read_bytes())
files=[Path('mods')/r['file'] for r in mods]
cp+=';'+ ';'.join(map(str,[Path('.'),*files,*[next(Path('../b/mods').glob(p+'-*.jar')) for p in ['jei','forestry','gravestone']]]))
jdk=Path(r'E:\All_Java\jdk1.8.0_261\bin')
subprocess.run([str(jdk/'javac.exe'),'-encoding','UTF-8','Verify.java'],check=True)
subprocess.run([str(jdk/'java.exe'),'-Xverify:all','-cp',cp,'Verify',*map(str,files)],check=True)
for row,f in zip(mods,files):
 assert row['sha256']==hashlib.sha256(f.read_bytes()).hexdigest()
 z=zipfile.ZipFile(f)
 cfg=tomllib.loads(z.read('META-INF/mods.toml').decode())
 assert cfg['mods'][0]['modId']==row['id']
 assert len(z.namelist())==len(set(z.namelist()))
 for n in z.namelist():
  if n.endswith('.json'):json.loads(z.read(n))
 print(row['id'],len(z.namelist()),len([i for i in z.namelist() if i.endswith('.class')]),len([i for i in z.namelist() if '/recipes/' in i]))
