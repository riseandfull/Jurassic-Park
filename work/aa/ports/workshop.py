"""补上 r59 的堆肥、渔网、太阳能和物品修复设备。"""
def install(r):
    # 1.16 的发射器按注册物品而非物品父类查找行为。手持肥料能催熟并不代表自动施肥已接入。
    r.patch("ActuallyAdditions",("            CraftingHelper.register(BoolConfigCondition.Serializer.INSTANCE);",
        """            CraftingHelper.register(BoolConfigCondition.Serializer.INSTANCE);
            de.ellpeck.actuallyadditions.mod.jurassic.Workshop.dispensers();"""))
    r.patch("ActuallyAdditionsClient",("ScreenManager.register(ActuallyContainers.BAG_CONTAINER", "ScreenManager.register(de.ellpeck.actuallyadditions.mod.jurassic.Workshop.MENU.get(), de.ellpeck.actuallyadditions.mod.jurassic.RepairScreen::new);\n        ScreenManager.register(ActuallyContainers.BAG_CONTAINER"))
    for id,zh,old in [("solar_panel","太阳能板","furnace_solar"),("fishing_net","渔网","fishing_net"),("compost","堆肥箱","compost")]:
        model=r.read(r.assets+"models_old/block/block_"+old)
        for k,texture in model["textures"].items():
            texture=texture.replace("actuallyadditions:blocks/models/","actuallyadditions:blocks_old/models/")
            texture=texture.replace("blocks/planks_oak","minecraft:block/oak_planks").replace("blocks/iron_block","minecraft:block/iron_block")
            model["textures"][k]=texture
        r.block(id,zh,model)
    tex="actuallyadditions:blocks_old/block_item_repairer"
    r.block("item_repairer","物品修复机",{"parent":"minecraft:block/cube_bottom_top","textures":{"top":tex+"_top","bottom":tex+"_bottom","side":tex}})
    r.shaped("solar_panel","IQI/CDC/IBI",I="empowered_enori_crystal",Q="iron_casing",C="advanced_coil",D="diamatine_crystal",B=".iron_bars")
    r.shaped("fishing_net","SSS/SDS/SSS",S=".string",D="empowered_emeradic_crystal")
    r.shaped("compost","W W/W W/WCW",W="#minecraft:planks",C="wood_casing")
    r.shaped("item_repairer","DID/OCO/DID",D="empowered_diamatine_crystal_block",I="empowered_enori_crystal",O="basic_coil",C="ender_casing")
    for id,name in [("biomass","生物质"),("biocoal","生物煤"),("mashed_food","食物泥")]:
        r.item(id,name,"items_old/item_misc_"+id)
    r.item("fertilizer","肥料","items_old/item_fertilizer")
    r.furnace("biomass","biocoal")
    r.recipe("mashed_food",{"type":"actuallyadditions:mashed_food"})
    r.recipe("solid_fuel/biocoal",{"type":"actuallyadditions:solid_fuel","item":{"item":"actuallyadditions:biocoal"},"total_energy":5400,"burn_time":180})
