import sys,json,requests,zipfile,concurrent.futures as cf
from pathlib import Path
root=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\mods')
def getorig():
 orig=[x for x in sorted(root.glob('*.jar'),key=lambda x:x.name.lower()) if "forestry"<=x.name.lower()<"x" and not x.name.lower().startswith(("optifine","jurassicraft","llibrary"))]
 return orig
if __name__=="__main__":
 for i,x in enumerate(getorig()):
  z=zipfile.ZipFile(x)
  print(i,x.name,end='  ')
  try:
   mc=z.read("mcmod.info").decode(errors='replace')
   import re
   print(" ".join(y[1] for y in re.findall(r'"(name|authorList|url|modid)"\s*:\s*(.*?)[\r\n]',mc))[:300])
  except Exception as ex:print(ex,str(z.namelist()[:10]))
 def probe(url):
  try:
   r=requests.get(url,timeout=12)
   print(r.status_code, url, len(r.content), r.text[:200])
   Path(url.split("/")[2]+'.txt').write_bytes(r.content)
  except Exception as e: print(url,e)
 with cf.ThreadPoolExecutor(6) as pool:
  list(pool.map(probe,["https://api.cfwidget.com/minecraft/mc-mods/jei","https://www.curseforge.com/minecraft/mc-mods/jei/files/all?page=1&pageSize=20&version=1.16.5","https://api.modrinth.com/v2/project/jei/version?game_versions=%5B%221.16.5%22%5D","https://api.curseforge.com/v1/mods/238222/files?gameVersion=1.16.5"]))
