"""本机私用的移植构建。只读取指定的原始素材包，不分发原模组。"""
from pathlib import Path
import re,io,os,sys,zipfile,json,math,subprocess,re,tempfile
root=Path(__file__).resolve().parent
old=Path(sys.argv[1]) if len(sys.argv)>1 else Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\mods\JurassiCraft-2.0.2-1.10.2.jar')
cp=Path(sys.argv[2] if len(sys.argv)>2 else root.parent/'compilecp.txt').read_text(encoding='utf-8-sig').strip()
# 将整合包现有的 JEI 作为独立客户端插件的编译依赖，设备逻辑无须加载 JEI。
jei=Path(sys.argv[3]) if len(sys.argv)>3 else next((root.parent/'rig7/mods').glob('jei-*.jar'))
cp+=os.pathsep+str(jei)
javac=os.environ.get('JAVAC8',r'E:\All_Java\jdk1.8.0_261\bin\javac.exe')
(root/'mods').mkdir(exist_ok=True)
target=root/'mods/JurassiCraft-LocalPort-1.16.5-0.7.0.jar'
z=zipfile.ZipFile(old)
temp=tempfile.TemporaryDirectory(dir=root)
classes=Path(temp.name)
subprocess.run([javac,'-J-Duser.language=en','-proc:none','-encoding','UTF-8','-cp',cp,'-d',str(classes),*map(str,(root/'src').glob('*.java'))],check=True)
o=zipfile.ZipFile(target,'w',compression=zipfile.ZIP_DEFLATED)
for f in classes.rglob('*.class'):o.write(f,f.relative_to(classes).as_posix())
A='assets/jurassicraft/';D='data/jurassicraft/'
N='jurassicraft:'
zh={'itemGroup.jurassicraft':'侏罗纪工艺 · 本地移植'};en={'itemGroup.jurassicraft':'JurassiCraft · Local Port'}
def put(path,x):
 o.writestr(path,json.dumps(x,ensure_ascii=False,separators=(',',':')).encode('utf8') if isinstance(x,dict) else x)
put('META-INF/mods.toml','''modLoader="javafml"
loaderVersion="[36,37)"
license="Private local adaptation. Original assets belong to the JurassiCraft team."
[[mods]]
modId="jurassicraft"
version="0.7.0"
displayName="JurassiCraft · 本地移植"
authors="原作 JurassiCraft Team；个人环境适配"
description="""面向本机 1.16.5 的部分功能移植。含七种恐龙与复活流程，旧世界数据尚不兼容。"""
[[dependencies.jurassicraft]]
modId="minecraft"
mandatory=true
versionRange="[1.16.5]"
ordering="NONE"
side="BOTH"
''')
put('pack.mcmeta',{'pack':{'pack_format':6,'description':'侏罗纪工艺 1.16.5 本地移植资源'}})
species=dict(zip('brachiosaurus dilophosaurus gallimimus parasaurolophus triceratops tyrannosaurus velociraptor'.split(),'腕龙 双冠龙 似鸡龙 副栉龙 三角龙 霸王龙 伶盗龙'.split()))
sounds={}
def pose(path):
 data=json.loads(zipfile.ZipFile(io.BytesIO(z.read(path))).read('model.json'))
 assert not data.get('cubeGroups')
 bones=[]
 def add(c,parent=-1):
  k=len(bones)
  bones.append({'name':c['name'],'parent':parent,'uv':c['txOffset'],'mirror':c['txMirror'],'box':c['offset']+c['dimensions']+[c.get('mcScale',0)],'hidden':c.get('hidden',False),'frames':[c['position']+[round(math.radians(a),6) for a in c['rotation']]]})
  for child in c['children']:add(child,k)
 for c in data['cubes']:add(c)
 return {'w':data['textureWidth'],'h':data['textureHeight'],'bones':bones}
def convert(n):
 prefix=A+'models/entities/'+n+'/adult/'+n+'_adult_'
 base=pose(prefix+'idle.tbl')
 groups={'walk':'walk','run':'run','swim':'swim','sleep':'sleep','rest':'rest','death':'death','eat':'eat','drink':'drink','spit':'spit','prepare':'prepare','leap':'leap','land':'land','roar':'roar','call':'calling|talk|speak','peck':'peck','look':'look','head':'head','hurt':'injured','attack':'attack'}
 base['clips']={};files=[]
 for group,pattern in groups.items():
  frames=sorted([i for i in z.namelist() if i.startswith(prefix) and i.endswith('.tbl') and re.match(pattern,i[len(prefix):])],key=lambda x:re.sub(r'[0-9]+',lambda m:m[0].zfill(3),x))
  if frames:base['clips'][group]=[1+len(files),len(frames)]
  files.extend(frames)
 base['steps']=base['clips']['walk'][1]
 for path in files:
  other=pose(path)['bones']
  byname={b['name']:b for b in other}
  for i,b in enumerate(base['bones']):
   cur=other[i] if len(other)>i and other[i]['name']==b['name'] else byname.get(b['name'],b)
   frame=list(cur['frames'][0])
   for j in range(3,6):
    orig=b['frames'][0][j]
    frame[j]=round(orig+(frame[j]-orig+math.pi)%(math.pi*2)-math.pi,6)
   b['frames'].append(frame)
 print(n,len(base['bones']),len(files),'帧')
 put(A+'poses/'+n+'.json',base)
 for sex in ['male','female']:
  for layer in ['adult','eyelid']:
   t=n+'_'+sex+'_'+layer+'.png'
   put(A+'textures/entity/'+t,z.read(A+'textures/entities/'+n+'/'+t.replace('_eyelid.png','_adult_eyelid.png')))
 for event in ['living','hurt','death','attack','spit','roar','call','breath','bark']:
  key=n+'_'+event
  snds=[i for i in z.namelist() if i.startswith(A+'sounds/dinosaurs/'+n+'/'+key) and i.endswith('.ogg')]
  if not snds:continue
  sounds[key]={'sounds':[N+i[len(A+'sounds/'):-4] for i in snds]}
  for i in snds:put(i,z.read(i))
def name(k,n,cn):
 zh[k+'.jurassicraft.'+n]=cn;en[k+'.jurassicraft.'+n]=n.replace('_',' ').title()
def item(n,cn,tex=None):
 name('item',n,cn)
 put(A+'textures/item/'+n+'.png',z.read(A+'textures/items/'+(tex or n)+'.png'))
 put(A+'models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':N+'item/'+n}})
def loot(k,what,entity=False):
 key='entities' if entity else 'blocks'
 entries=[{'type':'minecraft:item','name':N+t} for t in what]
 pools=[{'rolls':1,'entries':entries}]
 if not entity and k.startswith(('deposit_','fossil_block_','nest_fossil')):pools=[]
 if k in ('amber_ore','gypsum_stone','plant_fossil_block'):
  silk={'condition':'minecraft:match_tool','predicate':{'enchantments':[{'enchantment':'minecraft:silk_touch','levels':{'min':1}}]}}
  if k=='amber_ore':choices=[(N+'amber',1),(N+'amber_aphid',1)]
  if k=='gypsum_stone':choices=[(N+'gypsum_powder',1)]
  if k=='plant_fossil_block':choices=[(N+'plant_fossil',35),(N+'twig_fossil',15),('minecraft:coal',25),('minecraft:flint',10),('minecraft:cobblestone',15)]
  entries=[{'type':'minecraft:item','name':it,'weight':weight} for it,weight in choices]
  if k=='gypsum_stone':entries[0]['functions']=[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':4,'max':8}}]
  pools=[{'rolls':1,'conditions':[silk],'entries':[{'type':'minecraft:item','name':N+k}]},
         {'rolls':1,'conditions':[{'condition':'minecraft:inverted','term':silk}],'entries':entries}]
 put(D+'loot_tables/'+key+'/'+k+'.json',{'type':'minecraft:'+('entity' if entity else 'block'),'pools':pools})
def block(n,cn,tex=None,drops=None,machine=False):
 name('block',n,cn)
 put(A+'blockstates/'+n+'.json',{'variants':{'':{'model':N+'block/'+n}}})
 if machine:
  put(A+'textures/item/'+n+'.png',z.read(A+'textures/items/'+n+'.png'))
  model={'parent':'minecraft:block/cube_all','textures':{'all':'minecraft:block/iron_block','particle':'minecraft:block/iron_block'},'elements':[]}
  def cube(x,y,t,u,v,w,texture,front=False):
   model['elements'].append({'from':[x,y,t],'to':[u,v,w],'faces':{face:{'texture':texture,'uv':[0,0,16,16]} for face in (['north','south','west','east'] if front else ['down','up','north','south','west','east'])}})
  model['textures'].update({'panel':N+'item/'+n,'metal':'minecraft:block/smooth_stone','glass':'minecraft:block/light_blue_stained_glass','base':'minecraft:block/polished_blackstone'})
  cube(0,0,0,16,2,16,'#base');cube(0.5,2,0.5,15.5,14,15.5,'#all');cube(0,14,0,16,16,16,'#metal')
  cube(.4,2,.4,15.6,14,15.6,'#panel',True)
  put(A+'models/block/'+n+'.json',model)
 else:
  put(A+'textures/block/'+n+'.png',z.read(A+'textures/blocks/'+(tex or n)+'.png'))
  put(A+'models/block/'+n+'.json',{'parent':'minecraft:block/cube_all','textures':{'all':N+'block/'+n}})
 put(A+'models/item/'+n+'.json',{'parent':N+'block/'+n})
 loot(n,drops or [n])
def recipe(n,pattern,keys,count=1):
 data={'type':'minecraft:crafting_shaped','pattern':pattern.split('/'),'key':{k:{'item':(N+t[1:] if t[0]=='@' else 'minecraft:'+t)} for k,t in keys.items()},'result':{'item':N+n,'count':count}}
 put(D+'recipes/'+n+'.json',data)
for i,(n,cn) in enumerate(species.items()):
 name('entity',n,cn);convert(n);loot(n,[n+'_meat'],True)
 for suffix,label,tex in [('skull','头骨化石','bones/'+n+'_skull'),('tissue','软组织','soft_tissue/soft_tissue_'+str(i%6+1)),('dna',' DNA 样品','dna/dna'),('genome','基因组光盘','storage_disc'),('sample','合成 DNA','syringe/syringe'),('embryo','胚胎','petri_dish_plant_cells'),('egg','钙化蛋','egg/'+n),('hatched_egg','待放生幼体','hatched_egg/'+n),('spawn_egg','刷怪蛋（创造）','action_figure/'+n),('meat','生肉','meat/'+n),('steak','烤肉','steak/'+n)]:
  item(n+'_'+suffix,cn+label,tex)
 put(D+'recipes/'+n+'_steak.json',{'type':'minecraft:smelting','ingredient':{'item':N+n+'_meat'},'result':N+n+'_steak','experience':5.0,'cookingtime':200})
sounds['feeder']={'sounds':[N+'feeder']}
sounds['car_move']={'sounds':[N+'car_move']}
sounds['stomp']={'sounds':[N+'stomp_'+str(i) for i in range(1,5)]}
for key in ['car_move','stomp_1','stomp_2','stomp_3','stomp_4']:
 path=A+'sounds/'+key+'.ogg'
 put(path,z.read(path))
# 十一幅壁画沿用原像素比例，使用 1.16 的挂画图集。
for key in 'creation_lab fossils hunt_left hunt_middle hunt_right mosasaurus park_entrance riding sketch triceratops valley'.split():
 put(A+'textures/painting/mural_'+key+'.png',z.read(A+'textures/murals/'+key+'.png'))
name('entity','mural','侏罗纪壁画')
item('mural','侏罗纪壁画')
recipe('mural','IWI/WPW/IWI',{'I':'iron_ingot','W':'white_wool','P':'painting'})
music='jurassicraft_theme dont_move_a_muscle troodons_and_raptors'.split()
for song,cn in zip(music,['侏罗纪工艺主题曲','别动','伤齿龙与迅猛龙']):
 disc='disc_'+song
 item(disc,'音乐唱片',song)
 zh['item.jurassicraft.'+disc+'.desc']=cn
 en['item.jurassicraft.'+disc+'.desc']=song.replace('_',' ').title()
 sounds['music_disc.'+song]={'sounds':[{'name':N+'music/'+song,'stream':True}]}
 path=A+'sounds/music/'+song+'.ogg'
 put(path,z.read(path))
put('data/minecraft/tags/items/music_discs.json',{'replace':False,'values':[N+'disc_'+k for k in music]})
def chest_entry(key,w=1,many=False):
 obj={'type':'minecraft:item','name':N+key,'weight':w}
 if many:obj['functions']=[{'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':1,'max':3}}]
 return obj
put(D+'loot_tables/chests/relics.json',{'type':'minecraft:chest','pools':[
 {'rolls':{'min':1,'max':2},'entries':[chest_entry('action_figure_'+k) for k in species]},
 {'rolls':{'min':1,'max':2},'entries':[chest_entry('plant_fossil',40,True),chest_entry('twig_fossil',40,True),chest_entry('amber',15),chest_entry('amber_aphid',15)]+[chest_entry(k+'_skull',20) for k in species]},
 {'rolls':{'min':0,'max':2},'entries':[chest_entry('disc_'+k) for k in music]}]})


put(A+'sounds.json',sounds)
for i in range(4):block('fossil_block_'+str(i),'恐龙化石矿 '+str(i+1))
block('amber_ore','琥珀矿石')
block('gypsum_stone','石膏岩');block('gypsum_bricks','石膏砖');block('gypsum_cobblestone','石膏圆石')
block('plant_fossil_block','植物化石矿','plant_fossil_0')
block('calamites_planks','芦木木板','planks_calamites');block('ginkgo_planks','银杏木板','planks_ginkgo')
put('data/minecraft/tags/items/planks.json',{'replace':False,'values':[N+'calamites_planks',N+'ginkgo_planks']})
put(D+'recipes/gypsum_stone.json',{'type':'minecraft:smelting','ingredient':{'item':N+'gypsum_cobblestone'},'result':N+'gypsum_stone','experience':1.5,'cookingtime':200})
recipe('gypsum_bricks','ss/ss',{'s':'@gypsum_stone'},4)
tex={'amber':'amber_mosquito','hard_drive':'disc_reader','empty_test_tube':'dna/empty_test_tube','empty_syringe':'syringe/empty_syringe'}
for n,c in zip('amber iron_rod iron_blades keyboard computer_screen basic_circuit advanced_circuit dna_analyzer hard_drive storage_disc empty_test_tube empty_syringe plant_fossil petri_dish amber_cane amber_keychain'.split(),'蚊虫琥珀 铁杆 铁刀片 键盘 电脑屏幕 基础电路 高级电路 DNA分析仪 硬盘 存储光盘 空试管 空注射器 植物化石 培养皿 琥珀手杖 琥珀钥匙扣'.split()):item(n,c,tex.get(n))
def original_model(n,cn):
 name('block',n,cn)
 data=json.loads(z.read(A+'models/block/'+n+'.json'))
 data['parent']='minecraft:block/block'
 # 旧模型中五个遮挡面的 #-1 是未分配纹理，按相邻的铁壳补全。
 for element in data.get('elements',[]):
  for face in element.get('faces',{}).values():
   if face.get('texture')=='#-1':face['texture']='#0'
 for key,value in data['textures'].items():
  if value.startswith(N):
   oldpath=value.split(':')[1]
   dest=oldpath.replace('blocks/','block/')
   if A+'textures/'+dest+'.png' not in o.NameToInfo:put(A+'textures/'+dest+'.png',z.read(A+'textures/'+oldpath+'.png'))
   data['textures'][key]=N+dest
  else:data['textures'][key]='minecraft:'+value.replace('blocks/','block/').replace('anvil_base','anvil')
 put(A+'blockstates/'+n+'.json',{'variants':{'facing='+face:{'model':N+'block/'+n,'y':(i*90+180)%360} for i,face in enumerate(['north','east','south','west'])}})
 put(A+'models/block/'+n+'.json',data)
 put(A+'models/item/'+n+'.json',{'parent':N+'block/'+n})
 loot(n,[n])
for addname,pat in [('embryo_calcification_machine_egg','block/embryo_calcification_machine_egg'),('incubator_egg','entities/egg/tyrannosaurus')]:
 data=pose(A+'models/'+pat+'.tbl');data['steps']=1
 for bone in data['bones']:bone['frames']*=3
 put(A+'poses/'+addname+'.json',data)
put(A+'textures/lab/embryonic_machine_no_test_tubes.png',z.read(A+'textures/blocks/embryonic_machine_no_test_tubes.png'))
put(A+'textures/lab/incubator_egg.png',z.read(A+'textures/entities/egg/tyrannosaurus.png'))


for n,c,tip in zip('fossil_grinder dna_extractor dna_sequencer dna_synthesizer embryonic_machine embryo_calcification_machine incubator'.split(),'化石研磨机 DNA提取机 DNA测序仪 DNA合成仪 胚胎机 胚胎钙化机 孵化器'.split(),['将头骨化石研磨为软组织，也可以研磨植物化石','用软组织或琥珀提取 DNA 样品','用 DNA 样品制作基因组光盘','用基因组光盘合成 DNA','将合成 DNA 培养为胚胎','将胚胎制成钙化蛋','将钙化蛋孵化为幼体，随后右键地面放生']):
 if n=='fossil_grinder':original_model(n,c)
 else:block(n,c,machine=True)
 zh['tip.jurassicraft.'+n]='手持材料右键 · '+tip
item('field_guide','侏罗纪野外手册')
recipe('field_guide','ba',{'b':'book','a':'@amber'})
for n in ['dna_extractor','dna_sequencer','dna_synthesizer','embryonic_machine','embryo_calcification_machine','incubator']:
 data=pose(A+'models/block/'+n+'.tbl');data['steps']=1
 for bone in data['bones']:bone['frames']*=3
 put(A+'poses/'+n+'.json',data)
 put(A+'textures/lab/'+n+'.png',z.read(A+'textures/blocks/'+n+'.png'))
plants='ajuginucula_smithii small_royal_fern calamites_sapling small_chain_fern small_cycad ginkgo_sapling bennettitalean_cycadeoidea cry_pansy scaly_tree_fern cycad_zamites dicksonia wild_onion dicroidium_zuberi dictyophyllum west_indian_lilac serenna_veriformans ladinia_simplex orontium_mackii raphaelia umaltolepis encephalartos'.split()
labels='史密斯氏筋骨草 小紫萁 芦木树苗 小狗脊蕨 小苏铁 银杏树苗 本内苏铁 斑花堇菜 鳞木蕨 拟苏铁 蚌壳蕨 野葱 二歧羊齿 网叶蕨 西印度紫丁香 维里福曼斯 罗甸草 麦氏水烛 拉斐蕨 乌马托鳞 重鳞铁树'.split()
assert len(plants)==len(labels)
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


for n,cn in zip(plants,labels):
 if n in double_flora or n in ['wild_onion','ajuginucula_smithii']:plant_art(n,cn);continue
 paths=['plants/'+n,'plants/'+n+'_bottom','sapling_'+n.split('_')[0],'plants/'+n+'/stage_7','plants/'+n+'/stage_6']
 t=next(s for s in paths if A+'textures/blocks/'+s+'.png' in z.namelist())
 name('block',n,cn)
 put(A+'textures/block/'+n+'.png',z.read(A+'textures/blocks/'+t+'.png'))
 put(A+'models/block/'+n+'.json',{'parent':'minecraft:block/cross','textures':{'cross':N+'block/'+n}})
 put(A+'models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':N+'block/'+n}})
 put(A+'blockstates/'+n+'.json',{'variants':{'':{'model':N+'block/'+n}}});loot(n,[n])
for tree,cn in [('ginkgo','银杏'),('calamites','芦木')]:
 block(tree+'_log',cn+'原木','log_'+tree)
 block(tree+'_log_petrified','硅化'+cn+'木','log_'+tree+'_petrified')
 block(tree+'_leaves',cn+'树叶','leaves_'+tree,[tree+'_sapling'])
 recipe(tree+'_planks','L',{'L':'@'+tree+'_log'},4)
put('data/minecraft/tags/blocks/logs.json',{'replace':False,'values':[N+'ginkgo_log',N+'calamites_log']})
put('data/minecraft/tags/items/logs.json',{'replace':False,'values':[N+'ginkgo_log',N+'calamites_log']})
block('clear_glass','透明玻璃','clear_glass/clear_glass')
block('reinforced_stone','加固石');block('reinforced_bricks','加固石砖')
block('peat','泥炭')
recipe('clear_glass','gg/gg',{'g':'glass'},4)
recipe('reinforced_stone','sss/sis/sss',{'s':'stone','i':'iron_ingot'},8)
recipe('reinforced_bricks','ss/ss',{'s':'@reinforced_stone'},4)
recipe('moss','vv/vv',{'v':'vine'})
recipe('peat','md/dm',{'d':'dirt','m':'@moss'},4)


block('encased_fossil','包裹的化石','encased_fossil')
block('encased_nest_fossil','包裹的巢穴化石','encased_fossil')
for n,c in [('plaster_and_bandage','石膏绷带'),('gypsum_powder','石膏粉'),('growth_serum','生长血清'),('dna_base_material','DNA 基础材料')]:item(n,c)
recipe('gypsum_powder','G',{'G':'@gypsum_stone'},9)
recipe('plaster_and_bandage','PGP/GWG/PGP',{'G':'@gypsum_powder','W':'white_wool','P':'paper'},9)
recipe('growth_serum','RSM',{'R':'rabbit_foot','S':'@empty_syringe','M':'beef'})
put(D+'recipes/dna_base_material.json',{'type':'minecraft:smelting','ingredient':{'item':'minecraft:ink_sac'},'result':N+'dna_base_material','experience':1,'cookingtime':200})
n='dna_combinator_hybridizer'
block(n,'DNA 组合机',machine=True)
zh['tip.jurassicraft.'+n]='依次放入两张同种的基因组光盘以合并品质'
data=pose(A+'models/block/'+n+'.tbl');data['steps']=1
for bone in data['bones']:bone['frames']*=3
put(A+'poses/'+n+'.json',data)
put(A+'textures/lab/'+n+'.png',z.read(A+'textures/blocks/dna_combinator.png'))
recipe(n,'SCS/IDI/ K ',{'S':'@computer_screen','C':'@basic_circuit','I':'iron_ingot','D':'@hard_drive','K':'@keyboard'})
n='cleaning_station'
original_model(n,'化石清洗站')
recipe(n,'iii/RGR/IBI',{'i':'iron_ingot','R':'redstone','G':'glass_pane','I':'iron_block','B':'bucket'})
zh['tip.jurassicraft.'+n]='用水桶注水后放入包裹的化石'
name('block','feeder','恐龙喂食机')
zh['container.jurassicraft.feeder']='喂食机 · 上排肉食 / 下排植食'
en['container.jurassicraft.feeder']='Feeder · Meat / Plants'
data=pose(A+'models/block/feeder.tbl');data['steps']=1
for bone in data['bones']:bone['frames']*=3
assert {'Lid 1','Lid 2'} <= {bone['name'] for bone in data['bones']}
put(A+'poses/feeder.json',data)
put(A+'textures/lab/feeder.png',z.read(A+'textures/blocks/feeder.png'))
put(A+'textures/item/feeder.png',z.read(A+'textures/items/feeder.png'))
put(A+'models/item/feeder.json',{'parent':'minecraft:item/generated','textures':{'layer0':N+'item/feeder'}})
put(A+'models/block/feeder.json',{'textures':{'particle':'minecraft:block/iron_block'}})
put(A+'blockstates/feeder.json',{'variants':{'':{'model':N+'block/feeder'}}})
put(A+'sounds/feeder.ogg',z.read(A+'sounds/feeder.ogg'))
loot('feeder',['feeder'])
recipe('feeder','TDT/ICI/SSS',{'T':'iron_trapdoor','D':'dispenser','I':'iron_ingot','C':'chest','S':'cobblestone'})

# 园区扩展
# 移植园区部分，旧版方块状态、素材、合成关系取自原包。
def park():
 def variant(n,variants):
  put(A+'blockstates/'+n+'.json',{'variants':variants})
 def model(n,obj):
  put(A+'models/block/'+n+'.json',obj)
 def meta(n,cn,icon=None,automatic=True):
  name('block',n,cn)
  put(A+'models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':icon}} if icon else {'parent':N+'block/'+n})
  if automatic:loot(n,[n])
 def tex(n,path):
  put(A+'textures/block/'+n+'.png',z.read(A+'textures/'+path+'.png'))
  return N+'block/'+n
 def special(n,entry):
  put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[dict({'type':'minecraft:item','name':N+n},**entry)]}]})
 def condition(n,**props):
  return {'condition':'minecraft:block_state_property','block':N+n,'properties':props}
 def shaped(n,suffix,rows,items,count=1):
  put(D+'recipes/'+n+'_'+suffix+'.json',{'type':'minecraft:crafting_shaped','pattern':rows.split('/'),'key':items,'result':{'item':n if ':' in n else N+n,'count':count}})
 trees=['ginkgo','calamites']
 for tree,cn in zip(trees,['银杏','芦木']):
  p=tree+'_planks'
  n=tree+'_stairs'
  meta(n,cn+'木楼梯')
  v=json.loads(z.read(A+'blockstates/'+n+'.json'))['variants']
  assert len(v)==40
  for x in v.values():x['model']=x['model'].replace(N,N+'block/')
  variant(n,v)
  for kind in ('','inner_','outer_'):
   m=tree+'_'+kind+'stairs'
   model(m,json.loads(z.read(A+'models/block/'+m+'.json').decode().replace('blocks/planks_'+tree,'block/'+p)))
  recipe(n,'P  /PP /PPP',{'P':'@'+p},4)
  n=tree+'_slab'
  meta(n,cn+'木台阶',automatic=False)
  for top in ('','_top'):
   model(n+top,{'parent':'minecraft:block/slab'+top,'textures':{f:N+'block/'+p for f in ['top','bottom','side']}})
  variant(n,{'type='+k:{'model':N+'block/'+v} for k,v in [('bottom',n),('top',n+'_top'),('double',p)]})
  special(n,{'functions':[{'function':'minecraft:set_count','count':2,'conditions':[condition(n,type='double')]},{'function':'minecraft:explosion_decay'}]})
  recipe(n,'PPP',{'P':'@'+p},6)
 for layer in ('items','blocks'):
  for kind in ['stairs','slab']:
   put('data/minecraft/tags/'+layer+'/wooden_'+kind+('s' if kind=='slab' else '')+'.json',{'replace':False,'values':[N+t+'_'+kind for t in trees]})
 block('peat_moss','泥煤苔')
 recipe('peat_moss','MMM/MMM/MMM',{'M':'@moss'})
 for base,out in [('cobblestone','mossy_cobblestone'),('stone_bricks','mossy_stone_bricks')]:
  put(D+'recipes/park_'+out+'.json',{'type':'minecraft:crafting_shaped','pattern':['MCM','CMC','MCM'],'key':{'C':{'item':'minecraft:'+base},'M':{'item':N+'moss'}},'result':{'item':'minecraft:'+out,'count':4}})
 shaped('reinforced_bricks','iron','PPP/PIP/PPP',{'P':{'item':'minecraft:stone_bricks'},'I':{'item':'minecraft:iron_ingot'}},8)
 n='gracilaria_seaweed'
 meta(n,'江蓠',tex(n,'blocks/'+n))
 model(n,{'parent':'minecraft:block/cross','textures':{'cross':N+'block/'+n}})
 variant(n,{'':{'model':N+'block/'+n}})
 n='liriodendrites'
 meta(n,'古鹅掌楸',N+'block/'+n+'_bottom',False)
 special(n,{'conditions':[condition(n,half='lower')]})
 for part in ['top','bottom']:
  m=n+'_'+part
  model(m,{'parent':'minecraft:block/cross','textures':{'cross':tex(m,'blocks/plants/'+m)}})
 variant(n,{'half='+k:{'model':N+'block/'+n+'_'+v} for k,v in [('lower','bottom'),('upper','top')]})
 # 两种植物通过兼容配方获取，避免另建世界生成事件。
 recipe(n,'FP',{'F':'large_fern','P':'@plant_fossil'})
 recipe('gracilaria_seaweed','SP',{'S':'seagrass','P':'@plant_fossil'})
 for key,cn,ingredients in [
  ('cycadeoidea','本内苏铁','bennettitalean_cycadeoidea'),('cycad','苏铁','small_cycad'),
  ('leaves','树叶','calamites_leaves ginkgo_leaves'),('fern','蕨类','small_chain_fern small_royal_fern raphaelia'),
  ('other','杂草','ajuginucula_smithii cry_pansy dicksonia dicroidium_zuberi wild_onion cycad_zamites umaltolepis liriodendrites')]:
  n='paleo_bale_'+key
  meta(n,'史前'+cn+'捆')
  raw='paleo_bale/'+('bennettitalean' if key=='cycadeoidea' else key)
  for end in ['_side','_top']:tex(raw+end,'blocks/'+raw+end)
  model(n,json.loads(z.read(A+'models/block/'+raw+'.json').decode().replace('blocks/','block/')))
  v=json.loads(z.read(A+'blockstates/'+n+'.json'))['variants']
  for x in v.values():x['model']=N+'block/'+n
  variant(n,v)
  for part in ingredients.split():
   two=part in 'dicksonia dicroidium_zuberi cycad_zamites umaltolepis liriodendrites'.split()
   shaped(n,part,'PPP/PPP/PPP',{'P':{'item':N+part}},2 if two else 1)
 sites='aquarium aquarium_coral aviary aviary_plants gallimimus_valley gallimimus_valley_plants gentle_giants gentle_giants_plants raptor_paddock raptor_paddock_plants'.split()
 labels='水族馆 珊瑚水族馆 鸟舍 绿植鸟舍 似鸡龙谷 绿植似鸡龙谷 温柔巨兽 绿植温柔巨兽 迅猛龙围场 绿植迅猛龙围场'.split()
 for wide,group in [(True,dict(zip(sites,labels))),(False,species)]:
  prefix='attraction_sign_' if wide else 'paddock_sign_'
  ids=[prefix+k for k in group]
  shaped(ids[0],'base','III/SSS/III',{'I':{'item':'minecraft:iron_'+('ingot' if wide else 'nugget')},'S':{'tag':'minecraft:signs'}})
  for idx,(raw,cn) in enumerate(group.items()):
   n=prefix+raw
   image=tex(n,('attraction_sign/' if wide else 'paddock/')+raw)
   icon=n if wide else 'paddock_sign'
   put(A+'textures/item/'+n+'.png',z.read(A+'textures/items/'+icon+'.png'))
   meta(n,cn+('景点牌' if wide else '围场牌'),N+'item/'+n)
   variant(n,{'facing='+d:{'model':N+'block/'+n,'y':i*90} for i,d in enumerate(['north','east','south','west'])})
   low=3 if wide else 0
   def plane(layer,offset):
    return {'from':[0,low,7-offset],'to':[16,16-low,9+offset],'faces':{s:{'texture':'#'+layer,'uv':[0,0,16,10 if wide else 16]} for s in ['north','south']}}
   layers=[plane('art',0)]
   slots={'particle':image,'art':image}
   if wide:
    slots['detail']=tex(n+'_popout','attraction_sign/'+raw+'_popout')
    layers.append(plane('detail',0.25))
   model(n,{'parent':'minecraft:block/block','textures':slots,'elements':layers})
   put(D+'recipes/'+n+'_rotate.json',{'type':'minecraft:crafting_shapeless','ingredients':[{'item':N+ids[idx-1]}],'result':{'item':N+n}})
park()


# 扩展结束
n='action_figure_block'
name('block',n,'恐龙手办')
put(A+'models/block/'+n+'.json',{'textures':{'particle':'minecraft:block/terracotta'}})
put(A+'blockstates/'+n+'.json',{'variants':{'':{'model':N+'block/'+n}}})
pools=[]
for index,(sp,label) in enumerate(species.items()):
 key='action_figure_'+sp
 item(key,label+'手办','action_figure/'+sp)
 recipe(key,'CFC/CCC',{'C':'clay_ball','F':'@'+sp+'_skull'})
 pools.append({'rolls':1,'conditions':[{'condition':'minecraft:block_state_property','block':N+n,'properties':{'species':str(index)}}],'entries':[{'type':'minecraft:item','name':N+key}]})
put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':pools})
name('entity','jeep_wrangler','园区吉普车')
for key,cn in [('car_chassis','汽车底盘'),('car_seats','汽车座椅'),('car_tire','汽车轮胎'),('car_windscreen','挡风玻璃'),('car_engine_system','发动机系统'),('unfinished_car','未完工汽车'),('jeep_wrangler','园区吉普车')]:item(key,cn)
recipe('car_chassis','III/I I/III',{'I':'iron_ingot'})
recipe('car_seats','LWL/LSL/III',{'L':'leather','W':'white_wool','S':'saddle','I':'iron_ingot'})
recipe('car_tire','ISI/SPS/ISI',{'I':'black_dye','S':'slime_ball','P':'piston'},2)
recipe('car_windscreen',' I /IPI/ I ',{'I':'iron_ingot','P':'glass_pane'})
recipe('car_engine_system','BIL/cRC/BpP',{'B':'iron_bars','I':'iron_ingot','L':'lever','c':'clock','C':'compass','R':'repeater','p':'stone_pressure_plate','P':'piston'})
recipe('unfinished_car','SCW/TEI/TTT',{'S':'@car_seats','C':'@car_chassis','W':'@car_windscreen','T':'@car_tire','E':'@car_engine_system','I':'iron_ingot'})
recipe('jeep_wrangler','LRL/TCR/LRL',{'L':'gray_dye','R':'red_dye','T':'@car_tire','C':'@unfinished_car'})
data=pose(A+'models/entities/jeep_wrangler/jeep_wrangler.tbl');data['steps']=1
for bone in data['bones']:bone['frames']*=3
put(A+'poses/jeep_wrangler.json',data)
put(A+'textures/entity/jeep_wrangler.png',z.read(A+'textures/entities/jeep_wrangler/jeep_wrangler.png'))
for key,label in [('dinoMetabolism','恐龙代谢'),('dinoGrowth','恐龙生长'),('plantSpreading','古植物扩散')]:zh['gamerule.'+key]=label
for gui in "cleaning_station dna_combinator dna_extractor dna_sequencer dna_synthesizer embryonic_machine embryo_calcification_machine feeder fossil_grinder incubator".split():
 path=A+'textures/gui/'+gui+'.png'
 put(path,z.read(path))
# 按原 JAR 的化石图集校验 59 种骨骼及对应新鲜变体。
def specimens():
 bones={'arm_bones':'臂骨','foot_bones':'足骨','leg_bones':'腿骨','neck_vertebrae':'颈椎','pelvis':'骨盆','ribcage':'肋骨','shoulder_bone':'肩骨','skull':'头骨','tail_vertebrae':'尾椎','tooth':'牙齿','teeth':'颊齿','neck':'颈骨','shoulder':'肩骨','front_leg_bones':'前肢骨','hind_leg_bones':'后肢骨','horn':'角','claw':'爪'}
 aliases={'parasaurolophus_teeth':'parasaurolophus_cheek_teeth','tyrannosaurus_foot_bones':'tyrannosaurus_foot'}
 originals=0
 for i,(sp,cn) in enumerate(species.items()):
  group=[3,7,9,13,19,20,0][i]
  block('deposit_'+sp,cn+'化石矿','fossil_block_'+str(group%4))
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
   for file,orig in [(icon,base),(ov,'overlay/plants/'+plant.replace('_sapling','').replace('small_cycad','cycad'))]:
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
 put(D+'recipes/liquid_agar.json',{'type':'minecraft:smelting','ingredient':{'item':N+'gracilaria'},'result':N+'liquid_agar','experience':0.0,'cookingtime':200})
 for key,pat,keys,n in [('hard_drive','CLI/i  /iib',{'C':'@advanced_circuit','L':'@laser','I':'iron_ingot','i':'iron_nugget','b':'stone_button'},1),('dna_analyzer','iGi/CLi/iii',{'i':'iron_nugget','G':'glass','C':'@advanced_circuit','L':'@laser'},1),('storage_disc',' I /ICI/ I ',{'I':'iron_nugget','C':'@basic_circuit'},1),('petri_dish','G G/GGG',{'G':'glass_pane'},4)]:
  put(D+'recipes/classic_'+key+'.json',{'type':'minecraft:crafting_shaped','pattern':pat.split('/'),'key':{k:{'item':N+v[1:] if v.startswith('@') else 'minecraft:'+v} for k,v in keys.items()},'result':{'item':N+key,'count':n}})
specimens()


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


for name,cn in [('items','物品'),('blocks','方块'),('plants','植物'),('fossils','化石'),('dna','DNA'),('foods','食物'),('decorations','装饰')]:
 key='itemGroup.jurassicraft.'+name
 zh[key]='侏罗纪工艺 · '+cn
 en[key]='JurassiCraft · '+('DNA' if name=='dna' else name.title())
for k,v in [('en_us',en),('zh_cn',zh)]:put(A+'lang/'+k+'.json',v)
keys={'I':'iron_ingot','i':'iron_nugget','R':'@iron_rod','B':'@iron_blades','L':'lapis_lazuli','P':'piston','r':'redstone','G':'glass_pane','g':'gold_ingot','S':'@computer_screen','A':'@dna_analyzer','H':'@hard_drive','K':'@keyboard','C':'@advanced_circuit','c':'@basic_circuit','q':'quartz','e':'egg','b':'glass','x':'iron_block','d':'diamond','z':'blaze_rod','a':'@amber','s':'stick','u':'stone_button','w':'white_wool','f':'flint'}
allrecipes={'iron_rod':'I/I','iron_blades':' I /IRI/ I ','keyboard':'uuu/III','computer_screen':'III/GrG/III','basic_circuit':'iri/rgr/iri','advanced_circuit':'gqg/qcq/gqg','hard_drive':'III/rcI/III','dna_analyzer':'bqb/rcr/IbI','storage_disc':' f /frf/ f ','empty_test_tube':'G G/G G/ G ','empty_syringe':' i / G / I ','petri_dish':'G G/ G ','amber_cane':'a/s/s','amber_keychain':'a/I','fossil_grinder':'LBL/rRr/IPI','dna_extractor':'III/SAG/HII','dna_sequencer':'IAI/SAI/HAK','dna_synthesizer':'IIS/ICH/IIC','embryonic_machine':'iPb/ieb/IIb','embryo_calcification_machine':'IeK/RcR/RxR','incubator':'bIb/zzz/IKI'}
for n,p in allrecipes.items():recipe(n,p,{k:v for k,v in keys.items() if k in p}, 4 if n in ['iron_rod','empty_test_tube','empty_syringe'] else 1)
import classic_recipes
classic_recipes.generate(put,species)
o.close();z.close();temp.cleanup()
with zipfile.ZipFile(target) as f:assert not f.testzip()
print(target,target.stat().st_size)

