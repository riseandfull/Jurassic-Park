"""从原 MFS 本地文件构建可用于官方 Immersive Vehicles 飞机的独立兼容包。"""
from pathlib import Path
import argparse
import hashlib
import json
import os
import runpy
import subprocess
import tempfile
import zipfile

ROOT = Path(__file__).resolve().parent
SRC = ROOT / "src"
ID = "jurassicmfs"
MTS = "mts:mtsofficialpack."
OWN = "mts:jurassicmfs."
ASSETS = "assets/" + ID + "/"
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--original",type=Path,required=True,help="旧整合包 mods 目录")
parser.add_argument("--official",type=Path,required=True,help="含 Immersive Vehicles 与官方内容包的 1.16.5 mods 目录")
parser.add_argument("--out",type=Path,default=ROOT/"mods")
parser.add_argument("--classpath",type=Path,required=True)
parser.add_argument("--javac",default="javac")
opts = parser.parse_args()
opts.out.mkdir(parents=True,exist_ok=True)
iv = opts.official/"Immersive-Vehicles-1.16.5-25.0.0.jar"
official = opts.official/"MTS-Official-Pack-1.16.5-V30.jar"
models = runpy.run_path(str(SRC/"models.py"))
files = {}
recipes = {}
variants = {}
zh, en = {}, {}
with zipfile.ZipFile(opts.original/"Flight-Simulator-Mod-1.10.2.jar") as jar:
    source = {n[11:]:jar.read(n) for n in jar.namelist() if n.startswith("assets/mfs/") and n.endswith((".png",".ogg"))}
with zipfile.ZipFile(official) as jar:
    known = set(jar.namelist())


def js(name,obj):
    files[name] = json.dumps(obj,ensure_ascii=False,separators=(",",":"),allow_nan=False).encode("utf8")


def png(key):
    return source["textures/items/"+key+".png"]


def icon(name, texture, mts=True):
    files[ASSETS+"textures/item/"+name+".png"]=texture
    model={"parent":"minecraft:item/generated","textures":{"layer0":ID+":item/"+name}}
    if mts:
        files[ASSETS+"textures/items/parts/"+name+".png"]=texture
        js(ASSETS+"models/item/parts/"+name+".json",model)
        js("assets/mts/models/item/"+ID+"."+name+".json",model)
    else:
        js(ASSETS+"models/item/"+name+".json",model)


def material(key):
    if key.startswith("#"):
        return {"tag":key[1:]}
    return {"item":key if ":" in key else "minecraft:"+key}


def recipe(key, out, pattern, count=1, **mapping):
    assert key not in recipes
    assert set("".join(pattern))-{" "} == set(mapping)
    assert all(len(row)==len(pattern[0]) and len(row)<=3 for row in pattern)
    if out.startswith(MTS):
        assert "assets/mts/models/item/"+out[4:]+".json" in known, out
    obj={"type":"minecraft:crafting_shaped","pattern":pattern,
         "key":{k:material(v) for k,v in mapping.items()},"result":{"item":out,"count":count}}
    js("data/"+ID+"/recipes/"+key+".json",obj)
    recipes[key]=obj


def variant(base, suffix, name, iconName, texture=None, extra=None):
    key=base+suffix
    assert key not in variants
    variants[key]=name
    icon(key,png(iconName))
    files[ASSETS+"textures/parts/"+key+".png"]=png(iconName) if texture is None else texture
    zh["item.mts."+ID+"."+key]=name
    return {"subName":suffix,"name":name,"extraMaterialLists":[extra or []]}


def part(key, title, kind, materials, definitions, obj, **fields):
    payload={"general":{"name":title,"materialLists":[materials],"health":35},
             "generic":{"type":kind,"forwardsDamageMultiplier":1.0,"destroyable":True},
             "definitions":definitions,"rendering":{"modelType":"obj"}}
    for k,v in fields.items():
        if k in payload and isinstance(v,dict):
            payload[k].update(v)
        else:
            payload[k]=v
    js(ASSETS+"jsondefs/parts/"+key+".json",payload)
    files[ASSETS+"objmodels/parts/"+key+".obj"]=obj


def setup():
    files["META-INF/mods.toml"]=b'''modLoader="javafml"
loaderVersion="[36,37)"
license="Personal compatibility build"
[[mods]]
modId="jurassicmfs"
version="1.0.0"
displayName="Jurassic MFS"
authors="Jurassic"
credits="Minecraft Flight Simulator and Immersive Vehicles by Don Bruce and contributors"
'''
    files["META-INF/mods.toml"]+='description="""旧版飞行模拟器的装配部件与工作台配方。使用官方 Immersive Vehicles 的飞机和飞行系统。"""\n'.encode()
    for mod,ver in [("minecraft","[1.16.5]"),("forge","[36.2.0,37)"),("mts","[25,26)"),("mtsofficialpack","[30,31)")]:
        assert ver.strip(), "Forge 依赖区间不能为空"
        files["META-INF/mods.toml"]+=f'''[[dependencies.jurassicmfs]]
modId="{mod}"
mandatory=true
versionRange="{ver}"
ordering="AFTER"
side="BOTH"
'''.encode()
    js("pack.mcmeta",{"pack":{"pack_format":6,"description":"旧版飞行模拟器兼容包"}})
    js(ASSETS+"packdefinition.json",{"packID":ID,"packName":"飞行模拟器 · 原版部件","packItem":"seat_oak_white"})
    cp=opts.classpath.read_text(encoding="utf-8-sig").strip()+os.pathsep+str(iv)
    with tempfile.TemporaryDirectory(dir=ROOT) as tmp:
        subprocess.run([opts.javac,"-encoding","UTF-8","-proc:none","-source","8","-target","8","-Xlint:-options",
                        "-classpath",cp,"-d",tmp,*map(str,sorted(SRC.glob("*.java")))],check=True)
        for path in Path(tmp).rglob("*.class"):
            files[path.relative_to(tmp).as_posix()]=path.read_bytes()


def airframes():
    woods="oak spruce birch jungle acacia dark_oak".split()
    wood_names="橡木 云杉木 白桦木 丛林木 金合欢木 深色橡木".split()
    colors="white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split()
    labels="白 橙 品红 淡蓝 黄 黄绿 粉红 灰 淡灰 青 紫 蓝 棕 绿 红 黑".split()
    seats=[]
    for i,wood in enumerate(woods):
        slab=wood+"_slab"
        plane="mc172_"+wood.replace("_","")
        recipe(plane,MTS+plane,["AAA"," B ","ABA"],A=slab,B=wood+"_planks")
        for j,color in enumerate(colors):
            wool=color+"_wool"
            suffix="_"+wood+"_"+color
            name=wood_names[i]+"座椅 · "+labels[j]+"色"
            seats.append(variant("seat",suffix,name,"seat"+str(i*16+j),extra=["minecraft:"+slab+":5","minecraft:"+wool+":2"]))
            key="seat"+suffix
            recipe(key,OWN+key,[" BA"," BA","AAA"],A=slab,B=wool)
    part("seat","木制座椅","seat",[],seats,models["seat"](),seat={},generic={"mass":10})
    recipe("pzlp11",MTS+"pzlp11_green",["AAA"," B ","ABA"],A="iron_ingot",B="iron_bars")


def landing():
    # 官方 P.11 轮位允许 0.65 到 0.95 米直径的轮子，对应 MTS 中轮。
    for key,target,pattern in [("wheelsmall","wheelsmall",["ABA","ACA","ABA"]),("wheellarge","wheelmedium",["ABA","BCB","ABA"])]:
        recipe(key,MTS+target,pattern,A="white_wool",B="ink_sac",C="iron_ingot")
    recipe("pontoon",MTS+"pontoon",["AAA","BBB","AAA"],2,A="iron_ingot",B="white_wool")
    # 原浮筒同时适配两型飞机。P.11 的轮径要求不同，允许把原浮筒配成大型并还原。
    recipe("pontoon_pzl",OWN+"pontoon",["AB"],A=MTS+"pontoon",B="iron_nugget")
    recipe("pontoon_small",MTS+"pontoon",["A"],A=OWN+"pontoon")
    ground={"motiveFriction":.7,"lateralFriction":.8,"climbHeight":1.5,"frictionModifiers":{"water":-.4,"ice":-.13,"snow":.2}}
    part("pontoon","PZL P.11 浮筒","ground_pontoon_mfs",["minecraft:iron_ingot:3","minecraft:white_wool:2"],
         [variant("pontoon","","PZL P.11 浮筒","pontoon")],models["pontoon"](),
         ground={**ground,"width":.5,"height":.75,"extraCollisionBoxOffset":-2.0,"canFloat":True})
    recipe("skid",OWN+"skid",["A A"," A ","  A"],A="iron_bars")
    part("skid","PZL P.11 尾橇","ground_skid_mfs",["minecraft:iron_bars:4"],
         [variant("skid","","PZL P.11 尾橇","skid")],models["skid"](),
         ground={**ground,"width":.16,"height":.35,"lateralFriction":1.0})


def chest():
    # 原机型直接装入普通箱子。MTS 使用可交互的载具部件，装配前先加装金属卡扣。
    original=opts.original.parent/"versions"/"1.10.2"/"1.10.2.jar"
    with zipfile.ZipFile(original) as jar:
        texture=jar.read("assets/minecraft/textures/entity/chest/normal.png")
    key="plane_chest"
    model,hand=models["chest"]()
    name="机载储物箱 · 27 格"
    variants[key]=name
    files[ASSETS+"textures/parts/"+key+".png"]=texture
    icon(key,texture)
    js(ASSETS+"models/item/parts/"+key+".json",hand)
    js("assets/mts/models/item/"+ID+"."+key+".json",hand)
    zh["item.mts."+ID+"."+key]=name
    part(key,name,"interactable_crate",["minecraft:chest:1","minecraft:iron_nugget:1"],
         [{"subName":"","name":name,"extraMaterialLists":[[]]}],model,
         generic={"mass":10,"width":.85,"height":.85},
         interactable={"interactionType":"crate","inventoryUnits":3.0})
    recipe(key,OWN+key,["A","B"],A="iron_nugget",B="chest")


def screws():
    for code in [1120,1130,1140,1121,1131,1141,9121,1122,1132,1142,9122,9132,9142]:
        blades,mat=code//10%10,code%10
        pitch=55+3*(code//100%10)
        diameter=70+5*(code//1000)
        key="propeller_"+str(code)
        title=("木制","铁制","黑曜石")[mat]+str(blades)+" 叶螺旋桨 · "+str(code)
        top={2:["  A"," B ","A  "],3:["A A"," B ","A  "],4:["A A"," B ","A A"]}[blades]
        material_name=["oak_planks","iron_ingot","obsidian"][mat]
        center="iron_block" if code>9000 else "iron_ingot"
        recipe(key,OWN+key,top,A=material_name,B=center)
        move={"animationType":"rotation","variable":"propeller_rotation","centerPoint":[0,0,0],"axis":[0,0,1]}
        part(key,title,"propeller",["minecraft:"+material_name+":"+str(blades),"minecraft:"+center+":1"],
             [variant(key,"",title,"propeller"+str(mat))],models["propeller"](code),
             propeller={"pitch":pitch,"diameter":diameter},
             generic={"movementAnimations":[move],"forwardsDamageMultiplier":.5})


def engines():
    for n in ("small_engine_running","small_engine_starting","small_engine_cranking","large_engine_running"):
        files[ASSETS+"sounds/"+n+".ogg"]=source["sounds/"+n+".ogg"]
    for code in (2805,3007,2907,3210):
        key="engine_"+str(code)
        small=code in (2805,3007)
        size="small" if small else "large"
        title=("小型" if small else "大型")+"发动机 · "+str(code)
        metal="iron_ingot" if code in (2805,2907) else "diamond"
        rows=["ABA","BCB" if small else "ACA","ABA"]
        recipe(key,OWN+key,rows,A="piston",B="obsidian",C=metal)
        rpm=code//100*100
        engine={"type":"normal","isAutomatic":True,"starterPower":40,"shiftSpeed":20,"revResistance":10,
                "maxRPM":rpm,"maxSafeRPM":rpm,"idleRPM":800 if small else 500,"startRPM":600,"revlimitRPM":rpm,
                "revlimitBounce":10,"stallRPM":450 if small else 325,"engineWinddownRate":10,
                "heatingCoefficient":1,"coolingCoefficient":1,"engineWearFactor":1,"fuelConsumption":code%100/10,
                "gearRatios":[-1,0,1],"fuelType":"avgas"}
        mount={"pos":[0,0,.09],"maxValue":115,"types":["propeller"]}
        active=lambda v:[{"animationType":"visibility","variable":v,"clampMin":1.0,"clampMax":1.0}]
        sounds=[{"name":ID+":"+size+"_engine_running","activeAnimations":active("engine_running"),
                 "pitchAnimations":[{"animationType":"translation","variable":"engine_rpm","axis":[0,.00032,0],"offset":.5}],"looping":True}]
        if small:
            sounds.extend([{"name":ID+":small_engine_starting","activeAnimations":active("engine_running")},
                           {"name":ID+":small_engine_cranking","activeAnimations":active("engine_starter"),"looping":True}])
        part(key,title,"engine_aircraft_"+("horizontal" if small else "radial"),
             ["minecraft:piston:"+("4" if small else "6"),"minecraft:obsidian:"+("4" if small else "2"),"minecraft:"+metal+":1"],
             [variant(key,"",title,"engine"+size,source["textures/parts/engine"+size+".png"])],
             models["engine"](size),engine=engine,parts=[mount],rendering={"sounds":sounds})


def instruments():
    for key,name,eng in [("flightinstrumentbase","飞行仪表底座","Flight Instrument Base"),("pointershort","短指针","Short Pointer"),("pointerlong","长指针","Long Pointer")]:
        icon(key,png(key),False)
        zh["item."+ID+"."+key]=name
        en["item."+ID+"."+key]=eng
    base=ID+":flightinstrumentbase"
    recipe("flightinstrumentbase",base,["III","IGI","III"],16,I="iron_ingot",G="glass_pane")
    recipe("pointershort",ID+":pointershort",[" WW"," WW","B  "],W="bone_meal",B="ink_sac")
    recipe("pointerlong",ID+":pointerlong",["  W"," W ","B  "],W="bone_meal",B="ink_sac")
    common={"B":base,"L":ID+":pointerlong","S":ID+":pointershort","I":"iron_ingot",
            "R":"red_dye","Y":"yellow_dye","G":"lime_dye","W":"bone_meal"}
    for index,(key,rows) in enumerate([
            ("attitude",["LLL","RRR"," B "]),("altimeter",["WLW","WSW"," B "]),
            ("heading",[" W ","WIW"," B "]),("airspeed",["R W","YLG","GBG"]),
            ("turncoord",["WIW","WBW"]),("turnslip",["WWW"," I ","WBW"]),
            ("verticalspeed",["W W"," L ","WBW"]),("liftreserve",["RYG"," LG"," B "]),
            ("tachometer",["W W"," L ","WBR"]),("fuelqty",["RWW"," L "," B "]),("fuelflow",[" W ","WLW"," B "])]):
        values={k:v for k,v in common.items() if k in "".join(rows)}
        if index==0:
            values.update(L="lapis_lazuli",R="cocoa_beans")
        recipe(key,MTS+"instrument_aircraft_"+key,rows,**values)


def finish():
    js(ASSETS+"lang/zh_cn.json",zh)
    js(ASSETS+"lang/en_us.json",en)
    for key,obj in recipes.items():
        out=obj["result"]["item"]
        if out.startswith(OWN):
            assert out[len(OWN):] in variants
    assert len(variants)==116 and len(recipes)==141, (len(variants),len(recipes))
    path=opts.out/"Jurassic-MFS-1.16.5-1.0.0.jar"
    with zipfile.ZipFile(path,"w") as jar:
        for name,blob in sorted(files.items()):
            entry=zipfile.ZipInfo(name,(2026,12,19,0,0,0))
            assert blob
            jar.writestr(entry,blob,compress_type=zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(path) as jar:
        assert jar.testzip() is None
        for name in jar.namelist():
            if name.endswith((".json",".mcmeta")):
                json.loads(jar.read(name))
            elif name.endswith(".class"):
                assert int.from_bytes(jar.read(name)[6:8],"big")==52
    print(path.name,len(variants),"个配件",len(recipes),"项合成",hashlib.sha256(path.read_bytes()).hexdigest())


setup()
airframes()
landing()
chest()
screws()
engines()
instruments()
finish()

