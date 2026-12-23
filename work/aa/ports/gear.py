"""采用上游保留的 r59 图层，沿用 1.16 的多功能工具操作。"""

def install(r):
    for kind,art,ingredient,name in [
        ("emerald","emerald",".emerald","绿宝石"),
        ("obsidian","obsidian",".obsidian","黑曜石"),
        ("quartz","quartz","black_quartz","焦黑石英"),
        ("restonia","crystal_red","restonia_crystal","红石水晶"),
        ("palis","crystal_blue","palis_crystal","青金石水晶"),
        ("diamatine","crystal_light_blue","diamatine_crystal","钻石水晶"),
        ("void","crystal_black","void_crystal","煤晶"),
        ("emeradic","crystal_green","emeradic_crystal","绿宝石水晶"),
        ("enori","crystal_white","enori_crystal","铁晶")
    ]:
        for layer in ("1","2"):
            src="armor_"+art+"_layer_"+layer+".png"
            dst=kind+"_armor_material_layer_"+layer+".png"
            r.extra[r.assets+"textures/models/armor/"+dst]=(r.src/"main/resources"/r.assets/"textures/models_old/armor"/src).read_bytes()
        tools=[]
        for suffix,old,zh,pattern in [
            ("pickaxe","pickaxe","镐","MMM/ S / S "),
            ("sword","sword","剑","M/M/S"),
            ("shovel","shovel","锹","M/S/S"),
            ("hoe","hoe","锄","MM/ S/ S"),
            ("axe","axe","斧","MM/MS/ S"),
            ("helmet","helm","头盔","MMM/M M"),
            ("chestplate","chest","胸甲","M M/MMM/MMM"),
            ("leggings","pants","护腿","MMM/M M/M M"),
            ("boots","boots","靴子","M M/M M")
        ]:
            id=kind+"_"+suffix
            r.item(id,name+zh,"items_old/item_"+old+"_"+art)
            if "S" in pattern:
                model=r.assets+"models/item/"+id
                r.json(model,{**r.read(model),"parent":"minecraft:item/handheld"})
                tools.append(id)
                r.shaped(id,pattern,M=ingredient,S=".stick")
            else:
                r.shaped(id,pattern,M=ingredient)
        id=kind+"_aiot"
        r.mixed(id,*tools)
        overlay=kind in ("emerald","obsidian")
        r.item(id,name+"多功能工具","items_old/item_paxel" if overlay else "item/"+id)
        key=r.assets+"models/item/"+id
        model=r.read(key)
        model["parent"]="minecraft:item/handheld"
        if overlay:model["textures"]["layer1"]="actuallyadditions:items_old/item_paxel_overlay"
        r.json(key,model)
