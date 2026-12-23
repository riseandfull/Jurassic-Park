from pathlib import Path
import re,sys
base=Path(__file__).parent/'original/de/ellpeck/actuallyadditions/mod/crafting'
for name in sys.argv[1:]:
 for line in (base/(name+'Crafting.java')).read_text('utf8').splitlines():
  if not any(x in line for x in ('addRecipe','ShapedOreRecipe','ShapelessOreRecipe','addSmelting','addCrusherRecipe')):continue
  line=line.strip().replace('GameRegistry.addRecipe((IRecipe)new ','').replace('ShapedOreRecipe(', 'S ').replace('ShapelessOreRecipe(', 'U ').replace('new Object[]{','').replace('}));','').replace('new ItemStack(', '[').replace('.ordinal()', '').replace('InitBlocks.block','').replace('InitItems.item','').replace('TheMiscBlocks.','').replace('TheMiscItems.','').replace('TheFoods.','').replace('TheCrystals.','C_').replace('Items.field_', 'I').replace('Blocks.field_', 'B').replace(', 1, Short.MAX_VALUE','').replace('Short.MAX_VALUE','*').replace('Character.valueOf(', '(').replace(', 1, ',':')
  line=re.sub(r"\('(\w)'\), ",r"\1=",line).replace('[','').replace(')','').replace(', ', ' ').replace('\"','')
  print(line)
