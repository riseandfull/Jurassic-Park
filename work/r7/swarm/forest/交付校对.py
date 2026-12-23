"""只读检查配对快照、物品模型引用、木箱汉化和炭窑掉落。"""
from pathlib import Path
from zipfile import ZipFile
from contextlib import ExitStack
from hashlib import sha256
from collections import Counter
import argparse
import json
import re
import gzip
import os

root=Path(__file__).resolve().parent
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--version',help='默认核对 release/manifest.json 标记的最新快照')
parser.add_argument('--official',type=Path,required=True,help='测试所用的独立组件目录')
parser.add_argument('--classpath',type=Path,required=True)
args=parser.parse_args()


def read(file):
    return json.loads(file.read_text(encoding='utf-8-sig'))


def digest(path):
    return sha256(path.read_bytes()).hexdigest()


def references(data,key):
    if isinstance(data,dict):
        for k,v in data.items():
            if k==key and isinstance(v,str):yield v
            else:yield from references(v,key)
    elif isinstance(data,list):
        for v in data:yield from references(v,key)


def path_for(id,kind,ext):
    ns,path=id.split(':',1) if ':' in id else ('minecraft',id)
    return f'assets/{ns}/{kind}/{path}.{ext}'


def check_assets(bundle,available):
    count=Counter()
    missing=[]
    def check(path,source):
        if path not in available:missing.append((source,path))
    for s in bundle.namelist():
        if not s.endswith('.json'):continue
        obj=json.loads(bundle.read(s))
        if '/blockstates/' in s:
            count['方块状态']+=1
            for model in references(obj,'model'):
                check(path_for(model,'models','json'),s)
        if '/models/' in s:
            count['模型']+=1
            if 'parent' in obj:
                check(path_for(obj['parent'],'models','json'),s)
            for texture in obj.get('textures',{}).values():
                if not texture.startswith('#'):
                    count['贴图引用']+=1
                    check(path_for(texture,'textures','png'),s)
            for model in references(obj.get('overrides',[]),'model'):
                check(path_for(model,'models','json'),s)
    assert not missing,missing[:8]
    print('资源引用通过',dict(count))


def check_names(bundle,langmod):
    own=json.loads(bundle.read('assets/jurassicforest/lang/zh_cn.json'))
    forest=json.loads(langmod.read('assets/forestry/lang/zh_cn.json'))
    for key,text in own.items():
        assert re.search('[一-龥]',text),(key,text)
    for i in range(1,25):
        assert own['item.jurassicforest.kiln_charcoal_'+str(i)]=='窑制木炭'
    loads=[]
    for fruit in 'cherry walnut chestnut lemon plum papaya dates'.split():
        cargo=forest['item.forestry.fruit_'+fruit]
        assert re.search('[一-龥]',cargo)
        loads.append(forest['for.item.crated.grammar']%cargo)
    assert len(set(loads))==7 and all('箱' in name for name in loads)
    print('本组中文键',len(own),'果品箱显示',loads)


def check_drops(bundle):
    pools=json.loads(bundle.read('data/jurassicforest/loot_tables/blocks/pile_ash.json'))['pools']
    grades={}
    for pool in pools:
        assert pool['rolls']==1
        condition=next(c for c in pool['conditions']if c['condition']=='minecraft:block_state_property')
        assert condition['block']=='jurassicforest:pile_ash'
        key=int(condition['properties']['grade'])
        entry=pool['entries'][0]
        qty=entry['functions'][0]['count']
        grades.setdefault(key,Counter())[entry['name']]+=qty
    assert grades[0]==Counter({'forestry:ash':2,'minecraft:dirt':2})
    for k,(qty,degree) in enumerate([(3,18),(4,19),(4,20),(5,20),(4,21)],start=1):
        assert grades[k]==Counter({'forestry:ash':3,'jurassicforest:kiln_charcoal_'+str(degree):qty}),grades[k]
    print('六类灰堆掉落通过，混料样窑理论产量',dict(sum([grades[0]]*16+[grades[i] for i in [1,2,4,5]],Counter())))


def check_mushrooms(bundle,official,vanilla):
    addon='jurassic/forest/MushroomFarm'
    if addon+'.class' not in bundle.namelist():return
    assert b'farmShroom' in bundle.read(addon+'.class')
    assert b'field_196706_do' in bundle.read(addon+'$Mushroom.class')
    assert b'func_201696_r' in bundle.read(addon+'$Seedling.class')
    stock='forestry/farming/logic/farmables/FarmableVanillaMushroom.class'
    assert [s for s in official.namelist() if s.endswith('.class') and b'FarmableVanillaMushroom' in official.read(s)]==[stock]
    assert b'farmShroom' not in official.read('forestry/farming/ModuleFarming.class')
    lang=json.loads(bundle.read('assets/jurassicforest/lang/zh_cn.json'))
    for color,cn in [('red','红'),('brown','棕')]:
        name=color+'_mushroom'
        assert lang['block.jurassicforest.farm_'+name]=='农用'+cn+'蘑菇苗'
        model=json.loads(bundle.read('assets/jurassicforest/blockstates/farm_'+name+'.json'))
        assert model['variants']['']['model']=='minecraft:block/'+name
        for folder,layer in [('block','cross'),('item','layer0')]:
            base=json.loads(vanilla.read('assets/minecraft/models/'+folder+'/'+name+'.json'))
            assert base['textures'][layer]=='minecraft:block/'+name
            assert 'assets/minecraft/textures/block/'+name+'.png' in vanilla.namelist()
        drops=json.loads(bundle.read('data/jurassicforest/loot_tables/blocks/farm_'+name+'.json'))['pools']
        assert len(drops)==1 and drops[0]['rolls']==1 and drops[0]['entries']==[{'name':'minecraft:'+name,'type':'minecraft:item'}]
    print('正式农场缺项、蘑菇苗对应模型、两色贴图与掉落通过')


def check_jobs(bundle,official):
    path='jurassic/forest/ForestJobs.class'
    if path not in bundle.namelist():return
    lang=json.loads(bundle.read('assets/jurassicforest/lang/zh_cn.json'))
    classes={n:official.read(n) for n in official.namelist() if n.endswith('.class')}
    for module,career,site,zh in [('apiculture','beekeeper','bee_house','养蜂商'),('arboriculture','arborist','escritoire','树艺师')]:
        prefix='forestry/'+module+'/villagers/RegisterVillager'
        assert career.encode() in classes[prefix+'.class']
        assert (prefix+'$Registers').encode() in bundle.read(path) and site.encode() in bundle.read(path)
        assert b'VillagerTradesEvent' in classes[prefix+'$Events.class']
        assert b'PROFESSIONS' in classes[prefix+'$Registers.class']
        assert lang['entity.minecraft.villager.forestry.'+career]==zh
        for entity in ['villager','zombie_villager']:
            assert 'assets/forestry/textures/entity/'+entity+'/profession/'+career+'.png' in official.namelist()
        for biome in ['plains','snowy','desert','savanna','taiga']:
            template=gzip.decompress(official.read('data/forestry/structures/village/apiarist_house_'+biome+'_1.nbt'))
            assert ('forestry:'+site).encode() in template
    entry='forestry/core/registration/RegisterVillagerProfession'
    assert [n for n,data in classes.items() if entry.encode() in data]==[entry+'.class']
    print('两个职业的原厂交易处理、工作点、五种村庄小屋与四张服装通过')


def main():
    release=root/'release'
    latest=args.version or read(release/'manifest.json')['latest']
    assert re.fullmatch('[0-9a-f]{12}-[0-9a-f]{12}',latest)
    snap=release/latest
    meta=read(snap/'manifest.json')
    for fname,expected in meta['files'].items():
        assert digest(snap/fname)==expected,fname
    jars=[Path(s) for s in args.classpath.read_text(encoding='utf-8-sig').strip().split(os.pathsep)]
    forge=next(j for j in jars if j.name.endswith('-universal.jar') and j.name.startswith('forge-1.16.5-'))
    client=next(j for j in jars if j.name.endswith('-srg.jar') and j.name.startswith('client-1.16.5-'))
    extra=client.with_name(client.name.replace('-srg.jar','-extra.jar'))
    full=[snap/meta['jar'],args.official/'forestry-1.16.5-6.0.14.jar',next(args.official.glob('Gendustry*.jar')),extra,forge]
    with ExitStack() as stack:
        libs=[stack.enter_context(ZipFile(p)) for p in full]
        available=set().union(*(z.namelist()for z in libs))
        check_assets(libs[0],available)
        check_names(libs[0],libs[2])
        check_drops(libs[0])
        check_mushrooms(libs[0],libs[1],libs[3])
        check_jobs(libs[0],libs[1])
    print('归档源码、兼容包和验收代码哈希通过',latest)


if __name__=='__main__':
    main()

