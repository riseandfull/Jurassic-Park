from base import *
from run import deploy
import re
deploy()
dump(g/'resourcepacks/AmbienceSounds/pack.mcmeta',{"pack":{"pack_format":6,"description":"环境音乐接口 · 沿用旧包的关闭状态"}})
dump(g/'resourcepacks/AmbienceSounds/assets/ambience/sounds.json',{})
(g/'options.txt').write_text('version:2586\nlang:zh_cn\nrenderDistance:6\nmaxFps:90\nfullscreen:false\nresourcePacks:["vanilla","mod_resources","file/Jurassic-Fixes-1.16.5.zip"]\n',encoding='utf8')
for prefix in ['pamhc2foodextended','corail_recycler','Immersive-Vehicles','CyclopsCore','MTS-Official','WaterStrainer','Ambience']:
 p=next((g/'mods').glob(prefix+'*.jar'))
 orig=next((W/x/'mods'/p.name) for x in ['a','b'] if (W/x/'mods'/p.name).is_file())
 with zipfile.ZipFile(orig) as z:
  assert not any(x.upper().endswith(('.RSA','.SF','.DSA')) for x in z.namelist())
  with zipfile.ZipFile(p.with_suffix('.tmp'),'w',zipfile.ZIP_DEFLATED) as o:
   for x in z.namelist():
    d=z.read(x)
    if x.endswith('/recipes/cottoncandyitem.json'):
     d=d.replace(b'pamhc2foodextended:cottoncandyitem',b'pamhc2foodcore:cottoncandyitem')
    if x.endswith('/recipes/leafyfishsandwichitem.json'):
     j=json.loads(d);j['ingredients'][1]={'item':'pamhc2foodcore:basicfishsandwichitem'};d=json.dumps(j).encode()
    if x.endswith('data/mts/recipes/key.json'):
     d=re.sub(br'"tag"\s*:\s*"forge:clay"',b'"item":"minecraft:clay_ball"',d);print(d)
    if x.endswith('/lang/zh_cn.json') and prefix=='corail_recycler':
     with zipfile.ZipFile(g/'resourcepacks/Jurassic-Fixes-1.16.5.zip') as q:d=q.read(x)
    if x.endswith('META-INF/accesstransformer.cfg') and prefix=='CyclopsCore':
     d=b'\n'.join(l for l in d.splitlines() if l.strip()!=b'\x60')+b'\n'
    if x.endswith('objmodels/parts/engineamci4.obj'):
     d=d.replace(b'o genroller',b'o genpulley')
     for i in [b'1',b'2',b'3']:d=d.replace(b'o roller'+i,b'o pulley'+i)
    if x in ['assets/ambience/models/item/ocarina.json','assets/waterstrainer/models/block/worm_bin.json']:
     d=d.replace(b'"#missing"',b'"#0"')
    o.writestr(x,d)
 with zipfile.ZipFile(p.with_suffix('.tmp')) as q:assert not q.testzip()
 p.with_suffix('.tmp').replace(p)
 print('fixed',p.name,sha(p))

