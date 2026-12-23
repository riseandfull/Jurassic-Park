"""原作者 r59 随包中文条目、十张书页图与八个玩家书签。"""
import json,re
from fnmatch import fnmatchcase
from pathlib import Path

def install(r):
    data=json.loads(Path(__file__).with_name("guide.json").read_text("utf8"))
    if len(data)!=76 or len({row["id"] for row in data})!=76:
        raise ValueError("旧手册章节不完整")
    for row in data:
        if not row["title"] or not row["text"] or not re.fullmatch("[a-z0-9_]+",row["item"]):
            raise ValueError(row["id"])
        if row["image"] and not (r.src/"main/resources"/r.assets/"textures/gui/booklet"/("page_"+row["image"]+".png")).is_file():
            raise ValueError("缺少原手册插图 "+row["image"])
    # 服务端只需要章节标识与图标对应关系，不加载客户端的页面、纹理或屏幕。
    target=r.tmp/"generated/de/ellpeck/actuallyadditions/mod/jurassic/BookChapters.java"
    target.parent.mkdir(parents=True,exist_ok=True)
    target.write_text("""package de.ellpeck.actuallyadditions.mod.jurassic;
final class BookChapters {
    private static final String[] IDS={"""+','.join(json.dumps(row["id"]) for row in data)+"""};
    private static final String[] ICONS={"""+','.join(json.dumps(row["item"]) for row in data)+"""};
    static int index(String id){
        for(int i=0;i<IDS.length;i++)if(IDS[i].equals(id))return i;
        return -1;
    }
    static String id(int index){return index<0||index>=IDS.length?"":IDS[index];}
    static String icon(int index){return index<0||index>=ICONS.length?"":ICONS[index];}
}
""",encoding="utf8")
    r.json(r.assets+"guide/r59",data)
    r.patch("network/PacketHandler",("DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.Decoration.EDIT);",
        """DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.Decoration.EDIT);
        DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.Ribbons.EDIT);
        DATA_HANDLERS.add(de.ellpeck.actuallyadditions.mod.jurassic.Ribbons.OPEN);"""))

# 旧版 JEI 会查询每页的所有关联物品。1.16 改用独立注册名，将旧页的变种和后续分支的相关物品一并索引。
RELATED={
    "bookTutorial":"booklet_stand",
    "crystals":"*_crystal *_crystal_block *_crystal_shard *_crystal_cluster",
    "empowerer":"empowered_* display_stand",
    "craftingIngs":"basic_coil advanced_coil wood_casing ender_pearl_block ender_casing ring knife_handle knife_blade knife dough rice_dough lens",
    "banners":"drill_white leaf_blower phantom_connector",
    "miscDecorStuffsAndThings":"ethetic_*",
    "quartz":"*black_quartz*",
    "coalStuff":"tiny_charcoal charcoal_block",
    "lamps":"lamp_*",
    "lushCaves":"wild_* flax_seeds rice_seeds",
    "reconstructorLenses":"lens_*",
    "additionalRecipes":"crafter_on_a_stick",
    "itemStorage":"laser_relay_item item_interface hopping_item_interface",
    "breaker":"placer fluid_collector fluid_placer handheld_filler",
    "phantomfaces":"phantom_energyface phantom_liquiface phantom_connector phantom_booster",
    "phantomBreaker":"phantom_placer",
    "esd":"inputter",
    "xpSolidifier":"solidified_experience",
    "greenhouseGlass":"farmer",
    "compost":"fertilizer biomass biocoal mashed_food bio_reactor",
    "crate":"small_crate medium_crate crate_keeper *_crate_upgrade",
    "laserRelays":"laser_wrench laser_relay_advanced laser_relay_extreme laser_relay_fluids laser_upgrade_* engineers_goggles*",
    "coffeeMachine":"empty_cup coffee_beans coffee_seeds coffee_cup wild_coffee",
    "crusher":"crusher crushed_*",
    "lavaFactory":"lava_factory_casing",
    "energizer":"enervator",
    "playerInterface":"player_probe phantom_booster",
    "canola":"canola canola_seeds wild_canola oil_generator fermenting_barrel *_oil_bucket *_canola_seed",
    "bags":"void_sack",
    "wings":"bats_wing",
    "foods":"bacon baguette big_cookie carrot_juice cheese chocolate chocolate_cake chocolate_toast dough doughnut fish_n_chips french_fries french_fry hamburger mashed_food noodle paper_cone pumpkin_stew resonant_rice rice rice_bread rice_dough rice_seeds rice_slimeball spaghetti submarine_sandwich toast",
    "leafBlower":"advanced_leaf_blower",
    "aiots":"*_aiot *_axe *_sword *_shovel *_hoe *_pickaxe *_helmet *_chestplate *_leggings *_boots",
    "jams":"jam_*",
    "potionRings":"advanced_ring_of_* ring",
    "drill":"drill_*",
    "batteries":"*_battery battery_box",
}

def index(r):
    directory=r.assets+"models/item/"
    names={Path(p).stem for p in r.extra if p.startswith(directory) and p.endswith(".json")}
    for root in ("main","generated"):
        names.update(p.stem for p in (r.src/root/"resources"/directory).glob("*.json"))
    rows=r.read(r.assets+"guide/r59")
    unmatched=set(RELATED)-{e["id"] for e in rows}
    if unmatched:raise ValueError("手册不存在章节 "+str(unmatched))
    # 药水指环普通款及高级款共用章节。生长和磁力指环另有各自的章节。
    rings={id.removeprefix("advanced_") for id in names if id.startswith("advanced_ring_of_")}
    for row in rows:
        patterns=RELATED.get(row["id"],"").split()
        links={id for id in names if any(fnmatchcase(id,p) for p in patterns)}
        if row["id"]=="potionRings":links.update(rings)
        links.discard(row["item"])
        row["related"]=sorted(links)
    r.json(r.assets+"guide/r59",rows)
