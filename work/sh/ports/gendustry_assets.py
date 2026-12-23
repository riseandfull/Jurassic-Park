"""由旧版 Gendustry 自用素材生成 Forge 1.16.5 资源、配方和中文操作提示。"""
def generate(z,data,serial,model):
    items={'gene_sample':('genesample','基因样本'),'blank_sample':('genesampleblank','空白基因样本'),'labware':('labware','基因实验器皿'),'gene_template':('genetemplate','基因模板'),'genetics_processor':('geneticsprocessor','遗传处理器'),'power_module':('powermodule','电力模块')}
    items.update({'waste':('waste','实验废料'),'mutagen_tank':('mutagentank','诱变剂储罐'),'bee_receptacle':('beereceptacle','蜜蜂容器'),'climate_module':('climatemodule','气候模块'),'upgrade_frame':('upgradeframe','升级框架'),'env_processor':('envprocessor','环境处理器')})
    items.update(industrial_grafter=('grafter','工业嫁接器'),industrial_scoop=('scoop','工业捕蜂网'),pollen_kit=('pollenkit','花粉采集套件'))
    machines={
        'sampler':('基因取样机','消耗一个林业个体、空白样本和器皿，抽取一项性状'),
        'transposer':('基因转录机','复制样本或合并模板，原件保留，器皿有 20% 概率消耗'),
        'imprinter':('基因刻印机','放入林业个体、模板和器皿。人工蜂王与公主蜂有损失风险'),
        'replicator':('基因复制机','完整模板 + 1000 mB 液态 DNA + 5000 mB 蛋白液'),
        'mutatron':('基因突变机','公主蜂与雄蜂，或树苗与花粉。每次消耗 1000 mB 诱变剂'),
        'industrial_apiary':('工业蜂箱','左侧放蜂，底部七格放升级卡。右上角切换红石模式'),
        'mutagen_producer':('诱变剂生产机','红石粉、红石块、荧石粉或荧石。右侧空桶可装满取走'),
        'mutatron_adv':('高级基因突变机','点击候选个体开始，每次用一个器皿和 1000 mB 诱变剂'),
        'extractor':('DNA 提取机','林业个体和器皿。每次有 10% 概率消耗器皿'),
        'liquifier':('蛋白液化机','生猪肉、生牛肉、生鸡肉或生鳕鱼。右侧空桶可装满取走')}
    lang={'gendustry.power':'右键操作，潜行查看状态。可接 FE 或使用红石充电','gendustry.charge':'已储存 %s / %s FE','gendustry.status':'%s FE · %s','gendustry.blank_template':'与同一类林业样本合成，或使用基因转录机','gendustry.blank':'在取样机获取样本','gendustry.card':'已记录 %s 项性状','gendustry.invalid':'无法读取该模板或样本'}
    for key,tex,zh in [('import_cover','import','自动输入盖板'),('eject_cover','eject','自动输出盖板'),('error_sensor_cover','error_on','故障检测盖板')]:
        lang['item.gendustry.'+key]=zh
        data[f'assets/gendustry/textures/item/{key}.png']=z.read('assets/gendustry/textures/covers/'+tex+'.png')
        data[f'assets/gendustry/models/item/{key}.json']=serial(model('gendustry:item/'+key))
    for key,zh in [('mutagen','诱变剂'),('liquiddna','液态 DNA'),('protein','蛋白液')]:
        for tex in ('still','flowing'):
            for ext in ('.png','.png.mcmeta'):
                data[f'assets/gendustry/textures/block/{key}_{tex}{ext}']=z.read(f'assets/gendustry/textures/fluids/{key}/{tex}{ext}')
        for prefix in ('fluid.gendustry.','fluid.gendustry.flowing_','block.gendustry.'):lang[prefix+key]=zh
        lang['item.gendustry.'+key+'_bucket']=zh+'桶'
        data[f'assets/gendustry/models/item/{key}_bucket.json']=serial({'parent':'forge:item/bucket_drip','loader':'forge:bucket','fluid':'gendustry:'+key})
        data[f'assets/gendustry/models/block/{key}.json']=serial({'textures':{'particle':'gendustry:block/'+key+'_still'}})
        data[f'assets/gendustry/blockstates/{key}.json']=serial({'variants':{'':{'model':'gendustry:block/'+key}}})
        data[f'data/gendustry/tags/fluids/{key}.json']=serial({'replace':False,'values':['gendustry:'+key,'gendustry:flowing_'+key]})
    upgrades=[('prod', '增产', 'honeycomb'), ('life', '短寿', 'clock'), ('flowering', '开花', 'dandelion'), ('territory', '领地', 'compass'), ('humidifier', '加湿', 'water_bucket'), ('dryer', '除湿', 'sponge'), ('heater', '升温', 'blaze_powder'), ('cooler', '降温', 'snowball'), ('sealing', '密封', 'slime_ball'), ('light', '照明', 'glowstone'), ('sky', '模拟日照', 'daylight_detector'), ('hell', '下界', 'netherrack'), ('auto', '自动补蜂', 'hopper'), ('sieve', '花粉筛', 'string'), ('desert', '沙漠', 'sand'), ('plains', '平原', 'grass_block'), ('jungle', '丛林', 'jungle_leaves'), ('stabilizer', '稳定', 'emerald'), ('winter', '针叶林', 'spruce_log'), ('ocean', '海洋', 'kelp'), ('scrubber', '抑花', 'shears')]
    for key,zh,material in upgrades:items['upgrade_'+key]=('upgrades/'+key,'工业蜂箱升级卡 · '+zh)
    for name,(texture,title) in items.items():
        lang['item.gendustry.'+name]=title
        data[f'assets/gendustry/textures/item/{name}.png']=z.read(f'assets/gendustry/textures/items/{texture}.png')
        data[f'assets/gendustry/models/item/{name}.json']=serial(model('gendustry:item/'+name))
    for name,(title,guide) in machines.items():
        source='apiary' if name=='industrial_apiary' else name
        gui='mutagenproducer' if name=='mutagen_producer' else source
        data[f'assets/gendustry/textures/gui/{name}.png']=z.read('assets/gendustry/textures/gui/'+gui+'.png')
        lang['block.gendustry.'+name]=title
        lang['gendustry.use.'+name]=guide
        textures={}
        for face in ('top','side','bottom'):
            src=f'assets/gendustry/textures/blocks/{source}/{face}.png'
            if src not in z.namelist():
                textures[face]='minecraft:block/iron_block'
            else:
                textures[face]=f'gendustry:block/{name}_{face}'
                data[f'assets/gendustry/textures/block/{name}_{face}.png']=z.read(src)
        data[f'assets/gendustry/blockstates/{name}.json']=serial({'variants':{'':{'model':'gendustry:block/'+name}}})
        data[f'assets/gendustry/models/block/{name}.json']=serial({'parent':'minecraft:block/cube_bottom_top','textures':textures})
        data[f'assets/gendustry/models/item/{name}.json']=serial({'parent':'gendustry:block/'+name})
        data[f'data/gendustry/loot_tables/blocks/{name}.json']=serial({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'gendustry:'+name}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
    colors='black red green brown blue purple cyan silver gray pink lime yellow lightblue magenta orange white derpious'.split()
    names='黑 红 绿 棕 蓝 紫 青 浅灰 灰 粉红 黄绿 黄 浅蓝 品红 橙 白 呆萌'.split()
    lang.update({'for.genus.gendustry_color':'彩色蜂属','for.genus.gendustry_patreon':'赞助者蜂属','genus.gendustry_color':'彩色蜂属','genus.gendustry_patreon':'赞助者蜂属'})
    for key,zh in zip(colors,names):
        special=key=='derpious'
        lang['gendustry.bee.'+key]=zh+('蜂' if special else '色蜂')
        lang['gendustry.bee.about.'+key]='产出丝滑蜂巢' if special else '产出'+zh+'色蜂巢，可在离心机中取得染色蜜滴'
        if special:continue
        dye={'lightblue':'light_blue','silver':'light_gray'}.get(key,key)
        for part,cn,parent in [('honey_comb_','蜂巢','bee_combs'),('honey_drop_','蜜滴','honey_drop_honey')]:
            item=part+key
            lang['item.gendustry.'+item]=zh+'色'+cn
            data[f'assets/gendustry/models/item/{item}.json']=serial({'parent':'forestry:item/'+parent})
        drop='gendustry:honey_drop_'+key
        data[f'data/forge/tags/items/dyes/{dye}.json']=serial({'replace':False,'values':[drop]})
        data[f'data/gendustry/recipes/dye_{key}.json']=serial({'type':'minecraft:crafting_shapeless','ingredients':[{'item':drop}],'result':{'item':'minecraft:'+dye+'_dye'}})
        products=[{'chance':chance,'item':{'id':item,'Count':1}} for chance,item in [(1.0,drop),(.3,'forestry:honey_drop_honey')]]
        data[f'data/gendustry/recipes/centrifuge/{key}.json']=serial({'type':'forestry:centrifuge','time':10,'input':{'item':'gendustry:honey_comb_'+key},'products':products})
    for loc in ('zh_cn','en_us'):
        data[f'assets/gendustry/lang/{loc}.json']=serial(lang)
    def craft(name,pattern,inputs,count=1):
        keys={k:{'item':v if ':' in v else 'minecraft:'+v} for k,v in inputs.items()}
        data[f'data/gendustry/recipes/{name}.json']=serial({'type':'minecraft:crafting_shaped','pattern':pattern,'key':keys,'result':{'item':'gendustry:'+name,'count':count}})
    # 依照旧包 recipes.cfg 与 upgrades.cfg，将原版数字 ID 和林业材料改为注册名。
    def pattern(name,rows,**special):
        table=dict(A='forestry:gear_bronze',B='forestry:ingot_bronze',T='forestry:ingot_tin',D='diamond',Q='quartz',R='redstone',I='iron_ingot',S='piston',G='gold_ingot',L='glass',P='glass_pane',O='forestry:sturdy_machine',X='gendustry:upgrade_frame',Z='gendustry:genetics_processor')
        table.update(special)
        keys={k:table[k] for k in sorted(set(rows)-set('_/'))}
        craft(name,rows.replace('_',' ').split('/'),keys,16 if name=='labware' else 1)
    pattern('mutagen_tank','TPT/TPT/TPT')
    pattern('bee_receptacle','BBB/BPB/RZR',Z='light_weighted_pressure_plate')
    pattern('power_module','AGA/SRS/AGA')
    pattern('upgrade_frame','TgT/R_R/TgT',g='gold_nugget')
    pattern('climate_module','BRB/BAB/BRB')
    pattern('labware','P_P/P_P/_D_')
    pattern('genetics_processor','DQD/RYR/DQD',Y='ender_pearl')
    pattern('env_processor','DLD/LGL/DLD',L='lapis_lazuli')
    pattern('blank_sample','_T_/TRT/_T_')
    pattern('gene_template','RTR/TDT/RTR')
    pattern('import_cover','B_B/_S_/_A_')
    pattern('eject_cover','_A_/_S_/B_B')
    pattern('error_sensor_cover','BRB/RQR/BRB')
    base=dict(M='gendustry:mutagen_tank',P='gendustry:power_module',T='gendustry:bee_receptacle',H='hopper')
    for key,rows in dict(mutagen_producer='BHB/POP/AMA',extractor='AHA/ZOZ/APA',liquifier='AHA/SOS/APA',replicator='AZA/POP/AZA',transposer='ABA/ZOZ/APA',mutatron='TZB/POT/TMB',mutatron_adv='AQA/ZMZ/APA',imprinter='AZA/TOT/APA',sampler='AZA/TOD/APA',industrial_apiary='LTL/LOL/ASA').items():
        pattern(key,rows,**(dict(base,M='gendustry:mutatron') if key=='mutatron_adv' else base))
    pattern('upgrade_auto','_A_/RXR/_S_')
    pattern('upgrade_flowering','rbg/yXy/LLL',r='red_dye',b='blue_dye',g='green_dye',y='yellow_dye')
    pattern('upgrade_sky','bbb/LXL/LLL',b='blue_dye')
    pattern('upgrade_sieve','WWW/WXW/WAW',W='forestry:silk_wisp')
    pattern('upgrade_scrubber','AWA/WXW/AWA',W='forestry:silk_wisp')
    pattern('upgrade_sealing','WLW/LXL/WLW',W='forestry:beeswax')
    pattern('upgrade_light','WLW/LXL/WLW',W='glowstone_dust')
    pattern('upgrade_prod','BJB/SXS/BAB',J='forestry:royal_jelly',S='sugar')
    pattern('upgrade_life','FLF/LXL',F='fermented_spider_eye')
    pattern('upgrade_territory','I_I/_X_/I_I')
    pattern('upgrade_stabilizer','_Z_/RXR/_R_')
    for key,it in dict(dryer='sand',humidifier='sugar_cane',heater='netherrack',cooler='snowball').items():pattern('upgrade_'+key,'VVV/BXB/BLB',V=it)
    for key,it in dict(hell='blaze_powder',desert='sand',jungle='vine',plains='grass_block',winter='snow_block',ocean='water_bucket').items():pattern('upgrade_'+key,'ALA/VXV/AEA',V=it,L='gendustry:climate_module',E='gendustry:env_processor')
    pattern('industrial_grafter','_DD/_FD/P__',F='forestry:grafter',P='gendustry:power_module')
    pattern('industrial_scoop','__S/_D_/P__',S='forestry:scoop',P='gendustry:power_module')
    data['data/gendustry/recipes/pollen_kit.json']=serial({'type':'minecraft:crafting_shapeless','ingredients':[{'item':'gendustry:labware'},{'item':'minecraft:string'},{'item':'minecraft:paper'}],'result':{'item':'gendustry:pollen_kit'}})
    data['data/gendustry/recipes/gene_and_charge.json']=serial({'type':'gendustry:gene_and_charge'})
    for start,result in [('gene_sample','blank_sample'),('gene_template','gene_template')]:
        data[f'data/gendustry/recipes/erase_{start}.json']=serial({'type':'minecraft:smelting','ingredient':{'item':'gendustry:'+start},'result':'gendustry:'+result,'experience':10 if start=='gene_sample' else 0,'cookingtime':200})

