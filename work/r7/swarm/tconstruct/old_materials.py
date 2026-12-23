"""按 1.10.2 的 TinkerMaterials、TinkerIntegration、TinkerTools 与 TinkerSmeltery 注册数据迁移。"""
import json
ID='jurassic_tconstruct'
J=ID+':'
T='tconstruct:'
# 显示名、色值、材料阶级、旧工具头耐久/速度/挖掘等级/攻击、手柄倍率、头部特性、其他部件特性、直接材料源
MATERIALS={
 'cactus':('仙人掌','159B32',1,210,4.0,1,3.4,.85,'prickly','spiky','minecraft:cactus'),
 'obsidian':('旧式黑曜石','65417E',3,89,7.07,4,4.2,.9,'duritos','duritos','minecraft:obsidian'),
 'prismarine':('海晶石','75C4BD',2,430,5.5,1,6,.6,T+'jagged','aquadynamic','minecraft:prismarine'),
 'endstone':('末地石','DDD996',3,420,3.23,3,3.23,.85,'alien','enderference','minecraft:end_stone'),
 'paper':('纸','F7F3E7',1,12,.51,0,.05,.1,T+'writable*2',T+'writable',None),
 'sponge':('海绵','CACC4C',2,550,3.02,0,0,1.2,'squeaky '+T+'silky','squeaky '+T+'silky','minecraft:sponge'),
 'firewood':('烈焰木','F5924C',3,550,6,0,5.5,1,T+'autosmelt',T+'autosmelt',T+'blazewood'),
 'knightslime':('骑士史莱姆','F18DF0',3,850,5.8,3,5.1,.5,'crumbling','unnatural',None),
 'slime':('绿史莱姆','84CF73',2,1000,4.24,0,1.8,.7,'slimey_green','slimey_green',T+'earth_slime_crystal'),
 'blueslime':('蓝史莱姆','74CCF7',2,780,4.03,0,1.8,1.3,'slimey_blue','slimey_blue',T+'sky_slime_crystal'),
 'magmaslime':('岩浆史莱姆','FF994D',3,600,2.1,0,7,.85,'superheat','flammable',J+'magma_slime_crystal'),
 'netherrack':('下界岩','B8524F',2,270,4.5,1,3,.85,'aridiculous','hellish','minecraft:netherrack'),
 'ardite':('阿迪特','D99B23',4,990,3.5,4,3.6,1.4,T+'stonebound','petramor',None)
}
TRAITS={
 'prickly':('扎手','命中敌人时，尖刺造成额外伤害。'),
 'spiky':('尖刺','用战斗牌格挡时，增加反击伤害。'),
 'duritos':('不稳定耐久','受损时有四成几率免耗，一成几率消耗双倍耐久。'),
 'aquadynamic':('亲水','采掘更快，身处水中或下雨时还有额外提升。'),
 'alien':('异星','携带时每 72 刻随机增加一点成长，逐步提升耐久、攻击或挖掘速度，最多成长 800 次。'),
 'enderference':('末影干扰','命中末影人后，令其在五秒内无法传送。'),
 'squeaky':('吱吱作响','攻击不会造成伤害，敲击时会发出玩具的声音。'),
 'crumbling':('粉碎','加速破坏不要求特定工具的方块。'),
 'unnatural':('非凡','挖掘等级高于方块要求时额外提高挖掘速度。'),
 'aridiculous':('酷热','在炎热干燥的群系中，攻击和挖掘更有效。'),
 'hellish':('地狱之力','攻击下界以外的常见生物时增加两点伤害。'),
 'slimey_green':('绿黏液','有效采掘或击杀时，偶尔生成绿史莱姆。'),
 'slimey_blue':('蓝黏液','有效采掘或击杀时，偶尔生成蓝史莱姆。'),
 'superheat':('过热','攻击着火的目标时，增加基础攻击力的 35%。'),
 'flammable':('易燃','用战斗牌格挡时点燃攻击者，受到火焰伤害时可用三点耐久抵消。'),
 'petramor':('爱石','采掘岩石时有一成几率修复五点耐久。')
}
def legacy_materials(write,binary,old,current,langs,palettes):
 data='data/'+ID+'/'
 assets='assets/'+ID+'/'
 def recipe(name,obj):write(data+'recipes/'+name,obj)
 def tag(ns,path,values):write('data/'+ns+'/tags/'+path,{'replace':False,'values':values})
 def mat(name,suffix,ingredient,value=1,needed=1):
  recipe('tools/materials/'+name+'/'+suffix,{'type':T+'material','ingredient':ingredient,'value':value,'needed':needed,'material':J+name})
 def traits(raw):
  result=[]
  for entry in raw.split():
   key,_,level=entry.partition('*')
   result.append({'name':key if ':' in key else J+key,'level':int(level or '1')})
  return result
 def palette(color):
  rgb=[int(color[x:x+2],16) for x in (0,2,4)]
  stops=[]
  for grey,mult,white in [(0,.08,0),(63,.3,0),(102,.52,0),(140,.74,0),(178,1,0),(216,1,.35),(255,1,.75)]:
   shade=''.join(f'{round(v*mult+(255-v)*white):02X}' for v in rgb)
   stops.append(str(grey)+':'+shade)
  return ' '.join(stops)
 for key,(title,desc) in TRAITS.items():
  stem='modifier.'+ID+'.'+key
  langs[stem]=title;langs[stem+'.description']=desc;langs[stem+'.flavor']=title
 for index,(name,(zh,color,tier,dur,speed,level,attack,handle,head,other,source)) in enumerate(MATERIALS.items()):
  langs['material.'+ID+'.'+name]=zh
  write(data+'materials/definition/'+name,{'craftable':name!='ardite','tier':tier,'sortOrder':100+index,'textColor':'#'+color,'hidden':False})
  # 旧工具头攻击包含原先的基准值；新版在工具本体提供该加成，避免重复累加。
  stats={T+'extra':{},T+'handle':{'durability':handle,'miningSpeed':1.0,'attackSpeed':1.0,'attackDamage':1.0},
         T+'head':{'durability':dur,'miningSpeed':speed,'harvestLevel':level,'attack':max(0,round(attack-2,3))}}
  write(data+'materials/stats/'+name,{'stats':stats})
  obj={'default':traits(other)}
  if head!=other:obj['perStat']={T+'head':traits(head)}
  write(data+'materials/traits/'+name,obj)
  write(assets+'models/tool_materials/'+name,{'texture':J+name,'fallbacks':[],'color':color,'luminosity':0})
  palettes.append(ID+'_'+name+' '+palette(color))
  if source:mat(name,'main',{'item':source})
 mat('paper','paper',{'item':'minecraft:paper'},1,4)
 mat('prismarine','shard',{'item':'minecraft:prismarine_shard'},1,4)
 mat('prismarine','bricks',{'item':'minecraft:prismarine_bricks'},9,4)
 mat('prismarine','dark',{'item':'minecraft:dark_prismarine'},2)
 for name in ['knightslime','ardite']:
  mat(name,'ingot',{'tag':'forge:ingots/'+name})
  mat(name,'nugget',{'tag':'forge:nuggets/'+name},1,9)
  mat(name,'block',{'tag':'forge:storage_blocks/'+name},9)
 # 骑士史莱姆锭、烈焰木和前两类水晶均复用官方注册。岩浆史莱姆泥沿用旧包外观。
 def block(name,zh,texture):
  langs['block.'+ID+'.'+name]=zh
  binary(assets+'textures/block/'+name+'.png',old.read('assets/tconstruct/textures/blocks/'+texture+'.png'))
  write(assets+'blockstates/'+name,{'variants':{'':{'model':J+'block/'+name}}})
  write(assets+'models/block/'+name,{'parent':'minecraft:block/cube_all','textures':{'all':J+'block/'+name}})
  write(assets+'models/item/'+name,{'parent':J+'block/'+name})
  write(data+'loot_tables/blocks/'+name,{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':J+name}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
 def item(name,zh,texture):
  langs['item.'+ID+'.'+name]=zh
  binary(assets+'textures/item/'+name+'.png',old.read('assets/tconstruct/textures/items/materials/'+texture+'.png'))
  write(assets+'models/item/'+name,{'parent':'item/generated','textures':{'layer0':J+'item/'+name}})
 def mix(path,inputs,result,count=1):
  recipe(path,{'type':'minecraft:crafting_shapeless','ingredients':[{'item':v} if isinstance(v,str) else v for v in inputs],'result':{'item':result,'count':count}})
 for color,zh,ball,crystal in [('green','绿','minecraft:slime_ball',T+'earth_slime_crystal'),('blue','蓝',T+'sky_slime_ball',T+'sky_slime_crystal'),('magma','岩浆',T+'ichor_slime_ball',J+'magma_slime_crystal')]:
  name='slimy_mud_'+color
  block(name,zh+'史莱姆泥',name)
  inputs=[ball]*4+[{'tag':'forge:sand'},'minecraft:dirt']
  if color=='magma':inputs=[ball,'minecraft:magma_cream']*2+['minecraft:soul_sand','minecraft:netherrack']
  mix('mud/'+color,inputs,J+name)
  recipe('mud/'+color+'_crystal',{'type':'minecraft:smelting','ingredient':{'item':J+name},'result':crystal,'experience':0,'cookingtime':200})
 item('magma_slime_crystal','岩浆史莱姆水晶','slimecrystal_magma')
 mix('materials/firewood',['minecraft:blaze_powder',T+'lavawood','minecraft:blaze_powder'],T+'blazewood')
 block('ardite_ore','阿迪特矿石','ore_ardite')
 block('ardite_block','阿迪特块','block_ardite')
 item('ardite_ingot','阿迪特锭','ingot_ardite')
 item('ardite_nugget','阿迪特粒','nugget_ardite')
 for size,form in [('nugget','ingot'),('ingot','block')]:
  small=J+'ardite_'+size;large=J+'ardite_'+form
  mix('ardite/from_'+form,[large],small,9)
  recipe('ardite/from_'+size+'_grid',{'type':'minecraft:crafting_shaped','pattern':['AAA']*3,'key':{'A':{'item':small}},'result':{'item':large}})
 for typeid,label in [('ores','ore'),('storage_blocks','block'),('ingots','ingot'),('nuggets','nugget')]:
  tag('forge','items/'+typeid+'/ardite',[J+'ardite_'+label])
  tag('forge','items/'+typeid,['#forge:'+typeid+'/ardite'])
  if label in ('ore','block'):
   tag('forge','blocks/'+typeid+'/ardite',[J+'ardite_'+label])
   tag('forge','blocks/'+typeid,['#forge:'+typeid+'/ardite'])
 tag(ID,'fluids/molten_ardite',[J+'molten_ardite',J+'flowing_molten_ardite'])
 tag('forge','fluids/molten_ardite',['#'+J+'molten_ardite'])
 fluid=J+'molten_ardite'
 langs['fluid.'+ID+'.molten_ardite']='熔融阿迪特'
 langs['block.'+ID+'.molten_ardite_fluid']='熔融阿迪特'
 langs['item.'+ID+'.molten_ardite_bucket']='熔融阿迪特桶'
 write(assets+'blockstates/molten_ardite_fluid',{'variants':{'':{'model':J+'block/molten_ardite'}}})
 write(assets+'models/block/molten_ardite',{'textures':{'particle':J+'block/molten_ardite'}})
 write(assets+'models/item/molten_ardite_bucket',{'parent':'forge:item/bucket_drip','loader':'forge:bucket','fluid':fluid})
 for suffix in ['','_flow']:
  for ext in ['.png','.png.mcmeta']:
   binary(assets+'textures/block/molten_ardite'+suffix+ext,old.read('assets/tconstruct/textures/blocks/fluids/molten_metal'+suffix+ext))
 for kind,types in [('melting',['block','ore','ingot','nugget']),('casting',['block','ingot_gold_cast','ingot_sand_cast','nugget_gold_cast','nugget_sand_cast'])]:
  for typ in types:
   loc='smeltery/'+kind+'/metal/cobalt/'+typ
   obj=json.loads(current.read('data/tconstruct/recipes/'+loc+'.json').decode().replace('tconstruct:molten_cobalt',fluid).replace('cobalt','ardite'))
   obj.pop('byproducts',None)
   if 'temperature' in obj:obj['temperature']=1025
   recipe(loc.replace('cobalt','ardite'),obj)
 for name,tagname,metal,temp,amount in [('ardite',J+'molten_ardite',fluid,1025,144),('knightslime',T+'molten_knightslime',T+'molten_knightslime',1125,144),('obsidian',T+'molten_obsidian',T+'molten_obsidian',1000,1000)]:
  recipe('tools/materials/casting/'+name,{'type':T+'material_fluid','fluid':{'tag':tagname,'amount':amount},'temperature':temp,'output':J+name})
  recipe('tools/materials/melting/'+name,{'type':T+'material_melting','input':J+name,'temperature':temp,'result':{'fluid':metal,'amount':amount}})
 def alloy(name,inputs,amount,temp):
  recipe('smeltery/alloys/'+name,{'type':T+'alloy','inputs':[{'tag':k,'amount':v} for k,v in inputs],
         'result':{'fluid':T+'molten_'+name,'amount':amount},'temperature':temp})
 # 一份铁、紫色史莱姆和焦黑石。新版紫色史莱姆对应末影史莱姆。
 alloy('knightslime',[('forge:molten_iron',72),(T+'ender_slime',125),(T+'seared_stone',144)],72,1125)
 alloy('manyullyn',[('forge:molten_cobalt',2),(J+'molten_ardite',2)],2,1050)
 # 液态泥土、泥砖和旧合金。焦黑石、绿宝石和黏土以单件价对齐 1.16 单位。
 dirt=J+'molten_dirt'
 tag(ID,'fluids/molten_dirt',[dirt,J+'flowing_molten_dirt'])
 tag('forge','fluids/molten_dirt',['#'+dirt])
 langs['fluid.'+ID+'.molten_dirt']='熔融泥土'
 langs['block.'+ID+'.molten_dirt_fluid']='熔融泥土'
 langs['item.'+ID+'.molten_dirt_bucket']='熔融泥土桶'
 write(assets+'blockstates/molten_dirt_fluid',{'variants':{'':{'model':J+'block/molten_dirt'}}})
 write(assets+'models/block/molten_dirt',{'textures':{'particle':J+'block/molten_dirt'}})
 write(assets+'models/item/molten_dirt_bucket',{'parent':'forge:item/bucket_drip','loader':'forge:bucket','fluid':dirt})
 for suffix in ['','_flow']:
  for ext in ['.png','.png.mcmeta']:
   binary(assets+'textures/block/molten_dirt'+suffix+ext,old.read('assets/tconstruct/textures/blocks/fluids/liquid_stone'+suffix+ext))
 item('mud_brick','泥砖','mud_brick')
 def melt(path,source,result,amount,temp,time,**extra):
  recipe('smeltery/melting/'+path,{'type':T+'melting','ingredient':source,'result':{'fluid':result,'amount':amount},'temperature':temp,'time':time,**extra})
 melt('dirt',[{'item':'minecraft:'+x}for x in ('dirt','coarse_dirt','podzol')],dirt,144,200,38)
 melt('stone',[{'tag':'forge:stone'},{'tag':'forge:cobblestone'}],T+'seared_stone',144,600,56)
 recipe('smeltery/alloys/clay',{'type':T+'alloy','inputs':[{'name':'minecraft:water','amount':250},{'tag':T+'seared_stone','amount':144},{'tag':dirt,'amount':144}],
   'result':{'fluid':T+'molten_clay','amount':250},'temperature':600})
 recipe('smeltery/casting/seared_cobble',{'type':T+'casting_basin','cast':{'tag':'forge:cobblestone'},'cast_consumed':True,
   'fluid':{'tag':T+'seared_stone','amount':432},'result':T+'seared_cobble','cooling_time':96})
 alloy('pig_iron',[('forge:molten_iron',48),(T+'blood',33),(T+'molten_emerald',16)],144,811)
 for single,kind in [(False,'gold'),(True,'sand')]:
  recipe('smeltery/casting/mud_brick_'+kind,{'type':T+'casting_table','cast':{'tag':T+'casts/'+('single_use' if single else 'multi_use')+'/ingot'},
          'fluid':{'tag':dirt,'amount':144},'result':J+'mud_brick','cooling_time':35,'cast_consumed':single})
 for target,pattern in [('mud_bricks',['BB','BB']),('mud_bricks_slab',['BB'])]:
  recipe('gadgets/'+target,{'type':'minecraft:crafting_shaped','pattern':pattern,'key':{'B':{'item':J+'mud_brick'}},'result':{'item':T+target}})
 # 工具材料碎片按半份拆分。原包碎片只做金铸模，不生成黏土或砂铸模。
 langs['item.'+ID+'.shard_cast']='碎片金铸模'
 write(assets+'models/item/shard_cast',{'parent':'item/generated','textures':{'layer0':J+'item/cast/shard'}})
 recipe('smeltery/casts/gold_casts/shard',{'type':T+'casting_table','cast':{'item':J+'shard','type':T+'material'},
        'cast_consumed':True,'switch_slots':True,'fluid':{'tag':'forge:molten_gold','amount':144},'result':J+'shard_cast','cooling_time':57})
 legacy_fluids={'ardite':(J+'molten_ardite',J+'molten_ardite',144,1025),'knightslime':(T+'molten_knightslime',T+'molten_knightslime',144,1125),
                 'obsidian':(T+'molten_obsidian',T+'molten_obsidian',1000,1000)}
 metals='iron pig_iron cobalt manyullyn copper bronze lead silver electrum steel'.split()
 for name in [*MATERIALS,'wood','stone','flint','bone',*metals]:
  material=(J if name in MATERIALS else T)+name
  ingredient={'type':T+'material','item':J+'shard','material':material}
  extra={}
  if name in metals:
   casting=json.loads(current.read('data/tconstruct/recipes/tools/materials/casting/'+name+'.json'))
   melting=json.loads(current.read('data/tconstruct/recipes/tools/materials/melting/'+name+'.json'))
   legacy_fluids[name]=(casting['fluid']['tag'],melting['result']['fluid'],casting['fluid']['amount'],melting['temperature'])
   if 'conditions' in casting:extra['conditions']=casting['conditions']
  recipe('tools/materials/shard/'+name,{'type':T+'material','ingredient':ingredient,'value':1,'needed':2,'material':material,**extra})
  if name not in legacy_fluids:continue
  tagname,metal,amount,temp=legacy_fluids[name]
  melt('shard/'+name,ingredient,metal,amount//2,temp,50 if amount<200 else 155,**extra)
  recipe('smeltery/casting/shard/'+name,{'type':T+'casting_table','cast':{'item':J+'shard_cast'},'fluid':{'tag':tagname,'amount':amount//2},
    'result':{'item':J+'shard','nbt':'{Material:"'+material+'"}'},'cooling_time':37 if amount<200 else 135,**extra})
 # 旧式强化在官方工匠站执行，尽量复用原生强化，保留既有的 1.16 配方。
 for suffix,zh in [('w','横向扩展件'),('h','纵向扩展件')]:
  expander='expander_'+suffix
  item(expander,zh,expander)
  recipe('upgrades/'+expander,{'type':'minecraft:crafting_shaped','pattern':[' L ','PSP',' L '] if suffix=='w' else [' P ','LSL',' P '],
   'key':{'P':{'item':'minecraft:piston'},'S':{'item':T+'ender_slime_ball'},'L':{'tag':'forge:gems/lapis'}},'result':{'item':J+expander}})
 item('reinforcement','黑曜石加固板','reinforcement')
 block('graveyard_soil','墓地土','graveyard_soil')
 block('consecrated_soil','神圣土','consecrated_soil')
 mix('upgrades/graveyard_soil',['minecraft:dirt','minecraft:rotten_flesh','minecraft:bone_meal'],J+'graveyard_soil')
 recipe('upgrades/consecrated_soil',{'type':'minecraft:smelting','ingredient':{'item':J+'graveyard_soil'},'result':J+'consecrated_soil','experience':0,'cookingtime':200})
 recipe('upgrades/reinforcement',{'type':'minecraft:crafting_shaped','pattern':['OOO','OCO','OOO'],'key':{'O':{'item':'minecraft:obsidian'},'C':{'tag':T+'casts/gold'}},'result':{'item':J+'reinforcement'}})
 recipe('upgrades/silky_jewel',{'type':'minecraft:crafting_shaped','pattern':[' C ','CEC',' C '],'key':{'C':{'item':T+'silky_cloth'},'E':{'tag':'forge:gems/emerald'}},'result':{'item':T+'silky_jewel'}})
 for name in ('lapis','fortify'):recipe('upgrades/'+name,{'type':J+name})
 tag(ID,'items/expandable',[T+p for p in ('pickaxe','hand_axe','mattock','excavator','sledge_hammer','broad_axe')]+[J+p for p in ('shovel','mattock','excavator','lumberaxe')])
 def modifier(name,ingredients,tagname,result,maximum=1):
  recipe('upgrades/'+name,{'type':T+'modifier','inputs':[{'item':k} for k in ingredients],'tools':{'tag':tagname},
       'slots':{'upgrades':1},'result':{'name':result,'level':1},'max_level':maximum})
 for suffix,direction in [('w','width'),('h','height')]:
  modifier('harvest_'+direction,[J+'expander_'+suffix],J+'expandable',J+'harvest_'+direction)
 modifier('severing',['minecraft:ender_pearl','minecraft:obsidian'],T+'modifiable/melee',T+'severing',5)
 modifier('soulbound',['minecraft:nether_star'],T+'modifiable',T+'soulbound')
 modifier('silky',[T+'silky_jewel'],T+'modifiable/harvest',T+'silky')
 modifier('reinforced',[J+'reinforcement'],T+'modifiable/durability',J+'reinforced',7)
 modifier('necrotic',[T+'necrotic_bone'],T+'modifiable/melee',T+'necrotic',5)
 for k in ('piston','sticky_piston'):modifier('knockback_'+k,['minecraft:'+k],T+'modifiable/melee',T+'knockback',5)
 smite=json.loads(current.read('data/tconstruct/recipes/tools/modifiers/upgrade/smite.json'))
 smite['input']={'item':J+'consecrated_soil'}
 recipe('upgrades/smite',smite)
 for name,(title,tip) in {
   'harvest_width':('横向扩展','向采掘面的两侧扩展。镐、手斧与铲子增加一列，大型工具增加两列。'),
   'harvest_height':('纵向扩展','向采掘面的上下扩展。镐、手斧与铲子增加一行，大型工具增加两行。'),
   'reinforced':('旧式加固','每级增加 15% 的概率免耗耐久，七级后耐久不会下降。'),
   'fortify':('磨锐','工具与燧石、修理套件一同放进工匠站，提高采掘等级。使用后不占升级槽。'),
   'luck':('青金石时运','在工匠站加入青金石，累计 60、180、360 点分别升至一、二、三级。采掘及攻击偶尔自动增加一点。')
  }.items():
  stem='modifier.'+ID+'.'+name
  langs[stem]=title;langs[stem+'.description']=tip;langs[stem+'.flavor']=title
 langs['modifier.'+ID+'.luck.progress']='青金石时运 %s 级（%s/%s）'
 langs['recipe.'+ID+'.luck.conflict']='青金石时运不能与精准采集或另一种时运叠加。'
 from gadgets import gadgets
 gadgets(write,binary,old,langs,block,item,recipe,tag)
