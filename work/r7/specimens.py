# 按原 JAR 的化石图集校验 59 种骨骼及对应新鲜变体。
def specimens():
 bones={'arm_bones':'臂骨','foot_bones':'足骨','leg_bones':'腿骨','neck_vertebrae':'颈椎','pelvis':'骨盆','ribcage':'肋骨','shoulder_bone':'肩骨','skull':'头骨','tail_vertebrae':'尾椎','tooth':'牙齿','teeth':'颊齿','neck':'颈骨','shoulder':'肩骨','front_leg_bones':'前肢骨','hind_leg_bones':'后肢骨','horn':'角','claw':'爪'}
 aliases={'parasaurolophus_teeth':'parasaurolophus_cheek_teeth','tyrannosaurus_foot_bones':'tyrannosaurus_foot'}
 originals=0
 for i,(sp,cn) in enumerate(species.items()):
  group=[3,7,9,13,19,20,0][i]
  block('deposit_'+sp,cn+'化石矿','fossil_block_'+str(group%4),[sp+'_skull'])
  block('encased_'+sp,'包裹的'+cn+'化石','encased_fossil')
  for path in sorted(z.namelist()):
   if not path.startswith(A+'textures/items/bones/'+sp+'_') or not path.endswith('.png'):continue
   key=path.rsplit('/',1)[-1][:-4];label=bones[key[len(sp)+1:]]
   if label!='头骨':item(key,cn+label+'化石','bones/'+key)
   item(key+'_fresh',cn+'新鲜'+label,'fresh_bones/'+aliases.get(key,key.replace('_shoulder_bone','_shoulder')))
   originals+=1
 assert originals==59,originals
 for i in range(4):block('encased_fossil_'+str(i),'包裹的化石样本 '+str(i+1),'encased_fossil')
 for i in range(1,4):item('fossilized_egg_'+str(i),'化石蛋 '+str(i))
 for key,cn,src in [
  ('amber_aphid','蚜虫琥珀',None),('twig_fossil','枝条化石',None),('petri_dish_agar','琼脂培养皿',None),
  ('plant_cells','植物细胞',None),('plant_cells_petri_dish','含植物细胞的培养皿','petri_dish_plant_cells'),
  ('laser','激光器',None),('mr_dna_keychain','DNA 先生钥匙扣',None),('liquid_agar','液态琼脂',None),
  ('chilean_sea_bass','智利海鲈鱼',None),('onion','野葱鳞茎','plants/wild_onion'),
  ('ajuginucula_smithii_leaves','史密斯氏筋骨草叶','plants/ajuginucula_smithii_leaves'),
  ('ajuginucula_smithii_oil','史密斯氏筋骨草油','plants/multipurpose_plant_oil')
 ]:item(key,cn,src)
 name('item','gracilaria','江蓠藻体')
 put(A+'models/item/gracilaria.json',{'parent':'minecraft:item/generated','textures':{'layer0':N+'block/gracilaria_seaweed'}})
 for i,(plant,cn) in enumerate(list(zip(plants,labels))+[('liriodendrites','古鹅掌楸')]):
  if plant=='west_indian_lilac':continue
  for suffix,label,base in [('plant_tissue','软组织','soft_tissue/plant_tissue_'+str(1+i%10)),('plant_genome','基因组光盘','storage_disc'),('plant_dna',' DNA','dna/dna'),('callus','愈伤组织','plant_callus')]:
   key=plant+'_'+suffix;name('item',key,cn+' · '+label)
   icon='lab_'+base.replace('/','_');ov='plant_icon_'+plant
   for file,orig in [(icon,base),(ov,'overlay/plants/'+plant.replace('_sapling',''))]:
    dest=A+'textures/item/'+file+'.png'
    if dest not in o.NameToInfo:put(dest,z.read(A+'textures/items/'+orig+'.png'))
   put(A+'models/item/'+key+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':N+'item/'+icon,'layer1':N+'item/'+ov}})
 def mix(key,items,count=1):
  put(D+'recipes/'+key+'.json',{'type':'minecraft:crafting_shapeless','ingredients':[{'item':(N+k if ':' not in k else k)} for k in items],'result':{'item':N+key,'count':count}})
 mix('petri_dish_agar',['petri_dish']*4+['liquid_agar'],4)
 mix('plant_cells_petri_dish',['plant_cells','petri_dish_agar'])
 mix('ajuginucula_smithii_oil',['ajuginucula_smithii_leaves']*4+['minecraft:glass_bottle'])
 mix('chilean_sea_bass',['minecraft:cooked_cod','onion','minecraft:carrot','ajuginucula_smithii_leaves'])
 mix('gracilaria',['gracilaria_seaweed']);mix('onion',['wild_onion']);mix('ajuginucula_smithii_leaves',['ajuginucula_smithii'])
 recipe('laser','IDI/ICI/IRI',{'I':'iron_nugget','C':'@basic_circuit','D':'diamond','R':'redstone'})
 recipe('mr_dna_keychain','A/I',{'A':'@dna_base_material','I':'iron_ingot'})
 put(D+'recipes/liquid_agar.json',{'type':'minecraft:smelting','ingredient':{'item':N+'gracilaria'},'result':N+'liquid_agar','experience':.1,'cookingtime':200})
 for key,pat,keys,n in [('hard_drive','CLI/i  /iib',{'C':'@advanced_circuit','L':'@laser','I':'iron_ingot','i':'iron_nugget','b':'stone_button'},1),('dna_analyzer','iGi/CLi/iii',{'i':'iron_nugget','G':'glass','C':'@advanced_circuit','L':'@laser'},1),('storage_disc',' I /ICI/ I ',{'I':'iron_nugget','C':'@basic_circuit'},1),('petri_dish','G G/GGG',{'G':'glass_pane'},4)]:
  put(D+'recipes/classic_'+key+'.json',{'type':'minecraft:crafting_shaped','pattern':pat.split('/'),'key':{k:{'item':N+v[1:] if v.startswith('@') else 'minecraft:'+v} for k,v in keys.items()},'result':{'item':N+key,'count':n}})
specimens()

