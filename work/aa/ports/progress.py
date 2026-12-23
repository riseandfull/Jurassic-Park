"""手钻染色及旧包成就，使用可重载的配方和进度。"""
def install(r):
    colors="white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split()
    ids=["actuallyadditions:drill_"+color for color in colors]
    r.json(r.data+"tags/items/drills",{"replace":False,"values":ids})
    r.shaped("drill_light_blue","DDD/CRC/III",D="diamatine_crystal",C="advanced_coil",R="drill_core",I="enori_crystal_block")
    for color in colors:
        r.recipe("drill_dye/"+color,{"type":"actuallyadditions:drill_dye","group":"actuallyadditions:drill_dye",
            "ingredients":[{"tag":"actuallyadditions:drills"},{"tag":"forge:dyes/"+color}],
            "result":{"item":"actuallyadditions:drill_"+color}})
    r.tag("actuallyadditions/tags/items/basic_crystal_materials","#actuallyadditions:crystals",
        *[kind+"_crystal_block" for kind in ("restonia","palis","diamatine","void","enori","emeradic")])
    for name,key,icon,parent in [
        ("name_smiley_cloud","nameSmileyCloud","smiley_cloud","root"),
        ("open_treasure_chest","openTreasureChest","treasure_chest","root"),
        ("craft_firework_box","craftFireworkBox","firework_box","craft_reconstructor"),
        ("get_unprobed","getUnProbed","player_probe","root"),
        ("get_crystals_milestone","getCrystalsMilestone","diamatine_crystal_block","make_first_crystal"),
        ("open_booklet_milestone","openBookletMilestone","booklet","root")
    ]:
        title="achievement.actuallyadditions."+key
        entry="actuallyadditions:"+icon
        criteria={"trigger":"minecraft:impossible"}
        r.json(r.data+"advancements/"+name,{"parent":"actuallyadditions:"+parent,
            "display":{"icon":{"item":entry},"title":{"translate":title},"description":{"translate":title+".desc"},
                       "frame":"challenge" if name!="open_treasure_chest" else "task","show_toast":True,"announce_to_chat":True,"hidden":False},
            "criteria":{"action":criteria},"requirements":[["action"]]})
    # 原版由手册、合成或拾取事件触发，普通背包变化不应授予。沿用原条件名保留已有玩家进度。
    actions={}
    for src in ("main","generated"):
        root=r.src/src/"resources"/r.data/"advancements"
        for f in sorted(root.glob("*.json")):
            name=f.stem
            if not name.startswith("craft_") and name not in ("make_first_crystal","pickup_coffee"):continue
            row=r.read(r.data+"advancements/"+name)
            if len(row["criteria"])!=1:raise ValueError("检查进度条件 "+name)
            row["criteria"]={key:{"trigger":"minecraft:impossible"} for key in row["criteria"]}
            if name=="craft_item_interface":row["parent"]="actuallyadditions:craft_laser_relay_item"
            r.json(r.data+"advancements/"+name,row)
            if name.startswith("craft_"):actions[row["display"]["icon"]["item"]]=name
    actions["actuallyadditions:firework_box"]="craft_firework_box"
    if len(actions)!=16:raise ValueError("旧版合成进度数量 "+str(len(actions)))
    # 由实际注册名生成匹配表，避免插入包名不同而名称相同的物品。
    target=r.tmp/"generated/de/ellpeck/actuallyadditions/mod/jurassic/LegacyMilestones.java"
    target.parent.mkdir(parents=True,exist_ok=True)
    target.write_text("""package de.ellpeck.actuallyadditions.mod.jurassic;
final class LegacyMilestones {
    static String craft(String id){
        switch(id){
"""+''.join('            case "' + k + '":return "' + v + '";\n' for k,v in sorted(actions.items()))+"""            default:return null;
        }
    }
}
""",encoding="utf8")
    source=(r.src/"main/java/de/ellpeck/actuallyadditions/mod/items/ItemBooklet.java").read_text("utf8")
    original=source[source.index("            ServerPlayerEntity serverPlayer ="):source.index("        }\n//        player.openGui")]
    r.patch("items/ItemBooklet",
        (original,"            de.ellpeck.actuallyadditions.mod.jurassic.Progress.open(player);\n"),
        ("\n            if (context.getLevel().isClientSide) {","\n            if (!context.getLevel().isClientSide)de.ellpeck.actuallyadditions.mod.jurassic.Progress.open(context.getPlayer());\n            if (context.getLevel().isClientSide) {"))
