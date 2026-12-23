"""在原始 JAR 只读目录取回本地纹理，使用 Java 8 与 Forge 1.16.5 SRG classpath 编译三个独立模组。"""
from pathlib import Path
import hashlib,json,tempfile,zipfile,subprocess,argparse
P=Path(__file__).resolve().parent
A=argparse.ArgumentParser()
A.add_argument('--classpath',type=Path,default=P.parent.parent/'compilecp.txt',help='完整 SRG 类路径文本文件')
A.add_argument('--java',type=Path,default=Path(r'E:\All_Java\jdk1.8.0_261\bin\javac.exe'))
A.add_argument('--jei',type=Path,default=next((P.parent.parent/'b/mods').glob('jei*.jar'),None))
A.add_argument('--forestry',type=Path,default=next((P.parent.parent/'b/mods').glob('forestry-*.jar'),None))
A.add_argument('--gravestone',type=Path,default=next((P.parent.parent/'b/mods').glob('gravestone-*.jar'),None))
A.add_argument('--original',type=Path,default=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\mods'))
A.add_argument('--out',type=Path,default=P.parent/'mods')
args=A.parse_args()
args.out.mkdir(parents=True,exist_ok=True)
colours='white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black'.split()
zhcol='白 橙 品红 淡蓝 黄 黄绿 粉红 灰 淡灰 青 紫 蓝 棕 绿 红 黑'.split()
arrow_names='training egg extinguishing diamond bomb fire ice lightning'.split()
arrow_zh='训练 鸡蛋 灭火 钻石 爆炸 火焰 寒冰 闪电'.split()
heads='rabbit_hide egg potion diamond gunpowder blaze_powder snowball nether_star'.split()
def sha(f):return hashlib.sha256(f.read_bytes()).hexdigest()
def serial(obj):return json.dumps(obj,ensure_ascii=False,indent=2).encode('utf8')
def model(item):return {'parent':'minecraft:item/generated','textures':{'layer0':item}}
def recipe(ids,target,nbt=False):
 key={str(i):{'item':'minecraft:'+it} for i,it in enumerate(ids)}
 if nbt:key['0']={'type':'forge:nbt','item':'minecraft:potion','nbt':"{Potion:\"minecraft:water\"}"}
 if len(ids)==3:key['1']={'tag':'forge:rods/wooden'}
 return {'type':'minecraft:crafting_shaped','pattern':list(key),'key':key,'result':{'item':target,'count':4 if len(ids)==3 else 1}}
def pack(id,klass,name,author,pattern,notes,limit):
 old=next(args.original.glob(pattern))
 f=args.out/(name+'-1.16.5-local-1.0.jar')
 meta=f'''modLoader="javafml"
loaderVersion="[36,37)"
license="本机个人使用，原作品及素材归各原作者所有"
[[mods]]
modId="{id}"
version="1.0.0"
displayName="{name} (Jurassic)"
authors="{author}"
description="""{notes}"""
[[dependencies.{id}]]
modId="minecraft"
mandatory=true
versionRange="[1.16.5]"
ordering="NONE"
side="BOTH"
'''
 if id=='guidebook':
  meta+='''[[dependencies.guidebook]]
modId="jei"
mandatory=true
versionRange="[7.8,8)"
ordering="AFTER"
side="CLIENT"
'''
 if id=='graves':
  meta+='''[[dependencies.graves]]
modId="gravestone"
mandatory=true
versionRange="[1.0.7,2)"
ordering="AFTER"
side="BOTH"
'''
 if id=='gendustry':
  meta+='''[[dependencies.gendustry]]
modId="forestry"
mandatory=true
versionRange="[6.0.14,7)"
ordering="AFTER"
side="BOTH"
'''
 data={'META-INF/mods.toml':meta.encode('utf8'),'pack.mcmeta':serial({'pack':{'pack_format':6,'description':name+' 移植资源'}})}
 with tempfile.TemporaryDirectory(dir=P) as tmp:
  cp=args.classpath.read_text(encoding='utf8').strip()
  if id=='guidebook':
   assert args.jei and args.jei.is_file(),'请通过 --jei 指定 1.16.5 版 JEI 文件'
   cp+=';'+str(args.jei)
  if id=='recipehandler':
   cp+=';'+str(args.out/'GuideBook-1.16.5-local-1.0.jar')
   data['META-INF/coremods.json']=serial({'jurassic_recipe_choice':'recipe_choice.js'})
   data['recipe_choice.js']=(P/'RecipeConflict.js').read_bytes()
   data['assets/recipehandler/lang/zh_cn.json']=serial({'key.recipehandler.cycle':'切换合成配方','key.categories.recipehandler':'合成冲突处理'})
   data['assets/recipehandler/lang/en_us.json']=serial({'key.recipehandler.cycle':'Cycle recipes','key.categories.recipehandler':'NoMoreRecipeConflict'})
  if id=='graves':
   data['META-INF/coremods.json']=serial({'jurassic_graves_guard':'guard_death.js'})
   data['guard_death.js']=(P/'Graves.js').read_bytes()
   assert args.gravestone and args.gravestone.is_file(),'请用 --gravestone 指定 GraveStone Mod 1.0.7'
   cp+=';'+str(args.gravestone)
  if id=='gendustry':
   assert args.forestry and args.forestry.is_file(),'请用 --forestry 指定 Forestry 6.0.14'
   cp+=';'+str(args.forestry)+';'+str(args.jei)
  proc=subprocess.run([str(args.java),'-proc:none','-encoding','UTF-8','-cp',cp,'-d',tmp,*map(str,sorted(P.glob(klass+'*.java')))],capture_output=True)
  if proc.returncode: raise RuntimeError(proc.stderr.decode('gb18030','replace'))
  for c in Path(tmp).rglob('*.class'):data[c.relative_to(tmp).as_posix()]=c.read_bytes()
 with zipfile.ZipFile(old) as z:
  if id=='guidebook':
   for key in ['guideBook','bigSlot','craftingGrid','brewingGrid','smeltingGrid','infoTabIcon']:
    data[f'assets/guidebook/textures/gui/{key.lower()}.png']=z.read(f'assets/guidebook/textures/gui/{key}.png')
   data['assets/guidebook/textures/item/guidebook.png']=z.read('assets/guidebook/textures/items/guideBook.png')
   data['assets/guidebook/models/item/guidebook.json']=serial(model('guidebook:item/guidebook'))
   data['data/guidebook/recipes/guidebook.json']=serial(recipe(['book','crafting_table'],'guidebook:guidebook'))
   data['assets/guidebook/lang/zh_cn.json']=serial({'item.guidebook.guidebook':'合成指南书','key.guidebook.recipe':'查询配方','key.guidebook.usage':'查询用途','key.categories.guidebook':'合成指南书','guidebook.open':'右键打开书页。背包内悬停物品后按 Shift + R 或 Shift + U','guidebook.focus':'另一只手持物品可查配方，潜行时查用途'})
   data['assets/guidebook/lang/en_us.json']=serial({'item.guidebook.guidebook':'Guide Book','guidebook.open':'Use to browse recipes.','guidebook.focus':'Hold an item in the other hand. Sneak to see uses.'})
  if id=='graves':
   data['assets/graves/models/block/grave.obj']=z.read('assets/graves/models/block/grave.obj')
   data['assets/graves/models/block/grave.mtl']=z.read('assets/graves/models/block/grave.mtl').replace(b'minecraft:blocks/',b'minecraft:block/')
   data['assets/graves/models/block/grave.json']=serial({'loader':'forge:obj','model':'graves:models/block/grave.obj','flip-v':True,'automatic-culling':False,'textures':{'particle':'minecraft:block/stone'}})
   data['assets/graves/models/item/grave.json']=serial({'parent':'graves:block/grave','display':{'gui':{'rotation':[30,225,0],'scale':[0.64,0.64,0.64]},'ground':{'scale':[0.35,0.35,0.35]},'firstperson_righthand':{'rotation':[0,45,0],'scale':[0.4,0.4,0.4]}}})
   data['assets/graves/blockstates/grave.json']=serial({'variants':{'':{'model':'graves:block/grave'}}})
   data['assets/graves/lang/zh_cn.json']=serial({'block.graves.grave':'纪念碑','graves.guardian':'%s 的守墓者','entity.graves.player_zombie':'守墓者'})
   data['assets/graves/lang/en_us.json']=serial({'block.graves.grave':'Headstone','graves.guardian':'Guardian of %s','entity.graves.player_zombie':'Grave Guardian'})
   data['data/graves/recipes/grave.json']=serial({'type':'minecraft:crafting_shaped','pattern':[' S ','SOS','SSS'],'key':{'S':{'item':'minecraft:stone'},'O':{'item':'minecraft:obsidian'}},'result':{'item':'graves:grave'}})
   data['data/graves/loot_tables/blocks/grave.json']=serial({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'graves:grave','functions':[{'function':'minecraft:copy_name','source':'block_entity'}]}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
   data['assets/graves/sounds.json']=serial({'playerzombie.'+e:{'sounds':['graves:playerzombie/'+e]} for e in ['idle','attack','spawn','death']})
   for n in z.namelist():
    if n.endswith('.ogg'):data[n]=z.read(n)
  if id=='gendustry':
   from gendustry_assets import generate
   generate(z,data,serial,model)
   from forestry_locale import generate_locale
   generate_locale(args.forestry,data,serial)
  if id=='inventorytweaks':
   for file in (P/'inventory').glob('*.txt'):
    key=file.name[:-4] if file.name.endswith('.cfg.txt') else file.name
    data['assets/inventorytweaks/defaults/'+key]=file.read_bytes()
   for lang,caption in [('zh_cn','整理背包或箱子'),('en_us','Sort inventory or chest')]:
    data[f'assets/inventorytweaks/lang/{lang}.json']=serial({'invtweaks.key.sort':caption})
  if id=='bullseye':
   from PIL import Image
   from io import BytesIO
   sheet=Image.open(BytesIO(z.read('assets/bullseye/textures/particles/particles.png'))).convert('RGBA')
   sprites=[]
   for i in range(7,-1,-1):
    frame=BytesIO();sheet.crop((8*i,0,8*i+8,8)).save(frame,format='PNG')
    data[f'assets/bullseye/textures/particle/snowflake_{i}.png']=frame.getvalue()
    sprites.append(f'bullseye:snowflake_{i}')
   data['assets/bullseye/particles/snowflake.json']=serial({'textures':sprites})
   names={'particle.bullseye.snowflake':'雪花'};en={'particle.bullseye.snowflake':'Snowflake'};arrows=[]
   for j in range(24):
    name_=(arrow_names[j]+'_arrow') if j<8 else ('dye_arrow_'+colours[j-8])
    head=heads[j] if j<8 else colours[j-8]+'_dye'
    oldname=name_.replace('light_gray','silver')
    title=arrow_zh[j]+'箭' if j<8 else zhcol[j-8]+'色染料箭'
    key='item.bullseye.'+name_
    names[key]=title;en[key]=name_.replace('_',' ').title()
    names['entity.bullseye.'+name_]=title;en['entity.bullseye.'+name_]=en[key]
    arrows.append('bullseye:'+name_)
    data[f'assets/bullseye/textures/item/{name_}.png']=z.read(f'assets/bullseye/textures/items/{oldname}.png')
    data[f'assets/bullseye/textures/entity/projectile/{name_}.png']=z.read(f'assets/bullseye/textures/entity/projectile/{oldname}.png')
    data[f'assets/bullseye/models/item/{name_}.json']=serial(model('bullseye:item/'+name_))
    data[f'data/bullseye/recipes/{name_}.json']=serial(recipe([head,'stick','feather'],'bullseye:'+name_,head=='potion'))
    if j>=8:
     raw=json.loads(data[f'data/bullseye/recipes/{name_}.json'])
     raw['key']['0']={'tag':'forge:dyes/'+colours[j-8]}
     data[f'data/bullseye/recipes/{name_}.json']=serial(raw)
   for lang,table in [('zh_cn',names),('en_us',en)]:data[f'assets/bullseye/lang/{lang}.json']=serial(table)
   data['data/minecraft/tags/items/arrows.json']=serial({'replace':False,'values':arrows})
 with zipfile.ZipFile(f,'w') as z:
  for k,v in sorted(data.items()):
   zi=zipfile.ZipInfo(k);zi.compress_type=zipfile.ZIP_DEFLATED;z.writestr(zi,v)
 with zipfile.ZipFile(f) as z:
  assert z.testzip() is None
  for key in z.namelist():
   if key.endswith('.json'):json.loads(z.read(key))
   if key.endswith('.class'):assert z.read(key)[6:8]==b'\0\x34'
 print(f.name,len(data))
 return {'original':old.name,'original_sha256':sha(old),'id':id,'file':f.name,'sha256':sha(f),'source':klass+'.java','实现':notes,'差异':limit,'验证':'JDK 8 SRG 编译、字节码版本、ZIP CRC 和 JSON 结构检查通过。实际运行以整合包游戏日志为准。'}
rows=[
 pack('guidebook','GuideBook','GuideBook','Creysys','*GuideBook*.jar','首次加入发放指南书。用书在工作台物品上方竖排合成。右键打开 JEI 配方分类，另一只手持物品则按物品查配方，潜行查用途。','复用 1.16.5 的 JEI 7.8 客户端界面，不含原版翻页 UI、独立一键摆放逻辑和旧 Thaumcraft 扩展。'),
 pack('recipehandler','RecipeConflict','NoMoreRecipeConflict','stimmedcow, GotoLink','*NoMoreRecipeConflict*.jar','原版背包 2×2 或工作台 3×3 出现多个结果时，左键点击结果格上方的序号查看下一项，右键查看上一项。服务端复查窗口、输入、配方和权限。','支持原版容器。排除容器返还物不同的配方以免原版扣料逻辑结算错误。输入或产出变化后可再次选择，不支持任意第三方工作台。')
]
if (P/'Bullseye.java').exists():
 rows.append(pack('bullseye','Bullseye','Bullseye','Forstride','*Bullseye*.jar','恢复训练、鸡蛋、灭火、钻石、爆炸、火焰、寒冰、闪电及 16 色染料箭，含 24 份配方、弓弩、发射器、弹体渲染和中英文条目。','旧版 metadata 分为 24 个独立 ID。保留本地旧配置中的爆炸破坏、火焰点燃和闪电效果，未重建旧配置 GUI、全部粒子、特殊盔甲染色与跨模组联动。'))
rows.append(pack('inventorytweaks','InventoryTweaks','InventoryTweaks','Jimeo Wan, Kobata, Inventory Tweaks contributors','InventoryTweaks*.jar','按现有规则 D LOCKED 锁定快捷栏。背包和普通箱子中按 R 或中键按类别整理。箱子右上角依次是按行、按列、按注册名整理。Ctrl+Shift+左键转移同类物品。主手用尽或损坏后补充同类物品。','不解析旧版数字 ID 规则树及自定义快捷键组合，不处理任意第三方容器。若 JEI 抢占 R，使用中键或重新绑定按键。'))
rows.append(pack('graves','Graves','Graves','FireBall1725, FusionLord','Graves-Mod*.jar','复用 GraveStone Mod 1.0.7 的死亡存储。使用本机原版 OBJ 与声音，新增可合成的纪念碑，铁砧命名后放置、右键阅读。挖开真实死亡墓碑后，允许刷怪的非和平世界有 40% 概率生成具名守墓僵尸。','不创建第二个死亡容器。守墓者使用原版僵尸，不抢夺遗物，不锁定取物，未复刻旧玩家皮肤、Boss 栏与遗物随机销毁。原模型使用 1.16.5 的 forge:obj 加载器。'))
rows.append(pack('gendustry','Gendustry','Gendustry','bdew','Gendustry*.jar','使用 Forestry 6.0.14 蜜蜂 API。恢复基因样本、模板、双等位基因刻印、完整模板雄蜂复制、公开无附加条件的突变组合，以及可独立工作的 27 格工业蜂箱和 21 种升级卡。可接 FE 或右键红石粉供电。','以机器双手交互替代旧 GUI。采样不消耗原蜜蜂。刻印只处理单只未交配蜜蜂。空蜂箱可为上方林业蜂箱加速。升级配方和界面有差异，其他物种、液体处理线、全机物流和旧档转换仍有缺口。'))
(args.out.parent/'mods-report.json').write_bytes(serial(rows))
