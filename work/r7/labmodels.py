def original_model(n,cn):
 name('block',n,cn)
 data=json.loads(z.read(A+'models/block/'+n+'.json'))
 data['parent']='minecraft:block/block'
 for key,value in data['textures'].items():
  if value.startswith(N):
   oldpath=value.split(':')[1]
   dest=oldpath.replace('blocks/','block/')
   if A+'textures/'+dest+'.png' not in o.NameToInfo:put(A+'textures/'+dest+'.png',z.read(A+'textures/'+oldpath+'.png'))
   data['textures'][key]=N+dest
  else:data['textures'][key]='minecraft:'+value.replace('blocks/','block/').replace('anvil_base','anvil')
 put(A+'blockstates/'+n+'.json',{'variants':{'facing='+face:{'model':N+'block/'+n,'y':i*90} for i,face in enumerate(['north','east','south','west'])}})
 put(A+'models/block/'+n+'.json',data)
 put(A+'models/item/'+n+'.json',{'parent':N+'block/'+n})
 loot(n,[n])
for addname,pat in [('embryo_calcification_machine_egg','block/embryo_calcification_machine_egg'),('incubator_egg','entities/egg/tyrannosaurus')]:
 data=pose(A+'models/'+pat+'.tbl');data['steps']=1
 for bone in data['bones']:bone['frames']*=3
 put(A+'poses/'+addname+'.json',data)
put(A+'textures/lab/embryonic_machine_no_test_tubes.png',z.read(A+'textures/blocks/embryonic_machine_no_test_tubes.png'))
put(A+'textures/lab/incubator_egg.png',z.read(A+'textures/entities/egg/tyrannosaurus.png'))

