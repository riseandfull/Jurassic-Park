from cf import *
import csv
mapping={r[0]:r[1].lower() for r in csv.reader(zipfile.ZipFile('mcp110.zip').read('fields.csv').decode().splitlines())}
src=next(Path('localsrc/13').rglob('MineCreedItems.java')).read_text()
recipes={}
for line in src.splitlines():
 if 'GameRegistry.add' not in line:continue
 simple=re.sub(r'GameRegistry\.|new ItemStack|\(ItemStack\)|\(Block\)|\(Item\)|\(Object\[\]\)new Object\[\]|MineCreedItems\.|Character.valueOf|\(|\)','',line).strip()
 simple=re.sub(r'(?:Items|Blocks)\.(field_[\w]+)',lambda m:'minecraft:'+mapping[m[1]],simple)
 simple=simple.replace('minecraft:dye, 1, 0','minecraft:ink_sac').replace('minecraft:dye, 1, 1','minecraft:red_dye').replace('minecraft:dye, 1, 4','minecraft:lapis_lazuli').replace('minecraft:wool','minecraft:white_wool')
 m=re.fullmatch(r'add(Shapeless)?Recipe(\w+), (\d+), \{(.*)\};',simple)
 if not m:print('miss',simple);continue
 shapeless,name,n,parts=m.groups();name=name.lower()
 item=lambda s:{'item':s if ':' in s else 'minecreed:'+s.lower()}
 result={'item':'minecreed:'+name,'count':int(n)}
 if name in recipes:continue
 rest=parts.split(', ')
 if shapeless:recipe=dict(type='minecraft:crafting_shapeless',ingredients=[item(k) for k in rest],result=result)
 else:
  pattern=[]
  while rest[0].startswith('"'):pattern.append(rest.pop(0).strip('"'))
  key={rest[i].strip("'"):item(rest[i+1]) for i in range(0,len(rest),2)}
  recipe=dict(type='minecraft:crafting_shaped',pattern=pattern,key=key,result=result)
 recipes[name]=recipe
print(len(recipes),sorted(set(re.findall(r'minecraft:[a-z_]+',str(recipes)))))
print([x for x in recipes if not x.endswith(('body','helmet','boots','legs'))])
Path('ports/creed.json').write_text(json.dumps(recipes,indent=2),encoding='utf8')
