"""旧海床宝箱和毛球的权重、份量来自 r59 的两个 Handler。"""

def install(r):
    names=["cu_ba_ra","gra_ki_ba","pl_ap_le","ch_ap_ci","ho_me_ki","pi_co","ho_me_co"]
    for name in names:
        fruit=name.title().replace("_","")
        r.item("jam_"+name,fruit+"果酱",en=fruit+" Jam")
    r.item("hairy_ball","猫毛球",en="Ball of Fur")
    r.item("resonant_rice","谐振米")
    r.recipe("resonant_rice",{
        "type":"minecraft:crafting_shapeless",
        "conditions":[{"type":"forge:not","value":{"type":"forge:tag_empty","tag":"forge:nuggets/enderium"}}],
        "ingredients":[{"item":"actuallyadditions:rice"},{"tag":"forge:nuggets/enderium"},{"item":"minecraft:gunpowder"}],
        "result":{"item":"actuallyadditions:resonant_rice"}})
    t="actuallyadditions:block/treasure_chest_"
    r.block("treasure_chest","海底宝箱",{"parent":"minecraft:block/orientable_with_bottom",
        "textures":{k:t+k for k in ("bottom","front","side","top")}},drop=False)
    r.json(r.assets+"blockstates/treasure_chest",{"variants":{
        "facing="+d:{"model":"actuallyadditions:block/treasure_chest","y":90*i} for i,d in enumerate(["north","east","south","west"])
    }})
    def entry(item,weight,lo=1,hi=1):
        obj={"type":"minecraft:item","name":("minecraft:"+item if ":" not in item else item),"weight":weight}
        if lo!=1 or hi!=1:
            obj["functions"]=[{"function":"minecraft:set_count","count":{"min":lo,"max":hi}}]
        return obj
    treasure=[entry(*v) for v in [
        ("diamond",5,1,2),("iron_ingot",30,1,5),("gold_nugget",60,1,8),("gold_ingot",35,1,3),
        ("ender_pearl",10,1,2),("emerald",3),("experience_bottle",5,3,6),
        ("actuallyadditions:solidified_experience",15,3,6),("saddle",5),("name_tag",20,1,2),
        ("cod",80,1,3),("salmon",60,1,3),("tropical_fish",10),("pufferfish",40,1,2)
    ]]
    treasure.extend(entry("music_disc_"+k,1) for k in "11 13 blocks cat chirp far mall mellohi stal strad ward wait".split())
    # 第七种 HoMeCo 果酱原本只在村民处出售。
    treasure.extend(entry("actuallyadditions:jam_"+name,10,1,2) for name in names[:6])
    fur=[entry(k,w) for k,w in [
        ("string",100),("diamond",2),("name_tag",1),("cod",80),("salmon",60),
        ("tropical_fish",10),("pufferfish",40),("feather",60),("leather",30),
        ("ink_sac",70),("clay_ball",40),("stick",40),("iron_ingot",10),("gold_ingot",6),
        ("beef",30),("ender_pearl",2),("oak_planks",20),("lily_pad",10),("experience_bottle",3),
        ("gravel",40),("sand",50),("vine",30),("cobweb",4),("actuallyadditions:solidified_experience",20)
    ]]
    r.json(r.data+"loot_tables/chests/ocean_treasure",{"type":"minecraft:chest",
        "pools":[{"name":"treasure","rolls":{"min":3,"max":6},"entries":treasure}]})
    r.json(r.data+"loot_tables/gameplay/hairy_ball",{"type":"minecraft:chest",
        "pools":[{"name":"fur","rolls":1,"entries":fur}]})
