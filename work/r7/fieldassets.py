# 随原有语言包载入物种正文。图集保持旧版的坐标、按钮与状态图标。
for path in z.namelist():
 if path.startswith(A+'textures/field_guide/') and path.endswith('.png'):put(path,z.read(path))
for lang,target_language in [('zh_CN',zh),('en_US',en)]:
 source=dict(line.split('=',1) for line in z.read(A+'lang/'+lang+'.lang').decode('utf-8-sig').splitlines() if '=' in line)
 for sp in species:
  target_language['guide.jurassicraft.'+sp]=source['info.'+sp+'.name']
 for key in ['paleontology','fossils','amber','cleaningStation','fossilGrinder','reinforcedStone']:
  for end in ('','.desc'):
   target_language['advancement.jurassicraft.'+key+end]=source.get('achievement.jurassicraft.'+key+end,key)
for name_ach,key,things in [
 ('paleontology','paleontology',['plaster_and_bandage']),
 ('fossils','fossils',['encased_fossil','encased_nest_fossil']+['encased_'+k for k in species]+['encased_fossil_'+str(i) for i in range(4)]+['encased_nest_fossil_2','encased_nest_fossil_3']),
 ('amber','amber',['amber','amber_aphid']),('cleaning_station','cleaningStation',['cleaning_station']),
 ('fossil_grinder','fossilGrinder',['fossil_grinder']),('reinforced_stone','reinforcedStone',['reinforced_stone','reinforced_bricks'])]:
 display={'icon':{'item':N+things[0]},'title':{'translate':'advancement.jurassicraft.'+key},'description':{'translate':'advancement.jurassicraft.'+key+'.desc'},'frame':'task','show_toast':True,'announce_to_chat':True,'hidden':False}
 adv={'display':display,'criteria':{thing:{'trigger':'minecraft:inventory_changed','conditions':{'items':[{'item':N+thing}]}} for thing in things},'requirements':[things]}
 if name_ach=='paleontology':display['background']='minecraft:textures/block/stone.png'
 else:adv['parent']=N+'paleontology'
 put(D+'advancements/'+name_ach+'.json',adv)

