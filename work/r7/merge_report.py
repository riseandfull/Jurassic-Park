"""把每个协作组核实的结果合入原始 62 项清单。"""
from pathlib import Path
import json,sys
root=Path(__file__).resolve().parent
inv=root/'inventory.json'
data=json.loads(inv.read_text(encoding='utf-8-sig'))
assert len(data)==62
seen=set()
for group in sys.argv[1:]:
 entries=json.loads((root/'swarm'/group/'inventory.json').read_text(encoding='utf-8-sig'))
 for item in entries:
  n=item['编号']
  assert 0<n<=len(data) and n not in seen and item['新说明'] and isinstance(item['验收'],list)
  seen.add(n)
  x=data[n-1]
  # 保留主测试额外记录的实测证据，组内过期的待测说明由该组新清单取代。
  more=[s for s in x['验收'] if s not in item['验收'] and s.startswith(('第六批按相同顺序','placeui4 ','tinkerui3 ','utilityui3 '))] if isinstance(x['验收'],list) else []
  x.update({k:item[k] for k in ['新说明','验收']})
  x['验收'].extend(more)
  print(group,n,x['项目'],len(x['验收']))
for r in data:
 if isinstance(r['验收'],str):r['验收']=[r['验收']]
for n in (40,42):
 x=data[n-1]
 x['部署文件']=[v.replace('JurassiCraft-LocalPort-1.16.5-0.6.0.jar','JurassiCraft-LocalPort-1.16.5-0.7.0.jar') for v in x['部署文件']]
data[20]['部署文件']=['CustomSkinLoader_Universal-15.2.jar']
x=data[11]
for dest in data[26]['部署文件']:
 if dest not in x['部署文件']:x['部署文件'].append(dest)
# 一个旧项目的兼容功能可能同时分布在上游 JAR、桥接模组和资源中。
for no,file in [*((n,'Jurassic-Utilities-1.16.5-1.0.0.jar') for n in (41,46,49,62)),(54,'Jurassic-tconstruct-1.16.5-1.0.0.jar'),(51,'Jurassic-Classic-1.16.5-1.0.0.jar'),(52,'Jurassic-Classic-1.16.5-1.0.0.jar'),(25,'Jurassic-Lights-1.16.5-1.0.0.jar'),(48,'Jurassic-Placeable-1.16.5-1.0.0.jar'),(46,'jurassic_flight-1.16.5-1.0.0.jar'),(28,'Jurassic-MFS-1.16.5-1.0.0.jar'),(29,'Gendustry-1.16.5-local-1.0.jar'),(29,'Jurassic-Forestry-1.16.5-1.0.0.jar'),
                (58,'SereneSeasons-1.16.5-4.0.1.130-universal.jar'),
                *((n,'Jurassic-survival-1.16.5-1.0.0.jar') for n in (4,7,19,58))]:
 names=data[no-1]['部署文件']
 if file not in names:names.append(file)
tmp=inv.with_suffix('.json.writing')
tmp.write_text(json.dumps(data,ensure_ascii=False,indent=2),encoding='utf-8')
tmp.replace(inv)

