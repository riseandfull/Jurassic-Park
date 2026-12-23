# 双格古植物和两种作物均从旧版实际贴图路径生成。
double_flora='cycad_zamites dicksonia dicroidium_zuberi encephalartos scaly_tree_fern serenna_veriformans umaltolepis west_indian_lilac'.split()
def plant_art(n,cn):
 name('block',n,cn)
 crop=n in ('ajuginucula_smithii','wild_onion')
 if crop:
  maxage=6 if n=='wild_onion' else 7
  parts={'age='+str(i):'stage_'+str(i) for i in range(maxage+1)}
 else:parts={'half=lower':'bottom','half=upper':'top'}
 variants={}
 for state,part in parts.items():
  key=n+'_'+part;origin=n+('/' if crop else '_')+part
  put(A+'textures/block/'+key+'.png',z.read(A+'textures/blocks/plants/'+origin+'.png'))
  typ='crop' if crop else 'cross'
  put(A+'models/block/'+key+'.json',{'parent':'minecraft:block/'+typ,'textures':{typ:N+'block/'+key}})
  variants[state]={'model':N+'block/'+key}
 put(A+'blockstates/'+n+'.json',{'variants':variants})
 icon=n+('_stage_'+str(maxage) if crop else '_bottom')
 put(A+'models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':N+'block/'+icon}})
 def pool(k,cond,count=None):
  e={'type':'minecraft:item','name':N+k}
  if count:e['functions']=[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':count[0],'max':count[1]}}]
  return {'rolls':1,'conditions':[cond],'entries':[e]}
 def prop(k,v):return {'condition':'minecraft:block_state_property','block':N+n,'properties':{k:v}}
 if crop:
  mature=prop('age',str(maxage));onion=n=='wild_onion'
  seeds='onion' if onion else 'ajuginucula_smithii_seeds'
  pools=[pool(seeds,{'condition':'minecraft:inverted','term':mature}),pool(seeds,mature,[1,4])]
  if not onion:pools.append(pool('ajuginucula_smithii_leaves',mature,[2,5]))
 else:pools=[pool(n,prop('half','lower'))]
 put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':pools})
item('ajuginucula_smithii_seeds','史密斯氏筋骨草种子','plants/ajuginucula_smithii_seeds')
def deposits():
 # 巢穴、苔藓和足迹的侧面与顶面分开。
 for base in ('nest_fossil_side','moss'):
  put(A+'textures/block/'+base+'.png',z.read(A+'textures/blocks/'+base+'.png'))
 name('block','moss','苔藓')
 put(A+'blockstates/moss.json',{'variants':{'':{'model':N+'block/moss'}}})
 put(A+'models/block/moss.json',{'parent':'minecraft:block/carpet','textures':{'wool':N+'block/moss'}})
 put(A+'models/item/moss.json',{'parent':N+'block/moss'});loot('moss',['moss'])
 for i in range(1,4):
  key='nest_fossil'+('' if i==1 else '_'+str(i))
  name('block',key,'巢穴化石 '+str(i));loot(key,['fossilized_egg_'+str(i)])
  put(A+'textures/block/'+key+'.png',z.read(A+'textures/blocks/nest_fossil_top_'+str(i)+'.png'))
  put(A+'blockstates/'+key+'.json',{'variants':{'':{'model':N+'block/'+key}}})
  put(A+'models/block/'+key+'.json',{'parent':'minecraft:block/cube_bottom_top','textures':{'side':N+'block/nest_fossil_side','top':N+'block/'+key,'bottom':'minecraft:block/stone'}})
  put(A+'models/item/'+key+'.json',{'parent':N+'block/'+key})
  if i>1:block('encased_'+key,'包裹的巢穴化石 '+str(i),'encased_fossil')
 for suffix,cn in [('', '大型'),('_biped_small','小型双足'),('_biped_medium','中型双足'),('_raptor','伶盗龙')]:
  key='fossilized_trackway'+suffix;name('block',key,cn+'足迹化石');loot(key,[key])
  put(A+'textures/block/'+key+'.png',z.read(A+'textures/blocks/'+key+'.png'))
  put(A+'models/block/'+key+'.json',{'parent':'minecraft:block/cube_bottom_top','textures':{'top':N+'block/'+key,'bottom':'minecraft:block/stone','side':'minecraft:block/stone'}})
  put(A+'models/item/'+key+'.json',{'parent':N+'block/'+key})
  put(A+'blockstates/'+key+'.json',{'variants':{'facing='+d:{'model':N+'block/'+key,'y':a*90} for a,d in enumerate(['north','east','south','west'])}})
deposits()

