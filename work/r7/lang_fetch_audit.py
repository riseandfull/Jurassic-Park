"""获取已锁定版本的语言文件，在本地单独核对，不动官方模组。"""
from localization_audit import *
from concurrent.futures import ThreadPoolExecutor
import time,re,urllib.error
folder=R/'zh-cache/more'
folder.mkdir(exist_ok=True,parents=True)
names={'bdlib':'bdlib','codechickenlib':'codechicken-lib-1-8','colossalchests':'colossal-chests',
'cookingforblockheads':'cooking-for-blockheads','cyclopscore':'cyclops-core','mantle':'mantle',
'pamhc2crops':'pams-harvestcraft-2-crops','pamhc2foodcore':'pams-harvestcraft-2-food-core',
'pamhc2foodextended':'pams-harvestcraft-2-food-extended','pamhc2trees':'pams-harvestcraft-2-trees',
'patchouli':'patchouli','toughasnails':'tough-as-nails','waterstrainer':'water-strainer'}
def fetch(tag):
 p=folder/(tag+'.json')
 sub='projects/assets/'+names[tag]+'/1.16/'+tag+'/lang/zh_cn.json'
 if not p.exists():
  for n in range(3):
   try:
    raw=get('https://raw.githubusercontent.com/CFPAOrg/Minecraft-Mod-Language-Package/'+rev+'/'+sub)
    doc=json.loads(raw.decode('utf-8-sig'))
    assert type(doc)==dict
    p.write_bytes(raw)
    break
   except urllib.error.HTTPError as exc:
    if exc.code==404:return tag,'未收录'
    time.sleep(n+1)
   except Exception as exc:
    if n==2:return tag,str(exc)[:100]
    time.sleep(1)
 if not p.exists():return tag,'未下载'
 doc=json.loads(p.read_text(encoding='utf-8-sig'))
 return tag,len(doc),hashlib.sha256(p.read_bytes()).hexdigest()[:9]
if __name__=='__main__':
 with ThreadPoolExecutor(4) as w:
  for item in w.map(fetch,names):print(*item,flush=True)
