"""以原包模型、贴图和本地 Forge 类路径组装 Placeable Items 的缺件。不改动原 JAR。"""
from pathlib import Path
import argparse
import hashlib
import json
import os
import subprocess
import tempfile
import zipfile

ROOT=Path(__file__).resolve().parent
MOD="jurassicdisplay"
RES="assets/"+MOD+"/"
OLD="assets/placeableitems/"
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument("--original",type=Path,required=True,help="原 1.10.2 整合包 mods 目录")
parser.add_argument("--official",type=Path,required=True,help="装有新版 Placeable Items 的 mods 目录")
parser.add_argument("--classpath",type=Path,required=True,help="Forge 1.16.5 的 SRG 类路径文件")
parser.add_argument("--javac",default="javac")
parser.add_argument("--out",type=Path,default=ROOT/"mods")
args=parser.parse_args()
args.out.mkdir(exist_ok=True,parents=True)
cp=args.classpath.read_text(encoding="utf-8-sig").strip()+os.pathsep+str(args.official/"placeableitems-4.5.1.jar")
with zipfile.ZipFile(args.original/"placeableitems-1.10.2.jar") as z:
    raw={name[len(OLD):]:z.read(name) for name in z.namelist() if name.startswith(OLD)}
files={}
labels={}
models=set()
states=0


def js(path,value):
    files[path]=json.dumps(value,ensure_ascii=False,separators=(",",":"),allow_nan=False).encode()


def legacy(key):
    return json.loads(raw["blockstates/block_"+key+".json"])


def make(model,name,texture,y=0,x=0,extra=None):
    # Java 版方块状态仅接受 90 度倍数。余下的 45 度由 Forge 的中心旋转执行。
    name+=("_diag" if y%90 else "")
    path=RES+"models/block/"+name+".json"
    if path not in files:
        j=json.loads(raw["models/block/"+model+".json"])
        tex=texture.replace("placeableitems:blocks/","")
        files[RES+"textures/block/"+tex+".png"]=raw["textures/blocks/"+tex+".png"]
        ref=MOD+":block/"+tex
        j["textures"]={"texture":ref,"particle":ref,**(extra or {})}
        if y%90:
            j["transform"]={"rotation":{"y":-(y%90)},"origin":"center"}
        for part in j["elements"]:
            for face in part["faces"].values():
                assert face["texture"][1:] in j["textures"],(name,face)
        js(path,j)
        models.add(name)
    out={"model":MOD+":block/"+name}
    if y//90%4:
        out["y"]=90*(y//90%4)
    if x:
        out["x"]=x
    return out


def block(item,label,variants):
    global states
    js(RES+"blockstates/"+item+".json",{"variants":variants})
    assert all(v["model"].split("/",1)[1] in models for v in variants.values())
    states+=len(variants)
    labels["block."+MOD+"."+item]=label


def foods():
    for name,zh,base,kind in [
        ("golden_apple","金苹果","apple_golden",""),("enchanted_golden_apple","附魔金苹果","apple_golden",""),
        ("cod","生鳕鱼","fish","raw"),("cooked_cod","熟鳕鱼","fish","cooked"),
        ("salmon","生鲑鱼","salmon","raw"),("cooked_salmon","熟鲑鱼","salmon","cooked"),
        ("pufferfish","河豚","puffer_fish",""),("tropical_fish","热带鱼","clown_fish","")]:
        data=legacy(base)
        v=data["variants"]
        variants={}
        for hanging,side in [("true","up"),("false","down")]:
            if kind:
                entry=v["facing=d0,position="+side+",type="+kind]
                texture=entry["textures"]["texture"]
                angle=entry["y"]
            else:
                entry=v["position"][side]
                texture=data["defaults"]["textures"]["texture"]
                angle=v["facing"]["d0"]["y"]
            model=entry["model"].split(":")[1]
            for i in range(8):
                variants["turn=%d,hanging=%s"%(i,hanging)]=make(model,model,texture,angle+45*i)
        block(name,zh,variants)


def arrow():
    types=legacy("arrow")["variants"]["type"]
    for item,label,idx in (("arrow","箭",[0]),("spectral_arrow","光灵箭",[15]),("tipped_arrow","药箭",range(1,15))):
        variants={}
        for i in idx:
            texture=list(types.values())[i]["textures"]["texture"]
            for turn in range(8):
                key="turn="+str(turn)
                if item=="tipped_arrow":
                    key+=",kind="+str(i)
                variants[key]=make("arrow","arrow_"+str(i),texture,45*turn)
        block(item,label,variants)


def rods():
    for item,text in (("stick","木棍"),("blaze_rod","烈焰棒")):
        data=legacy(item)
        variants={}
        is_stick=item=="stick"
        for name,model in (data["variants"] if is_stick else data["variants"]["facing"]).items():
            for state in ([""] if is_stick else ["on","off"]):
                texture=(data["defaults"] if is_stick else data["variants"]["state"][state])["textures"]["texture"]
                key=name if is_stick else "facing="+name+",lit="+("true" if state=="on" else "false")
                variants[key]=make(item,item+state,texture,model.get("y",0),model.get("x",0))
        block(item,text,variants)


def dials():
    variants={}
    for t in range(64):
        for pose in range(12):
            # 0 到 7 是水平摆设，8 到 11 分别挂在东、南、西、北面。
            model="clock" if pose<8 else "clock_wall"
            y=45*pose if pose<8 else 90*(pose-8)
            variants["pose=%d,time=%d"%(pose,t)]=make(model,model+"_%02d"%t,"clock_static",y,
                extra={"clock":"minecraft:item/clock_%02d"%t})
    block("clock","时钟",variants)
    variants={}
    for angle in range(32):
        for turn in range(8):
            model="compass/compass_%02d"%angle
            variants["turn=%d,angle=%d"%(turn,angle)]=make(model,model,"compass",turn*45)
    block("compass","指南针",variants)


def extras():
    files[RES+"textures/block/quill.png"]=raw["textures/blocks/quill.png"]
    v={}
    for mode,tex in (("true","book_and_ink"),("false","book_and_ink_empty")):
        for i in range(8):
            v["turn=%d,written=%s"%(i,mode)]=make("book_and_quill",tex,tex,i*45,extra={"quill":MOD+":block/quill"})
    block("writable_book","书与笔",v)
    block("snowball","雪球",{"turn=%d"%i:make("snowball","snowball","snowball",i*45) for i in range(8)})
    block("magma_cream","岩浆膏",{"turn=%d,hanging=%s"%(i,m):make("magma_cream","magma_cream","magma_cream",45*i,r)
          for i in range(8) for m,r in (("true",180),("false",0))})


def swords():
    # 前两项采用旧模组顶面造型，后六项保留官方新版造型，墙面依旧按原来的 25 姿态轮换。
    names=["side"+str(i*45) for i in range(8)]+["side_lean"]+[s+str(i*45) for s in ("side_in","side_out") for i in range(8)]
    with zipfile.ZipFile(args.official/"placeableitems-4.5.1.jar") as official:
        for material,current,zh in (("wood","wooden","木"),("stone","stone","石"),("iron","iron","铁"),("gold","golden","金"),("diamond","diamond","钻石")):
            data=json.loads(raw["blockstates/tool/block_sword_"+material+".json"])
            texture=data["defaults"]["textures"]["texture"]
            key=current+"_sword"
            v={}
            for facing in range(8):
                angle=facing*45
                for i,n in enumerate(("top","top_vertical")):
                    src=data["variants"]["facing=d%d,smodel=%s"%(angle,n)]
                    v["style=%d"%(8*facing+i)]=make(src["model"].split(":")[1],key+"_"+n,texture,angle)
                for i in range(6):
                    # 去掉新版自定义加载器，由同一个方块状态统一处理旋转。
                    name=key+"_new_"+str(i)+("_diag" if angle%90 else "")
                    model=json.loads(official.read(OLD+"models/block/sword/wooden_sword_"+str(i)+".json"))
                    model.pop("loader",None)
                    model["textures"]={"0":"placeableitems:block/sword/"+key,"particle":"placeableitems:block/sword/"+key}
                    if angle%90:
                        model["transform"]={"rotation":{"y":-45},"origin":"center"}
                    js(RES+"models/block/"+name+".json",model)
                    models.add(name)
                    v["style=%d"%(8*facing+2+i)]={"model":MOD+":block/"+name,"y":angle//90*90}
            for side in range(4):
                for i,n in enumerate(names):
                    src=data["variants"]["facing=d%d,smodel=%s"%(side*90,n)]
                    rot=src.get("transform",{}).get("rotation",[])
                    yaw=src.get("y",0) if not rot else -rot[0].get("y",0)
                    angle=rot[1]["z"] if len(rot)>1 else 0
                    name=key+"_"+n
                    variant=make(src["model"].split(":")[1],name,texture,yaw%360)
                    if angle:
                        dest=RES+"models/block/"+name+".json"
                        model=json.loads(files[dest])
                        model["transform"]={"rotation":{"z":angle},"origin":"center"}
                        js(dest,model)
                    v["style=%d"%(64+25*side+i)]=variant
            block(key,zh+"剑",v)


foods()
arrow()
rods()
dials()
extras()
swords()
assert len(labels)==23
js(RES+"lang/zh_cn.json",labels)
js("pack.mcmeta",{"pack":{"pack_format":6,"description":"原版物品摆放补充包"}})
files["META-INF/mods.toml"]='''modLoader="javafml"
loaderVersion="[36,)"
license="本地整合包适配，原资源权利归原作者所有"
[[mods]]
modId="jurassicdisplay"
version="1.0.0"
displayName="物品摆放 · 原版补充"
description="恢复原版鱼、金苹果、药箭、时钟、指南针、杆件、墙挂剑、书与笔和部分摆件互动。"
[[dependencies.jurassicdisplay]]
modId="placeableitems"
mandatory=true
versionRange="[4.5.1,5)"
ordering="AFTER"
side="BOTH"
'''.encode()
with tempfile.TemporaryDirectory(dir=ROOT) as tmp:
    subprocess.run([args.javac,"-encoding","UTF-8","-proc:none","-source","8","-target","8",
        "-Xlint:-options","-classpath",cp,"-d",tmp,*map(str,sorted((ROOT/"src").glob("*.java")))],check=True)
    for path in Path(tmp).rglob("*.class"):
        files[path.relative_to(tmp).as_posix()]=path.read_bytes()
target=args.out/"Jurassic-Placeable-1.16.5-1.0.0.jar"
with zipfile.ZipFile(target,"w",compression=zipfile.ZIP_DEFLATED) as jar:
    for name,contents in sorted(files.items()):
        info=zipfile.ZipInfo(name,(2020,1,1,0,0,0))
        jar.writestr(info,contents,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
print(target.name,len(labels),"项摆放",len(models),"个模型",states,"项外观",hashlib.sha256(target.read_bytes()).hexdigest())

