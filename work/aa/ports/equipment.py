def install(r):
    r.patch("items/ItemWaterRemovalRing",("super(800000, 1000);","super(1000000, 5000);"),("int energyUse = 150;","int energyUse = 350;"),("Block block = world.getBlockState(pos).getBlock();","if (!world.hasChunkAt(pos) || !world.mayInteract((PlayerEntity)player, pos)) continue;\n                        Block block = world.getBlockState(pos).getBlock();"))
    r.patch("items/ItemWingsOfTheBats",("return true;\n    }\n\n    @Override\n    public double getDurabilityForDisplay", "return false;\n    }\n\n    @Override\n    public double getDurabilityForDisplay"))
    r.item("ring_of_liquid_banning","禁液指环","items_old/item_water_removal_ring")
    r.item("spawner_shard","刷怪笼碎片","items_old/item_misc_spawner_shard")
    r.item("spawner_changer","刷怪笼转换器","items_old/item_spawner_changer")
    r.shaped("spawner_changer","MSM/SDS/MSM",M=".magma_cream",S="spawner_shard",D="empowered_diamatine_crystal_block")
    r.mixed("spawner_changer","spawner_changer",key="clear_spawner_changer")
    r.shaped("ring_of_liquid_banning","BIB/IOI/BIB",B=".water_bucket",I="empowered_diamatine_crystal",O="ring")
    r.shaped("ring","IGI/GDG/IGI",I="#ingots/iron",G="#ingots/gold",D="#dusts/glowstone")
    r.mixed("ender_star",".nether_star",".dragon_breath","black_quartz",".prismarine_shard")
    for id,zh,material in zip("speed haste strength jump_boost regeneration resistance fire_resistance water_breathing invisibility night_vision".split(),
                  "迅捷 急迫 力量 跳跃提升 生命恢复 抗性提升 防火 水下呼吸 隐身 夜视".split(),
                  "sugar repeater blaze_powder piston ghast_tear slime_ball magma_cream pufferfish fermented_spider_eye golden_carrot".split()):
        base="ring_of_"+id
        r.item(base,zh+"指环"); r.item("advanced_"+base,"高级"+zh+"指环")
        r.mixed(base,*(["."+material]*4),"diamatine_crystal_block",".nether_wart",".potion","ring")
        r.mixed("advanced_"+base,base,"ender_star")
