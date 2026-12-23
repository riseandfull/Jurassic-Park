"""以旧版 JAR 为资源输入，针对 1.16.5 的 SRG 接口编译。"""
from pathlib import Path
import tempfile,subprocess,zipfile,json,os,sys,re
base=Path(__file__).resolve().parent
old=Path(sys.argv[1]) if len(sys.argv)>1 else Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\mods')
cp=Path(sys.argv[2] if len(sys.argv)>2 else base.parent/'compilecp.txt').read_text(encoding='utf-8-sig').strip()
compiler=os.environ.get('JAVAC8',r'E:\All_Java\jdk1.8.0_261\bin\javac.exe')
mods=Path(os.environ.get('LOCAL_PORT_OUT',base.parent/'extra/mods'));mods.mkdir(exist_ok=True,parents=True)
def start(key,src,glob):
 global jar,out,A,D,N,zh,en,z
 z=zipfile.ZipFile(next(old.glob(glob+'*.jar')))
 jar=mods/(src+'-LocalPort-1.16.5-0.2.0.jar')
 with tempfile.TemporaryDirectory(dir=mods) as tmp:
  files=sorted((base/'src').glob(src+'*.java'))
  if src=='SonarCore':files+=sorted((base/'src/sonar').rglob('*.java'))
  subprocess.run([compiler,'-J-Duser.language=en','-encoding','UTF-8','-proc:none','-cp',cp,'-d',tmp,*map(str,files)],check=True)
  out=zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED)
  for p in sorted(Path(tmp).rglob('*.class')):put(p.relative_to(tmp).as_posix(),p.read_bytes())
 A='assets/'+key+'/';D='data/'+key+'/';N=key+':';zh={};en={}
 put('pack.mcmeta',{'pack':{'pack_format':6,'description':src+' · 本地移植'}})
 put('META-INF/mods.toml',f'''modLoader="javafml"
loaderVersion="[36,37)"
license="Private compatibility build with local assets"
[[mods]]
modId="{key}"
version="0.2.0"
displayName="{src} · 本地移植"
description="""根据旧整合包制作的 1.16.5 部分功能移植。"""
[[dependencies.{key}]]
modId="minecraft"
mandatory=true
versionRange="[1.16.5]"
ordering="NONE"
side="BOTH"
''')
def put(n,text):
 # 固定归档时间使同一源码复建的校验值可直接比较。
 info=zipfile.ZipInfo(n,(2020,1,1,0,0,0))
 raw=json.dumps(text,ensure_ascii=False,indent=1).encode() if isinstance(text,dict) else text
 out.writestr(info,raw,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
def name(t,n,cn):
 k=t+'.'+N[:-1]+'.'+n;zh[k]=cn;en[k]=n.replace('_',' ').title()
def item(n,cn,tex):
 name('item',n,cn)
 put(A+'textures/item/'+n+'.png',z.read(A+'textures/items/'+tex+'.png'))
 put(A+'models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':N+'item/'+n}})
def block(n,cn,model,drop=None):
 name('block',n,cn)
 put(A+'blockstates/'+n+'.json',{'variants':{'':{'model':N+'block/'+n}}})
 put(A+'models/block/'+n+'.json',model)
 put(A+'models/item/'+n+'.json',{'parent':N+'block/'+n})
 put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':drop or N+n}]}]})
def rec(n,pattern,parts,count=1):
 ks={k:{('tag' if v.startswith('#')else'item'):v.lstrip('#')} for k,v in parts.items() if k in pattern}
 put(D+'recipes/'+n+'.json',{'type':'minecraft:crafting_shaped','pattern':pattern.split('/'),'key':ks,'result':{'item':N+n,'count':count}})
def end():
 put(A+'lang/zh_cn.json',zh);put(A+'lang/en_us.json',en)
 out.close();z.close()
 with zipfile.ZipFile(jar) as q:assert not q.testzip()
 print(jar)
def cube(low,high,t):
 return {'from':low,'to':high,'faces':{face:{'texture':t}for face in 'up down east west north south'.split()}}
def totemic():
 start('totemic','Totemic','Totemic')
 put(A+'textures/gui/crafting_overlay.png',z.read(A+'textures/gui/craftingOverlay.png'))
 def tex(n,t):
  put(A+'textures/block/'+n+'.png',z.read(A+'textures/blocks/'+t+'.png'))
  return N+'block/'+n
 def variants(n,label,v,model=None,drop=True,keep=False):
  name('block',n,label)
  put(A+'blockstates/'+n+'.json',{'variants':v})
  if model:put(A+'models/item/'+n+'.json',{'parent':N+'block/'+model})
  if drop:
   e={'type':'minecraft:item','name':N+n}
   if keep:e['functions']=[{'function':'minecraft:copy_state','block':N+n,'properties':['wood']}]
   put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[e]}]})
 def original(key,textures):
  data=json.loads(z.read(A+'models/block/'+key+'.json'))
  data['parent']='minecraft:block/block';data['textures']=textures
  return data
 def single(n,cn,t):
  name('item',n,cn)
  put(A+'textures/item/'+n+'.png',z.read(A+'textures/items/'+t+'.png'))
  model={'parent':'minecraft:item/generated','textures':{'layer0':N+'item/'+n}}
  old=A+'models/item/'+t+'.json'
  if old in z.namelist():
   src=json.loads(z.read(old))
   if 'display' in src:model['display']=src['display']
  put(A+'models/item/'+n+'.json',model)
 for n,cn,t in [('flute','长笛','flute'),('flute_infused','灌注长笛','fluteInfused'),('rattle','仪式摇铃','ceremonialRattle'),('totempedia','图腾百科全书','totempedia'),('whittling_knife','图腾刻刀','totemWhittlingKnife'),('totemic_staff','图腾权杖','totemicStaff'),('bark_stripper','剥皮器','barkStripper'),('iron_bells','铁铃','bellsIron'),('iron_nugget','铁粒','nuggetIron'),('jingle_dress','叮当舞装','jingleDress'),('buffalo_hide','野牛皮','buffaloHide'),('buffalo_teeth','野牛牙','buffaloTeeth'),('buffalo_meat','生野牛肉','buffaloMeat'),('buffalo_cooked_meat','熟野牛肉','buffaloCookedMeat'),('baykok_bow','Baykok 的弓','baykokBow')]:single(n,cn,t)
 for dest,source in [('models/armor/jingle_dress_layer_2','models/armor/jingleDress_layer_2'),('gui/totempedia','gui/totempedia'),('gui/ceremony_hud','gui/ceremonyHUD'),('entity/baykok_arrow','models/baykokArrow'),('block/wind_chime','models/windChime')]:
  put(A+'textures/'+dest+'.png',z.read(A+'textures/'+source+'.png'))
 for key,label in [('horse','马图腾'),('bat','蝙蝠图腾'),('spider','蜘蛛图腾')]:
  name('effect',key,label)
  put(A+'textures/mob_effect/'+key+'.png',z.read(A+'textures/blocks/totemPole'+{'horse':'Oak','bat':'DarkOak','spider':'Birch'}[key]+'.png'))
 for kind in ['base','pole']:
  models={}
  for i,wood in enumerate(['Oak','Spruce','Birch','Jungle','Acacia','DarkOak','Cedar']):
   key='totem'+kind.title();n='totem_'+kind+'_'+str(i)
   t=tex(n,key+wood)
   put(A+'models/block/'+n+'.json',original(key,{'base':t,'pole':t,'particle':t}))
   models['wood='+str(i)]={'model':N+'block/'+n}
  for k,cn in ([('base','图腾基座')]if kind=='base' else zip('horse squid blaze ocelot bat spider cow'.split(),'马图腾 鱿鱼图腾 烈焰人图腾 豹猫图腾 蝙蝠图腾 蜘蛛图腾 牛图腾'.split())):
   variants('totem_'+k,cn,models,'totem_'+kind+'_0',keep=True)
 for kind,label in [('drum','图腾族鼓'),('torch','图腾火炬')]:
  n='totem_'+kind;t=tex(n,'drum' if kind=='drum' else 'totemTorch')
  block(n,label,original('totem'+kind.title(),{kind:t,'particle':t}))
 # 风铃原分件的 UV 与不同长度的四根管子。
 def chime_box(x,y,z0,a,b,c,u=0,v=0):
  el=cube([x,y,z0],[x+a,y+b,z0+c],'#all')
  for f,(du,dv,w,h) in zip('up down east west north south'.split(),[(c,0,a,c),(c+a,0,a,c),(0,c,c,b),(c+a,c,c,b),(c,c,a,b),(2*c+a,c,a,b)]):
   el['faces'][f]['uv']=[(u+du)/2,(v+dv)/2,(u+du+w)/2,(v+dv+h)/2]
  return el
 parts=[chime_box(4.5,13,4.5,7,1,7),chime_box(7.5,14,7.5,1,2,1)]
 for x,z0,h in [(8,5.5,8),(5.5,8,5),(8,10.5,7),(10.5,8,11)]:
  parts+=[chime_box(x-.5,11,z0-.5,1,2,1),chime_box(x-1,11-h,z0-1,2,h,2,0,8)]
 block('totem_chime','风铃',{'parent':'minecraft:block/block','textures':{'particle':N+'block/wind_chime','all':N+'block/wind_chime'},'elements':parts})
 for n,label,side,top in [('cedar_log','红柏原木','cedarWoodSide','cedarWoodTopAndBot'),('stripped_cedar_log','去皮红柏原木','cedarLogStrippedSide','cedarLogStrippedTop')]:
  put(A+'models/block/'+n+'.json',{'parent':'minecraft:block/cube_column','textures':{'end':tex(n+'_top',top),'side':tex(n,side)}})
  variants(n,label,{'axis='+axis:{'model':N+'block/'+n,'x':x,'y':y}for axis,x,y in [('x',90,90),('y',0,0),('z',90,0)]},n)
 block('cedar_planks','红柏木板',{'parent':'minecraft:block/cube_all','textures':{'all':tex('cedar_planks','cedarPlank')}})
 block('cedar_sapling','红柏树苗',{'parent':'minecraft:block/cross','textures':{'cross':tex('cedar_sapling','infusedSapling')}})
 n='cedar_leaves'
 variants(n,'红柏树叶',{'':{'model':N+'block/'+n}},n,False)
 put(A+'models/block/'+n+'.json',{'parent':'minecraft:block/leaves','textures':{'all':tex(n,'cedarLeavesTransparent')}})
 put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:alternatives','children':[
  {'type':'minecraft:item','name':N+n,'conditions':[{'condition':'minecraft:alternative','terms':[{'condition':'minecraft:match_tool','predicate':{'item':'minecraft:shears'}},{'condition':'minecraft:match_tool','predicate':{'enchantments':[{'enchantment':'minecraft:silk_touch','levels':{'min':1}}]}}]}]},
  {'type':'minecraft:item','name':N+'cedar_sapling','conditions':[{'condition':'minecraft:table_bonus','enchantment':'minecraft:fortune','chances':[.0125,.015,.02,.035,.065]}]}]}]}]})
 for key,label in [('buffalo','野牛'),('baykok','Baykok')]:
  name('entity',key,label)
  name('item',key+'_spawn_egg',label+'刷怪蛋')
  put(A+'models/item/'+key+'_spawn_egg.json',{'parent':'minecraft:item/template_spawn_egg'})
  put(A+'textures/entity/'+key+'.png',z.read(A+'textures/models/'+key+'.png'))
  put(D+'loot_tables/entities/'+key+'.json',{'type':'minecraft:entity','pools':[]})
 name('entity','invis_arrow','隐形箭')
 for typ,ticks in [('smelting',200),('smoking',100),('campfire_cooking',600)]:put(D+'recipes/buffalo_'+typ+'.json',{'type':'minecraft:'+typ,'ingredient':{'item':N+'buffalo_meat'},'result':N+'buffalo_cooked_meat','experience':.35,'cookingtime':ticks})
 for n in ['cedar_log','stripped_cedar_log']:put(D+'recipes/charcoal_'+n+'.json',{'type':'minecraft:smelting','ingredient':{'item':N+n},'result':'minecraft:charcoal','experience':.5,'cookingtime':200})
 # 保留旧 JAR 的完整帐篷几何和 UV，旧版 Forge 坐标绕方块中心放大。
 tex('tipi','tipi');obj=z.read(A+'models/block/tipi.obj').decode().splitlines()
 for i,line in enumerate(obj):
  if line.startswith('v '):
   x,y,z0=map(float,line.split()[1:])
   obj[i]='v %.6f %.6f %.6f'%((x-.5)*2.85+.5,(y-.5)*2.85+1.45,(z0-.5)*2.85+.5)
 put(A+'models/block/tipi.obj','\n'.join(obj)+'\n')
 put(A+'models/block/tipi.mtl','newmtl tipi\nKd 1 1 1\nmap_Kd totemic:block/tipi\n')
 data={'loader':'forge:obj','model':N+'models/block/tipi.obj','flip-v':True,'detectCullableFaces':False,'textures':{'particle':N+'block/tipi'}}
 put(A+'models/block/tipi.json',data)
 put(A+'models/item/tipi.json',dict(data,display={'gui':{'rotation':[20,225,0],'translation':[0,-5,0],'scale':[.138]*3},'ground':{'scale':[.08]*3},'fixed':{'scale':[.12]*3},**{kind+'_'+hand+'hand':{'scale':[.09]*3,'translation':[0,-2,0],'rotation':[0,45,0]}for kind in ['firstperson','thirdperson'] for hand in ['left','right']}}))
 parts={}
 for i,d in enumerate(['south','west','north','east']):parts['camp=true,facing='+d]={'model':N+'block/tipi','y':i*90}
 for half in ['head','foot']:
  old='tipi_'+half
  put(A+'models/block/'+old+'.json',{'parent':'minecraft:block/block','textures':{'skin':N+'block/tipi','particle':N+'block/tipi'},'elements':[cube([0,0,0],[16,3,16],'#skin')]+[cube([x,3,0],[x+1,22,16],'#skin') for x in [0,15]]+[cube([0,22,0],[16,24,16],'#skin')]})
  for i,d in enumerate(['north','east','south','west']):parts['camp=false,facing='+d+',part='+half]={'model':N+'block/'+old,'y':i*90}
 variants('tipi','圆锥帐篷',parts,drop=False)
 variants('dummy_tipi','帐篷支架',{'':{'model':N+'block/dummy_tipi'}},drop=False)
 put(A+'models/block/dummy_tipi.json',{'textures':{'particle':N+'block/tipi'},'elements':[]})
 put(D+'loot_tables/blocks/dummy_tipi.json',{'type':'minecraft:block','pools':[]})
 put(D+'loot_tables/blocks/tipi.json',{'type':'minecraft:block','pools':[{'rolls':1,'conditions':[{'condition':'minecraft:block_state_property','block':N+'tipi','properties':{'part':'head'}}],'entries':[{'type':'minecraft:item','name':N+'tipi'}]}]})
 def tag(domain,key,values):
  for d in domain.split():put('data/'+key.split(':')[0]+'/tags/'+d+'/'+key.split(':')[1]+'.json',{'replace':False,'values':[N+v for v in values]})
 for k,v in [('logs',['cedar_log','stripped_cedar_log']),('logs_that_burn',['cedar_log','stripped_cedar_log']),('saplings',['cedar_sapling']),('leaves',['cedar_leaves']),('planks',['cedar_planks'])]:tag('items blocks','minecraft:'+k,v)
 for k,v in [('nuggets/iron','iron_nugget'),('bells/iron','iron_bells'),('teeth/buffalo','buffalo_teeth'),('hide/buffalo','buffalo_hide'),('raw_beef','buffalo_meat'),('cooked_beef','buffalo_cooked_meat')]:tag('items','forge:'+k,[v])
 # Pam 的烹饪配方与旧饮食分组分别读取两套标签，生、熟野牛肉都要接入。
 for state,n in [('raw','buffalo_meat'),('cooked','buffalo_cooked_meat')]:
  for k in [state+'beef',state+'meats','beef'+state,'listallmeat'+state,'listallbeef'+state]:
   tag('items','forge:'+k,[n])
 tag('items','forge:stock_ingredients',['buffalo_meat'])
 def shapeless(key,source,result,count):
  put(D+'recipes/'+key+'.json',{'type':'minecraft:crafting_shapeless','ingredients':[{'item':source}],'result':{'item':result,'count':count}})
 shapeless('cedar_planks',N+'cedar_log',N+'cedar_planks',3)
 shapeless('stripped_cedar_planks',N+'stripped_cedar_log',N+'cedar_planks',5)
 shapeless('buffalo_leather',N+'buffalo_hide','minecraft:leather',1)
 shapeless('iron_nugget','minecraft:iron_ingot',N+'iron_nugget',9)
 put(D+'recipes/iron_ingot.json',{'type':'minecraft:crafting_shaped','pattern':['nnn']*3,'key':{'n':{'tag':'forge:nuggets/iron'}},'result':{'item':'minecraft:iron_ingot'}})
 snd={}
 for nm,files in [('drum',['drum']),('wind_chime',['windChime']),('flute',['flute1','flute2']),('rattle',['rattle'])]:
  snd[nm]={'sounds':[]}
  for f in files:
   put(A+'sounds/'+f.lower()+'.ogg',z.read(A+'sounds/'+f+'.ogg'));snd[nm]['sounds'].append(N+f.lower())
 put(A+'sounds.json',snd)
 k={'i':'minecraft:iron_ingot','s':'minecraft:stick','f':'minecraft:flint','l':'#minecraft:logs','p':'minecraft:paper','e':'minecraft:leather','w':'#minecraft:wool','t':'minecraft:string','v':'#minecraft:leaves','b':N+'buffalo_teeth','h':N+'buffalo_hide','n':'#forge:nuggets/iron','r':N+'iron_bells','a':'minecraft:torch'}
 for n,r in [('whittling_knife','  i/ sf/s  '),('totempedia','lpl/lpl/lpl'),('totem_drum','eee/lwl/wlw'),('totem_chime','ili/sts/  s'),('flute',' vs/ s /s  '),('rattle',' ll/ bl/s  '),('totemic_staff',' vs/ s /s v'),('totem_torch','sas/sls/ s '),('bark_stripper','iii/s s/s s'),('jingle_dress',' v /rhr/vrv'),('iron_bells',' n /nnn/ n '),('tipi',' s /shs/h h')]:rec(n,r,k,3 if n=='iron_bells' else 1)
 put(D+'recipes/tipi_wool.json',{'type':'minecraft:crafting_shaped','pattern':[' s ','sws','w w'],'key':{'w':{'tag':'minecraft:wool'},'s':{'item':'minecraft:stick'}},'result':{'item':N+'tipi'}})
 end()
if __name__=='__main__':totemic()
def immersive():
 start('immcraft','ImmersiveCraft','Immersive-Craft')
 for n in ['bundle','planks_chest','planks_workbench','furnace','toollabel','fire','empty']:
  put(A+'textures/block/'+n+'.png',z.read(A+'textures/blocks/'+n+'.png'))
 put(A+'textures/block/fire.png.mcmeta',{'animation':{'frametime':2}})
 for n,label in [('chisel','凿子'),('saw','锯子')]:item(n,label,n)
 for k,c,e in [('categories.immcraft','沉浸工艺','Immersive Craft'),('immcraft.next','下一个工作台配方','Next workbench recipe'),('immcraft.previous','上一个工作台配方','Previous workbench recipe'),('immcraft.place','将手中物品摆在世界中','Display held item')]:
  zh['key.'+k]=c;en['key.'+k]=e
 name('entity','immcraft_rock','投掷的石子')
 # 原模型中的大小写和旧材质路径在 1.16 的资源定位符里不再合法。
 def obj(new,old,particle):
  key=A+'models/block/'+old
  mtl=z.read(key+'.mtl').decode().replace('immcraft:blocks/','immcraft:block/')
  mesh=z.read(key+'.obj').decode()
  mesh=re.sub(r'(?m)^mtllib .*','mtllib '+new+'.mtl',mesh)
  key=A+'models/block/'+new
  put(key+'.obj',mesh);put(key+'.mtl',mtl)
  data={'loader':'forge:obj','model':N+'models/block/'+new+'.obj','flip-v':True,'detectCullableFaces':False,'textures':{'particle':N+'block/'+particle}}
  put(key+'.json',data)
  return data
 for n,old in [('chest_lid','chestLid'),('cupboard_lid','cupboardLid')]:obj(n,old,'planks_chest')
 def angles(n,south=False,suffix=''):
  return {'facing='+d+suffix:{'model':N+'block/'+n,'y':(i*90+(180 if south else 0))%360} for i,d in enumerate(['north','east','south','west'])}
 def states(n,label,v,inventory=None,drop=True):
  name('block',n,label)
  put(A+'blockstates/'+n+'.json',v if 'multipart' in v else {'variants':v})
  put(A+'models/item/'+n+'.json',inventory or {'parent':N+'block/'+n})
  put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':N+n}]}]if drop else []})
 for n,old,label,particle in [('workbench','workbenchLeft','沉浸式工作台','planks_workbench'),('workbench_sec','workbenchRight','工作台工具架','planks_workbench'),('furnace','furnace','沉浸式熔炉','furnace'),('chest','chest','置物箱','planks_chest'),('cupboard','cupboard','橱柜','planks_chest'),('shelf','cupboard','置物架','planks_chest'),('rock','rock','石子','furnace')]:
  data=obj(n,old,particle)
  v=angles(n,n in ['workbench','workbench_sec','furnace'])
  model=None
  if n=='rock':
   model=dict(data,display={'gui':{'rotation':[30,225,0],'translation':[0,7,0],'scale':[1.45]*3},'ground':{'translation':[0,3,0],'scale':[.6]*3},'fixed':{'translation':[0,5,0],'scale':[1.1]*3}})
  if n=='furnace':
   put(A+'models/block/flame.json',{'parent':'minecraft:block/block','textures':{'fire':N+'block/fire','particle':N+'block/fire'},'elements':[{'from':[4,0,10],'to':[12,7.2,10.02],'faces':{'south':{'texture':'#fire','uv':[0,0,16,16]}}}]})
   v={'multipart':[{'when':{'facing':d},'apply':angles(n,True)['facing='+d]}for d in ['north','east','south','west']]+[{'when':{'facing':d,'burning':'true'},'apply':angles('flame',True)['facing='+d]}for d in ['north','east','south','west']]}
  states(n,label,v,model,n!='workbench_sec')
 for n,key in [('sticks1','sticks1'),('sticks2','sticks2'),('sticks3','sticks3'),('sticks4','sticks')]:obj(n,key,'planks_workbench')
 # 一到三根、六根、九根及更大堆分别使用原包四种造型。燃烧时叠加动画火焰。
 part=[]
 for first_count,endcount,idx in [(1,3,1),(4,6,2),(7,9,3),(10,64,4)]:
  for face,app in angles('sticks'+str(idx)).items():
   part.append({'when':{'sticks':'|'.join(map(str,range(first_count,endcount+1))),'facing':face.split('=')[1]},'apply':app})
 for i in range(4):part.append({'when':{'burning':'true'},'apply':{'model':N+'block/flame','y':i*90}})
 states('sticks','枯枝堆',{'multipart':part},{'parent':N+'block/sticks2'},False)
 # 拆下时按剩余根数归还，避免一堆枯枝与一根木棍循环复制。
 # 掉落通过 Block.getDrops 生成。
 for n,label in [('in_world_placer','水平摆放台'),('in_world_vertical_placer','竖直摆放台')]:
  put(A+'models/block/'+n+'.json',{'textures':{'particle':N+'block/planks_workbench'},'elements':[]})
  states(n,label,{'':{'model':N+'block/'+n}},{'parent':'minecraft:item/generated','textures':{'layer0':N+'block/toollabel'}},False)
 block('bundle','线缆束',{'parent':'minecraft:block/block','textures':{'particle':N+'block/bundle','wire':N+'block/bundle'},'elements':[cube([6,6,0],[10,10,16],'#wire')]})
 k={'b':'minecraft:cobblestone','p':'#minecraft:planks','s':'minecraft:stick','r':N+'rock','c':'minecraft:crafting_table','l':'#minecraft:logs'}
 for n,pattern in [('saw',' sr/sr /s  '),('chisel','  r/ r /s  '),('workbench','pcp/s s'),('furnace','bbb/brb/bbb'),('chest','ppp/prp/ppp'),('cupboard','ppp/ppp/prp'),('shelf','prp/ppp/ppp'),('in_world_placer','spr'),('in_world_vertical_placer','s/p/r'),('sticks','ss/ss')]:rec(n,pattern,k)
 put(D+'recipes/rock.json',{'type':'minecraft:crafting_shapeless','conditions':[{'type':'immcraft:rock_recipe'}],'ingredients':[{'item':k['b']}],'result':{'item':N+'rock','count':9}})
 end()
if __name__=='__main__':immersive()
def sonar():
 start('sonarcore','SonarCore','Sonar-Core')
 put('META-INF/coremods.json',{'jurassic_ambience_silence':'jurassic/ambience.js'})
 put('jurassic/ambience.js',(base/'src/AmbienceFix.js').read_bytes())
 def stable(n,label,t):
  put(A+'textures/block/'+n+'.png',z.read(A+'textures/blocks/'+t+'.png'))
  block(n,label,{'parent':'minecraft:block/cube_all','textures':{'all':N+'block/'+n}})
 seen=set()
 def connected(n,label,source):
  # 旧 Forge 将每个面的纹理写在状态里。新版本需要先为相应组合生成方块模型。
  config=json.loads(z.read(A+'blockstates/'+source+'.json'))
  states={};models={};plain=None
  for key,data in config['variants'].items():
   if key=='inventory':continue
   textures={**config['defaults']['textures'],**data.get('textures',{})}
   for face,t in textures.items():
    assert t.startswith(N+'blocks/connected/')
    resource=t.replace(':blocks/',':block/')
    if resource not in seen:
     put(A+'textures/'+resource.split(':')[1]+'.png',z.read(A+'textures/'+t.split(':')[1]+'.png'))
     seen.add(resource)
    textures[face]=resource
   fingerprint=tuple(sorted(textures.items()))
   if fingerprint not in models:
    path='block/connected/'+n+'_'+str(len(models))
    put(A+'models/'+path+'.json',{'parent':'minecraft:block/cube','textures':textures})
    models[fingerprint]=N+path
   states[key]={'model':models[fingerprint]}
   if 'true' not in key:plain=models[fingerprint]
  assert len(states)==64 and plain
  name('block',n,label)
  put(A+'blockstates/'+n+'.json',{'variants':states})
  put(A+'models/item/'+n+'.json',{'parent':plain})
  put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':N+n}]}]})
 def convert(n,target,count=1):
  put(D+'recipes/'+n+'.json',{'type':'minecraft:crafting_shapeless','ingredients':[{'item':N+target}]*count,'result':{'item':N+n,'count':count}})
 def variant(n,cn,kind):
  name('block',n,cn);root=n[:-(len(kind)+1)]
  t=N+'block/'+root
  def model(k,parent,texture):
   put(A+'models/block/'+n+k+'.json',{'parent':'minecraft:block/'+parent,'textures':texture})
  if kind=='stairs':
   variants={}
   for shape in ['straight','inner_left','inner_right','outer_left','outer_right']:
    for half in ['top','bottom']:
     for face,angle in zip(['east','south','west','north'],[0,90,180,270]):
      offset=0 if shape=='straight' else (-90 if shape.endswith('left') else 0)+(90 if half=='top' else 0)
      variants[f'facing={face},half={half},shape={shape}']={'model':N+'block/'+n+('' if shape=='straight' else '_'+shape.split('_')[0]),'x':180 if half=='top' else 0,'y':(angle+offset)%360,'uvlock':True}
   for k in ['','inner','outer']:model('_'+k if k else '',k+'_stairs' if k else 'stairs',dict.fromkeys(['bottom','top','side'],t))
   put(A+'blockstates/'+n+'.json',{'variants':variants})
   rec(n,'A  /AA /AAA',{'A':N+root},4)
  elif kind=='fence':
   for k,m in [('_post','fence_post'),('_side','fence_side'),('','fence_inventory')]:model(k,m,{'texture':t})
   parts=[{'apply':{'model':N+'block/'+n+'_post'}}]+[{'when':{f:'true'},'apply':{'model':N+'block/'+n+'_side','y':i*90,'uvlock':True}} for i,f in enumerate(['north','east','south','west'])]
   put(A+'blockstates/'+n+'.json',{'multipart':parts})
   rec(n,'ASA/ASA',{'A':N+root,'S':'#forge:rods/wooden'},6)
  else:
   variants={}
   for wall in [False,True]:
    for op in [False,True]:
     suffix=('_wall' if wall else '')+('_open' if op else '')
     model(suffix,'template_fence_gate'+suffix,{'texture':t})
     for i,f in enumerate(['south','west','north','east']):
      variants[f'facing={f},in_wall={str(wall).lower()},open={str(op).lower()}']={'model':N+'block/'+n+suffix,'y':i*90,'uvlock':True}
   put(A+'blockstates/'+n+'.json',{'variants':variants})
   rec(n,'SAS/SAS',{'A':N+root,'S':'minecraft:stick'})
  put(A+'models/item/'+n+'.json',{'parent':N+'block/'+n})
  put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':N+n}]}]})
 for root,label in zip('stone stone_brick dirt dirt_brick'.split(),'强化石 强化石砖 强化泥土 强化泥砖'.split()):
  n='reinforced_'+root
  stable(n,label,n.replace('_',''))
  if root.endswith('brick'):convert(n,n[:-6],2)
  else:rec(n,'AAA/AIA/AAA',{'A':'minecraft:'+root,'I':'minecraft:iron_nugget'},8)
  for k,cn in [('stairs','楼梯'),('fence','栅栏'),('gate','栅栏门')]:variant(n+'_'+k,label+cn,k)
 for tag,suffix in [('stairs','stairs'),('fences','fence'),('fence_gates','gate')]:
  put('data/minecraft/tags/blocks/'+tag+'.json',{'replace':False,'values':[N+'reinforced_'+x+'_'+suffix for x in ['stone','stone_brick','dirt','dirt_brick']]})
 stones=[]
 for color,label in zip('normal black blue brown cyan green lightblue lightgrey lime magenta orange pink plain purple red yellow'.split(),'原色 黑 蓝 棕 青 绿 淡蓝 淡灰 黄绿 品红 橙 粉红 白 紫 红 黄'.split()):
  for style,tx,desc in [('','StableStone_',''),('rimmed_','StableStoneRimmed_','包边'),('black_rimmed_','StableStoneBlackRimmed_','黑边')]:
   n='stable_stone_'+style+color
   connected(n,label+desc+'稳定石',tx+{'lightblue':'LightBlue','lightgrey':'LightGrey'}.get(color,color.title()))
   stones.append(N+n)
   if not style:
    if color=='normal':convert(n,'reinforced_stone_brick',2)
    else:rec(n,'SSS/SDS/SSS',{'S':N+'stable_stone_normal','D':'minecraft:'+{'lightblue':'light_blue','lightgrey':'light_gray','plain':'white'}.get(color,color)+'_dye'},8)
   src='black_rimmed_' if not style else '' if style=='rimmed_' else 'rimmed_'
   put(D+'recipes/cycle_'+n+'.json',{'type':'minecraft:crafting_shapeless','ingredients':[{'item':N+'stable_stone_'+src+color}],'result':{'item':N+n}})
 connected('stable_glass','稳定玻璃','StableGlass')
 connected('clear_stable_glass','透明稳定玻璃','ClearStableGlass')
 assert len(seen)==800
 for kind in ['blocks','items']:
  put(D+'tags/'+kind+'/stable_stone.json',{'replace':False,'values':stones})
  put(D+'tags/'+kind+'/stable_glass.json',{'replace':False,'values':[N+'stable_glass',N+'clear_stable_glass']})
 rec('stable_glass','GGG/GSG/GGG',{'G':'minecraft:glass','S':N+'stable_stone_normal'},8)
 convert('clear_stable_glass','stable_glass')
 put(D+'recipes/glass_reverse.json',{'type':'minecraft:crafting_shapeless','ingredients':[{'item':N+'clear_stable_glass'}],'result':{'item':N+'stable_glass'}})
 end()
if __name__=='__main__':sonar()
