"""从旧包的晾晒架模型、食品及建材纹理生成 1.16.5 资源。"""
import json
ID='jurassic_tconstruct'
J=ID+':'
T='tconstruct:'
M='minecraft:'
WOODS={'oak':'橡木','spruce':'云杉木','birch':'白桦木','jungle':'丛林木','acacia':'金合欢木','dark_oak':'深色橡木','crimson':'绯红木','warped':'诡异木','lavawood':'熔岩木','greenheart':'绿心木','skyroot':'天根木','bloodshroom':'血菇木'}
FOODS={
 'jerky_monster':'怪物肉干','jerky_beef':'牛肉干','jerky_chicken':'鸡肉干','jerky_pork':'猪肉干',
 'jerky_mutton':'羊肉干','jerky_rabbit':'兔肉干','jerky_fish':'鳕鱼干','jerky_salmon':'鲑鱼干',
 'jerky_clownfish':'热带鱼干','jerky_pufferfish':'河豚干','slimedrop_green':'绿史莱姆滴',
 'slimedrop_blue':'蓝史莱姆滴','slimedrop_purple':'紫史莱姆滴','slimedrop_blood':'鲜血史莱姆滴','slimedrop_magma':'岩浆史莱姆滴'
}

BROWN={'rough':'粗糙棕石','smooth':'平滑棕石','paver':'棕石铺路砖','brick':'棕石砖','brick_cracked':'裂纹棕石砖','brick_fancy':'錾制棕石砖','brick_square':'方纹棕石砖','brick_triangle':'三角纹棕石砖','creeper':'苦力怕棕石砖','brick_small':'小块棕石砖','tile':'棕石瓦','road':'棕石路面'}

def gadgets(write,binary,old,langs,block,item,recipe,tag):
 assets='assets/'+ID+'/'
 data='data/'+ID+'/'
 binary(assets+'textures/gui/jei/dryingrack.png',old.read('assets/tconstruct/textures/gui/jei/dryingrack.png'))
 langs['gui.'+ID+'.drying']='晾晒架'
 def loot(name,slab=False):
  entry={'type':M+'item','name':J+name}
  if slab:
   double={'condition':M+'block_state_property','block':J+name,'properties':{'type':'double'}}
   entry['functions']=[{'function':M+'set_count','conditions':[double],'count':2},{'function':M+'explosion_decay'}]
  pool={'rolls':1,'entries':[entry]}
  if not slab:pool['conditions']=[{'condition':M+'survives_explosion'}]
  write(data+'loot_tables/blocks/'+name,{'type':M+'block','pools':[pool]})
 def craft(name,pattern,source,count=1,path=None):
  recipe('gadgets/'+(path or name),{'type':M+'crafting_shaped','pattern':pattern,'key':{'X':{'item':source}},'result':{'item':J+name,'count':count}})
 def state(name,zh,variants,model=None):
  langs['block.'+ID+'.'+name]=zh
  write(assets+'blockstates/'+name,{'variants':variants})
  write(assets+'models/item/'+name,{'parent':J+'block/'+(model or name)})
  loot(name,name.endswith('_slab'))
 def family(base,zh,texture=None):
  block(base,zh,texture or base)
  src=J+'block/'+base
  slab=base+'_slab'
  stairs=base+'_stairs'
  textures={'bottom':src,'top':src,'side':src}
  for suffix,parent in [('','slab'),('_top','slab_top')]:
   write(assets+'models/block/'+slab+suffix,{'parent':M+'block/'+parent,'textures':textures})
  state(slab,zh+'台阶',{'type=bottom':{'model':src+'_slab'},'type=top':{'model':src+'_slab_top'},'type=double':{'model':src}})
  variants={}
  for suffix,parent in [('','stairs'),('_inner','inner_stairs'),('_outer','outer_stairs')]:
   write(assets+'models/block/'+stairs+suffix,{'parent':M+'block/'+parent,'textures':textures})
  for facing,deg in [('east',0),('south',90),('west',180),('north',270)]:
   for half in ('bottom','top'):
    for shape in ('straight','inner_left','inner_right','outer_left','outer_right'):
     x=180 if half=='top' else 0
     y=(deg+(-90 if shape.endswith('left') else 0)+(90 if x and shape!='straight' else 0))%360
     model=src+'_stairs'+('' if shape=='straight' else '_'+shape.split('_')[0])
     variants[f'facing={facing},half={half},shape={shape}']={'model':model,'x':x,'y':y,'uvlock':bool(x or y)}
  state(stairs,zh+'楼梯',variants)
  craft(slab,['XXX'],J+base,6)
  craft(stairs,['X  ','XX ','XXX'],J+base,4)
 for wood,zh in WOODS.items():
  if wood=='lavawood':
   texture=T+'block/lavawood';source=T+'lavawood_slab'
  elif wood in ('greenheart','skyroot','bloodshroom'):
   texture=T+'block/wood/'+wood+'/planks';source=T+wood+'_planks_slab'
  else:
   texture=M+'block/'+wood+'_planks';source=M+wood+'_slab'
  for type_ in ('rack','rack_side','rack_down'):
   model=json.loads(old.read('assets/tconstruct/models/block/'+type_+'.json'))
   model.pop('__comment',None)
   model['textures']['leg']=texture
   write(assets+'models/block/'+wood+'_'+type_,model)
  name=wood+'_rack'
  variants={}
  for mount,y in enumerate((180,270,0,90,0,90,0,90)):
   variants['mount='+str(mount)]={'model':J+'block/'+name+('_side' if mount<4 else '_down' if mount>=6 else ''),'y':y}
  for suffix,title,count in [('_item_rack','陈列架',2),('_drying_rack','晾晒架',3)]:
   state(wood+suffix,zh+title,variants,name)
   craft(wood+suffix,['X'*count],source)
 for suffix in ('item_rack','drying_rack'):
  names=[J+x+'_'+suffix for x in WOODS]
  for kind in ('items','blocks'):tag(ID,kind+'/'+suffix+'s',names)
 for name,zh in FOODS.items():
  langs['item.'+ID+'.'+name]=zh
  binary(assets+'textures/item/'+name+'.png',old.read('assets/tconstruct/textures/items/food/'+name+'.png'))
  write(assets+'models/item/'+name,{'parent':'item/generated','textures':{'layer0':J+'item/'+name}})
 item('dried_brick','风干砖','dried_brick')
 family('dried_clay','风干黏土')
 family('dried_clay_bricks','风干砖块')
 craft('dried_clay_bricks',['XX','XX'],J+'dried_brick')
 craft('dried_clay_bricks_slab',['XX'],J+'dried_brick',path='slab_from_bricks')
 families=['dried_clay','dried_clay_bricks']
 for key,title in BROWN.items():
  family('brownstone_'+key,title,'brownstone/'+key)
  families.append('brownstone_'+key)
 for suffix in ['slab','stairs']:
  names=[J+x+'_'+suffix for x in families]
  for kind in ('items','blocks'):tag('minecraft',kind+'/'+suffix+('s' if suffix=='slab' else ''),names)
 # 棕石粗胚用三份砂岩与两份红石。平滑棕石开始的装饰循环是旧包的一换一无序合成。
 def shaped(name,pattern,key,result,count=1):
  recipe('gadgets/'+name,{'type':M+'crafting_shaped','pattern':pattern,'key':key,'result':{'item':result,'count':count}})
 def mix(name,inputs,result):
  recipe('gadgets/'+name,{'type':M+'crafting_shapeless','ingredients':[{'item':v} if isinstance(v,str) else v for v in inputs],'result':{'item':result}})
 def cook(key,out):
  recipe('gadgets/brownstone_'+out,{'type':M+'smelting','ingredient':{'item':J+'brownstone_'+key},'result':J+'brownstone_'+out,'experience':.1,'cookingtime':200})
 sandstones=[{'item':M+s} for s in ('sandstone','cut_sandstone','chiseled_sandstone','smooth_sandstone','red_sandstone','cut_red_sandstone','chiseled_red_sandstone','smooth_red_sandstone')]
 shaped('brownstone_rough',[' S ','RSR',' S '],{'S':sandstones,'R':{'tag':'forge:dusts/redstone'}},J+'brownstone_rough',3)
 cook('rough','smooth');cook('brick','brick_cracked')
 path='smooth paver brick brick_fancy brick_square brick_triangle creeper brick_small tile road paver'.split()
 for prev,nxt in zip(path,path[1:]):
  mix('brownstone_'+nxt+'_from_'+prev,[J+'brownstone_'+prev],J+'brownstone_'+nxt)
 # 用户旧包没有启用冶炼炉关闭时才适用的阿迪特普通熔炉配方。
 mix('flint',[M+'gravel']*3,M+'flint')
 item('stone_stick','石棒','stone_rod')
 write(assets+'models/item/stone_stick',{'parent':M+'item/handheld','textures':{'layer0':J+'item/stone_stick'}})
 for source in ['cobblestone','stone']:
  shaped('stone_stick_from_'+source,['X','X'],{'X':{'tag':'forge:'+source}},J+'stone_stick')
 tag('forge','items/rods/stone',[J+'stone_stick'])
 rod={'tag':'forge:rods/stone'}
 shaped('stone_ladder',['S S','SSS','S S'],{'S':rod},J+'stone_ladder',3)
 shaped('stone_torch',['C','S'],{'S':rod,'C':{'tag':M+'coals'}},J+'stone_torch',4)
 shaped('jack_o_lantern',['P','T'],{'P':{'item':M+'carved_pumpkin'},'T':{'item':J+'stone_torch'}},M+'jack_o_lantern')
 shaped('wood_rail',['P P','PSP','P P'],{'P':{'tag':M+'planks'},'S':{'item':M+'stick'}},J+'wood_rail',4)
 # 官方 3.3.4.335 保留了尖刺和投掷物的实体逻辑。补旧配方，不另外注册同名实体。
 shaped('punji',['S S',' S ','S S'],{'S':{'item':M+'sugar_cane'}},T+'punji',3)
 mix('efln_ball',[M+'flint',M+'gunpowder'],T+'efln_ball')
 for name in ['stone_torch','stone_ladder','wood_rail','wood_rail_turn']:
  binary(assets+'textures/block/'+name+'.png',old.read('assets/tconstruct/textures/blocks/'+name+'.png'))
  if name!='wood_rail_turn':
   write(assets+'models/item/'+name,{'parent':M+'item/generated','textures':{'layer0':J+'block/'+name}})
   loot(name)
 for name,zh in [('stone_torch','石火把'),('stone_wall_torch','壁挂石火把'),('stone_ladder','石梯'),('wood_rail','木制铁轨')]:
  langs['block.'+ID+'.'+name]=zh
 def variant(name,y=0):
  return {'model':J+'block/'+name,'y':y}
 def mul(name,parent,key,texture):
  write(assets+'models/block/'+name,{'parent':M+'block/'+parent,'textures':{key:J+'block/'+texture}})
 mul('stone_torch','template_torch','torch','stone_torch')
 mul('stone_wall_torch','template_torch_wall','torch','stone_torch')
 write(assets+'blockstates/stone_torch',{'variants':{'':variant('stone_torch')}})
 for name,start in [('stone_wall_torch',270),('stone_ladder',0)]:
  write(assets+'blockstates/'+name,{'variants':{'facing='+face:variant(name,(start+90*i)%360) for i,face in enumerate(['north','east','south','west'])}})
 write(assets+'models/block/stone_ladder',{'parent':M+'block/ladder','textures':{'particle':J+'block/stone_ladder','texture':J+'block/stone_ladder'}})
 for suffix,parent in [('','rail_flat'),('_corner','rail_curved'),('_raised_ne','template_rail_raised_ne'),('_raised_sw','template_rail_raised_sw')]:
  mul('wood_rail'+suffix,parent,'rail','wood_rail_turn' if suffix=='_corner' else 'wood_rail')
 rails={}
 for shape,suffix,deg in [('north_south','',0),('east_west','',90),('north_east','_corner',270),('north_west','_corner',180),('south_east','_corner',0),('south_west','_corner',90),('ascending_east','_raised_ne',90),('ascending_north','_raised_ne',0),('ascending_south','_raised_sw',0),('ascending_west','_raised_sw',90)]:
  rails['shape='+shape]=variant('wood_rail'+suffix,deg)
 write(assets+'blockstates/wood_rail',{'variants':rails})
 tag('minecraft','blocks/climbable',[J+'stone_ladder'])
 for kind in ['items','blocks']:tag('minecraft',kind+'/rails',[J+'wood_rail'])
 # 原包 TinkerWorld=true，靴底取凝固史莱姆块，鞋面可混用不同黏液球。
 binary(assets+'textures/item/slime_boots.png',old.read('assets/tconstruct/textures/items/armor/slime_boots.png'))
 binary(assets+'textures/models/armor/slime_layer_1.png',old.read('assets/tconstruct/textures/models/armor/slime_layer_1.png'))
 write(assets+'models/item/slime_boots',{'parent':'item/generated','textures':{'layer0':J+'item/slime_boots'}})
 langs['item.'+ID+'.slime_boots']='旧式史莱姆靴'
 shaped('slime_boots',['S S','B B'],{'S':{'tag':'forge:slimeballs'},'B':{'tag':T+'congealed_slime'}},J+'slime_boots')
 shaped('piggy_backpack',[' S ','L L',' S '],{'S':{'item':'minecraft:stick'},'L':{'tag':'forge:leather'}},T+'piggy_backpack')
 shaped('gold_frame',['NNN','NON','NNN'],{'N':{'tag':'forge:nuggets/gold'},'O':{'item':'minecraft:obsidian'}},T+'gold_item_frame')
 shaped('manyullyn_frame',[' N ','NON',' N '],{'N':{'tag':'forge:nuggets/manyullyn'},'O':{'item':'minecraft:obsidian'}},T+'manyullyn_item_frame')
