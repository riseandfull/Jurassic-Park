def install(r):
    r.patch("ActuallyAdditions",("ActuallyContainers.CONTAINERS.register(eventBus);","de.ellpeck.actuallyadditions.mod.jurassic.Crates.init();\n        ActuallyContainers.CONTAINERS.register(eventBus);"))
    r.patch("ActuallyAdditionsClient",("ScreenManager.register(ActuallyContainers.BAG_CONTAINER", "ScreenManager.register(de.ellpeck.actuallyadditions.mod.jurassic.Crates.MENU.get(), de.ellpeck.actuallyadditions.mod.jurassic.CrateScreen::new);\n        ScreenManager.register(ActuallyContainers.BAG_CONTAINER"))
    plank="#minecraft:planks"
    for i,size in enumerate(["small","medium","large"]):
        id=size+"_crate"
        tex="actuallyadditions:blocks_old/block_giant_chest"
        r.block(id,["小型储物箱","中型储物箱","大型储物箱"][i],{"parent":"minecraft:block/cube_column","textures":{"side":tex+("_"+size if i else ""),"end":tex+"_top"}})
        if i==0:r.shaped(id,"CWC/WDW/CWC",C=".chest",W=plank,D="wood_casing")
        else:
            r.shaped(id,"CWC/WDW/CWC",C="void_crystal_block" if i==1 else "empowered_void_crystal_block",W=plank,D=previous)
            key=r.data+"recipes/"+id
            recipe=r.read(key)
            recipe["type"]="actuallyadditions:copy_nbt"
            recipe["key"]["D"]["type"]="actuallyadditions:nbt_target"
            r.json(key,recipe)
        previous=id
        upgrade=["chest_to_crate_upgrade","small_to_medium_crate_upgrade","medium_to_large_crate_upgrade"][i]
        r.item(upgrade,["木箱升小型储物箱","小型升中型储物箱","中型升大型储物箱"][i],"items_old/item_"+upgrade)
        r.shaped(upgrade," W /WCW/ W ",W=plank,C=id)
    r.name("item.actuallyadditions.crate_keeper","储物箱保留器")
