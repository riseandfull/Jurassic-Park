"""编译生存兼容层。读取原整合包资源和官方 API，所有输出都在本目录。"""
from pathlib import Path
import json,os,sys,subprocess,zipfile,tempfile,argparse,hashlib
base=Path(__file__).resolve().parent
work=base.parents[2]
parser=argparse.ArgumentParser()
parser.add_argument('--original',type=Path,default=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\mods'))
parser.add_argument('--official',type=Path,default=work/'rig7/mods')
parser.add_argument('--classpath',type=Path,default=work/'compilecp.txt')
parser.add_argument('--qa',action='store_true')
parser.add_argument('--stage',action='store_true',help='候选独立存入本组 reference/stage，不同步到上层 QA')
args=parser.parse_args()
mods=base/'reference/stage' if args.stage else base/'mods';mods.mkdir(exist_ok=True,parents=True)
out=mods/'Jurassic-survival-1.16.5-1.0.0.jar'
cp=args.classpath.read_text(encoding='utf-8-sig').strip()
for label in ('ToughAsNails-','SereneSeasons-','WaterStrainer-','CookingForBlockheads_'):
 jar=next((p for root in (args.official,mods) for p in root.glob(label+'*.jar')),None)
 if not jar:raise RuntimeError('缺少官方模组 '+label)
 cp+=';'+str(jar)
javac=os.environ.get('JAVAC8',r'E:\All_Java\jdk1.8.0_261\bin\javac.exe')
def compile_java(dest,src,path):
 Path(dest).mkdir(exist_ok=True,parents=True)
 cmd=[javac,'-J-Duser.language=en','-encoding','UTF-8','-proc:none','-cp',path,'-d',str(dest),*map(str,src)]
 if subprocess.run(cmd).returncode:raise SystemExit(1)
A='assets/jurassic_survival/';D='data/jurassic_survival/';N='jurassic_survival:'
zh={};en={};content={}
def put(path,data):
 if path in content:raise RuntimeError('重复路径 '+path)
 content[path]=json.dumps(data,ensure_ascii=False,indent=1).encode() if isinstance(data,dict) else data
def name(key,n,label):
 key=key+'.jurassic_survival.'+n;zh[key]=label;en[key]=n.replace('_',' ').title()
def rec(n,pattern,parts,count=1,output=None):
 def ingredient(t):
  if isinstance(t,dict):return t
  return {'tag':t[1:]} if t.startswith('#') else {'item':t if ':' in t else N+t}
 result={'item':output or N+n,'count':count}
 if pattern:
  obj={'type':'minecraft:crafting_shaped','pattern':pattern.split('/'),'key':{k:ingredient(v) for k,v in parts.items()}}
 else:
  obj={'type':'minecraft:crafting_shapeless','ingredients':[ingredient(t) for t in parts]}
 put(D+'recipes/'+n+'.json',dict(obj,result=result))
def loot(n):
 put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':N+n}]}]})
def tan():
 with zipfile.ZipFile(next(args.original.glob('ToughAsNails-*.jar'))) as z:
  src='assets/toughasnails/'
  # 旧版 Tough As Nails 的八项成就。以玩家的实际动作授予，不把全物品浏览当作达成。
  for key,parent,icon,title,description in (
    ('thirst_quencher',None,'toughasnails:empty_canteen','解渴的饮料','用皮革制作水壶。'),
    ('thirst_ender','thirst_quencher',N+'juice_apple','脱水终结者','制作一瓶新鲜果汁。'),
    ('campfire_song','thirst_quencher',N+'campfire','篝火晚会','点燃用原木和圆石搭起的野外营火。'),
    ('life_or_death','campfire_song',N+'lifeblood_crystal','生存与死亡','使用生命水晶恢复一颗生命之心。'),
    ('into_ice','campfire_song',N+'freeze_rod','与冰共舞','捡起一根凛冰棒。'),
    ('hot_or_cold','into_ice',N+'thermometer','冰与火','用钻石和下界石英制作温度计。'),
    ('that_time_of_year','thirst_quencher',N+'season_clock','一年之计','用下界石英和红石制作季节钟。'),
    ('year_one','that_time_of_year','sereneseasons:calendar','新年大吉','在游戏中存活一个完整的季节周期。')):
   display={'icon':{'item':icon},'title':{'text':title},'description':{'text':description},
     'frame':'challenge' if key=='year_one' else 'task','announce_to_chat':True,'show_toast':True,'hidden':False}
   progress={'display':display,'criteria':{'earned':{'trigger':'minecraft:impossible'}}}
   if parent:progress['parent']=N+'trail/'+parent
   else:display['background']='minecraft:textures/gui/advancements/backgrounds/adventure.png'
   put(D+'advancements/trail/'+key+'.json',progress)
  def texture(n,t):
   put(A+'textures/'+n+'.png',z.read(src+'textures/'+t+'.png'))
   return N+n
  def item(n,label):
   name('item',n,label)
   put(A+'models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':texture('item/'+n,'items/'+n)}})
  for n,label in [('lifeblood_crystal','生命水晶'),('ice_cube','小冰块'),('freeze_rod','凛冰棒'),('freeze_powder','凛冰粉'),('ice_charge','冰弹'),('jelled_slime','凝胶黏液'),('charcoal_filter','木炭过滤片')]:
   item(n,label)
  for line,prefix,material in [('wool','羊毛','#minecraft:wool'),('jelled_slime','凝胶黏液','jelled_slime')]:
   for layer in [1,2]:
    texture(f'models/armor/{line}_armor_layer_{layer}',f'models/armor/{line}_armor_layer_{layer}')
   for piece,cn,pattern in [('helmet','头盔','###/# #'),('chestplate','胸甲','# #/###/###'),('leggings','护腿','###/# #/# #'),('boots','靴子','# #/# #')]:
    n=line+'_'+piece;item(n,prefix+cn);rec(n,pattern,{'#':material})
  for name0,fruit,label in zip('apple beetroot cactus carrot chorus_fruit glistering_melon golden_apple golden_carrot melon pumpkin'.split(),'apple beetroot cactus carrot chorus_fruit glistering_melon_slice golden_apple golden_carrot melon_slice pumpkin'.split(),'苹果 甜菜 仙人掌 胡萝卜 紫颂果 闪烁西瓜 金苹果 金胡萝卜 西瓜 南瓜'.split()):
   n='juice_'+name0;item(n,label+'汁')
   rec(n,None,[{'type':'forge:nbt','item':'minecraft:potion','nbt':'{Potion:"minecraft:water"}'},'minecraft:sugar','minecraft:'+fruit])
  rec('freeze_powder',None,['freeze_rod'],2)
  rec('ice_charge',None,['ice_cube','minecraft:gunpowder','freeze_powder'],3)
  rec('jelled_slime','III/ISI/III',{'I':'ice_cube','S':'minecraft:slime_ball'},3)
  rec('charcoal_filter','PPP/CCC/PPP',{'P':'minecraft:paper','C':'minecraft:charcoal'},3)
  item('filtered_water_bottle','过滤水瓶')
  rec('clean_bottle',None,['charcoal_filter','toughasnails:dirty_water_bottle'],1,N+'filtered_water_bottle')
  put(D+'recipes/clean_canteen.json',{'type':N+'clean_canteen'})
  put(D+'recipes/boiled_bottle.json',{'type':'minecraft:smelting','ingredient':{'item':N+'filtered_water_bottle'},'result':'toughasnails:purified_water_bottle','experience':0,'cookingtime':200})
  rec('rain_collector_legacy','IBI/C C/CCC',{'I':'#forge:ingots/iron','B':'minecraft:iron_bars','C':'minecraft:cobblestone'},1,'toughasnails:rain_collector')
  name('item','season_clock','季节钟')
  clock=[]
  for i in range(24):
   n='season_clock_%02d'%i
   put(A+'models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':texture('item/'+n,'items/'+n)}})
   clock.append({'predicate':{N+'season_time':i/24},'model':N+'item/'+n})
  put(A+'models/item/season_clock.json',{'parent':N+'item/season_clock_00','overrides':clock})
  rec('season_clock',' Q /QRQ/ Q ',{'Q':'minecraft:quartz','R':'minecraft:redstone'})
  rec('season_sensor_legacy','GGG/QSQ/CCC',{'G':'minecraft:glass','Q':'minecraft:quartz','S':'season_clock','C':'minecraft:cobblestone_slab'},1,'sereneseasons:season_sensor')
  name('item','thermometer','温度计')
  overrides=[]
  for i in range(21):
   n='thermometer_%02d'%i
   put(A+'models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':texture('item/'+n,'items/'+n)}})
   overrides.append({'predicate':{N+'temperature':i/21},'model':N+'item/'+n})
  put(A+'models/item/thermometer.json',{'parent':N+'item/thermometer_10','overrides':overrides})
  rec('thermometer',' D /DQD/ D ',{'D':'minecraft:diamond','Q':'minecraft:quartz'})
  for effect,cn in [('hypothermia','失温'),('hyperthermia','中暑'),('cold_resistance','抗寒'),('heat_resistance','耐热')]:
   name('effect',effect,cn)
   if effect.endswith('_resistance'):
    for item0,title in [('potion','药水'),('splash_potion','喷溅型药水'),('lingering_potion','滞留型药水'),('tipped_arrow','之箭')]:
     key='item.minecraft.'+item0+'.effect.'+effect
     zh[key]=cn+title;en[key]=effect.replace('_',' ').title()+' '+item0.replace('_',' ').title()
  for key in ('overlay','ice_vignette','fire_vignette'):texture('gui/'+key,'gui/'+key)
  name('block','dead_crops','枯萎的作物')
  put(A+'models/block/dead_crops.json',{'parent':'minecraft:block/crop','textures':{'crop':texture('block/dead_crops','blocks/dead_crops')}})
  put(A+'blockstates/dead_crops.json',{'variants':{'':{'model':N+'block/dead_crops'}}})
  put(D+'loot_tables/blocks/dead_crops.json',{'type':'minecraft:block','pools':[]})
  off=texture('block/torch_off','blocks/torch_off')
  for n,cn,light in [('torch_new','限时火把','minecraft:block/torch'),('glowstone_torch','萤石火把',texture('block/glowstone_torch','blocks/glowstone_torch'))]:
   name('block',n,cn)
   put(A+'models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':light}})
   for wall in (False,True):
    key=n+('_wall' if wall else '')
    directions=(('east',0),('south',90),('west',180),('north',270)) if wall else (('',0),)
    variants={}
    for burning in ((True,False) if n=='torch_new' else (True,)):
     model=key+('' if burning else '_off')
     put(A+'models/block/'+model+'.json',{'parent':'minecraft:block/template_torch_wall' if wall else 'minecraft:block/template_torch','textures':{'torch':light if burning else off}})
     for direction,rotation in directions:
      state=(['facing='+direction] if direction else [])+(['lit='+str(burning).lower()] if n=='torch_new' else [])
      variants[','.join(state)]={'model':N+'block/'+model,'y':rotation}
    put(A+'blockstates/'+key+'.json',{'variants':variants})
    put(D+'loot_tables/blocks/'+key+'.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':N+n}]}]})
  rec('torch_new',None,['minecraft:torch','minecraft:string'])
  rec('glowstone_torch','G/S',{'G':'minecraft:glowstone_dust','S':'#forge:rods/wooden'})
  texture('entity/freeze','entity/freeze')
  name('entity','freeze','凛冰怪');name('entity','iceball','冰弹');name('item','freeze_spawn_egg','凛冰怪刷怪蛋')
  put(A+'models/item/freeze_spawn_egg.json',{'parent':'minecraft:item/template_spawn_egg'})
  for n in ['iceball','freeze']:put(D+'loot_tables/entities/'+n+'.json',{'type':'minecraft:entity','pools':[]})
  for n in ['log_burnt','log_burnt_top','cooling_coil_on','heating_coil_on','cooling_coil_off','heating_coil_off']:
   texture('block/'+n,'blocks/'+n)
  for n in ['campfire','campfire_out','cooling_coil_on','heating_coil_on','cooling_coil_off','heating_coil_off']:
   obj=json.loads(z.read(src+'models/block/'+n+'.json'));obj['parent']='minecraft:block/block'
   for key,path in obj['textures'].items():
    obj['textures'][key]=path.replace('toughasnails:',N).replace('blocks/','block/').replace('items/','item/').replace('log_oak','oak_log')
   put(A+'models/block/'+n+'.json',obj)
  for n,cn in [('campfire','野外营火'),('cooling_coil','制冷线圈'),('heating_coil','加热线圈')]:
   name('block',n,cn);loot(n)
   put(A+'models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':texture('item/'+n,'items/'+n)}})
   if n=='campfire':
    states={'age='+str(i)+',lit='+b:{'model':N+'block/campfire'+('_out' if i==15 and b=='false' else '')} for i in range(16) for b in ('true','false')}
    rec(n,' L /LLL/CCC',{'L':'#minecraft:logs','C':'minecraft:cobblestone'})
   else:
    states={'powered='+b:{'model':N+'block/'+n+'_'+suffix} for b,suffix in [('true','on'),('false','off')]}
    rec(n,'RRR/RRR/CCC',{'R':'freeze_rod' if n.startswith('cooling') else 'minecraft:blaze_rod','C':'minecraft:cobblestone'})
   put(A+'blockstates/'+n+'.json',{'variants':states})
  with tempfile.TemporaryDirectory(dir=base) as dest:
   folder=Path(dest)
   (folder/'icons.png').write_bytes(z.read(src+'textures/potions/TANPotionFX.png'))
   compile_java(dest,[base/'Sprites.java'],'.')
   subprocess.run([str(Path(javac).with_name('java.exe')),'-Djava.awt.headless=true','-cp',dest,'Sprites',dest],check=True)
   for icon in folder.glob('*.png'):
    if icon.stem!='icons':put(A+'textures/mob_effect/'+icon.name,icon.read_bytes())
def water():
 with zipfile.ZipFile(next(args.original.glob('*WaterStrainer*.jar'))) as z:
  for weave,style,cn in [('normal','SXS/ X /SXS','普通'),('tight','SXS/XXX/SXS','密'),('wide','S S/ X /S S','宽')]:
   for suffix,tier,s,x in [('','','stick','string'),('_solid','坚固','iron_ingot','iron_bars'),('_reinforced','强化','diamond','obsidian')]:
    n='strainer_survivalist'+('' if weave=='normal' else '_'+weave)+suffix
    if weave!='normal':
     name('item',n,tier+'生存滤网（'+cn+'孔）')
     put(A+'textures/item/'+n+'.png',z.read('assets/waterstrainer/textures/items/'+n+'.png'))
     put(A+'models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':N+'item/'+n}})
    rec(n,style,{'S':'minecraft:'+s,'X':'minecraft:'+x},1,('waterstrainer:' if weave=='normal' else N)+n)
 rec('strainer_base','B B/PHP/PCP',{'B':'minecraft:iron_bars','P':'#minecraft:planks','H':'minecraft:hopper','C':'minecraft:chest'},1,'waterstrainer:strainer_base')
def farm():
 # 从原包注册表提取的静态数据保留旧名称与饱食度。编译时不需要反编译器。
 data=json.loads((base/'farm.json').read_text(encoding='utf-8'))
 # 原汉化把两种蜂巢和数种鱼翻成了同名，按原料用途和物种区分。
 for key,title in {'honeycomb':'蜜巢','waxcomb':'蜡巢','plainyogurt':'原味酸奶','perchraw':'生河鲈','carpraw':'生鲤鱼','grouperraw':'生石斑鱼','herringraw':'生鲱鱼','troutraw':'生鳟鱼','crayfishraw':'生小龙虾','crayfishcooked':'熟小龙虾','curryleaf':'咖喱叶'}.items():
  data['items'][key+'item'][1]=title
 source=['package local.survival;', 'final class FarmCatalog {',' static void init(){']
 def java(value):return json.dumps(value,ensure_ascii=False)
 def add_tag(n,values):
  cat,key=n.split(':')
  put('data/'+cat+'/tags/items/'+key+'.json',{'replace':False,'values':sorted(set(values))})
 crops=('bambooshoot','curryleaf','seaweed')
 cakes=('cherrycheesecake','redvelvetcake')
 with zipfile.ZipFile(next(args.original.glob('*HarvestCraft*.jar'))) as z:
  src='assets/harvestcraft/textures/'
  def tex(n,t=None):
   k='textures/block/'+n+'.png'
   if A+k not in content:put(A+k,z.read(src+'blocks/'+(t or n)+'.png'))
   return N+'block/'+n
  def model(n,obj):
   put(A+'models/block/'+n+'.json',obj)
   return N+'block/'+n
  for n,(stem,cn,count,sat) in data['items'].items():
   name('item',n,cn)
   put(A+'textures/item/'+n+'.png',z.read(src+'items/'+stem+'.png'))
   put(A+'models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':N+'item/'+n}})
   if n not in [x+'seeditem' for x in crops] and n not in [x+'item' for x in cakes]:
    source.append('  Farmstead.entry('+java(n)+f',{count},{sat}f);')
  for n in crops:
   name('block',n,data['items'][n+'item'][1])
   stages=[]
   for age in range(4):
    stage=n+'_stage_'+str(age)
    stages.append(model(stage,{'parent':'minecraft:block/crop','textures':{'crop':tex(stage,'crops/'+stage)}}))
   put(A+'blockstates/'+n+'.json',{'variants':{'age='+str(i):{'model':stages[i//2]} for i in range(8)}})
   put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':[
    {'rolls':1,'entries':[{'type':'minecraft:item','name':N+n+'seeditem'}]},
    {'rolls':1,'conditions':[{'condition':'minecraft:block_state_property','block':N+n,'properties':{'age':'7'}}],
     'entries':[{'type':'minecraft:item','name':N+n+'item','functions':[{'function':'minecraft:set_count','count':{'min':1,'max':3}}]}]}]})
   rec(n+'seeditem',None,[n+'item'])
   add_tag('forge:crops/'+n,[N+n+'item'])
   add_tag('forge:seeds/'+n,[N+n+'seeditem'])
  for n in cakes:
   name('block',n,data['items'][n+'item'][1])
   textures={face:tex(n+'_'+face) for face in ('top','bottom','side','inner')}
   textures['particle']=textures['side']
   stages={}
   for i in range(7):
    key=n+'_slice_'+str(i)
    shape={'from':[1+i*2,0,1],'to':[15,8,15],'faces':{side:{'texture':'#'+t} for side,t in [('west','inner' if i else 'side'),('up','top'),('down','bottom'),('north','side'),('east','side'),('south','side')]}}
    stages['bites='+str(i)]={'model':model(key,{'parent':'minecraft:block/block','textures':textures,'elements':[shape]})}
   put(A+'blockstates/'+n+'.json',{'variants':stages})
   put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':[]})
  for n,cn in [('presser','压榨机'),('apiary','养蜂箱'),('beehive','野生蜂巢'),('groundtrap','地面陷阱'),('watertrap','水中陷阱'),('market','市场')]:
   name('block',n,cn)
   if n=='beehive':
    put(D+'loot_tables/blocks/'+n+'.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':N+'queenbeeitem'}]}]})
   else:loot(n)
   if n.endswith('trap'):
    obj={'parent':'minecraft:block/cube_all','textures':{'all':tex(n)}}
   else:
    front=n in ('presser','apiary')
    side=tex(n+'side')
    textures={k:side for k in ('north','east','west','south','particle')}
    textures.update(up=tex(n+'top'),down=side if front else tex(n+'bottom'))
    if front:textures['north']=tex(n+'front')
    obj={'parent':'minecraft:block/cube','textures':textures}
   b=model(n,obj)
   put(A+'models/item/'+n+'.json',{'parent':b})
   if n=='beehive':variants={'':{'model':b}}
   else:variants={'facing='+d:{'model':b,'y':i*90} for i,d in enumerate(('north','east','south','west'))}
   put(A+'blockstates/'+n+'.json',{'variants':variants})
 for raw,outputs in data['press'].items():
  source.append('  Farmstead.press('+','.join(java(k) for k in [raw]+outputs)+');')
 source+=[' }','}']
 # 模组标签与旧矿辞互通，保留旧名对应的蜂蜜、浓奶油、研钵等材料。
 fish=[N+k for k in data['items'] if k.endswith('rawitem') and k not in ('turkeyrawitem','venisonrawitem')]+[N+'greenheartfishitem']
 cooked=[N+k for k in data['items'] if k.endswith('cookeditem') and k not in ('turkeycookeditem','venisoncookeditem')]
 add_tag('forge:rawfish',fish)
 add_tag(N+'fish_for_cod',fish)
 add_tag('forge:cookedfish',cooked)
 add_tag('forge:rawmeats',[N+'turkeyrawitem',N+'venisonrawitem'])
 add_tag('forge:cookedmeats',[N+'turkeycookeditem',N+'venisoncookeditem'])
 add_tag('forge:tool_grinder',[N+'mortarandpestleitem'])
 add_tag('forge:cream',[N+'heavycreamitem'])
 add_tag('forge:honey',[N+'honeyitem'])
 add_tag('forge:cookingoil',[N+'oliveoilitem'])
 # 官方厨房会自动读取此数据包目录，补上旧版厨房插件里的额外材料、研钵及烤制规则。
 kitchen_foods=[N+n+'item' for n in ('oliveoil','mayo','heavycream','noodles','bubblywater','toastedsesameseeds')]
 kitchen_foods+=['pamhc2foodextended:'+n+'item' for n in ('cornmeal','vanilla','groundcinnamon','groundnutmeg','saladdressing')]
 put(D+'cookingforblockheads/compat/harvestcraft.json',{'modid':'jurassic_survival',
   'foods':{'INGREDIENTS':kitchen_foods},'tools':[N+'mortarandpestleitem'],
   'oven_fuel':[{'item':N+'oliveoilitem','value':1600}],
   'oven_recipes':[{'input':N+n+'rawitem','output':N+n+'cookeditem'} for n in ('venison','turkey')]})
 add_tag('forge:vegetables',[N+'seaweeditem',N+'bambooshootitem'])
 add_tag('forge:spices',[N+'curryleafitem'])
 add_tag('forge:seeds',[N+k+'seeditem' for k in crops])
 add_tag('forge:crops',[N+k+'item' for k in crops])
 add_tag(N+'smoothies',data['smoothies'])
 add_tag(N+'green_vegetables',['pamhc2crops:'+k+'item' for k in 'asparagus broccoli celery cucumber lettuce peas spinach zucchini'.split()])
 # 旧 GeneralOreRegistry 的豆腐替代只扩展旧食谱，避免让其他模组把豆腐当成鸡蛋或鱼饵。
 core='pamhc2foodcore:'
 extended='pamhc2foodextended:'
 substitutes={key:extended+'firmtofuitem' for key in 'rawmeats cookedfish egg cookedpork rawpork rawbeef cookedbeef rawchicken cookedchicken rawmutton cookedmutton'.split()}
 substitutes.update({'cream':extended+'silkentofuitem','icecreams':extended+'silkentofuitem','milk':extended+'soymilkitem','sugar':N+'honeyitem'})
 substitutes.update({'juices':extended+'carrotjuiceitem','citrusfruits':'pamhc2trees:orangeitem',
  'vegetables':['pamhc2crops:'+name+'item' for name in ('corn','bean','soybean','whitemushroom')]})
 old_tags={};extra_tags={}
 for key,extra in substitutes.items():
  local=N+'pantry/'+key
  extras=extra if isinstance(extra,list) else [extra]
  add_tag(local,['#forge:'+key,*extras])
  old_tags['#forge:'+key]='#'+local
  # 鲜奶和奶油已由官方或本兼容包补过，同一份食谱无需重复登记。
  if key not in ('milk','cream'):
   if len(extras)>1:
    add_tag(local+'_extra',extras)
    extra='#'+local+'_extra'
   extra_tags['#forge:'+key]=extra
 # 再核对官方已覆盖的 173 条旧方，仅给其中 77 道新增原料路径。
 # 每条限定一个旧替代原料，其前按原料名排序的位置只收普通原料，防止同一组合重复出现。
 route=0
 for out,qty,parts in data['substitutions']:
  seen=set()
  for i,part in enumerate(parts):
   if part not in extra_tags or part in seen:continue
   seen.add(part)
   inputs=parts[:i]+[extra_tags[part]]+[old_tags.get(x,x) for x in parts[i+1:]]
   route+=1
   rec('pantry/substitutions/'+str(route)+'_'+out.split(':')[1],None,inputs,qty,out)
 assert route==84
 add_tag(N+'pantry/flour',['minecraft:wheat',core+'flouritem'])
 rec('pantry/cake','MMM/SES/FFF',{'M':old_tags['#forge:milk'],'S':old_tags['#forge:sugar'],'E':old_tags['#forge:egg'],'F':'#'+N+'pantry/flour'},1,'minecraft:cake')
 # 原 RecipeRegistry 对每种金属分别注册，不能把不同金属拼装成同一件厨具。
 for metal in ('iron','copper','steel'):
  ingot='forge:ingots/'+metal
  def shaped(key,rows,components,out):
   path='pantry/'+key+'_'+metal
   rec(path,rows,dict(components,M='#'+ingot),1,out)
   if metal!='iron':
    file=D+'recipes/'+path+'.json'
    obj=json.loads(content[file])
    obj['conditions']=[{'type':'forge:not','value':{'type':'forge:tag_empty','tag':ingot}}]
    content[file]=json.dumps(obj,ensure_ascii=False,indent=1).encode()
  stick={'S':'#forge:rods/wooden'}
  shaped('pot','SMM/ MM',stick,core+'potitem')
  shaped('skillet','M  / M /  S',stick,core+'skilletitem')
  shaped('saucepan','M/S',stick,core+'saucepanitem')
  shaped('cuttingboard','M  / S /  P',dict(stick,P='#minecraft:planks'),core+'cuttingboarditem')
  if metal!='iron':shaped('presser','MOM/M M/MOM',{'O':'minecraft:piston'},N+'presser')
 rec('pantry/bakeware','BBB/B B/BBB',{'B':'minecraft:nether_brick'},1,core+'bakewareitem')
 rec('pantry/juicer','S/P',{'S':'#forge:stone','P':'minecraft:stone_pressure_plate'},1,core+'juiceritem')
 used={}
 for out,qty,parts in data['recipes']:
  parts=[old_tags.get(part,part) for part in parts]
  # 以下原料在新官方包里被用于另一件物品。加一只不消耗的旧研钵，避免两个配方互相覆盖。
  if out.split(':')[1] in ('heavycreamitem','mayoitem','caramelitem','pbandjitem','lemonbaritem','jaffaitem','cranberrybaritem'):
   parts=parts+['mortarandpestleitem']
  key='harvest/'+out.split(':')[1]
  index=used.get(key,0)+1
  used[key]=index
  rec(key+('_'+str(index) if index>1 else ''),None,parts,qty,out)
 # 原版烤蘑菇、热茶、咖啡已有新版炉子配方，旧餐品可在工作台换取。
 for food,official in [('teaitem','hotteaitem'),('coffeeitem','hotcoffeeitem'),('grilledmushroomitem','roastedmushroomitem')]:
  rec('harvest/serve_'+food,None,['pamhc2crops:'+official,'mortarandpestleitem'],1,N+food)
 for raw,out in data['smelt']:
  if out in (N+'grilledmushroomitem',N+'teaitem',N+'coffeeitem'):continue
  key='harvest/smelt_'+raw.split(':')[1]
  put(D+'recipes/'+key+'.json',{'type':'minecraft:smelting','ingredient':{'item':raw},'result':out,'experience':.1,'cookingtime':200})
 rec('mortarandpestleitem','XSX/ X ',{'X':'minecraft:stone','S':'#forge:rods/wooden'})
 for name0,shape in [('helmet','XXX/X X'),('chestplate','X X/XXX/XXX'),('leggings','XXX/X X/X X'),('boots','X X/X X')]:
  rec('cotton_'+name0,shape,{'X':'wovencottonitem'},1,'minecraft:leather_'+name0)
 rec('presser','#O#/# #/#O#',{'#':'#forge:ingots/iron','O':'minecraft:piston'})
 rec('apiary','#O#/#O#/#O#',{'#':'#minecraft:planks','O':'minecraft:item_frame'})
 rec('market','XOX/OEO/XOX',{'X':'#minecraft:planks','O':'#minecraft:wool','E':'minecraft:emerald'})
 for n,t in [('groundtrap','minecraft:oak_trapdoor'),('watertrap','minecraft:fishing_rod')]:
  rec(n,'XTX/OCO/XOX',{'X':'#forge:rods/wooden','O':'minecraft:string','C':'#forge:chests/wooden','T':t})
 rec('beehive',None,['minecraft:bee_nest'])
 rec('honeycombitem',None,['minecraft:honeycomb'])
 rec('sunflower_to_seed',None,['minecraft:sunflower']*2,2,'pamhc2foodcore:sunflowerseedsitem')
 put(D+'recipes/royaljellyitem.json',{'type':N+'royal_jelly'})
 put('data/forge/loot_modifiers/global_loot_modifiers.json',{'replace':False,'entries':[N+'wild_gardens']})
 put(D+'loot_modifiers/wild_gardens.json',{'type':N+'wild_gardens','conditions':[]})
 return '\n'.join(source)
def assemble():
 put('META-INF/mods.toml','''modLoader="javafml"
loaderVersion="[36,37)"
license="Private compatibility build with local assets"
[[mods]]
modId="jurassic_survival"
version="1.0.0"
displayName="侏罗纪 · 野外生存"
description="""复原旧包的气温、生命和饮食互动，使用官方季节和口渴系统。"""
[[dependencies.jurassic_survival]]
modId="toughasnails"
mandatory=true
versionRange="[1.16.5-4,)"
ordering="AFTER"
side="BOTH"
[[dependencies.jurassic_survival]]
modId="sereneseasons"
mandatory=true
versionRange="[1.16.5-4,)"
ordering="AFTER"
side="BOTH"
[[dependencies.jurassic_survival]]
modId="waterstrainer"
mandatory=true
versionRange="[0,)"
ordering="AFTER"
side="BOTH"
'''.encode())
 put('pack.mcmeta',{'pack':{'pack_format':6,'description':'侏罗纪 · 野外生存'}})
 tan();water();catalog=farm()
 put(A+'lang/zh_cn.json',zh);put(A+'lang/en_us.json',en)
 with tempfile.TemporaryDirectory(dir=base) as tmp:
  generated=Path(tmp)/'FarmCatalog.java';generated.write_text(catalog,encoding='utf-8')
  compile_java(tmp,sorted((base/'src').rglob('*.java'))+[generated],cp)
  for file in Path(tmp).rglob('*.class'):put(file.relative_to(tmp).as_posix(),file.read_bytes())
  temp=Path(tmp)/out.name
  with zipfile.ZipFile(temp,'w',zipfile.ZIP_DEFLATED) as z:
   for n,data in sorted(content.items()):
    if n.endswith('.json'):json.loads(data)
    info=zipfile.ZipInfo(n,(2020,1,1,0,0,0));info.compress_type=zipfile.ZIP_DEFLATED
    z.writestr(info,data)
  with zipfile.ZipFile(temp) as z:assert not z.testzip()
  temp.replace(out)
 print('独立构建',out,'条目',len(content),'SHA256',hashlib.sha256(out.read_bytes()).hexdigest())
if __name__=='__main__':
 assemble()
 if args.qa:
  qa=base/'SurvivalChecks.java'
  compile_java(base/'tests',[work/'qa/Checks.java',qa],cp+';'+str(out)+';'+str(work/'qa/classes'))
  if not args.stage:(work/'qa/SurvivalChecks.java').write_bytes(qa.read_bytes())
