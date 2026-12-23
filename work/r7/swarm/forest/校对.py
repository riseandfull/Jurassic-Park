"""只读校对林业增补记录。输入为原实例、官方组件目录、项目内编译类路径和冻结版。"""
from pathlib import Path
from hashlib import sha256
from zipfile import ZipFile
import argparse
import collections
import json
import os
import re
import subprocess
import runpy

root=Path(__file__).resolve().parent


def contents(path):
    return json.loads(path.read_text(encoding='utf-8-sig'))


def verify_files():
    base=root/'release'
    index=contents(base/'manifest.json')
    total=0
    for row in index['versions']:
        version=row['version']
        folder=base/version
        item=contents(folder/'manifest.json')
        assert {k:v for k,v in item.items() if k!='files'}==row
        assert item['jar_sha256'][:12]+'-'+item['qa_sha256'][:12]==version
        for path,digest in item['files'].items():
            assert sha256((folder/path).read_bytes()).hexdigest()==digest,(version,path)
            total+=1
        for kind in ('jar','qa'):
            assert item['files'][item[kind]]==item[kind+'_sha256']
    print(f'已逐件复核 {len(index["versions"])} 份配对快照、{total} 个归档文件。')
    latest=base/index['latest']
    return latest/contents(latest/'manifest.json')['jar']


def enums(javap,jar,classname):
    # -public 输出中只选枚举常量，忽略普通字段、数组、values 和 valueOf 方法。
    output=subprocess.check_output([javap,'-public','-classpath',str(jar),classname]).decode('ascii','ignore')
    return set(re.findall('public static final '+re.escape(classname)+r' ([\w$]+);',output))


def genetics(javap,old,new):
    for package,name,count in (('apiculture','BeeDefinition',44),('arboriculture','TreeDefinition',35),
                               ('lepidopterology','ButterflyDefinition',31),('lepidopterology','MothDefinition',4)):
        where='forestry.'+package+'.genetics.'+name
        a,b=(enums(javap,jar,where) for jar in (old,new))
        assert a==b and len(a)==count,(name,a-b,b-a,len(a))
        message=f'{name} 的 {len(a)} 个枚举名称一致。'
        if package!='lepidopterology':
            paths=[root/t/'forestry'/package/'genetics'/(name+'.java') for t in ('old','new')]
            if all(p.exists() for p in paths):
                mutations=[]
                for p in paths:
                    lines=p.read_text(encoding='utf-8').splitlines()
                    # 群系 API 在两版不同，保留后面的具体类别作比对。
                    mutations.append([re.sub(r'BiomeDictionary\.Type\.|Biome\.Category\.','',s.strip())
                                      for s in lines if '.registerMutation(' in s])
                n=len(mutations[0])
                assert mutations[0]==mutations[1] and n==({'apiculture':36,'arboriculture':35}[package]),name
                message+=f'附带反编译对照中 {n} 处突变注册参数一致。'
        print(message)


def backpacks(official,addon,runtime):
    files=set(official.namelist())
    for runtime_jar in runtime:
        with ZipFile(runtime_jar) as z:
            files.update(z.namelist())
    counts={}
    for path in addon.namelist():
        if '/tags/items/backpack/' not in path:
            continue
        accepted=json.loads(addon.read(path))
        assert accepted['replace'] is False and path in files
        assert set(accepted['values']).isdisjoint(json.loads(official.read(path))['values'])
        for entry in accepted['values']:
            namespace,key=entry.lstrip('#').split(':')
            ref=(f'data/{namespace}/tags/items/{key}.json' if entry.startswith('#')
                 else f'assets/{namespace}/models/item/{key}.json')
            assert ref in files,(path,entry)
        counts[Path(path).stem]=len(accepted['values'])
    assert counts==dict(builder=46,digger=6,forester=17,hunter=22),counts
    print('背包追加引用全部可解析，无重复或覆盖。',counts)


def crate_rules(official,addon):
    prefix='data/jurassicforest/recipes/carpenter/crates/'
    names=['fruit_'+k for k in 'cherry walnut chestnut lemon plum papaya dates'.split()]+['podzol']
    for name in names:
        unpack=json.loads(addon.read(prefix+'unpack/'+name+'.json'))
        pack=json.loads(addon.read(prefix+'pack/'+name+'.json'))
        assert pack['time']==unpack['time']==5
        assert pack['box']=={'item':'forestry:crate'}
        assert pack['liquid']==dict(FluidName='minecraft:water',Amount=100)
        assert not unpack['box'] and 'liquid' not in unpack
        item={'item':('minecraft:' if name=='podzol' else 'forestry:')+name}
        box={'item':'jurassicforest:crated_'+name}
        assert pack['recipe']['key']=={'#':item} and pack['recipe']['pattern']==['###']*3
        assert pack['recipe']['result']==box
        assert unpack['recipe']['ingredients']==[box] and unpack['recipe']['result']=={**item,'count':9}
        assert 'assets/jurassicforest/models/item/crated_'+name+'.json' in addon.namelist()
        assert 'assets/forestry/models/item/crated_'+name+'.json' not in official.namelist()
    print('七种林业果品及灰化土共八款装拆箱配方逐对校验通过。')


def kiln(official,addon):
    spec=runpy.run_path(str(root/'src/kiln.py'))
    names=[*spec['VANILLA'],*spec['FORESTRY']]
    assert len(set(names))==35
    original=root/'old/forestry/api/arboriculture'
    weights={}
    for source in ('Vanilla','Forestry'):
        p=original/('Enum'+source+'WoodType.java')
        if not p.exists():continue
        for line in p.read_text(encoding='utf-8').splitlines():
            m=re.match(r'\s*([A-Z_]+)\((?:BlockPlanks\.EnumType\.\w+, )?(\d+), (\d+)',line)
            if not m:continue
            key=m[1].lower()
            if source=='Forestry' and key=='acacia':key='acacia_desert'
            weights[key]=(int(m[2]),int(m[3]))
    files=set(addon.namelist())
    for wood in names:
        if weights:
            assert spec['GRADES'][spec['grade'](wood)]==weights[wood],wood
        key='pile_'+wood
        setting=json.loads(addon.read('data/jurassicforest/recipes/kiln/'+key+'.json'))
        assert setting['type']=='jurassicforest:pile' and setting['result']['item']=='jurassicforest:'+key
        assert len(setting['ingredients'])==4 and all(s==setting['ingredients'][0]for s in setting['ingredients'])
        obj=json.loads(addon.read('assets/jurassicforest/models/block/'+key+'.json'))
        assert len(obj['elements'])==4
        for material in obj['textures'].values():
            if material.startswith('jurassicforest:'):
                assert 'assets/jurassicforest/textures/'+material.split(':')[1]+'.png' in files
        for path in ['assets/jurassicforest/blockstates/', 'assets/jurassicforest/models/item/', 'data/jurassicforest/loot_tables/blocks/']:
            assert path+key+'.json' in files
    assert 'data/forge/tags/items/charcoal.json' not in files
    assert len(json.loads(addon.read('data/minecraft/tags/items/coals.json'))['values'])==24
    assert json.loads(official.read('data/forestry/recipes/charcoal_from_block.json'))['recipes'][0]['recipe']['result']['count']==9
    for kind in ['ash','loam','controller']:
        variants=json.loads(addon.read('assets/jurassicforest/blockstates/pile_'+kind+'.json'))['variants']
        assert len(variants)==9
        for val in variants.values():
            assert 'assets/jurassicforest/models/'+val['model'].split(':')[1]+'.json' in files
    print('35 种原木、24 档木炭、3 组壤土与灰堆外观校验通过。核实原版木材参数',len(weights),'组。')


def recipes(official,addon):
    paths={name for name in addon.namelist() if '/recipes/' in name and name.endswith('.json')}
    assert all(n.startswith('data/jurassicforest/recipes/')for n in paths)
    assert not paths.intersection(official.namelist())
    formats=collections.Counter(json.loads(addon.read(p))['type']for p in paths)
    print(f'附加包 {len(paths)} 份配方资源，未覆盖官方配方文件。',dict(formats))
    output=json.loads(official.read('data/forestry/recipes/honeyed_slice.json'))['recipes'][0]['recipe']['result']
    sand=json.loads(official.read('data/forestry/recipes/squeezer/lava_sand.json'))
    assert output.get('count',1)==1 and sand['output']==dict(FluidName='minecraft:lava',Amount=2000)
    assert sand['resources'][2]==[{'item':'minecraft:sand'},{'item':'minecraft:red_sand'}]
    print('保留官方差异。蜂蜜面包产量 1，双磷加普通沙或红沙均压出 2000 mB 熔岩。')


def fermenter(official,addon):
    values={'minecraft:saplings':250,'minecraft:cactus':50,'forge:crops/wheat':50,'forge:crops/potato':100,
            'minecraft:sugar_cane':50,'minecraft:brown_mushroom':50,'minecraft:red_mushroom':50}
    factors={'minecraft:water':1.0,'forestry:juice':1.5,'forestry:honey':1.5}
    seen={}
    for jar in [official,addon]:
        for name in jar.namelist():
            if '/recipes/fermenter/' not in name or not name.endswith('.json'):continue
            data=json.loads(jar.read(name))
            if data['output']!='forestry:biomass':continue
            raw=next(iter(data['resource'].values()))
            fluid=data['fluidResource']['FluidName']
            assert data['type']=='forestry:fermenter' and data['fermentationValue']==values[raw]
            assert data['modifier']==factors[fluid] and data['fluidResource']['Amount']>0
            assert (raw,fluid) not in seen,(raw,fluid,seen)
            seen[raw,fluid]=name
    assert len(seen)==len(values)*len(factors)==21
    assert sum(s.startswith('data/jurassicforest/') for s in seen.values())==12
    print('正式九份与补回十二份发酵配方覆盖七类原料和三种液体，各组合仅一份。')


def industry(official,addon,mods):
    wrapper=json.loads(addon.read('data/jurassicforest/recipes/squeezer/reclaim_gene_sample.json'))
    assert wrapper['type']=='forge:conditional'
    branch,=wrapper['recipes']
    assert branch['conditions']==[dict(type='forge:mod_loaded',modid='gendustry')]
    recipe=branch['recipe']
    assert recipe['resources']==[{'item':'gendustry:gene_sample'}]
    assert recipe['type']=='forestry:squeezer' and recipe['time']==1 and recipe['chance']==0.9
    assert recipe['remnant']=={'id':'gendustry:blank_sample','Count':1}
    assert recipe['output']=={'FluidName':'gendustry:liquiddna','Amount':50}
    with ZipFile(next(mods.glob('Gendustry*.jar'))) as local:
        for key,material in [('combs','honey_comb'),('drop_honey','honey_drop')]:
            path='data/forestry/tags/items/'+key+'.json'
            tag=json.loads(addon.read(path))
            ids={x['id'] for x in tag['values']}
            assert not tag['replace'] and len(tag['values'])==len(ids)==16
            assert not ids.intersection(json.loads(official.read(path))['values'])
            assert all(x['required'] is False for x in tag['values'])
            for item in ids:
                assert item.startswith('gendustry:'+material+'_')
                assert 'assets/gendustry/models/item/'+item.split(':')[1]+'.json' in local.namelist()
    print('Gendustry 基因样本压榨配方与 16 色蜂巢、蜜滴的两组可选附加标签通过。')


def main():
    ap=argparse.ArgumentParser(description=__doc__)
    ap.add_argument('--original',type=Path,required=True,help='原版 mods 目录')
    ap.add_argument('--official',type=Path,required=True,help='正式 6.0.14 所在目录')
    ap.add_argument('--classpath',type=Path,required=True,help='项目的 compilecp.txt')
    ap.add_argument('--javap',default='javap')
    args=ap.parse_args()
    old=args.original/'Forestry-Mod-1.10.2.jar'
    new=args.official/'forestry-1.16.5-6.0.14.jar'
    plugins=(args.original.parent/'config/forestry/plugins.cfg').read_text(encoding='utf-8')
    assert all('B:forestry.'+k+'=true' in plugins for k in ('apiculture','arboriculture','lepidopterology','factory',
                                                         'food','greenhouse','mail','storage'))
    latest=verify_files()
    genetics(args.javap,old,new)
    jars=[Path(j) for j in args.classpath.read_text(encoding='utf-8-sig').strip().split(os.pathsep)]
    forge=next(j for j in jars if j.name.startswith('forge-1.16.5-') and j.name.endswith('-universal.jar'))
    client=next(j for j in jars if j.name.startswith('client-1.16.5-') and j.name.endswith('-srg.jar'))
    extra=client.with_name(client.name.replace('-srg.jar','-extra.jar'))
    with ZipFile(new) as official,ZipFile(latest) as addon:
        assert addon.testzip() is None
        backpacks(official,addon,[forge,extra])
        crate_rules(official,addon)
        kiln(official,addon)
        recipes(official,addon)
        fermenter(official,addon)
        industry(official,addon,args.official)


if __name__=='__main__':
    main()

