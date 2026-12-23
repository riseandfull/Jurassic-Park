from pathlib import Path
import re,sys,json,zipfile,collections
sys.path.insert(0,str(Path(__file__).resolve().parents[1]))
from base import *
z=zipfile.ZipFile(next((src/'.minecraft/mods').glob('JurassiCraft-*.jar')))
groups=collections.defaultdict(list)
for name in z.namelist():
 if name.startswith('assets/jurassicraft/') and not name.endswith('/'):
  n=name[20:];groups[n.rsplit('/',1)[0]].append(n.rsplit('/',1)[-1])
for k,v in sorted(groups.items()):
 if (len(sys.argv)>1 and re.search(sys.argv[1],k))or (len(sys.argv)==1 and ('velociraptor' in k or 'tyrannosaurus' in k)):print(k,len(v),' '.join(n.replace('velociraptor_','').replace('tyrannosaurus_','').replace('adult_','').split('.')[0] for n in v)[:520])
dump(W/'r7/jassets.json',groups)

