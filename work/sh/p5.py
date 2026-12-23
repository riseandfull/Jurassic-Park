from pathlib import Path
s=Path('ports/rebuild.py').read_text(encoding='utf8')
s=s.replace("A.add_argument('--original'","""A.add_argument('--gravestone',type=Path,default=next((P.parent.parent/'b/mods').glob('gravestone-*.jar'),None))
A.add_argument('--original'""")
s=s.replace(" data={'META-INF",''' if id=='graves':
  meta+=\'\'\'[[dependencies.graves]]
modId="gravestone"
mandatory=true
versionRange="[1.0.7,2)"
ordering="AFTER"
side="BOTH"
\'\'\'
 data={'META-INF''')
s=s.replace("  proc=subprocess.run",'''  if id=='graves':
   assert args.gravestone and args.gravestone.is_file(),'请用 --gravestone 指定 GraveStone Mod 1.0.7'
   cp+=';'+str(args.gravestone)
  proc=subprocess.run''')
s=s.replace("  if id=='inventorytweaks':",'''  if id=='graves':
   data['assets/graves/models/block/grave.obj']=z.read('assets/graves/models/block/grave.obj')
   data['assets/graves/models/block/grave.mtl']=z.read('assets/graves/models/block/grave.mtl').replace(b'minecraft:blocks/',b'minecraft:block/')
   data['assets/graves/models/block/grave.json']=serial({'loader':'forge:obj','model':'graves:models/block/grave.obj','flip-v':True,'automatic-culling':False,'textures':{'particle':'minecraft:block/stone'}})
   data['assets/graves/models/item/grave.json']=serial({'parent':'graves:block/grave','display':{'gui':{'rotation':[30,225,0],'scale':[0.64,0.64,0.64]},'ground':{'scale':[0.35,0.35,0.35]},'firstperson_righthand':{'rotation':[0,45,0],'scale':[0.4,0.4,0.4]}}})
   data['assets/graves/blockstates/grave.json']=serial({'variants':{'':{'model':'graves:block/grave'}}})
   data['assets/graves/lang/zh_cn.json']=serial({'block.graves.grave':'纪念碑','graves.guardian':'%s 的守墓者'})
   data['assets/graves/lang/en_us.json']=serial({'block.graves.grave':'Headstone','graves.guardian':'Guardian of %s'})
   data['data/graves/recipes/grave.json']=serial({'type':'minecraft:crafting_shaped','pattern':[' S ','SOS','SSS'],'key':{'S':{'item':'minecraft:stone'},'O':{'item':'minecraft:obsidian'}},'result':{'item':'graves:grave'}})
   data['data/graves/loot_tables/blocks/grave.json']=serial({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'graves:grave','functions':[{'function':'minecraft:copy_name','source':'block_entity'}]}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
   data['assets/graves/sounds.json']=serial({'playerzombie.'+e:{'sounds':['graves:playerzombie/'+e]} for e in ['idle','attack','spawn','death']})
   for n in z.namelist():
    if n.endswith('.ogg'):data[n]=z.read(n)
  if id=='inventorytweaks':''')
s=s.replace("(args.out.parent/'mods-report.json')",'''rows.append(pack('graves','Graves','Graves','FireBall1725, FusionLord','Graves-Mod*.jar','复用 GraveStone Mod 1.0.7 的死亡存储。使用本机原版 OBJ 与声音，新增可合成的纪念碑，铁砧命名后放置、右键阅读。挖开真实死亡墓碑后，允许刷怪的非和平世界有 40% 概率生成具名守墓僵尸。','不创建第二个死亡容器。守墓者使用原版僵尸，不抢夺遗物，不锁定取物，未复刻旧玩家皮肤、Boss 栏与遗物随机销毁。原模型使用 1.16.5 的 forge:obj 加载器。'))
(args.out.parent/'mods-report.json')''')
Path('ports/rebuild.py').write_text(s,encoding='utf8')
