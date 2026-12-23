from pathlib import Path
import argparse, json, zipfile, hashlib, tomllib
p=argparse.ArgumentParser(description="静态校验本地兼容版模组及材质修复包")
p.add_argument("--dir", type=Path, required=True, help="build.py 输出目录")
p.add_argument("--reference", type=Path, help="供逐字节比对的已有版本目录")
p.add_argument("--pack", type=Path, help="附加检查的修复包 zip")
p.add_argument("--report", type=Path, help="输出校验记录")
args=p.parse_args()
result=[]
paths=[args.dir/("jurassic_"+k+"-1.16.5-1.0.0.jar") for k in "field diet tools ribbons gods flight creed".split()]
if args.pack:paths.append(args.pack)
for file in paths:
    row={"file":file.name,"sha256":hashlib.sha256(file.read_bytes()).hexdigest()}
    with zipfile.ZipFile(file) as z:
        assert z.testzip() is None, file
        names=set(z.namelist())
        assert len(names)==len(z.namelist()), file
        assert json.loads(z.read("pack.mcmeta"))["pack"]["pack_format"]==6, file
        docs={n:json.loads(z.read(n)) for n in names if n.endswith(".json")}
        row.update(json=len(docs),pack_format=6)
        if file.suffix==".jar":
            info=tomllib.loads(z.read("META-INF/mods.toml").decode("utf8"))
            modid=info["mods"][0]["modId"]
            classes=[n for n in names if n.endswith(".class")]
            assert classes and all(z.read(n)[:8]==bytes.fromhex("cafebabe00000034") for n in classes), file
            recipes=[r for k,r in docs.items() if k.startswith(f"data/{modid}/recipes/")]
            for r in recipes:
                target=r.get("result")
                if isinstance(target,dict):target=target.get("item")
                if isinstance(target,str) and target.startswith(modid+":"):
                    assert f"assets/{modid}/models/item/{target.split(':')[1]}.json" in names,(file,target)
            for k,doc in docs.items():
                if k.startswith(f"assets/{modid}/models/item/"):
                    for tex in doc.get("textures",{}).values():
                        if tex.startswith(modid+":"):
                            assert f"assets/{modid}/textures/{tex.split(':')[1]}.png" in names,(file,k,tex)
            row.update(modId=modid,classes=len(classes),classMajor=52,recipes=len(recipes))
            if args.reference:
                assert file.read_bytes()==(args.reference/file.name).read_bytes(),file
                row.update(byteIdentical=True)
    result.append(row)
    print(file.name,"✓",row)
if args.report:args.report.write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding="utf8")
