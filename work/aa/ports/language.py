"""将分支随附的旧中文键名映射到 1.16 的方块、物品、容器及提示键。"""
import re
def install(r):
    root=r.src/"main/resources"/r.assets/"lang"
    en=r.read(r.assets+"lang/en_us")
    old=dict(line.split("=",1) for line in (root/"zh_CN.lang").read_text("utf8").splitlines() if "=" in line and not line.startswith("#"))
    def norm(k):
        k=k.replace("tile.","block.").replace("actuallyadditions.","").removesuffix(".name")
        k=re.sub(r"^(item|block)\.(?:item_|block_)(?:misc_)?",r"\1.",k)
        return re.sub("[^a-zA-Z0-9]","",k).lower()
    mapped={norm(k):v for k,v in old.items()}
    zh=r.language["zh_cn"]
    for k,v in en.items():
        val=old.get(k,mapped.get(norm(k)))
        if val and re.findall(r"%(?:\d+\$)?[dsf]",v)==re.findall(r"%(?:\d+\$)?[dsf]",val):
            zh.setdefault(k,val)
    def group(prefix,values):
        for k,v in values.items():zh[prefix+".actuallyadditions."+k]=v
    zh["itemGroup.actuallyadditions"]="实用拓展"
    qu={ "black_quartz":"焦黑石英","chiseled_black_quartz":"錾制焦黑石英","black_quartz_pillar":"焦黑石英柱","smooth_black_quartz":"平滑焦黑石英","black_quartz_brick":"焦黑石英砖","ethetic_green":"翠绿装饰","ethetic_white":"纯白装饰" }
    for core,cn in qu.items():
        for suffix,tail in [("block","块"),("stairs","楼梯"),("stair","楼梯"),("slab","台阶"),("wall","墙")]:
            group("block",{core+"_"+suffix:cn+tail})
    machines={"crusher":"磨粉机","crusher_double":"双仓磨粉机","powered_furnace":"双仓电炉","phantom_itemface":"幻灵接口","vertical_digger":"垂直采矿机","bio_reactor":"生物反应堆","coal_generator":"燃煤发电机","atomic_reconstructor":"原子再构机","canola_press":"油菜压榨机","fermenting_barrel":"发酵桶","oil_generator":"原油发电机","coffee_machine":"咖啡机","empowerer":"充能台","lamp_controller":"彩灯控制器","laser_relay_item_advanced":"高级物品激光中继器","long_range_breaker":"远程破坏机","item_interface":"物品接口","hopping_item_interface":"漏斗式物品接口"}
    for t in ["container","block"]:group(t,machines)
    group("container",{"coalGenerator":"燃煤发电机","oilGenerator":"原油发电机","coffeeMachine":"咖啡机","bioReactor":"生物反应堆","giantChest":"小型储物箱","giantChestMedium":"中型储物箱","giantChestLarge":"大型储物箱"})
    group("block",{"black_quartz_ore":"焦黑石英矿","wood_casing":"木制外壳","iron_casing":"铁制外壳","ender_casing":"末影外壳","lava_factory_casing":"熔岩工厂外壳","greenhouse_glass":"温室玻璃","item_repairer":"物品修复机"})
    for metal,cn in zip("wooden stone iron gold diamond netherite".split(),"木 石 铁 金 钻石 下界合金".split()):group("item",{metal+"_aiot":cn+"多功能工具"})
    for kind,cn in zip("single double triple quadruple quintuple".split(),"一二三四五"):group("item",{kind+"_battery":cn+"阶电池"})
    for key,cn in zip("restonia enori palis diamantine diamatine void emeradic".split(),"红石水晶 铁晶 青金石水晶 钻石水晶 钻石水晶 煤晶 绿宝石水晶".split()):
        for pre,zhpre in [("",""),("empowered_","充能")]:
            k=pre+key+"_crystal"
            group("item",{k:zhpre+cn,k+"_shard":zhpre+cn+"碎片"})
            group("block",{k+"_block":zhpre+cn+"块",k+"_cluster":zhpre+cn+"簇"})
    for key,cn in zip("white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split(),"白 橙 品红 淡蓝 黄 黄绿 粉红 灰 淡灰 青 紫 蓝 棕 绿 红 黑".split()):
        group("block",{"lamp_"+key:cn+"色灯"})
        group("item",{"drill_"+key:cn+"色手钻"})
    for key,cn in zip("canola_oil refined_canola_oil crystallized_oil empowered_oil".split(),"菜籽油 精制菜籽油 晶化油 充能油".split()):
        group("block",{key:cn});group("fluid",{key:cn});group("item",{key+"_bucket":cn+"桶"})
    group("item",{"rice":"稻米","rice_dough":"米面团","rice_seeds":"水稻种子","tiny_coal":"小块煤炭","tiny_charcoal":"小块木炭","rice_slimeball":"米制黏液球","ring_of_growth":"生长指环","ring_of_magnetizing":"磁力指环","bats_wing":"蝙蝠翅膀","empty_cup":"空咖啡杯","coffee_cup":"咖啡","coffee_seeds":"咖啡种子","coffee_beans":"咖啡豆","canola_seeds":"油菜种子","canola":"油菜","dough":"面团","paper_cone":"纸筒","black_quartz":"焦黑石英","ring":"指环","ring.storage":"储存烈焰粉","teleport_staff":"传送法杖","advanced_leaf_blower":"高级吹叶机","basic_coil":"基础线圈","advanced_coil":"高级线圈","flax_seeds":"亚麻种子","drill_core":"手钻核心","lens":"透镜","lens_of_color":"色彩透镜","lens_of_detonation":"爆破透镜","lens_of_certain_death":"致死透镜","lens_of_disenchanting":"祛魔透镜","ender_star":"末影之星","spawner_shard":"刷怪笼碎片","biomass":"生物质","biocoal":"生物煤","travelers_sack":"旅行袋","void_sack":"虚空袋","crystallized_canola_seed":"晶化油菜种子","empowered_canola_seed":"充能油菜种子","lens_of_the_miner":"采矿透镜","lens_of_the_killer":"杀戮透镜","handheld_filler":"手持填充器","engineers_goggles":"工程师护目镜","engineers_goggles_advanced":"高级工程师护目镜","booklet":"实用拓展手册","crushed_black_quartz":"焦黑石英粉"})
    group("misc",{"energy_tick":"CF/刻","energy":"CF","energy_name":"水晶能量","power_long":"%s/%s 水晶能量","power_single":"%s 水晶能量","power_single_short":"%s CF","power_double":"%s / %s 水晶能量","power_double_short":"%s / %s CF","power_name_long":"水晶能量","power_name_short":"CF"})
    group("info",{"gui.coffee_amount":"%d/%d 咖啡粉","gui.ok":"开始","gui.the":"该","gui.coffee":"咖啡"})
    group("tooltip",{"item_booklet.desc":"查阅物品与机器的实际配方。","item_booklet.sub.1":"右键打开，滚轮翻页。","item_booklet.sub.2":"搜索中文名或英文注册名。","item_booklet.sub.3":"点击材料可追溯来源。","item_booklet.sub.4":"潜行右键机器可直达对应条目。"})
    group("tooltip",{"clearStorage.desc":"潜行右击空气，或单独放入合成格清除记录。","laser.cantConnect.desc":"无法连接。请检查中继器类型、所在维度、端点距离和已有连线。","laser.stored.desc":"已记录第一个中继器。","laser.connected.desc":"已更新中继器连线。"})
    group("info",{"laserRelay.mode.inputOnly":"仅输入网络","laserRelay.mode.outputOnly":"仅输出至机器","laserRelay.mode.both":"双向","laserRelay.energy.extra":"能量方向","laserRelay.fluid.extra":"流体方向","laserRelay.energy.display":"右击切换方向","laserRelay.item.display.1":"右击提高优先级","laserRelay.item.display.2":"潜行右击降低优先级","laserRelay.mode.noCompasss":"手持%s调节"})
    group("achievement",{"getCrystalsMilestone.desc":"累计拾取基础水晶或水晶块 200 次","openBookletMilestone.desc":"累计打开手册 50 次","makeCrystal.desc":"拾取一枚基础水晶或一块基础水晶块","pickUpCoffee.desc":"拾取咖啡豆"})
    missing=[k for k in en if k not in zh and k.split(".")[0] in ("item","block","info","container","tooltip","misc")]
    if missing:print("AA 待核对文本",len(missing),", ".join(missing[:8]))
