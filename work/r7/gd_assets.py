from pathlib import Path
p=Path("work/sh/ports/gendustry_assets.py")
s=p.read_text(encoding="utf-8-sig")
s=s.replace('蜜蜂基因','基因')
s=s[:s.index('    machines={')]+'''    items.update({'waste':('waste','实验废料'),'mutagen_tank':('mutagentank','诱变剂储罐'),'bee_receptacle':('beereceptacle','蜜蜂容器'),'climate_module':('climatemodule','气候模块'),'upgrade_frame':('upgradeframe','升级框架'),'env_processor':('envprocessor','环境处理器')})
    machines={
        'sampler':('基因取样机','消耗一个林业个体、空白样本和器皿，抽取一项性状'),
        'transposer':('基因转录机','复制样本或合并模板，原件保留，器皿有 20% 概率消耗'),
        'imprinter':('基因刻印机','放入林业个体、模板和器皿。人工蜂王与公主蜂有损失风险'),
        'replicator':('基因复制机','完整模板 + 1000 mB 液态 DNA + 5000 mB 蛋白液'),
        'mutatron':('基因突变机','公主蜂与雄蜂，或树苗与花粉。每次消耗 1000 mB 诱变剂'),
        'industrial_apiary':('工业蜂箱','左侧放蜂，底部七格放升级卡。红石信号暂停工作'),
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
''' + s[s.index('    upgrades='):]
s=s.replace("        lang['block.gendustry.'+name]=title","""        gui='mutagenproducer' if name=='mutagen_producer' else source
        data[f'assets/gendustry/textures/gui/{name}.png']=z.read('assets/gendustry/textures/gui/'+gui+'.png')
        lang['block.gendustry.'+name]=title""")
p.write_text(s[:s.index("    craft('labware'")],encoding='utf-8')
