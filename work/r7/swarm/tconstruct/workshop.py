"""旧模具台、部件台与模具箱只复用原整合包提供的模型和贴图。"""
import json
ID='jurassic_tconstruct'
J=ID+':'
T='tconstruct:'
M='minecraft:'

def workshop(write,binary,old,langs,parts,aliases,plan):
 assets='assets/'+ID+'/'
 data='data/'+ID+'/'
 def item(name):return {'item':name}
 def tag(name):return {'tag':name}
 def recipe(name,obj):write(data+'recipes/gadgets/workshop/'+name,obj)
 def shaped(name,rows,key,result,count=1):
  recipe(name,{'type':M+'crafting_shaped','pattern':rows,'key':key,'result':{'item':result,'count':count}})
 def old_model(name):return json.loads(old.read('assets/tconstruct/models/block/'+name+'.json'))
 for texture in ['stenciltable_top','partbuilder_top','table_side','patternchest']:
  binary(assets+'textures/block/'+texture+'.png',old.read('assets/tconstruct/textures/blocks/'+texture+'.png'))
 for texture in ['blank','stenciltable','partbuilder']:
  binary(assets+'textures/gui/'+texture+'.png',old.read('assets/tconstruct/textures/gui/'+texture+'.png'))
 write(assets+'models/block/table',dict({'parent':M+'block/block'},**old_model('table')))
 for name,oldname,zh in [('stencil_table','stenciltable','旧式模具台'),('part_builder','partbuilder','旧式部件制造台'),('pattern_chest','patternchest','旧式模具箱')]:
  model=old_model(oldname)
  if name=='pattern_chest':
   model['parent']=M+'block/block'
   model['textures'].update({'side':J+'block/patternchest','bottom':'#side','top':'#side'})
  else:
   model['parent']=J+'block/table'
   model['textures']={k:v.replace('tconstruct:blocks/',J+'block/').replace('minecraft:blocks/log_oak',M+'block/oak_log').replace('minecraft:blocks/planks_oak',M+'block/oak_planks') for k,v in model['textures'].items()}
  langs['block.'+ID+'.'+name]=zh
  write(assets+'blockstates/'+name,{'variants':{'':{'model':J+'block/'+name}}})
  write(assets+'models/block/'+name,model)
  write(assets+'models/item/'+name,{'parent':J+'block/'+name})
  entry={'type':M+'item','name':J+name}
  if name=='pattern_chest':
   entry['functions']=[{'function':M+'copy_nbt','source':'block_entity','ops':[{'source':'Storage','target':'BlockEntityTag.Storage','op':'replace'}]}]
  write(data+'loot_tables/blocks/'+name,{'type':M+'block','pools':[{'rolls':1,'entries':[entry],'conditions':[{'condition':M+'survives_explosion'}]}]})
 plan.append(('shard','items/parts/shard','item/tool/parts/shard',0,0,0))
 langs['item.'+ID+'.shard']='材料碎片'
 write(assets+'models/item/shard',{'loader':T+'material','parent':'forge:item/default','textures':{'texture':J+'item/tool/parts/shard'}})
 for name in [*parts,*aliases]:
  zh=parts[name][0] if name in parts else aliases[name][1]
  langs['item.'+ID+'.'+name+'_stencil']=zh+'模具'
  write(assets+'models/item/'+name+'_stencil',{'parent':M+'item/generated','textures':{'layer0':J+'item/stencil/'+name}})
 p=item(T+'pattern')
 wood=tag(M+'planks')
 rod=tag('forge:rods/wooden')
 chest=tag('forge:chests/wooden')
 shaped('pattern',['PS','SP'],{'P':wood,'S':rod},T+'pattern',4)
 recipe('crafting_station',{'type':M+'crafting_shapeless','ingredients':[item(M+'crafting_table')],'result':item(T+'crafting_station')})
 # 部分旧配方与新版工作站共用摆法，整合包内“不再有合成冲突”可选结果。熔岩木与烈焰木分别用于独立入口。
 for name,base in [('stencil_table',[wood,item(T+'lavawood'),item(M+'rail'),item(M+'melon')]),('part_builder',[tag(M+'logs'),item(T+'blazewood'),item(M+'powered_rail'),item(M+'cactus')])]:
  shaped(name,['P','B'],{'P':p,'B':base},J+name)
 shaped('pattern_chest',['P','B'],{'P':p,'B':chest},J+'pattern_chest')
 shaped('pattern_chest_planks',['BBB','BPB','BBB'],{'P':p,'B':wood},J+'pattern_chest')
 shaped('part_chest',[' P ','SCS',' B '],{'P':p,'C':chest,'S':rod,'B':wood},T+'part_chest')
 shaped('tinker_station',['P','B'],{'P':p,'B':tag('forge:workbenches')},T+'tinker_station')
 metals='iron gold knightslime pig_iron cobalt ardite manyullyn copper bronze tin lead silver electrum steel brass nickel zinc aluminum alubrass'.split()
 # TinkerTools.registerToolForgeRecipe 按矿词典项各注册一条。Mantle 的 match_all 只决定纹理，不能单独阻止异种金属混装。
 blocks={k:M+k+'_block' for k in ('iron','gold')}
 blocks.update({k:T+k+'_block' for k in ('knightslime','pig_iron','cobalt','manyullyn')})
 blocks['ardite']=J+'ardite_block'
 for material in metals:
  key='forge:storage_blocks/'+material
  metal=item(blocks[material]) if material in blocks else tag(key)
  obj={'type':'mantle:crafting_shaped_retextured','pattern':['BBB','MTM','M M'],'key':{'B':tag(T+'seared_blocks'),'M':metal,'T':item(T+'tinker_station')},'result':item(T+'tinkers_anvil'),'texture':metal,'match_all':True}
  if material not in blocks:
   obj['conditions']=[{'type':'forge:not','value':{'type':'forge:tag_empty','tag':key}}]
  recipe('tool_forge' if material=='iron' else 'tool_forge_'+material,obj)
 shaped('silky_cloth',['CCC','CGC','CCC'],{'C':item(M+'string'),'G':tag('forge:ingots/gold')},T+'silky_cloth')
 shaped('slime_sling',['FBF','S S',' S '],{'F':item(M+'string'),'B':tag(T+'congealed_slime'),'S':tag('forge:slimeballs')},T+'earth_slime_sling')

 # 原包的焦黑砖只含石料。两种旧机器各有自己的掉落和回炉入口，不能回收新版的铜。
 brick={'B':item(T+'seared_brick')}
 shaped('seared_bricks_slab',['BB'],brick,T+'seared_bricks_slab')
 for name,zh,rows,count,duration in [
     ('smeltery_controller','旧式冶炼炉控制器',['BBB','B B','BBB'],8,160),
     ('seared_drain','旧式冶炼炉排液口',['B B','B B','B B'],6,139)]:
  shaped(name,rows,brick,J+name)
  langs['block.'+ID+'.'+name]=zh
  write(data+'loot_tables/blocks/'+name,{'type':M+'block','pools':[{'rolls':1,'entries':[{'type':M+'item','name':J+name}],'conditions':[{'condition':M+'survives_explosion'}]}]})
  write(data+'recipes/smeltery/melting/seared/'+name,{'type':T+'melting','ingredient':item(J+name),
   'result':{'fluid':T+'seared_stone','amount':144*count},'temperature':600,'time':duration})
 for target,ids in [('blocks/smeltery/wall',['seared_drain']),('blocks/smeltery/floor',['seared_drain']),
                    ('items/smeltery',['smeltery_controller','seared_drain']),('tile_entity_types/crafting_station_blacklist',['smeltery'])]:
  write('data/tconstruct/tags/'+target,{'replace':False,'values':[J+i for i in ids]})
 for texture in ['seared_brick','smeltery_active','smeltery_inactive','drain_front','drain_back']:
  binary(assets+'textures/block/smeltery/'+texture+'.png',old.read('assets/tconstruct/textures/blocks/smeltery/'+texture+'.png'))
 tex=J+'block/smeltery/'
 rotations={'north':0,'east':90,'south':180,'west':270}
 assembled={}
 for formed in [False,True]:
  name='smeltery_active' if formed else 'smeltery_inactive'
  write(assets+'models/block/'+name,{'parent':M+'block/orientable','textures':{
   'particle':'#side','top':tex+'seared_brick','side':'#top','front':tex+name}})
  for facing,angle in rotations.items():
   assembled['in_structure='+str(formed).lower()+',facing='+facing]={'model':J+'block/'+name,'uvlock':True,'y':angle}
 write(assets+'blockstates/smeltery_controller',{'variants':assembled})
 write(assets+'models/item/smeltery_controller',{'parent':J+'block/smeltery_inactive'})
 write(assets+'models/block/seared_drain',{'parent':M+'block/cube','textures':{
  'particle':'#up','up':tex+'drain_front','down':'#up','east':'#up','west':'#up','south':'#up','north':tex+'drain_back'}})
 write(assets+'blockstates/seared_drain',{'variants':{
  'facing='+f:{'model':J+'block/seared_drain','y':(a+180)%360,'uvlock':True} for f,a in rotations.items()}})
 write(assets+'models/item/seared_drain',{'parent':J+'block/seared_drain'})
