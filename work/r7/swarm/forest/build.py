"""离线复建林业原功能兼容包。只读取用户旧包和官方 1.16.5，写入独立目录。"""
from pathlib import Path
import argparse, hashlib, json, os, re, subprocess, tempfile, zipfile, runpy

root=Path(__file__).resolve().parent
src=root/'src'
parser=argparse.ArgumentParser(description=__doc__)
for option in ('original','official','classpath'):
    parser.add_argument('--'+option,type=Path,required=True)
parser.add_argument('--out',type=Path,default=root/'mods')
parser.add_argument('--javac',default='javac')
args=parser.parse_args()
if args.out.resolve() in (args.original.resolve(),args.official.resolve()):
    parser.error('请指定独立的输出目录')
args.out.mkdir(exist_ok=True,parents=True)
old=args.original/'Forestry-Mod-1.10.2.jar'
new=args.official/'forestry-1.16.5-6.0.14.jar'
mid='jurassicforest'
files={}
lang={'itemGroup.jurassicforest':'林业旧版扩展'}
def js(name,obj):
    files[name]=json.dumps(obj,ensure_ascii=False,sort_keys=True,separators=(',',':')).encode()
def asset(name,obj):
    js('assets/'+mid+'/'+name+'.json',obj)
def recipe(name,obj):
    js('data/'+mid+'/recipes/'+name+'.json',obj)
def item(id):
    return {'item':id}
def tag(id):
    return {'tag':id}
def shaped(name,pattern,keys,count=1):
    recipe(name,{'type':'minecraft:crafting_shaped','pattern':pattern,'key':keys,'result':{'item':mid+':'+name,'count':count}})
def original(path,dest):
    files['assets/'+mid+'/textures/'+dest+'.png']=classic.read('assets/forestry/textures/'+path+'.png')
with zipfile.ZipFile(old) as classic, zipfile.ZipFile(new) as current:
    assert b'Implementation-Version: 6.0.14' in current.read('META-INF/MANIFEST.MF')
    for career,zh in [('beekeeper','养蜂商'),('arborist','树艺师')]:
        for kind in ('villager','zombie_villager'):
            assert 'assets/forestry/textures/entity/'+kind+'/profession/'+career+'.png' in current.namelist()
        lang['entity.minecraft.villager.forestry.'+career]=zh
    for path in ['greenhouse/PluginGreenhouse','food/PluginFood']:
        assert 'forestry/'+path+'.class' in classic.namelist()
    # 官方仅在不加载工厂模块时才启用的两项工作台配方，沿用工厂启用后的木工机配方。
    for name in ['portable_analyzer','habitat_screen']:
        assert 'data/forestry/recipes/carpenter/'+name+'.json' in current.namelist()
    for name in ['foresters_manual_honeydrop','foresters_manual_sapling','foresters_manual_butterfly']:
        entry=json.loads(current.read('data/forestry/recipes/'+name+'.json'))['recipes'][0]
        assert entry['conditions'][0]['module']=='book' and entry['recipe']['result']['item']=='forestry:foresters_manual'
        recipe(name,entry['recipe'])
    for a,b in [('items/infuser','item/infuser'),('items/liquids/glass.bottle','item/bottle'),
                ('items/liquids/glass.contents','item/contents'),('gui/infuser','gui/infuser')]:
        original(a,b)
    for name,zh in [('infuser','浸泡器'),('mead_short','短酿蜂蜜酒'),('mead_curative','解毒蜂蜜酒')]:
        lang['item.'+mid+'.'+name]=zh
        layers=['infuser'] if name=='infuser' else ['bottle','contents']
        asset('models/item/'+name,{'parent':'minecraft:item/generated','textures':{
            'layer'+str(i):mid+':item/'+path for i,path in enumerate(layers)}})
    shaped('infuser',['B','I','B'],{'B':tag('forge:ingots/bronze'),'I':tag('forge:ingots/iron')})
    # 旧版仅能从创造栏取出酒瓶。提供一条连接官方蜂蜜酒发酵线的装瓶配方。
    recipe('mead_short',{'type':'minecraft:crafting_shapeless','ingredients':[item('forestry:bucket_short_mead'),item('minecraft:glass_bottle')],
                         'result':item(mid+':mead_short')})
    # 旧 RecipeUtil.addFermenterRecipes 为每类原料各登记水、果汁和蜂蜜。
    # 取正式版对应的物品标签与发酵值，仅补资源和液体组合确实缺失的配方。
    for raw in ('sapling','cactus','wheat','potato','sugar_cane','brown_mushroom','red_mushroom'):
        isMushroom=raw.endswith('_mushroom')
        source=raw+'_juice' if isMushroom else raw
        template=json.loads(current.read('data/forestry/recipes/fermenter/'+source+'.json'))
        assert template['type']=='forestry:fermenter' and template['output']=='forestry:biomass'
        for liquid in (('water',) if isMushroom else ('juice','honey')):
            path='fermenter/'+raw+'_'+liquid
            assert 'data/forestry/recipes/'+path+'.json' not in current.namelist()
            water=liquid=='water'
            recipe(path,dict(template,modifier=1.0 if water else 1.5,
                fluidResource=dict(FluidName=('minecraft:' if water else 'forestry:')+liquid,Amount=1000 if water else 1)))
    # 按旧 Gendustry 脚本恢复林业压榨机及物品标签。当前客户端未加载 Gendustry 时自动跳过。
    with zipfile.ZipFile(args.original/'Gendustry-Mod-1.10.2.jar') as gd:
        oldRecipes=gd.read('assets/gendustry/config/recipes.cfg').decode('utf-8-sig')
        source=gd.read('assets/gendustry/config/bees_color.cfg').decode('utf-8-sig')
    oldPress=re.search(r'squeezer:\s+I:gendustry:GeneSample, (\d+) cycles => liquiddna (\d+) mb \+ (\d+)% I:gendustry:GeneSampleBlank',oldRecipes)
    assert oldPress
    time,volume,recovery=map(int,oldPress.groups())
    assert (time,volume,recovery)==(1,50,90)
    press=dict(type='forestry:squeezer',time=time,resources=[item('gendustry:gene_sample')],
               output=dict(FluidName='gendustry:liquiddna',Amount=volume),
               remnant=dict(id='gendustry:blank_sample',Count=1),chance=recovery/100)
    recipe('squeezer/reclaim_gene_sample',dict(type='forge:conditional',recipes=[dict(
        conditions=[dict(type='forge:mod_loaded',modid='gendustry')],recipe=press)]))
    colors=sorted(set(re.findall(r'^        cfg ([a-z]+) \{',source,re.MULTILINE)))
    assert len(colors)==16
    for key,material,oldName,group in [('combs','honey_comb','HoneyComb','beeComb'),('drop_honey','honey_drop','HoneyDrop','dropHoney')]:
        assert 'regOreDict: I:gendustry:'+oldName+' => '+group in oldRecipes
        path='data/forestry/tags/items/'+key+'.json'
        assert path in current.namelist()
        js(path,dict(replace=False,values=[dict(id='gendustry:'+material+'_'+c,required=False) for c in colors]))
    runpy.run_path(str(src/'greenhouse.py'))['pack'](globals())
    runpy.run_path(str(src/'backpacks.py'))['pack'](globals())
    runpy.run_path(str(src/'crates.py'))['pack'](globals())
    kiln=runpy.run_path(str(src/'kiln.py'))['pack'](globals())
    # 1.10.2 农场种下的蘑菇苗沿用原版小蘑菇模型，挖掉时只返回一株小蘑菇。
    assert 'forestry/farming/blocks/BlockMushroom.class' in classic.namelist()
    assert 'forestry/farming/logic/farmables/FarmableVanillaMushroom.class' in current.namelist()
    for color,zh in [('brown','棕'),('red','红')]:
        vanilla=color+'_mushroom'
        name='farm_'+vanilla
        lang['block.'+mid+'.'+name]='农用'+zh+'蘑菇苗'
        asset('blockstates/'+name,{'variants':{'':{'model':'minecraft:block/'+vanilla}}})
        asset('models/item/'+name,{'parent':'minecraft:item/'+vanilla})
        js('data/'+mid+'/loot_tables/blocks/'+name+'.json',{'type':'minecraft:block','pools':[{
            'rolls':1,'entries':[{'type':'minecraft:item','name':'minecraft:'+vanilla}],
            'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
    # 原 PluginLepidopterology 把交配作为动态无序合成登记，不能用固定成品覆盖亲本。
    assert 'forestry/lepidopterology/recipes/MatingRecipe.class' in classic.namelist()
    assert 'forestry/lepidopterology/recipes/MatingRecipe.class' not in current.namelist()
    recipe('butterfly_mating',{'type':mid+':butterfly_mating'})
    # 官方有空罐、两类胶囊及两种矿车，但无对应工作台产出，按旧注册表接回。
    for name,rows,material,count in (
        ('can',[' # ','# #'],tag('forge:ingots/tin'),12),
        ('capsule',['###'],item('forestry:beeswax'),4),
        ('refractory',['###'],item('forestry:refractory_wax'),4)):
        recipe(name,dict(type=mid+':vessel',pattern=rows,key={'#':material},result={'item':'forestry:'+name,'count':count}))
    for name in ('bee_house','apiary'):
        recipe('cart_'+name,dict(type='minecraft:crafting_shaped',pattern=['B','C'],
            key=dict(B=item('forestry:'+name),C=item('minecraft:minecart')),result=item('forestry:cart_'+name)))
    for value in ('1n','2n','5n','10n','20n','50n','100n'):
        # 取官方工作台面额材料，替换下排黏合剂为旧木工机的 300 mB 种子油。
        srcstamp=json.loads(current.read('data/forestry/recipes/stamp_'+value+'.json'))['recipes'][0]
        r=srcstamp['recipe']
        assert r['pattern']==['XXX','###','ZZZ'] and r['result']=={'item':'forestry:stamp_'+value,'count':9}
        r['pattern'].pop()
        r['key'].pop('Z')
        machine=dict(type='forestry:carpenter',time=10,liquid=dict(FluidName='forestry:seed_oil',Amount=300),box=[],recipe=r)
        cond=srcstamp['conditions']+[dict(type=mid+':stamp',value=value)]
        recipe('carpenter/stamp_'+value,dict(type='forge:conditional',recipes=[dict(conditions=cond,recipe=machine)]))
    empty=[item('forestry:letter_'+size+'_emptied') for size in ('empty','small','big')]
    recipe('paper_from_emptied_letters',dict(type='minecraft:crafting_shaped',pattern=['###'],key={'#':empty},result=item('minecraft:paper')))
asset('lang/zh_cn',lang)
asset('lang/en_us',lang)
js('pack.mcmeta',{'pack':{'pack_format':6,'description':'林业原包玩法兼容'}})
toml='''modLoader="javafml"
loaderVersion="[36,37)"
license="Personal compatibility build"
[[mods]]
modId="jurassicforest"
version="1.0.0"
displayName="林业旧版扩展"
authors="本地兼容移植"
credits="Forestry 团队与原作者"
description="""保留正式版林业的机器、基因和手册，接回原整合包的玩法。"""
'''
for key,versions in [('minecraft','[1.16.5]'),('forge','[36.2,37)'),('forestry','[6.0.14]')]:
    toml+=f'''[[dependencies.jurassicforest]]
modId="{key}"
mandatory=true
versionRange="{versions}"
ordering="AFTER"
side="BOTH"
'''
files['META-INF/mods.toml']=toml.encode()
cp=args.classpath.read_text('utf-8-sig').strip()+os.pathsep+str(new)
with tempfile.TemporaryDirectory(dir=root) as tmp:
    kiln_java=Path(tmp)/'KilnData.java'
    kiln_java.write_text(kiln,encoding='utf-8')
    subprocess.run([args.javac,'-encoding','UTF-8','-proc:none','-source','8','-target','8','-Xlint:-options',
                    '-classpath',cp,'-d',tmp,str(kiln_java),*map(str,sorted(src.glob('*.java')))],check=True)
    for path in Path(tmp).rglob('*.class'):
        content=path.read_bytes()
        assert int.from_bytes(content[6:8],'big')==52
        files[path.relative_to(tmp).as_posix()]=content
dest=args.out/'Jurassic-Forestry-1.16.5-1.0.0.jar'
with zipfile.ZipFile(dest,'w') as jar:
    for path,data in sorted(files.items()):
        jar.writestr(zipfile.ZipInfo(path,(2020,1,1,0,0,0)),data,compress_type=zipfile.ZIP_DEFLATED)
with zipfile.ZipFile(dest) as jar:
    assert jar.testzip() is None
print(dest.name,len(files),'项',sum(n.startswith('data/') and '/recipes/' in n for n in files),'配方',hashlib.sha256(dest.read_bytes()).hexdigest())

