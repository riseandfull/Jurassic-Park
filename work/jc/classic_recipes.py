"""按本机原包 RecipeHandler 和 1.10.2 的物品映射保存原配方，兼容前版已开放的配方。"""
def generate(put, species):
    def identifier(k):
        if k.startswith('@'):return 'jurassicraft:'+k[1:]
        return k if ':' in k else 'minecraft:'+k
    def ingredient(k):
        if isinstance(k,list):return [ingredient(entry) for entry in k]
        if k.startswith('#'):return {'tag':identifier(k[1:])}
        return {'item':identifier(k)}
    def add(name,output,count,content):
        content['result']={'item':identifier(output),'count':count}
        put('data/jurassicraft/recipes/original/'+name+'.json',content)
    def shaped(key,rows,count=1,**items):
        add(key,('@'+key if not key.startswith('mossy_') else key),count,{
            'type':'minecraft:crafting_shaped','pattern':rows.split('/'),
            'key':{k:ingredient(v) for k,v in items.items()}})
    def mix(key,count,parts):
        add(key,'@'+key,count,{'type':'minecraft:crafting_shapeless','ingredients':[ingredient(k) for k in parts]})

    shaped('iron_rod','ISI/ISI/ISI',4,I='iron_ingot',S='stick')
    shaped('iron_blades','I I/ S /I I',I='iron_ingot',S='stick')
    shaped('gypsum_stone','GGG/GGG/GGG',G='@gypsum_powder')
    shaped('reinforced_bricks','PPP/PWP/PPP',8,P='stone_bricks',W='iron_ingot')
    shaped('empty_test_tube','G/G',8,G='glass')
    shaped('empty_syringe',' I / T /III',I='#forge:nuggets/iron',T='@empty_test_tube')
    # 1.10.2 的 POTIONITEM 元数据 0 为水瓶。限定 NBT，避免吞掉玩家存下的药水。
    put('data/jurassicraft/recipes/original/dna_base_material.json',{
        'type':'minecraft:smelting','ingredient':{'type':'forge:nbt','item':'minecraft:potion','nbt':'{Potion:"minecraft:water"}'},
        'result':'jurassicraft:dna_base_material','experience':1.0,'cookingtime':200})
    shaped('dna_extractor','III/SAP/HII',I='iron_ingot',S='@computer_screen',A='@dna_analyzer',P='glass_pane',H='@hard_drive')
    # 旧包 2.0.2 的测序仪与 DNA 合成仪使用相同基础部件。
    shaped('embryonic_machine','npb/ngb/iib',n='#forge:nuggets/iron',p='piston',b=['stone_button','#wooden_buttons'],g='glowstone_dust',i='iron_ingot')
    shaped('embryo_calcification_machine','iBK/RCR/RIR',i='iron_ingot',B='bowl',K='@keyboard',R='@iron_rod',C='@basic_circuit',I='iron_block')
    shaped('incubator','GIG/RRR/IKI',G='glass',I='iron_ingot',R='comparator',K='@keyboard')
    mix('basic_circuit',2,['#forge:nuggets/iron']*4+['gold_nugget']*4+['redstone'])
    mix('advanced_circuit',1,['@basic_circuit']*2+['#forge:nuggets/iron','gold_nugget','redstone'])
    for output,kind in [('mossy_cobblestone','cobblestone'),('mossy_stone_bricks','stone_bricks')]:
        shaped(output,'MCM/CMC/MCM',4,M='@moss',C=kind)
    shaped('computer_screen','IGI/RPB/CQI',I='iron_ingot',G='green_dye',R='red_dye',P='glass_pane',B='lapis_lazuli',C='@basic_circuit',Q='quartz')
    shaped('keyboard','bbb/bbb/psc',b='stone_button',p='stone_pressure_plate',s='smooth_stone_slab',c='@basic_circuit')
    shaped('car_engine_system','BIL/cRC/BpP',B='iron_bars',I='iron_ingot',L='lever',c='comparator',R='repeater',C='cauldron',p='stone_pressure_plate',P='piston')
    shaped('car_tire','ISI/SPS/ISI',2,I='ink_sac',S='slime_ball',P='piston')
    shaped('field_guide','WBW/PPP/WBW',W='light_blue_wool',B='bone',P='paper')
    shaped('clear_glass','GGG/GIG/GGG',8,G='glass',I='iron_ingot')
    meats=['cooked_'+m for m in ['beef','chicken','cod','salmon','mutton','porkchop','rabbit']]+['@'+k+'_steak' for k in species]
    mix('growth_serum',1,['golden_carrot','@empty_syringe','water_bucket',meats])

