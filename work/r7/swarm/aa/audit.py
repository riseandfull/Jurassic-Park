"""将用户原包 r59 的注册字段和元数据逐项对照新版成品。"""
import collections,json,pathlib,re,zipfile
base=pathlib.Path(__file__).resolve().parent
orig=base/'original/de/ellpeck/actuallyadditions/mod'
z=zipfile.ZipFile(next((base/'mods').glob('*.jar')))
def load(path):
    return json.loads(z.read(path))
def enums(name):
    file,=orig.glob('*/metalists/The'+name+'.java')
    return re.findall(r'^    ([A-Z_][A-Z_0-9]+)\(',file.read_text('utf8'),flags=re.M)
def fields(kind):
    field=(orig/(kind.lower()+'s')/('Init'+kind+'s.java')).read_text('utf8')
    return re.findall(r'public static '+kind+r' (\w+);',field)
def lines(code):
    return dict(row.strip().split() for row in code.strip().splitlines())
def snake(s):
    return re.sub(r'(?<=[a-z])([A-Z])',r'_\1',s).lower()
def paths(section):
    prefix='assets/actuallyadditions/'+section+'/'
    return {x[len(prefix):-5] for x in z.namelist() if x.startswith(prefix) and x.endswith('.json')}
models,states=paths('models/item'),paths('blockstates')
lang=load('assets/actuallyadditions/lang/zh_cn.json')
blocks=lines("""
GiantChest small_crate
GiantChestMedium medium_crate
GiantChestLarge large_crate
Grinder crusher
GrinderDouble crusher_double
FurnaceDouble powered_furnace
FurnaceSolar solar_panel
Phantomface phantom_itemface
LampPowerer lamp_controller
XPSolidifier xp_solidifier
DirectionalBreaker long_range_breaker
LaserRelayItemWhitelist laser_relay_item_advanced
ItemViewer item_interface
Miner vertical_digger
""")
items=lines("""
CrafterOnAStick crafter_on_a_stick
LeafBlowerAdvanced advanced_leaf_blower
RiceSeed rice_seeds
CanolaSeed canola_seeds
FlaxSeed flax_seeds
CoffeeSeed coffee_seeds
CoffeeBean coffee_beans
Coffee coffee_cup
Battery single_battery
TeleStaff teleport_staff
GrowthRing ring_of_growth
MagnetRing ring_of_magnetizing
WaterRemovalRing ring_of_liquid_banning
ColorLens lens_of_color
ExplosionLens lens_of_detonation
DamageLens lens_of_certain_death
DisenchantingLens lens_of_disenchanting
Bag travelers_sack
VoidBag void_sack
""")
for c in ['Green','White']:
    for field,id in zip(['Wall','Fence','Stairs','Slab'],['block','wall','stairs','slab']):
        blocks['TestifiBucks'+c+field]='ethetic_'+c.lower()+'_'+id
for c,id in zip(['Quartz','PillarQuartz','ChiseledQuartz'],['black_quartz','black_quartz_pillar','chiseled_black_quartz']):
    for f in ['Stair','Slab','Wall']:
        blocks[c+f]=id+'_'+f.lower()
for c in ['Double','Triple','Quadruple','Quintuple']:
    items['Battery'+c]=c.lower()+'_battery'
colors=enums('ColoredLampColors')
crystals='restonia palis diamatine void emeradic enori'.split()
crystal_gear=dict(zip('Red Blue LightBlue Black Green White'.split(),crystals))
equipment=lines("""
Pickaxe pickaxe
Axe axe
Sword sword
Shovel shovel
Hoe hoe
Paxel aiot
Helm helmet
Chest chestplate
Pants leggings
Boots boots
""")
def mapping(kind,f):
    if f.startswith(kind.lower()): f=f[len(kind):]
    if f in ['Crystal','CrystalEmpowered']:
        return zip(enums('Crystals'),[('empowered_' if f.endswith('Empowered') else '')+x+'_crystal'+('_block' if kind=='Block' else '') for x in crystals])
    if kind=='Block':
        if f=='Misc': return zip(enums('MiscBlocks'),'black_quartz_pillar_block chiseled_black_quartz_block black_quartz_block black_quartz_ore wood_casing charcoal_block ender_pearl_block lava_factory_casing ender_casing iron_casing'.split())
        if f=='WildPlant':return [(x,'wild_'+x.lower()) for x in enums('WildPlants')]
        if f.startswith('ColoredLamp'):return [(x,'lamp_'+x.lower()) for x in colors]
        return [('',blocks.get(f,snake(f)))]
    if f=='Misc':return zip(enums('MiscItems'),'paper_cone mashed_food knife_blade knife_handle dough black_quartz ring basic_coil advanced_coil rice_dough tiny_coal tiny_charcoal rice_slimeball canola empty_cup bats_wing drill_core minecraft:black_dye lens ender_star spawner_shard biomass biocoal -'.split())
    if f in ['Foods','Jams']:return [(x,('jam_' if f=='Jams' else '')+x.lower()) for x in enums(f)]
    if f=='Dust':return [(x,'crushed_'+x.lower().replace('quartz_black','black_quartz')) for x in enums('Dusts')]
    if f.startswith('PotionRing'):return [(x,('advanced_' if f.endswith('Advanced') else '')+'ring_of_'+x.lower().replace('regen','regeneration')) for x in enums('PotionRings')]
    if f=='Drill':return [(x,'drill_'+x.lower()) for x in colors]
    if f.endswith('Paxel'):return [('',f[:-5]+'_aiot')]
    m=re.fullmatch(r'('+'|'.join(equipment)+')(Emerald|Obsidian|Quartz|Crystal.*)',f)
    if m:
        mat=m[2].lower() if not m[2].startswith('Crystal') else crystal_gear[m[2][7:]]
        return [('',mat+'_'+equipment[m[1]])]
    return [('',items.get(f,snake(f)))]
rows=[(kind,f,x,id) for kind in ['Block','Item'] for f in fields(kind) for x,id in mapping(kind,f)]
known={kind:{id for k,f,x,id in rows if k==kind} for kind in ['Block','Item']}
recipes={x.split('recipes/')[1][:-5]:load(x) for x in z.namelist() if x.startswith('data/actuallyadditions/recipes/') and x.endswith('.json')}
production=collections.defaultdict(list)
for name,r in recipes.items():
    if r['type']=='forge:conditional':
        r=r['recipes'][0]['recipe']
    result=r.get('result',[])
    for obj in result if isinstance(result,list) else [result]:
        id=obj if isinstance(obj,str) else obj.get('item','')
        if id.startswith('actuallyadditions:'):production[id.split(':')[1]].append(name)
crop={'rice','canola','flax','coffee'}
exceptions={'-','minecraft:black_dye'}
item_ids=(known['Item']|known['Block'])-exceptions
def title(kind,id):
    return lang.get(kind.lower()+'.actuallyadditions.'+id,'')
obtained=lines("""
bats_wing 击杀蝙蝠
biomass 堆肥箱
black_lotus 野生黑莲花
booklet_stand 果酱屋或创造栏
coffee_beans 咖啡作物收获
coffee_cup 咖啡机冲泡
coffee_seeds 咖啡作物收获
fertilizer 堆肥箱
flax_seeds 亚麻作物收获
hairy_ball 驯服的猫掉落
mashed_food 小刀加工食品，动态配方
solidified_experience 生物额外掉落
spawner_shard 破坏刷怪笼
treasure_chest 海底宝箱，开启取物
water_bowl 木碗取水
worm 锄草地时获得
canola 油菜作物收获
rice 稻米作物收获
minecraft:black_dye 沿用原版黑色染料
- 原包隐藏的视频图标，仅用于书内；无独立道具
""")
def source(kind,id):
    if kind=='Block' and id in crop:return '栽种 '+id+'_seeds'
    if id.startswith('jam_'):return '果酱商人交易'
    if id.startswith('wild_'):return '野生作物'
    origins=[obtained[id]] if id in obtained else []
    origins.extend('配方 '+name for name in production[id])
    assert origins,(kind,id)
    return '、'.join(origins)
old_items=(known['Item']|known['Block'].difference(crop))-exceptions
def qa_names():
    import textwrap
    for name,ids in [('AA_BLOCKS',known['Block']),('AA_ITEMS',old_items)]:
        string=' '.join(sorted(ids))
        chunks=textwrap.wrap(string,width=108,break_long_words=False)
        yield '    static final String '+name+'=\n        ' + '+\n        '.join('"'+part+(' ' if i+1<len(chunks) else '')+'"' for i,part in enumerate(chunks))+';'
def report():
    assert known['Block']<=states
    assert old_items<=models
    notes=['# 实用拓展 r59 旧注册与新版获取对照','',
      '从原包 InitBlocks、InitItems 和元数据枚举展开。字段后附原枚举名，方便比对改名、合并与拆分。已检查新版模型或方块状态、中文名称和配方资源，下表不表示每一项都在游戏里逐一完成过。游戏内证据见进度.md。','',
      '16 种灯的亮、灭两组字段共享同一注册名，亮灭依赖方块状态。4 种耕地作物从种子栽种，作物方块不单独提供方块物品。油菜、稻米与同名收获物使用不同注册表。黑色染料复用原版。旧手册视频图标原本就不在创造栏，未单独注册。','',
      '旧字段共 %d 个。展开后共 %d 行，去除合并项后关联 %d 个新版方块和 %d 个新版物品。'%(len(fields('Item'))+len(fields('Block')),len(rows),len(known['Block']),len(old_items)),'',
      '本表列出原包条目。开发分支另外引入的水晶簇、流体桶、农夫机、下界合金一体工具等没有计入原包覆盖率。配方一栏显示资源路径，合成方式也可能是充能、烧制、粉碎、透镜或条件配方。','']
    for category,label in [('Block','方块'),('Item','物品')]:
        notes+=['## '+label,'','| r59 字段 | 元数据 | 新注册名 | 简体中文 | 取得或使用来源 |','|---|---|---|---|---|']
        for k,f,x,id in rows:
            if k!=category:continue
            zh={'minecraft:black_dye':'黑色染料','-':'视频图标'}.get(id,title(k,id))
            assert zh,(k,id)
            notes.append('| '+ ' | '.join([f,x or '无',id,zh,source(k,id)])+' |')
        notes.append('')
    (base/'对应.md').write_text('\n'.join(notes),encoding='utf8')
    print('原包记录',len(rows),'方块',len(known['Block']),'物品',len(old_items),'配方资源',len(recipes))
if __name__=='__main__':
    report()
