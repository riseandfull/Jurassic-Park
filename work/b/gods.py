from cf import *
import io,csv
zp=Path('mcp110.zip')
if not zp.exists():zp.write_bytes(requests.get('https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_stable/29-1.10.2/mcp_stable-29-1.10.2.zip').content)
d={r[0]:r[1].lower() for r in csv.reader(zipfile.ZipFile(zp).read('fields.csv').decode().splitlines())}
src=next(Path('localsrc/3').rglob('RecipeManager.java')).read_text()
print({k:d[k] for k in re.findall('field_[0-9]+_[a-zA-Z]+',src)})
def item(s):
 if '.' not in s or s.startswith('ModItems.'):return 'godweapons:'+s.split('.')[-1]
 k=d[s.split('.')[-1]]
 return 'minecraft:'+k
ench={}
for k,f,n in re.findall(r'(\w+).func_77966_a\(Enchantments\.(\w+), (\d+)\)',src):ench.setdefault(k,[]).append((d[f],int(n)))
rec={}
for line in src.splitlines():
 if 'GameRegistry.add' not in line or 'Smelting' in line:continue
 simplified=re.sub(r'GameRegistry\.|new ItemStack|\(ItemStack\)|\(Block\)|\(Item\)|\(Object\[\]\)new Object\[\]|ModItems\.|Character.valueOf|\(|\)','',line).strip()
 pieces=re.fullmatch(r'add(Shapeless)?Recipe(\w+)(?:, (\d+))?, \{(.*)\};',simplified)
 if not pieces:print('failed',simplified);continue
 shapeless,name,quantity,parts=pieces.groups()
 vals=parts.split(', ')
 result={"item":"godweapons:"+name,"count":int(quantity or 1)}
 if name in ench:
  result["nbt"]='{Enchantments:['+','.join('{id:"minecraft:'+k+'",lvl:'+str(v)+'s}' for k,v in ench[name])+']}'
 if shapeless:
  recipe=dict(type='minecraft:crafting_shapeless',ingredients=[dict(item=item(s)) for s in vals],result=result)
 else:
  pattern=[]
  while vals[0].startswith('"'):pattern.append(vals.pop(0).strip('"'))
  materials={vals[i].strip("'"):dict(item=item(vals[i+1])) for i in range(0,len(vals),2)}
  recipe=dict(type='minecraft:crafting_shaped',pattern=pattern,key=materials,result=result)
 if name in rec:
  if name=='apollo_bow':continue
  name+='_pair'
 rec[name]=recipe
rec['dark_steel']=dict(type='minecraft:smelting',ingredient={"item":"godweapons:dark_steel_ore"},result='godweapons:dark_steel',experience=5.0,cookingtime=200)
print(len(rec),ench)
Path('ports/gods.json').write_text(json.dumps(rec,ensure_ascii=False,indent=2),encoding='utf8')
