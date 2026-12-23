from grab import *
for jf in Path('mods').glob("*.jar"):
 with zipfile.ZipFile(jf) as z:
  vs=set(int.from_bytes(z.read(n)[6:8],'big') for n in z.namelist() if n.endswith(".class") and not n.startswith("META-INF/"))
  print(jf.name,vs)
Path('alt').mkdir(exist_ok=True)
fetch(matching('inventory-tweaks-renewed')[0],'alt')
