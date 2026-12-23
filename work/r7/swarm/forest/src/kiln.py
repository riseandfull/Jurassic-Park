"""从原树种参数生成旧式炭窑模型、掉落、配方和 Java 注册表。"""
import json

# 原 EnumVanillaWoodType 和 EnumForestryWoodType。两种金合欢在新版按 acacia 和 acacia_desert 区分。
VANILLA = {'oak':'橡树','spruce':'云杉树','birch':'白桦树','jungle':'丛林树','acacia':'金合欢树','dark_oak':'深色橡树'}
FORESTRY = ('larch teak acacia_desert lime chestnut wenge baobab sequoia kapok ebony mahogany balsa '
            'willow walnut greenheart cherry mahoe poplar palm papaya pine plum maple citrus giganteum '
            'ipe padauk cocobolo zebrawood').split()
# 等级 0 为壤土。其余各为出炭数及可燃度（单件燃料时长为可燃度 × 100）。
GRADES = [(0,0),(3,18),(4,19),(4,20),(5,20),(4,21)]
def grade(wood):
    if wood in ('giganteum','sequoia'):return 1
    if wood in ('birch','spruce','lime'):return 2
    if wood in ('oak','dark_oak','jungle'):return 4
    if wood in ('chestnut','walnut'):return 5
    return 3


def pack(ctx):
    mid,classic,current,asset,original,recipe,item,tag,lang,js=(
        ctx[k] for k in ('mid','classic','current','asset','original','recipe','item','tag','lang','js'))
    assert 'forestry/arboriculture/multiblock/CharcoalPileController.class' in classic.namelist()
    names=dict(line.split('=',1) for line in classic.read('assets/forestry/lang/zh_CN.lang').decode().splitlines() if '=' in line)
    logtags=json.loads(current.read('data/minecraft/tags/items/logs.json'))['values']
    woods=[*VANILLA,*FORESTRY]
    assert len(set(woods))==35 and len(logtags)>29
    prefix='data/'+mid+'/loot_tables/blocks/'
    def model(name):
        return {'model':mid+':block/'+name}
    def blockitem(name):
        asset('models/item/'+name,{'parent':mid+':block/'+name})
    def pool(id,count=1,g=None):
        entry={'type':'minecraft:item','name':id}
        if count>1:entry['functions']=[{'function':'minecraft:set_count','count':count}]
        cond=[{'condition':'minecraft:survives_explosion'}]
        if g is not None:
            cond.append({'condition':'minecraft:block_state_property','block':mid+':pile_ash','properties':{'grade':str(g)}})
        return {'rolls':1,'entries':[entry],'conditions':cond}
    def loot(name,*pools):
        js(prefix+name+'.json',{'type':'minecraft:block','pools':pools})
    wood_model=json.loads(classic.read('assets/forestry/models/block/woodPile.json'))
    # 六类原版树使用客户端当前资源包，林业树种沿用原包树皮与心材贴图。
    for k in woods:
        key='pile_'+k
        raw=k if k!='acacia_desert' else 'acacia'
        if k in VANILLA:
            label=VANILLA[k]
            log='minecraft:'+k+'_log'
            side='minecraft:block/'+k+'_log'
            end=side+'_top'
        else:
            label=names['for.trees.woodType.'+raw]
            if k=='acacia_desert':label='沙漠金合欢树'
            log='forestry:'+k+'_log'
            assert log in logtags,log
            for texture in ('bark','heart'):
                original('blocks/wood/'+texture+'.'+raw,'block/pile/'+texture+'_'+k)
            side=mid+':block/pile/bark_'+k
            end=mid+':block/pile/heart_'+k
        lang['block.'+mid+'.'+key]=label+'原木堆'
        asset('models/block/'+key,{**wood_model,'textures':{'woodBark':side,'woodTop':end,'particle':side}})
        asset('blockstates/'+key,{'variants':{'':model(key)}})
        blockitem(key)
        loot(key,pool(mid+':'+key))
        recipe('kiln/'+key,{'type':mid+':pile','ingredients':[item(log)]*4,'result':item(mid+':'+key)})
    recipe('kiln/pile_loam',dict(type='minecraft:crafting_shapeless',
        ingredients=[tag('forge:dusts/ash')]*2+[item('minecraft:clay_ball')]*2+
                    [item('minecraft:dirt')]*3+[tag('minecraft:leaves')]*2,
        result=item(mid+':pile_loam')))
    lang['block.'+mid+'.pile_loam']='炭窑壤土'
    lang['block.'+mid+'.pile_controller']='炭窑壤土'
    lang['block.'+mid+'.pile_ash']='炭窑灰烬堆'
    loot('pile_loam',pool(mid+':pile_loam'))
    loot('pile_controller',pool(mid+':pile_loam'))
    drops=[pool('minecraft:dirt',2,0),pool('forestry:ash',2,0)]
    for g,(qty,heat) in enumerate(GRADES[1:],1):
        drops.extend([pool(mid+':kiln_charcoal_'+str(heat),qty,g),pool('forestry:ash',3,g)])
    loot('pile_ash',*drops)
    # 正式版 forge:charcoal 代表整块炭块，可以拆九件。单件绝不加入该标签。
    fuels=[]
    for heat in range(1,25):
        name='kiln_charcoal_'+str(heat)
        lang['item.'+mid+'.'+name]='窑制木炭'
        asset('models/item/'+name,{'parent':'minecraft:item/charcoal'})
        fuels.append(mid+':'+name)
    js('data/minecraft/tags/items/coals.json',{'replace':False,'values':fuels})
    # 边缘按朝向保留下半格与上方半边或四分角。与服务端模型使用相同九种截面。
    def piece(low,high):
        return {'from':low,'to':high,'faces':{f:{'texture':'#all'}for f in ('down','up','north','south','west','east')}}
    for mat in ('loam','ash'):
        original('blocks/'+mat,'block/pile/'+mat)
        variants={}
        for edge,(x,z) in enumerate(((0,0),(-1,0),(1,0),(0,-1),(0,1),(-1,-1),(1,-1),(-1,1),(1,1))):
            path='pile_'+mat+('_'+str(edge) if edge else '')
            if edge:
                parts=[piece([0,0,0],[16,8,16]),piece([8 if x<0 else 0,8,8 if z<0 else 0],
                    [8 if x>0 else 16,16,8 if z>0 else 16])]
            else:parts=[piece([0,0,0],[16,16,16])]
            asset('models/block/'+path,{'parent':'minecraft:block/block',
                                         'textures':{'particle':'#all','all':mid+':block/pile/'+mat},'elements':parts})
            variants['edge='+str(edge)]=model(path)
        asset('blockstates/pile_'+mat,{'variants':variants})
        if mat=='loam':
            blockitem('pile_loam')
            asset('blockstates/pile_controller',{'variants':variants})
    return """package jurassic.forest;
// 参数来自原版两种木材枚举，等级 0 表示壤土。
final class KilnData {
    static final String[] NAMES={%s};
    static final int[] GRADES={%s};
    static final int[] HEAT={%s};
    static final int[] COUNT={%s};
}
""" % (','.join(json.dumps(n) for n in woods),','.join(str(grade(k))for k in woods),
       ','.join(str(h)for _,h in GRADES),','.join(str(n)for n,_ in GRADES))

