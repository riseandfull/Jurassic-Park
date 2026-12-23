from base import *
g=W/'trial'
sys.path.insert(0,str(W/'deps'))
from collections import Counter
import nbtlib
level=nbtlib.load(g/'saves/QA_Jurassic_1165_06h/level.dat')
d=level['fml']
known={str(r['ModId']):str(r['ModVersion']) for r in d['LoadingModList'] if str(r['ModId'])!='jctest'}
new={k:{str(i['K']) for i in v['ids']} for k,v in d['Registries'].items() if k in ['minecraft:block','minecraft:item','minecraft:entity_type','minecraft:block_entity_type']}
meta=load(W/'metabase.json')
for v in meta:v['目标发现同名']=v['原名'] in new['minecraft:block']
byspace={}
for v in meta:
 ns=v['原名'].split(':')[0]
 item=byspace.setdefault(ns,{'原名数':0,'目标同名数':0,'缺同名方块总量':0,'缺同名示例':[]})
 item['原名数']+=1
 if v['目标发现同名']:item['目标同名数']+=1
 else:
  item['缺同名方块总量']+=sum(v['各metadata数量'].values())
  if len(item['缺同名示例'])<5:item['缺同名示例'].append(v['原名'])
print(byspace['jurassicraft'],len(known),len(meta),sum(v['目标发现同名'] for v in meta),known.get('jurassicraft'))
print({k:v['原名数']-v['目标同名数'] for k,v in byspace.items()})
baseline={k:sorted(name for name in group if name.split(':')[0] not in ('jctest','minecraft')) for k,group in new.items()}
dump(W/'registry.json',{'目标DataVersion':int(level['Data']['DataVersion']),'测试存档记录的模组版本':dict(sorted(known.items())),'目标非原版注册名':baseline,'输入方块按命名空间汇总':byspace,'旧方块数字ID及变体':meta,'解读':'旧版每方块的 Data 以 4 bit 变体计数。同名只证明目标注册表存在相同键。未执行替换，未判定方块状态、NBT 或逻辑兼容。没有同名键也可能对应改名或拆分。','旧恐龙编号':{'0':'velociraptor','3':'brachiosaurus','7':'dilophosaurus','9':'gallimimus','13':'parasaurolophus','19':'triceratops','20':'tyrannosaurus'}})

