"""保留官方 JAR，用旧整合包的七份配置生成客户端光源补充包和独立配置暂存件。"""
from pathlib import Path
import argparse
import hashlib
import json
import os
import re
import subprocess
import tempfile
import zipfile

ROOT=Path(__file__).resolve().parent
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument("--original",type=Path,required=True,help="原整合包 mods 路径")
parser.add_argument("--official",type=Path,required=True,help="已安装官方 1.16.5.1 的 mods 路径")
parser.add_argument("--classpath",type=Path,required=True,help="Forge 1.16.5 的 SRG 类路径文件")
parser.add_argument("--out",type=Path,default=ROOT/"mods")
parser.add_argument("--configs",type=Path,default=ROOT/"staging/config",help="独立暂存的配置目录")
parser.add_argument("--javac",default="javac")
args=parser.parse_args()
current=args.official.parent/"config"
old=args.original.parent/"config"
if args.configs.resolve() in (current.resolve(),old.resolve()):
    parser.error("配置请暂存到单独目录")
for p in (args.out,args.configs):
    p.mkdir(parents=True,exist_ok=True)
official=args.official/"dynamiclights-1.16.5.1.jar"
with zipfile.ZipFile(official) as z:
    assert "atomicstryker/dynamiclights/server/DynamicLights.class" in z.namelist()
with zipfile.ZipFile(args.original/"Dynamic-Lights-Mod-1.10.2.jar") as z:
    assert "atomicstryker/dynamiclights/client/modules/FloodLightSource.class" in z.namelist()


def read(name):
    data={}
    for line in (old/("DynamicLights_"+name+".cfg")).read_text(encoding="utf-8-sig").splitlines():
        match=re.fullmatch(r'\s*[SIB]:(.+?)=(.*)',line)
        if match:
            data[match[1].strip('"')]=match[2].strip()
    return data


def lighting(text):
    result={}
    for pair in text.split(","):
        name,_,value=pair.strip().partition("=")
        if not name:
            continue
        if ":" not in name:
            name="minecraft:"+name
        if name=="minecraft:lit_pumpkin":
            name="minecraft:jack_o_lantern"
        result[name]=max(0,min(15,int(value or "15")))
    return result


def encode(value):
    return (json.dumps(value,ensure_ascii=False,indent=2)+"\n").encode("utf-8")


rules={}
for section,out in (("thePlayer","player"),("otherPlayers","others"),("dropItems","drops"),("mobEquipment","equipment")):
    values=read(section)
    rules[out]=lighting(values["LightItems"])
    if "TurnedOffByWaterItems" in values:
        rules[out+"WaterOff"]=list(lighting(values["TurnedOffByWaterItems"]))
values=read("floodLights")
rules["beam"]=lighting(values["FloodLightItems"])
rules["simpleMode"]=values["simpleMode"].lower()=="true"
rules["entityLight"]={k:int(v) for k,v in read("entityClasses").items() if k!="update Interval"}
rules["burning"]={k:int(v)!=0 for k,v in read("onFire").items() if k!="update Interval"}
rules["scanMillis"]=max(50,int(read("mobEquipment").get("update Interval",1000)))
rules["flameArrows"]=True
rules["primedCreepers"]=True
rules["yieldToOptifine"]=True
files={"jurassic-light-defaults.json":encode(rules)}
(args.configs/"jurassiclights-client.json").write_bytes(encode(rules))

# 1.16.5.1 以维度 path 比较屏蔽列表。着火玩家分支不查物品表，故同时禁用整合包内现有维度。
dims={"overworld","the_nether","the_end"}
for jar in args.official.glob("*.jar"):
    with zipfile.ZipFile(jar) as z:
        for name in z.namelist():
            m=re.fullmatch("data/[^/]+/dimension/(.+)[.]json",name)
            if m:
                dims.add(m[1])
for name in ("dynamiclights.cfg","dynamiclights_selflight.cfg","dynamiclights_droppeditems.cfg"):
    src=current/name
    data=json.loads(src.read_text(encoding="utf-8-sig")) if src.exists() else {}
    if name=="dynamiclights.cfg":
        data["bannedDimensions"]=sorted(set(data.get("bannedDimensions",[]))|dims)
    else:
        data["itemsList"]=[]
        data.setdefault("notWaterProofList",['{nameId:"minecraft:torch"}'])
    (args.configs/name).write_bytes(encode(data))
files["META-INF/mods.toml"]='''modLoader="javafml"
loaderVersion="[36,)"
license="本地整合包适配"
[[mods]]
modId="jurassiclights"
version="1.0.0"
displayName="动态光源 · 经典照明"
description="恢复旧整合包的装备、燃烧、末影之眼投光与分级亮度。"
[[dependencies.jurassiclights]]
modId="dynamiclights"
mandatory=true
versionRange="[1.16.5.1,)"
ordering="AFTER"
side="CLIENT"
'''.encode()
files["pack.mcmeta"]=encode({"pack":{"pack_format":6,"description":"动态光源 · 经典照明"}})
for locale,words in (("zh_cn",["动态光源开关","已开启动态光源","已关闭动态光源","OptiFine 动态光源已开启，经典照明已暂停"]),
                     ("en_us",["Toggle Dynamic Lights","Dynamic Lights enabled","Dynamic Lights disabled","OptiFine Dynamic Lights is active, classic lighting suspended"])):
    files["assets/jurassiclights/lang/"+locale+".json"]=encode(dict(zip(
        ["key.jurassiclights.toggle","jurassiclights.on","jurassiclights.off","jurassiclights.optifine"],words)))
with tempfile.TemporaryDirectory(dir=ROOT) as tmp:
    subprocess.run([args.javac,"-encoding","UTF-8","-proc:none","-source","8","-target","8","-Xlint:-options",
        "-classpath",args.classpath.read_text(encoding="utf-8-sig").strip(),"-d",tmp,*map(str,sorted((ROOT/"src").glob("*.java")))],check=True)
    for path in Path(tmp).rglob("*.class"):
        files[path.relative_to(tmp).as_posix()]=path.read_bytes()
target=args.out/"Jurassic-Lights-1.16.5-1.0.0.jar"
with zipfile.ZipFile(target,"w") as jar:
    for name,value in sorted(files.items()):
        jar.writestr(zipfile.ZipInfo(name,(2020,1,1,0,0,0)),value,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
print(target.name,hashlib.sha256(target.read_bytes()).hexdigest(),"维度",sorted(dims))

