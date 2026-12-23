"""普通和高级输入输出器。两个型号共用菜单与物品传递逻辑。"""

def install(r):
    r.patch("ActuallyAdditionsClient",("ScreenManager.register(ActuallyContainers.BAG_CONTAINER",
        "ScreenManager.register(de.ellpeck.actuallyadditions.mod.jurassic.Inputter.MENU.get(), de.ellpeck.actuallyadditions.mod.jurassic.InputterScreen::new);\n        ScreenManager.register(ActuallyContainers.BAG_CONTAINER"))
    r.patch("network/PacketHandler",("DATA_HANDLERS.add(PLAYER_DATA_TO_SERVER);",
        "DATA_HANDLERS.add(PLAYER_DATA_TO_SERVER);\n        DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.Inputter.RANGE);"))
    for id,cn in [("inputter","输入输出器"),("inputter_advanced","高级输入输出器")]:
        r.block(id,cn,{"parent":"minecraft:block/cube_all","textures":{"all":"actuallyadditions:blocks_old/block_"+id}})
    r.shaped("inputter","WWW/CHC/WWW",W="#minecraft:planks",C="wood_casing",H="enori_crystal")
    r.mixed("inputter_advanced","inputter","advanced_coil","black_quartz","restonia_crystal")
