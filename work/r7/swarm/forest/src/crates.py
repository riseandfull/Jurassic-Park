"""采用正式版相同的木工机装箱、拆箱格式，保留每箱九件和原版一百毫桶用水。"""
import json


def pack(ctx):
    current,asset,recipe,item,mid=(ctx[k] for k in ('current','asset','recipe','item','mid'))
    base='data/forestry/recipes/carpenter/crates/'
    def template(mode):
        return json.loads(current.read(base+mode+'/minecraft/apple.json'))

    names=['forestry:fruit_'+fruit for fruit in ('cherry','walnut','chestnut','lemon','plum','papaya','dates')]
    for name in names+['minecraft:podzol']:
        namespace,kind=name.split(':')
        box='crated_'+kind
        assert 'assets/forestry/models/item/'+box+'.json' not in current.namelist()
        assert base+'pack/'+namespace+'/'+kind+'.json' not in current.namelist()
        if namespace=='forestry':
            assert 'assets/forestry/models/item/'+kind+'.json' in current.namelist()
        asset('models/item/'+box,{'parent':'forestry:item/crate-filled','loader':mid+':crate-filled','variant':box})
        fill=template('pack')
        assert fill['time']==5 and fill['liquid']==dict(FluidName='minecraft:water',Amount=100)
        assert fill['box']==item('forestry:crate') and fill['recipe']['pattern']==['###']*3
        fill['recipe']['key']['#']=item(name)
        fill['recipe']['result']=item(mid+':'+box)
        empty=template('unpack')
        assert empty['time']==5 and 'liquid' not in empty and empty['recipe']['result']['count']==9
        empty['recipe']['ingredients']=[item(mid+':'+box)]
        empty['recipe']['result']['item']=name
        recipe('carpenter/crates/pack/'+kind,fill)
        recipe('carpenter/crates/unpack/'+kind,empty)

