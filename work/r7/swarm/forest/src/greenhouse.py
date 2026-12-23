"""按 Forestry 旧注册表恢复温室方块、伪装板、木工机及合成配方。"""
import json

def pack(ctx):
    mid,lang,classic,asset,original,recipe,shaped,item,tag=(
        ctx[k] for k in ('mid','lang','classic','asset','original','recipe','shaped','item','tag'))
    names=dict(plain='温室砖墙',glass='温室玻璃',gearbox='温室齿轮箱',valve='温室水阀',heater='温室加热器',
               fan='温室风扇',dryer='温室干燥器',sprinkler='温室喷头',control='温室红石控制器',
               hatch_input='温室输入口',hatch_output='温室输出口',butterfly_hatch='温室蝴蝶收集口',door='温室门')
    def model(id,data):asset('models/block/'+id,data)
    def greenhouse(id):return item(mid+':greenhouse_'+id)
    def vanilla(id):return item('minecraft:'+id)
    def forestry(id):return item('forestry:'+id)
    def tube(id):return forestry('electron_tube_'+id)
    def fixed(name,pattern,keys):shaped('greenhouse_'+name,pattern,keys)
    def manualModel(id):asset('models/item/'+id,dict(parent='minecraft:item/generated',textures=dict(layer0=mid+':item/'+id)))
    for key in ('greenhouse','greenhouse_butterfly_hatch'):original('gui/'+key,'gui/'+key)
    for key in ('shared','viewable','private'):original('gui/misc/access.'+key,'gui/access_'+key)
    original('items/greenhouse.door','item/greenhouse_door')
    original('items/camouflagedPaneling','item/camouflaged_paneling')
    manualModel('camouflaged_paneling')
    lang['item.'+mid+'.camouflaged_paneling']='伪装镶板'
    p=item(mid+':camouflaged_paneling')
    recipe('carpenter/camouflaged_paneling',dict(type='forestry:carpenter',time=50,liquid=dict(FluidName='forestry:biomass',Amount=500),box=[],
        recipe=dict(type='minecraft:crafting_shaped',pattern=[' A ','###','RPR'],key={
            '#':tag('minecraft:planks'),'A':forestry('ash'),'R':vanilla('redstone'),'P':forestry('wood_pulp')},result=p)))
    fixed('plain',['PPP','PXP','PPP'],{'P':p,'X':vanilla('bricks')})
    fixed('glass',['PPP','PXP','PPP'],{'P':p,'X':tag('forge:glass')})
    wall,glass,gear=greenhouse('plain'),greenhouse('glass'),forestry('gear_tin')
    for n,rows in [('hatch_input',['TXT','#H#']),('hatch_output',['#H#','TXT'])]:
        fixed(n,rows,{'T':tube('bronze'),'X':wall,'#':gear,'H':tag('minecraft:wooden_trapdoors')})
    fixed('control',[' X ','#T#'],{'X':wall,'#':vanilla('redstone'),'T':tube('gold')})
    fixed('gearbox',[' X ','###'],{'X':wall,'#':gear})
    fixed('valve',[' X ','#G#'],{'X':wall,'#':tag('forge:glass'),'G':gear})
    for n,metal,kind in [('heater','gold','gold'),('fan','tin','tin'),('dryer','bronze','blaze')]:
        fixed(n,['T#T','#X#','T#T'],{'X':wall,'#':tag('forge:ingots/'+metal),'T':tube(kind)})
    fixed('sprinkler',['TXT',' I ','III'],{'T':tube('lapis'),'X':glass,'I':vanilla('iron_ingot')})
    fixed('door',['GG','GG','GG'],{'G':glass})
    # 蝴蝶收集口原版已注册，但没有工作台配方，仅留创造栏。
    brick='minecraft:block/bricks'
    tint='minecraft:block/green_stained_glass'
    def old(path):return json.loads(classic.read('assets/forestry/'+path+'.json'))
    def cube(tex,offset=0):
        return {'from':[0-offset]*3,'to':[16+offset]*3,
            'faces':{d:{'uv':[0,0,16,16],'texture':'#'+tex,'cullface':d} for d in ('east','west','south','north','up','down')}}
    for n,title in names.items():
        id='greenhouse_'+n
        lang['block.'+mid+'.'+id]=title
        variants={}
        if n=='door':
            manualModel(id)
            for key,var in old('blockstates/greenhouse.door')['variants'].items():
                suffix=var['model'].split('.')[1]
                name='greenhouse_'+suffix
                originalModel=old('models/block/greenhouse.'+suffix)
                originalModel['textures']={'top':tint,'bottom':tint}
                model(name,originalModel)
                variants[key]={**var,'model':mid+':block/'+name}
        else:
            states=('off','on') if n in ('fan','heater','sprinkler') else ('',)
            for state in states:
                name=id+('_'+state if state else '')
                if n=='sprinkler':
                    base,iron=(old('models/block/greenhouse.sprinkler_'+suffix)['elements'] for suffix in ('base','iron'))
                    tex=dict(glass=tint,particle=tint,iron_base='minecraft:block/anvil')
                    model(name,{'textures':tex,'elements':base+iron if state=='off' else base})
                    if state=='on':
                        model('greenhouse_sprinkler_iron',{'textures':tex,'elements':iron})
                elif n in ('plain','glass'):
                    model(name,dict(parent='minecraft:block/cube_all',textures=dict(all=tint if n=='glass' else brick)))
                else:
                    texture=('gears' if n=='gearbox' else n)+('.'+state if state else '')
                    original('blocks/greenhouse/'+texture,'block/'+name)
                    model(name,{'textures':dict(base=brick,particle=brick,face=mid+':block/'+name),
                                'elements':[cube('base'),cube('face',.008)]})
                variants[('active='+str(state=='on').lower()) if state else '']={'model':mid+':block/'+name}
            asset('models/item/'+id,dict(parent=next(iter(variants.values()))['model']))
        asset('blockstates/'+id,{'variants':variants})
        cond=[{'condition':'minecraft:block_state_property','block':mid+':'+id,'properties':{'half':'lower'}}] if n=='door' else []
        ctx['js']('data/'+mid+'/loot_tables/blocks/'+id+'.json',dict(type='minecraft:block',pools=[{
            'rolls':1,'entries':[{'type':'minecraft:item','name':mid+':'+id,'conditions':cond}],
            'conditions':[{'condition':'minecraft:survives_explosion'}]}]))

