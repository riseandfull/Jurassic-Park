from cf import *
from collections import Counter
for jf in Path('alt').glob("*.jar"):
 with zipfile.ZipFile(jf) as z:
  print(jf.name,z.read('META-INF/mods.toml').decode(),z.read('META-INF/MANIFEST.MF').decode()[:1000])
  classes=[n for n in z.namelist() if n.endswith('.class')]
  print(Counter(n.split('/')[0] for n in classes))
  for n in classes:
   data=z.read(n)
   found=re.findall(rb'java/net/[^; ]{2,23}|java/lang/(?:ProcessBuilder|Runtime|ClassLoader)|(?:https?://[ -~]{5,100})|javax/crypto[^; ]{1,20}|java/util/Base64',data)
   if found:print(n,found[:8])
