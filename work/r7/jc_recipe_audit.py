"""把 1.10.2 的配方显示为可读的物品名和排列，不修改源文件。"""
from pathlib import Path
import re, json,sys
W=Path(__file__).resolve().parent.parent
maps={k:v for n,k,v,*_ in (s.split('\t')for s in (W/'aa/map.tsv').read_text(encoding='utf8').splitlines() if s.count('\t')>=2) if n in ('net/minecraft/item/Items','net/minecraft/block/Blocks')}
maps.update({k:v for k,v,*_ in [s.split(',') for s in (W/'a/ref/old/fields.csv').read_text(encoding='utf8').splitlines() if ',' in s] if k.startswith('field_')})
orig=(W/'oldsrc/org/jurassicraft/server/recipe/RecipeHandler.java').read_text(encoding='utf8')
rows=[]
for i,t in enumerate(orig.splitlines(),1):
 if not re.search(r'addRecipe|addShapelessRecipe|addSmelting|addGrowthSerumRecipe|addPaleoBaleRecipe',t):continue
 s=t.strip().replace('GameRegistry.add','').replace('RecipeHandler.add','')
 s=re.sub(r'(Items|Blocks)\.(field_\w+)',lambda m:maps.get(m[2],m[2]).lower(),s)
 s=re.sub(r'\((?:Block|Item|ItemStack|IRecipe|Object\[\]|Object|float|int)\)|new (ItemStack|Object\[\])|\w+Handler\.|Character.valueOf','',s)
 s=re.sub(r"\('([A-Za-z])'\), ",r'\1=',s)
 s=s.replace('ShapelessRecipe','mix').replace('Recipe','').replace('Item.','').replace('Block.','').replace('new ShapedOre','').replace(');','')
 rows.append(str(i)+' '+s)
(W/'r7/jc_recipes110.txt').write_text('\n'.join(rows),encoding='utf8')
print(len(rows),'条')
print('未解析字段',sorted(set(re.findall(r'field_\w+',' '.join(rows)))))
