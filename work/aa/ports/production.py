"""按原 r59 的方块、物品、食物与粉碎配方转为 1.16 数据包。"""
def install(r):
    s,u=r.shaped,r.mixed
    cob,wood,plank="#cobblestone","#minecraft:logs","#minecraft:planks"
    frame,box,end="iron_casing","wood_casing","ender_casing"
    coil,adv,q="basic_coil","advanced_coil","black_quartz"
    red,iron,void,blue,diamond="restonia_crystal","enori_crystal","void_crystal","palis_crystal","diamatine_crystal"
    def emp(x):return "empowered_"+x
    for id,zh,texture,core,n in [("charcoal_block","木炭块","charcoal",".charcoal",9),("ender_pearl_block","末影珍珠块","enderpearl",".ender_pearl",4)]:
        r.block(id,zh,{"parent":"minecraft:block/cube_all","textures":{"all":"actuallyadditions:blocks_old/block_misc_"+texture}})
        s(id,"XXX/XXX/XXX" if n==9 else "XX/XX",X=core)
        u(core,id,n=n,key="unpack_"+id)
    s("black_quartz_block","QQ/QQ",Q=q)
    # r59 允许煤炭和下界石英直接合成，柱块用两颗石英，錾制块用两块整石英。
    u(q,".coal",".quartz")
    s("black_quartz_pillar_block","Q/Q",Q=q)
    s("chiseled_black_quartz_block","Q/Q",Q="black_quartz_block",n=2)
    # 开发分支普通款误用柱块且所有变体仅产出一件，导致同形配方冲突。
    for kind in ("black_quartz","black_quartz_pillar","chiseled_black_quartz","ethetic_green","ethetic_white","black_quartz_brick","smooth_black_quartz"):
        for suffix,shape in (("slab","QQQ"),("wall","QQQ/QQQ"),("stairs" if kind.startswith("ethetic") else "stair","Q  /QQ /QQQ")):
            s(kind+"_"+suffix,shape,n=6,Q=kind+"_block")
    s("black_quartz_brick_block","QQ/QQ",Q="black_quartz_block",n=4)
    r.furnace("black_quartz_block","smooth_black_quartz_block")
    r.furnace("black_quartz_ore",q,1.0,True)
    r.tag("forge/tags/items/gems/black_quartz",q)
    r.tag("forge/tags/items/ores/black_quartz","black_quartz_ore")
    r.tag("forge/tags/blocks/ores/black_quartz","black_quartz_ore")
    s("coal_generator","CRC/CBC/CRC",C=cob,B=frame,R=".coal")
    s("oil_generator","CRC/CBC/CRC",C=cob,R=frame,B="canola")
    s("canola_press","CHC/CDC/CRC",C=cob,H=iron,R=adv,D="canola")
    s("fermenting_barrel","CHC/CDC/CRC",C=wood,H=iron,R=box,D="canola")
    s("leaf_generator","IEI/GLG/ICI",I=iron,G=emp(red),E=frame,L="#minecraft:leaves",C=adv)
    s("heat_collector","BRB/CDC/BQB",B=".iron_bars",R=".repeater",C=adv,D=iron,Q=frame)
    s("bio_reactor","GIG/ACA/GIG",I=frame,C=emp(void),A=adv,G="#minecraft:saplings")
    s("crusher","MFC/DQD/CFM",M=red,C=cob,D=coil,Q=frame,F=".flint")
    s("crusher_double","CDC/RFR/CDC",C=cob,D=adv,R="crusher",F=frame)
    s("powered_furnace","PDC/RFR/CDP",C=cob,D=coil,R=".furnace",F=frame,P=iron)
    s("feeder","WCW/DHD/WCW",W=plank,D=coil,C=".golden_carrot",H=box)
    s("coffee_machine"," C / S /AMA",M=void,C="coffee_beans",S=frame,A=coil)
    s("energizer","I I/CAC/I I",I=red,C=adv,A=frame)
    s("enervator"," I /CAC/ I ",I=red,C=adv,A=frame)
    s("lava_factory_controller","SCS/ISI/LLL",C=frame,S=adv,I=emp(iron)+"_block",L=".lava_bucket")
    s("lava_factory_casing","ICI",n=32,C=frame,I=iron+"_block")
    s("ranged_collector"," A /EHE/ C ",E=".ender_pearl",H=".hopper",C=frame,A=void)
    s("long_range_breaker","BBB/ C ",C=void,B="breaker")
    s("xp_solidifier","XXX/DCD/XXX",X="solidified_experience",D=emp(diamond)+"_block",C=adv)
    s("phantom_booster","RDR/DCD/RDR",R=red,D=diamond,C=end)
    s("phantom_itemface"," C /EBE/ S ",E=emp(diamond),C=".chest",S=adv,B="ender_pearl_block")
    s("player_interface","BCB/EBE/BSB",E=emp(diamond),C=".wither_skeleton_skull",S=adv,B=end)
    for id,core in (("placer",blue),("breaker",void)):
        s(id,"CCC/CRP/CCC",C=cob,R=coil,P=core)
        u("phantom_"+id,id,"phantom_itemface")
        s("fluid_"+("placer" if id=="placer" else "collector"),"RFR",R=".bucket",F=id)
    s("phantom_energyface"," R /RFR/ R ",R=emp(red),F="phantom_itemface")
    s("phantom_redstoneface","SRS/RFR/SRS",R=emp(red),S=".redstone",F="phantom_itemface")
    s("phantom_liquiface","RFR",R=".bucket",F="phantom_itemface")
    s("dropper","CBC/CDR/CBC",B=blue,C=cob,D=".dropper",R=adv)
    s("greenhouse_glass","GSG/SDS/GSG",n=3,G="#glass",D=emp(blue)+"_block",S="#minecraft:saplings")
    s("firework_box","GGG/SSS/CCC",G=".gunpowder",S="#rods/wooden",C=iron)
    s("laser_relay","OBO/RCR/OBO",n=2,B=".redstone_block",O="#obsidian",R=red,C=adv)
    s("laser_relay_advanced"," I /XRX/ I ",I=emp(iron),R="laser_relay",X=red)
    u("laser_relay_item_advanced","laser_relay_item",adv,q,red)
    s("teleport_staff"," FE/ S /SB ",F=emp(diamond),E="ender_pearl_block",S=end,B="single_battery")
    s("drill_core","ICI/CRC/ICI",I=iron+"_block",C=coil,R=red)
    s("drill_upgrade_silk_touch","DSD/SCS/DSD",D="empowered_emeradic_crystal",S=diamond,C=adv)
    s("wings_of_the_bats","WNW/WDW/WNW",W="bats_wing",N=emp(diamond)+"_block",D="ender_star")
    u("laser_relay_item","laser_relay",adv)
    colors="white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split()
    for color in colors:
        s("lamp_"+color,"GCG/DQD/GCG",n=6,C=blue,G=".glowstone",D="#dyes/"+color,Q=q)
    s("lamp_controller","XXX/XLX/XXX",n=4,X=red,L=["lamp_"+color for color in colors])
    # r59 煤炭发电量为每刻 30。保留开发版数据包可覆盖的燃料体系。
    for id in ["coal","charcoal","coal-block","lava","stick","tiny-coal"]:
        k="solid_fuel/"+id
        fuel=r.read(r.data+"recipes/"+k)
        fuel["total_energy"]=int(fuel["burn_time"])*30
        r.recipe(k,fuel)
    for id,t in [("tiny_charcoal",200),("charcoal_block",16000),("crushed_coal",1200)]:
        r.recipe("solid_fuel/"+id,{"type":"actuallyadditions:solid_fuel","item":{"item":"actuallyadditions:"+id},"total_energy":30*t,"burn_time":t})
    # 同一资源同时供 JEI、配方管理器和机器调用，铁矿另有 20% 副产金粉。
    for id,zh in zip("iron gold diamond emerald lapis quartz coal black_quartz".split(),"铁 金 钻石 绿宝石 青金石 石英 煤 黑石英".split()):
        dust="crushed_"+id
        r.item(dust,zh+"粉")
        r.tag("forge/tags/items/dusts/"+id,dust)
        r.tag("forge/tags/items/dusts",dust)
        core=q if id==q else "."+{"iron":"iron_ingot","gold":"gold_ingot","lapis":"lapis_lazuli"}.get(id,id)
        r.crush(core,dust)
        r.furnace(dust,core,1.0,id in ("iron","gold"))
        if id in ("iron","gold","emerald","diamond",q):
            r.crush("black_quartz_ore" if id==q else "."+id+"_ore",dust,2,"crushed_gold" if id=="iron" else None,0.2)
        if id in ("iron","gold","diamond"):r.crush("."+("golden" if id=="gold" else id)+"_horse_armor",dust,8)
    for name,dst,n in [
        ("redstone_ore","redstone",10),("lapis_ore","lapis_lazuli",12),("coal_ore","coal",3),
        ("coal_block","coal",9),("nether_quartz_ore","quartz",3),("cobblestone","sand",1),("stone","cobblestone",1),
        ("sugar_cane","sugar",3),("netherrack","nether_brick",1),("glowstone","glowstone_dust",4)]:
        r.crush("."+name,"."+dst,n)
    r.crush(".gravel",".flint",1,".flint",0.5)
    r.crush("rice",".sugar",2)
    for flower,color in zip("dandelion poppy blue_orchid allium azure_bluet red_tulip orange_tulip white_tulip pink_tulip oxeye_daisy sunflower lilac rose_bush peony".split(),"yellow red light_blue magenta light_gray red orange light_gray pink light_gray yellow magenta red pink".split()):
        r.crush("."+flower,"."+color+"_dye",4 if flower in ("sunflower","lilac","rose_bush","peony") else 3)
    for name,zh,texture,drops in [
        ("wild_canola","野生油菜","canola_stage_4",[("canola",1),("canola_seeds",2)]),
        ("wild_coffee","野生咖啡","coffee_stage_6",[("coffee_beans",3)]),
        ("wild_flax","野生亚麻","flax_stage_6",[(".string",1),("flax_seeds",2)]),
        ("wild_rice","野生水稻","rice_stage_6",[("rice",1),("rice_seeds",2)]),
        ("black_lotus","黑莲花","black_lotus",[("black_lotus",1)])]:
        r.block(name,zh,{"parent":"minecraft:block/cross","textures":{"cross":"actuallyadditions:block/"+texture}},drop=False)
        r.loot(name,drops)
    u(".black_dye","black_lotus",n=2,key="black_dye")
    r.crush("black_lotus",".black_dye",3)
    u("dough",".wheat",".wheat",n=2)
    # 三粒米斜排专用于造纸，保留其他摆法的无序面团配方。
    r.recipe("rice_dough",{"type":"actuallyadditions:rice_dough","ingredients":[{"item":"actuallyadditions:rice"}]*3,
                           "result":{"item":"actuallyadditions:rice_dough","count":2}})
    s(".paper","R  / R /  R",n=3,key="rice_paper",R="rice")
    for id,center in (("rice_slime",".water_bucket"),("rice_slime_potion",".potion")):
        s("rice_slimeball"," R /RBR/ R ",n=4,key=id,R="rice_dough",B=center)
    s("paper_cone","P P/ P ",P=".paper")
    r.item("knife_blade","刀刃","items_old/item_misc_knife_blade")
    r.item("knife_handle","刀柄","items_old/item_misc_knife_handle")
    r.item("knife","菜刀")
    u("knife_handle","#rods/wooden",".leather")
    s("knife_blade","K/K/F",K="#ingots/iron",F=".flint")
    u("knife","knife_blade","knife_handle")
    r.furnace("rice_dough","rice_bread")
    r.furnace("dough","baguette")
    for food,zh in zip("cheese pumpkin_stew carrot_juice fish_n_chips french_fries french_fry spaghetti noodle chocolate_cake chocolate toast submarine_sandwich big_cookie hamburger pizza baguette rice_bread doughnut chocolate_toast bacon".split(),
                         "奶酪 南瓜汤 胡萝卜汁 炸鱼薯条 一筒薯条 薯条 意大利面 面条 巧克力蛋糕 巧克力 吐司 潜艇三明治 大曲奇 汉堡 披萨 法棍 米面包 甜甜圈 巧克力吐司 培根".split()):
        r.item(food,zh,"item/food_"+("toast_o_chocolate" if food=="chocolate_toast" else food))
    u("cheese",".milk_bucket")
    u("toast",".bread",n=2)
    u("chocolate_toast","toast","chocolate")
    u("bacon","knife",".cooked_porkchop",n=3)
    u("french_fry",".baked_potato","knife",n=2)
    u("carrot_juice",".glass_bottle",".carrot","knife")
    u("noodle",".wheat","knife")
    s("pumpkin_stew","P/B",P=".pumpkin",B=".bowl")
    s("spaghetti","NNN/ B ",N="noodle",B=".bowl")
    s("french_fries","FFF/ P ",F="french_fry",P="paper_cone")
    s("fish_n_chips","FIF/ P ",F="french_fry",P="paper_cone",I=[".cooked_cod",".cooked_salmon"])
    s("hamburger","KT/CB/ T",T="toast",C="cheese",K="knife",B=".cooked_beef")
    s("pizza","HKH/MCF/ D ",D="dough",M=".brown_mushroom",C=".carrot",F=[".cooked_cod",".cooked_salmon"],K="knife",H="cheese")
    s("big_cookie","DCD/CDC/DCD",D="dough",C=".cocoa_beans")
    s("submarine_sandwich","KCP/FB /PCP",P=".paper",C="cheese",F=".cooked_beef",B="baguette",K="knife")
    s("chocolate","C C/CMC/C C",n=3,C=".cocoa_beans",M=".milk_bucket")
    s("chocolate_cake","MMM/CCC/EDS",M=".milk_bucket",E=".egg",D="dough",S=".sugar",C=".cocoa_beans")
    s("doughnut","DSD/S S/DSD",n=4,D="dough",S=".sugar")
