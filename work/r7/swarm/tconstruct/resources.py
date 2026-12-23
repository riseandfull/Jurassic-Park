"""用旧包的实际层表与配色生成工具、部件、铸模和官方工作站配方。"""
import collections,json,re
from old_materials import legacy_materials
from workshop import workshop
ID='jurassic_tconstruct'
T='tconstruct:'
J=ID+':'
# 名称、原版材料用量
parts={'pan_head':('平底锅头',3),'sign_head':('战斗牌面',3),'knife_blade':('小刀刃',1),
       'wide_guard':('宽护手',1),'hand_guard':('护手',1),'cross_guard':('十字护手',1),
       'shovel_head':('铲头',2),'excavator_head':('开掘铲头',8),'tough_binding':('坚韧绑定结',3)}
# 中文名、工作站提示、借用的相同功能标签、部件顺序、基础伤害、速度、伤害/耐久/挖掘倍率
tools={
 'broadsword':('宽剑','宽护手配小剑刃。蓄满普通攻击可横扫。','sword','small_blade tool_handle wide_guard',3,1.6,1,1.1,.5),
 'longsword':('长剑','右键蓄力超过五刻后松开，向视线方向跃进。','sword','small_blade tool_handle hand_guard',2.5,1.4,1.1,1.05,.5),
 'rapier':('刺剑','快速刺击有一半伤害穿过护甲。着地时右键后跃。','sword','small_blade tool_handle cross_guard',2,3,.55,.8,.5),
 'frypan':('平底锅','普通攻击擅长击退。右键蓄力一秒半后松开，把面前的敌人击飞。满蓄击杀可获得熟肉。','dagger','pan_head tool_handle',2,1.4,1,1,.5),
 'battlesign':('战斗牌','按住右键格挡。受物理近战时减伤并反伤，能弹回迎面飞来的箭。','dagger','sign_head tool_handle',2,1.2,.86,1,.5),
 'shuriken':('手里剑','用四片刀刃组装。右键投掷，消耗一点耐久。靠近落在地上的手里剑，给相同材质和强化的手里剑补回一发。','dagger','knife_blade knife_blade knife_blade knife_blade',1,1,.7,.1,.5),
 'shovel':('铲子','专挖泥土、砂和砾石，也能将草地整为土径。','mattock','shovel_head tool_handle tool_binding',1,1,.9,1,1),
 'mattock':('旧式鹤嘴锄','组合小斧头和铲头，可挖泥土或砍木头。','mattock','small_axe_head tool_handle shovel_head',3,.9,1.1,1,.95),
 'excavator':('旧式开掘铲','大型铲头配大板和坚韧绑定结，成片挖掘泥土。','excavator','excavator_head tough_handle large_plate tough_binding',1.5,.7,1.25,1.75,.28),
 'lumberaxe':('伐木斧','阔斧头配大板和坚韧绑定结，能连续砍下相连的原木。','broad_axe','broad_axe_head tough_handle large_plate tough_binding',3,.8,1.2,2,.35)
}
def ident(part):return (J if part in parts else T)+part
def key(item):return 'item.'+item.replace(':','.')
def generate(dest,old,current,tmp):
 def binary(path,body):
  file=dest/path
  file.parent.mkdir(parents=True,exist_ok=True)
  file.write_bytes(body)
 def write(path,body):
  binary(path+'.json',(json.dumps(body,ensure_ascii=False,separators=(',',':'))+'\n').encode())
 def load(path):return json.loads(current.read('data/tconstruct/'+path+'.json'))
 assets='assets/'+ID+'/'
 data='data/'+ID+'/'
 binary('META-INF/mods.toml',f'''modLoader="javafml"
loaderVersion="[36,)"
license="仅供原整合包用户本地使用"
[[mods]]
modId="{ID}"
version="1.0.0"
displayName="侏罗纪 · 匠魂旧式工具"
description="复原原整合包的平底锅、战斗牌、长剑、刺剑、手里剑等工具，接入匠魂的部件制造与组装系统。"
[[dependencies.{ID}]]
modId="tconstruct"
mandatory=true
versionRange="[3.3.4,3.4)"
ordering="AFTER"
side="BOTH"
[[dependencies.{ID}]]
modId="mantle"
mandatory=true
versionRange="[1.6,1.7)"
ordering="AFTER"
side="BOTH"
'''.encode())
 binary('pack.mcmeta',json.dumps({'pack':{'pack_format':6,'description':'侏罗纪匠魂旧式工具'}},ensure_ascii=False).encode())
 binary(assets+'sounds/frypan_hit.ogg',old.read('assets/tconstruct/sounds/frypan_hit.ogg'))
 binary(assets+'sounds/toy_squeak.ogg',old.read('assets/tconstruct/sounds/toy_squeak.ogg'))
 write(assets+'sounds',{n:{'subtitle':'subtitles.'+ID+'.'+n,'sounds':[J+n]} for n in ['frypan_hit','toy_squeak']})
 langs={'subtitles.'+ID+'.frypan_hit':'平底锅敲击','entity.'+ID+'.shuriken':'手里剑'}
 tags=collections.defaultdict(list)
 plan=[]
 # 复用已安装匠魂的部件制造、浇铸、复合浇铸与铸模配方格式。
 recipes=sorted(x for x in current.namelist() if x.startswith('data/tconstruct/recipes/') and '/small_blade' in x and x.endswith('.json'))
 assert len(recipes)==7
 for name,(zh,cost) in parts.items():
  item=J+name
  langs[key(item)]=zh
  langs['pattern.'+ID+'.'+name]=zh
  tags['parts'].append(item)
  src=json.loads(old.read('assets/tconstruct/models/item/parts/'+name+'.tmat.json'))
  offset=src.get('offset',{})
  tex='item/tool/parts/'+name
  plan.append(('part',src['textures']['layer0'].split(':')[1],tex,offset.get('x',0),offset.get('y',0),0))
  write(assets+'models/item/'+name,{'loader':'tconstruct:material','parent':'forge:item/default','textures':{'texture':J+tex}})
  for cast,zh_cast,group in [('cast','金铸模','gold'),('sand_cast','砂铸模','sand'),('red_sand_cast','红砂铸模','red_sand')]:
   k=name+'_'+cast
   langs[key(J+k)]=zh+zh_cast
   tags['casts/'+group].append(J+k)
   write(assets+'models/item/'+k,{'parent':'item/generated','textures':{'layer0':J+'item/'+cast+'/'+name}})
  for kind,items in [('multi_use',[item+'_cast']),('single_use',[item+'_sand_cast',item+'_red_sand_cast',item+'_clay_cast'])]:
   tags['casts/'+kind].append('#'+J+'casts/'+kind+'/'+name)
   write(data+'tags/items/casts/'+kind+'/'+name,{'replace':False,'values':items})
  for path in recipes:
   raw=current.read(path).decode().replace(T+'small_blade',item)
   for kind in ('multi_use','single_use'):
    raw=raw.replace(T+'casts/'+kind+'/small_blade',J+'casts/'+kind+'/'+name)
   obj=json.loads(raw)
   for prop in ('cost','item_cost'):
    if prop in obj:obj[prop]=cost
   write(data+path[len('data/tconstruct/'):-5].replace('small_blade',name),obj)
 # 旧包黏土铸模消耗两团黏土，1.16.5 中每团提供 250 mB。其余材料数量由安装版的浇铸系统决定。
 clay_aliases={
  'tough_handle':('tough_tool_rod','坚韧手柄'),'small_blade':('sword_blade','小剑刃'),'tool_handle':('tool_rod','手柄'),
  'repair_kit':('sharpening_kit','修补套件'),'broad_axe_head':('broad_axe_head','宽斧头'),'small_axe_head':('axe_head','小斧头'),
  'tool_binding':('binding','绑定结'),'large_plate':('large_plate','大板'),'hammer_head':('hammer_head','锤头'),
  'pickaxe_head':('pick_head','镐头'),'broad_blade':('large_sword_blade','大剑刃')}
 clay_casts=[]
 for name in [*parts,*clay_aliases]:
  mold=J+name+'_clay_cast'
  clay_casts.append(mold)
  if name in clay_aliases:
   old_name,zh=clay_aliases[name]
   src=json.loads(old.read('assets/tconstruct/models/item/parts/'+old_name+'.tmat.json'))
   offset=src.get('offset',{})
   plan.append(('clay',src['textures']['layer0'].split(':')[1],name,offset.get('x',0),offset.get('y',0),0))
   tags['casts/single_use/'+name].append(mold)
  else:zh=parts[name][0]
  langs[key(mold)]=zh+'黏土铸模'
  write(assets+'models/item/'+name+'_clay_cast',{'parent':'item/generated','textures':{'layer0':J+'item/clay_cast/'+name}})
  obj=load('recipes/smeltery/casts/gold_casts/small_blade')
  obj['cast']['item']=ident(name)
  obj['fluid']={'tag':T+'molten_clay','amount':500}
  obj['result']=mold
  obj['cooling_time']=90
  write(data+'recipes/smeltery/casts/clay_casts/'+name,obj)
 write(data+'tags/items/casts/clay',{'replace':False,'values':clay_casts})
 # 构成顺序采用当前匠魂的头、柄、附属件顺序。旧图层 0 为柄、1 为头，渲染时单独映射。
 tagfiles=[p for p in current.namelist() if p.startswith('data/tconstruct/tags/items/modifiable/') and p.endswith('.json')]
 sword_layout=load('tinkering/station_layouts/sword')
 recipes_built=0
 for idx,(name,(zh,tip,ref,sequence,damage,speed,mult,durability,mining)) in enumerate(tools.items()):
  item=J+name; seq=[ident(k) for k in sequence.split()]
  langs[key(item)]=zh
  langs[key(item)+'.description']=tip
  for path in tagfiles:
   if T+ref not in json.loads(current.read(path))['values']:continue
   tag=path[len('data/tconstruct/tags/items/'):-5]
   if tag=='modifiable/aoe' and name in ('longsword','rapier','shovel'):continue
   if tag=='modifiable/harvest' and name in ('frypan','battlesign','shuriken'):continue
   tags[tag].append(item)
  stats={'base':{T+'attack_damage':damage,T+'attack_speed':speed},
         'multipliers':{T+'attack_damage':mult,T+'durability':durability,T+'mining_speed':mining}}
  if name=='mattock':stats['multipliers'][T+'secondary_mining']=.65
  traits=load('tinkering/tool_definitions/'+ref)['traits']
  if name=='frypan':traits=[{'name':T+'knockback','level':2}]
  elif name=='shovel':traits=[{'name':T+'shovel_transform_hidden','level':1}]
  elif name in ('battlesign','shuriken'):traits=[]
  traits=traits+[{'name':J+'old_materials','level':1}]
  definition={'parts':[{'item':p} for p in seq],'stats':stats,'slots':{'upgrades':2 if name in ('lumberaxe','excavator') else 3,'abilities':1},'traits':traits}
  write(data+'tinkering/tool_definitions/'+name,definition)
  points=[(48,26),(12,62),(30,44)]
  if name=='mattock':points=[(29,27),(12,62),(49,37)]
  elif name=='shuriken':points=[(31,23),(51,43),(31,63),(11,43)]
  elif len(seq)==4:points=[(49,26),(13,62),(27,26),(31,46)]
  elif len(seq)==2:points=[(41,32),(19,54)]
  slots=[{'icon':p,'translation_key':key(p),'x':x,'y':y,'filter':{'item':p}} for p,(x,y) in zip(seq,points)]
  write(data+'tinkering/station_layouts/'+name,{'translation_key':key(item),'icon':dict(sword_layout['icon'],item=item),'sortIndex':30+idx,'input_slots':slots})
  write(data+'recipes/tools/building/'+name,{'type':T+'tool_building','result':item})
  recipes_built+=1
  src=json.loads(old.read('assets/tconstruct/models/item/tools/'+name+'.tcon.json'))
  folder='item/tool/'+name+'/'
  model={'loader':T+'tool','parent':'forge:item/default-tool','textures':{},'parts':[],'modifier_roots':[J+folder+'modifiers/']}
  if 'display' in src:model['display']=src['display']
  rotations=src.get('layerrotation',[0]*len(seq))
  for i,rot in enumerate(rotations):
   part={'name':'layer'+str(i),'index':(i if name=='shuriken' or i>=2 else 1-i)}
   for prefix in ('layer','broken'):
    layer=prefix+str(i)
    if layer not in src['textures']:continue
    if prefix=='broken':part['broken']=layer
    plan.append(('tool',src['textures'][layer].split(':')[1],folder+layer,0,0,rot))
    model['textures'][layer]=J+folder+layer
   model['parts'].append(part)
  assert len(model['parts'])==len(seq)
  write(assets+'models/item/'+name,model)
  old_prefix='assets/tconstruct/textures/items/'+name+'/mod_'
  for path in old.namelist():
   if not path.startswith(old_prefix) or not path.endswith('.png'):continue
   mod=path[len(old_prefix):-4]
   new={'silk':'silky','beheading':'severing','bane_spider':'bane_of_sssss','fortified':'netherite'}.get(mod,mod)
   binary(assets+'textures/'+folder+'modifiers/tconstruct_'+new+'.png',old.read(path))
   if mod in ('reinforced','luck','fortified'):
    localname='fortify' if mod=='fortified' else mod
    binary(assets+'textures/'+folder+'modifiers/'+ID+'_'+localname+'.png',old.read(path))
 tags['casts/gold'].append(J+'shard_cast')
 for tag,values in tags.items():
  write('data/tconstruct/tags/items/'+tag,{'replace':False,'values':sorted(values)})
 langs['subtitles.'+ID+'.toy_squeak']='玩具吱吱作响'
 # 读取已安装版本的材料 API 调色数据。纹理形状、材质层、破损图和强化图只来自原整合包。
 palettes=[]
 for path in sorted(current.namelist()):
  if not path.startswith('assets/tconstruct/models/tool_materials/') or not path.endswith('.json'):continue
  label=path.split('/')[-1][:-5]
  if 'assets/tconstruct/textures/item/tool/parts/small_blade_tconstruct_'+label+'.png' not in current.namelist():continue
  obj=json.loads(current.read(path))
  stops=obj.get('generator',{}).get('transformer',{}).get('color_mapping',{}).get('palette',[])
  if not stops:stops=[{'grey':0,'color':'FF000000'},{'grey':180,'color':'FF'+obj['color']},{'grey':255,'color':'FFFFFFFF'}]
  palettes.append('tconstruct_'+label+' '+' '.join(str(x['grey'])+':'+x['color'][-6:] for x in stops))
 langs['modifier.'+ID+'.old_materials']='旧式材料'
 langs['modifier.'+ID+'.old_materials.flavor']='熟悉的手感'
 langs['modifier.'+ID+'.old_materials.description']='旧式工具按部件材料获得额外特性。更换部件后重新计算。'
 langs['death.attack.jurassic_tconstruct.splinter']='%1$s 被木刺扎伤'
 for effect,title in [('iron_magnet','磁力'),('bone_splinter','骨片'),('cobalt_momentum','动量'),('steel_bleeding','流血')]:
  langs['effect.'+ID+'.'+effect]=title
 legacy_materials(write,binary,old,current,langs,palettes)
 workshop(write,binary,old,langs,parts,clay_aliases,plan)
 legacy_book(write,binary,assets)
 for locale in ('zh_cn','en_us'):write(assets+'lang/'+locale,langs)
 (tmp/'palette.txt').write_text('\n'.join(palettes),encoding='utf-8')
 (tmp/'atlas.txt').write_text('\n'.join(' '.join(map(str,row)) for row in plan),encoding='utf-8')
 print('匠魂旧式工具',recipes_built,'种，部件及铸模配方',len(parts)*len(recipes),'种，纹理层',len(plan),'个，材料色板',len(palettes),'种',flush=True)

def legacy_book(write,binary,assets):
 """Mantle 附加书库给入门书与百科增加独立章节，不覆盖主包的任何页面。"""
 root=assets+'book/legacy/'
 chapter='jurassic_tools'
 pages=[]
 def add(name,kind,body):
  path='legacy/'+name+'.json'
  pages.append({'name':name,'type':kind,'data':path})
  for locale in ('zh_cn','en_us'):write(root+locale+'/'+path[:-5],body)
 def prose(name,title,*paragraphs):
  add(name,'text',{'title':title,'text':[{'text':part,'paragraph':bool(i)} for i,part in enumerate(paragraphs)]})
 prose('start','旧式工具','把空白模具和材料放进部件制造台，选择想要的部件。木、石、纸等可以直接加工。金属可先用部件制作金铸模或砂铸模，再到浇铸台浇入熔液。','按图组装。两件和三件工具可用工匠站，四件工具需用工匠砧。打开工具页查看部件图示。')
 prose('repair','维修与强化','在工匠站放入损坏的工具，再放入与工具头匹配的材料。铁头用铁锭修理。材料用量和修复值以预览为准。','加入一颗钻石可提高耐久。纸制头部给出两个升级槽，纸制手柄或附属部件给出一个。想更换材料，可先制好对应的新部件，再与工具一同放入工匠站。')
 for name,(zh,tip,ref,sequence,damage,speed,mult,durability,mining) in tools.items():
  hints=['工匠砧' if len(sequence.split())>3 else '工匠站或工匠砧']
  if name=='shuriken':hints+=['四片小刀刃可用不同材料','每次投掷冷却 4 刻']
  else:hints+=[f'基础攻击速度 {speed:g}',f'耐久倍率 {durability:g}']
  add(name,'tool',{'tool':J+name,'text':[{'text':tip}],'properties':hints})
 prose('sources','旧材料','仙人掌、下界岩、末地石、海绵和黑曜石可直接制件。四张纸或四片海晶碎片各算一份材料。海晶石块、海晶石砖和暗海晶石也可以用。','仙人掌工具头可追加刺伤。末地石工具头在携带时逐渐成长，其他末地石部件可阻止末影人传送。海绵工具安静采集，敲击只会发出玩具声，不会造成伤害。')
 prose('slime','三种史莱姆泥','四个绿黏液球或四个天史莱姆球，配一份沙和一份泥土，做成绿或蓝史莱姆泥。两颗灵液史莱姆球和两个岩浆膏，配灵魂沙、下界岩，做成岩浆史莱姆泥。','把泥放进熔炉烧成水晶，再用水晶制件。岩浆史莱姆工具头对着火的目标伤害更高。手柄装在战斗牌上，格挡时可点燃来袭者。')
 prose('ore','下界的矿脉','在下界岩中寻找橙色的阿迪特矿。使用采掘等级 4 或以上的镐开采，再放入冶炼炉。用阿迪特工具头挖掘，耐久降低后速度会提高。','等量熔融阿迪特和熔融钴可炼出玛玉灵。每种各耗两份，得到两份熔融玛玉灵。新版的远古残骸配方也保留。')
 prose('alloys','合金与烈焰木','用 72 mB 熔融铁、125 mB 末影史莱姆液和 144 mB 焦黑石液合炼 72 mB 骑士史莱姆。将合金浇铸成锭、放进部件制造台，或直接浇铸工具部件。','熔岩木配两份烈焰粉可制烈焰木。将它做成部件，工具会自动冶炼合适的采掘掉落物。')
 prose('expansion','扩展与磨锐','用一颗末影史莱姆球居中，左右放活塞、上下放青金石，得到横向扩展件。把活塞和青金石对调即可制作纵向扩展件。安装在采掘工具上，按住潜行时暂停旧式扩展。','把燧石、修理套件和工具放在工匠站。若套件材料的采掘等级更高，便能提升这件工具的采掘等级，不占用升级槽。')
 prose('luck','青金石与加固','在工匠站把青金石或青金石块加到武器或采掘工具上。累计 60、180、360 点时分别获得一、二、三级时运，每块计九点。采掘和攻击也有小概率获得一点。','用八个黑曜石围住一个金铸模，制成黑曜石加固板。旧式加固每级增加 15% 的免耗耐久概率，七级后工具耐久不会下降。')
 prose('weapons','武器强化','末影珍珠和黑曜石能给武器增加斩首。活塞或黏性活塞可以增加击退。凋零骨带来吸血，下界之星可绑定灵魂。','泥土、腐肉和骨粉混合成墓地土，给踩上的亡灵补血。烧成神圣土后对亡灵有灼烧效果，也能强化武器的亡灵杀手。')
 prose('silk','精准采集','在绿宝石的上下左右各放一块丝滑布，可以制作丝滑宝石。把这颗宝石与采掘工具放进工匠站即可获得精准采集。','青金石时运与精准采集互斥。工具的部件、耐久上限和现有强化会影响装配结果，确认预览后再取出。')
 prose('racks','晾晒与陈列','把三块同种木台阶横排合成晾晒架，换成两块就能做陈列架。架子可贴在墙上、地面和天花板。右键挂上一个物品，再点一次取回。陈列架只展示物品。','在晾晒架上挂一份生肉、生鱼或腐肉，五分钟后可收获肉干。挂上黏液球或史莱姆球，五分钟后得到带短时增益的史莱姆滴。熟肉或熟鱼晾八分半会变成皮革。')
 prose('clay','风干建材','一团黏土晾两分钟做成风干砖，四块砖排成方形做成风干砖块，两块横排做成台阶。整块黏土要晾六分钟，干后也能制作台阶和楼梯。','湿海绵晾两分钟可恢复吸水能力。树苗晾六分钟可得到枯萎的灌木。在架上挂好原料后，比较器能检测成品，漏斗可以接收成品。')
 prose('roads','棕石道路','竖排三块砂岩，在中间砂岩的左右各放一份红石粉，得到三块粗糙棕石。放进熔炉烧成平滑棕石。踏上棕石路面，水平速度会提高四分之一。','一块平滑棕石放进合成栏，会变为铺路砖。继续合成可轮换九种装饰花纹。烧制棕石砖可做出裂纹。每种棕石均可做成台阶或楼梯。')
 prose('utility','石棒与木轨','两块圆石或两块石头竖排做成石棒。煤炭或木炭放在石棒上方，可做四根石火把。七根石棒按梯子形状排放，可做三架石梯。','六块木板与一根木棍按铁轨形状排放，做四段木制铁轨。五根甘蔗按对角线排成叉形，可做三份尖刺。三份沙砾合成一块燧石。')
 prose('clay_cast','黏土铸模','旧式黏土铸模可以替代砂铸模。先在部件制造台制作一个石头或木头部件，把它放上浇铸台。熔化两团黏土，浇上 500 mB 熔融黏土。冷却后部件会被消耗，铸模留在台上。','直接浇入熔融金属，冷却后取出对应部件。每个黏土铸模只用一次。想反复使用同一形状，可浇一个金铸模。')
 prose('clay_metal','浇铸和维修','青铜、钴、阿迪特等金属部件可以浇铸。制作金属修补套件时，也可先把一个便宜的修补套件放在浇铸台上，浇入熔融黏土做模。','在工匠站放入受损工具，再加相同材料的修补套件即可修复。向锭铸模内倒入 250 mB 熔融黏土，能浇出一块红砖。')
 prose('slime_boots','旧式史莱姆靴','将两颗黏液球放在一行两侧，再把两块凝固史莱姆块放到它们正下方，就能做一双旧式史莱姆靴。黏液球和凝固史莱姆块可以混用不同颜色。','靴子不提供护甲，也不磨损。落差超过两格时自动反弹。按住潜行可停止反弹，此时只承受一成摔落伤害。配合对准地面拉开的地球史莱姆弹弓，可以跨越峡谷。')
 prose('carrying','背负与展示','把木棍分放在上下，左右各放一张皮革，中间留空，制作背负包。右键对准适合携带的生物，按背负包的提示把它带走。','用八个金粒围一块黑曜石，可制作金色展示框。改用四个玛玉灵粒放在黑曜石上下左右，可制作玛玉灵展示框。查看物品的配方时，搜索晾晒架还可以查每种食材的加工时间。')
 prose('stencils','模具台与旧模具','在一块木板上放一张空白模具，合成旧式模具台。用空白模具或已经刻过的模具作原料，点选顶部的形状，再点击右侧成品。二十种旧模具都能改刻。','一张空白模具放在木箱上可做旧式模具箱。把箱子放在模具台旁，按住 Shift 点击成品可直接存入。箱中每种只收一件，木模具和铸模要分箱保存。挖下时保留内容。')
 prose('old_parts','双格制件','空白模具放在原木或烈焰木上方可做旧式部件制造台。若出现多个合成结果，用合成切换按钮选取。放入模具，或点带有绿色标记的图标从相邻箱子换模。','同种材料可分放两格。原木算四份，木板一份，木棍半份。点击成品后保留模具，多余材料按每半份一片结算。碎片可继续补料。铁、钴等金属请用冶炼炉浇铸。')
 prose('old_forge','旧式工作台配方','把工作台单独放入合成栏可做匠魂合成站。空白模具放在工作台上方则可选工匠站。模具箱旁放旧式部件制造台可直接换模。','三块焦黑砖块排成顶行，中间放工匠站，剩下的四角位置放同种金属块，如铁块、金块或钴块。制成工匠砧后可装配手里剑和伐木斧。')
 prose('shards','碎片与浇铸','一片碎片相当于半份材料，可再投入旧式部件台，或在工匠站修理对应材质的工具。把一片碎片放上浇铸台，再浇入熔融金，就能做出可重复使用的碎片铸模。','金属碎片通常需要 72 mB 金属液，黑曜石碎片需要 500 mB 熔融黑曜石。碎片可熔回等量材料。金属碎片不能绕过冶炼炉直接制件。')
 prose('mud','泥砖与黏土','一块泥土熔出 144 mB 熔融泥土。浇入锭铸模可做泥砖。两块横放合成泥砖台阶，四块排成方形合成泥砖块。石头或圆石在炉中能熔成焦黑石液。','用一块泥土熔出的液体，配 144 mB 焦黑石液和 250 mB 水，可炼出 250 mB 熔融黏土。两份能制作一个一次性黏土铸模。')
 prose('pig_iron','旧式生铁合金','冶炼炉中加入 48 mB 熔融铁、33 mB 血和 16 mB 熔融绿宝石，可以炼成一锭生铁所需的 144 mB 熔液。绿宝石按现版的每颗 144 mB 计算，每次消耗九分之一颗。','新版用熔融黏土的配方也保留。若想单独使用旧配方，先把炉中剩余的熔融黏土浇出。')
 prose('early_smeltery','焦黑砖起炉','将黏土球、沙子和沙砾合成砖泥，烧制焦黑砖。用八块焦黑砖围一圈，如果得到焦黑加热器，就用合成切换按钮选择旧式冶炼炉控制器。左右两列各放三块焦黑砖可做旧式排液口。两块横放可做台阶。','旧式机器没有铜。控制器回炉得到 1152 mB 焦黑石液，排液口得到 864 mB。新版含铜的机器仍按原配方回收铜。')
 prose('smeltery_walls','搭建与浇铸','地面铺焦黑砖块，沿底板外侧向上围一圈。四角可以留空。侧壁放一个旧式控制器、一个焦黑燃料储罐和一个旧式排液口，中间留空。炉子成形后，控制器正面会亮起。','将熔岩装入燃料储罐，把矿石放进控制器。在排液口外侧放焦黑浇注口，下方放焦黑铸造盆或焦黑铸件台。右键浇注口，将炉中底部的熔液放出来。')
 prose('old_common','旧式部件特性','本章十种旧式工具保留新版材料效果。装上特定部件，还可得到旧特性。工作站换件后重新计算，同一特性不会叠加两次。','木料能缓慢修复，木柄和木护手偶尔会扎手。石制工具头损失两成耐久，其他石制部件可让修理多恢复 5%。')
 prose('old_attack','攻击与连击','燧石工具头对无甲目标提高 10% 基础伤害，其他燧石部件提供 5%。骨制工具头会让目标留下骨片，两秒内连续击中，每层增加 0.3 点伤害，最多六层。','其他骨制部件增加 1.5 点基础攻击力。玛玉灵柄与护手对满生命目标多造成一半基础伤害。')
 prose('old_mining','采掘和吸物','铁制部件在采掘或命中后吸引周围的掉落物，持续一秒半。铁制工具头吸得更远。铜制部件会增加部分采掘和击杀经验。','钴制头部连续采掘时提速，最多积累 32 层。生铁头部在击杀或采掘时偶尔掉落培根。')
 prose('old_metals','更多金属','当对应金属可用时，青铜留有的耐久越多，越容易节省损耗。铅会让目标中毒。钢刃能造成持续流血，钢柄让战斗牌多抵挡一点伤害。','手持含琥珀金的工具移动可蓄电。充满后击中目标会释放电荷，额外造成五点伤害。')
 write(root+'index',[{'name':chapter,'data':'sections/'+chapter+'.json','icon':{'item':{'id':J+'pan_head','nbt':{'Material':T+'iron'}}}}])
 write(root+'sections/'+chapter,pages)
 for locale in ('zh_cn','en_us'):
  binary(root+locale+'/language.lang',(chapter+'=旧式工具\n'+chapter+'.subtext=旧式武器、材料与冶炼\n').encode())
