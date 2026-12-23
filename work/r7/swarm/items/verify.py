"""离线核对六个本地移植包。仅从 --original 指定的原始 mods 目录读取原版贴图。"""
from pathlib import Path
import argparse
import hashlib
import json
import re
import struct
import zipfile

BASE = Path(__file__).resolve().parent
WORK = BASE.parents[2]
SPECS = {
    "creed": ("minecreed", 67, 55, ["minecreed-1.9-MC-1.10.jar"]),
    "field": ("jurassic_field", 2, 2, ["Harvester-Scythe-Mod-1.10.2.jar", "torcharrows-1.10.2-1.jar"]),
    "flight": ("vc", 8, 4, ["ViesCraft-0.2.9b-mc1.10.2.jar"]),
    "gods": ("godweapons", 63, 59, ["Gods-Weapons-Mod-1.10.2.jar"]),
    "ribbons": ("jurassic_ribbons", 8, 16, ["TwinTails-Mod-1.10.2.jar"]),
    "tools": ("jurassic_tools", 260, 260, ["Frankenstein-Items-Mod-1.10.2.jar"]),
}


def check_tiers():
    old = (WORK / "b/localsrc/1/com/shirtandtieler/frankenitems/items/ModItems.java").read_text(encoding="utf8")
    new = (WORK / "b/ports/src/jurassic/tools/Materials.java").read_text(encoding="utf8")
    old = re.sub(r"\((?:int|float|String)\)|\s+", "", old)
    new = re.sub(r"\s+", "", new)
    def parse(s, prefix):
        rows = re.findall(re.escape(prefix) + r'([wsigd]{2,3})",([^)]*)\)', s)
        assert len(rows) == 140
        return {key: tuple(map(float, values.replace("f", "").split(","))) for key, values in rows}
    a, b = parse(old, 'addToolMaterial("mat_'), parse(new, 'newTools.Tier("')
    assert len(a) == 140 and a == b
    print("工具材料表 140 组，采掘等级、耐久、效率、伤害及附魔能力均与原表一致。")


def ingredient(value):
    return json.dumps(value, sort_keys=True)


def signatures(data):
    if "pattern" in data:
        key = data["key"]
        mat = tuple(tuple(ingredient(key.get(c)) for c in row) for row in data["pattern"])
        assert set(key) == set("".join(data["pattern"])) - {" "}
        yield ("shaped", mat)
        if data["type"] != "jurassic_tools:ordered_pickaxe":
            yield ("shaped", tuple(row[::-1] for row in mat))
    elif "ingredients" in data:
        yield ("shapeless", tuple(sorted(ingredient(i) for i in data["ingredients"])))
    else:
        yield (data["type"], ingredient(data["ingredient"]))


def check_jar(module, source, folder):
    mod, n_models, n_recipes, names = SPECS[module]
    source_pngs = set()
    for name in names:
        with zipfile.ZipFile(source / name) as src:
            source_pngs.update(src.read(n) for n in src.namelist() if n.endswith(".png"))
    jar = folder / f"jurassic_{module}-1.16.5-1.0.0.jar"
    with zipfile.ZipFile(jar) as z:
        files = set(z.namelist())
        assert len(files) == len(z.namelist()) and z.testzip() is None
        blobs = {n: json.loads(z.read(n)) for n in files if n.endswith((".json", ".mcmeta"))}
        assert f'modId="{mod}"' in z.read("META-INF/mods.toml").decode()
        assert blobs["pack.mcmeta"]["pack"]["pack_format"] == 6
        assert all(int.from_bytes(z.read(n)[6:8], "big") == 52 for n in files if n.endswith(".class"))
        pngs = [n for n in files if n.endswith(".png")]
        for n in pngs:
            assert z.read(n) in source_pngs, n
        models = {n: d for n, d in blobs.items() if "/models/" in n}
        recipes = {n: d for n, d in blobs.items() if "/recipes/" in n}
        assert len(models) == n_models and len(recipes) == n_recipes
        zh = blobs[f"assets/{mod}/lang/zh_cn.json"]
        assert zh.keys() == blobs[f"assets/{mod}/lang/en_us.json"].keys()
        for n, data in models.items():
            assert n == n.lower(), n
            for texture in data.get("textures", {}).values():
                if texture.startswith(mod + ":"):
                    assert f"assets/{mod}/textures/{texture.split(':', 1)[1]}.png" in files, (n, texture)
            links = [data.get("parent", "")]
            for stage in data.get("overrides", []):
                links.append(stage["model"])
                assert stage["predicate"].get("pulling", 1) in (0, 1), n
            for link in links:
                if link.startswith(mod + ":"):
                    assert f"assets/{mod}/models/{link.split(':', 1)[1]}.json" in files, (n, link)
        seen = {}
        for n, data in recipes.items():
            out = data["result"]
            out = out if isinstance(out, str) else out["item"]
            ns, key = out.split(":", 1)
            if ns == mod:
                assert f"assets/{mod}/models/item/{key}.json" in files, (n, out)
                assert f"item.{mod}.{key}" in zh or f"block.{mod}.{key}" in zh, (n, out)
            for sig in signatures(data):
                assert seen.setdefault(sig, out) == out, (n, seen[sig], out)
        for n, data in blobs.items():
            if "/tags/items/" in n:
                for item in data["values"]:
                    if item.startswith(mod + ":"):
                        assert f"assets/{mod}/models/item/{item.split(':', 1)[1]}.json" in files, (n, item)
        if module == "ribbons":
            meshes = [n for n in files if n.endswith(".mesh")]
            assert len(meshes) == 8
            for n in meshes:
                raw = z.read(n)
                size, = struct.unpack(">I", raw[:4])
                assert size > 0 and size % 4 == 0 and len(raw) == 4 + size*32
        if module == "gods":
            assert all(f"assets/godweapons/textures/gui/book/r{i}.png" in files for i in range(1, 20))
        if module == "creed":
            assert all(f"assets/minecreed/textures/entity/model{i}.png" in files for i in "bolt bullet knife medicine pbd poison tomahawk".split())
        print(f"{mod}  模型 {len(models)}  原贴图 {len(pngs)}  配方 {len(recipes)}  SHA-256 {hashlib.sha256(jar.read_bytes()).hexdigest()[:16]}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--original", type=Path, required=True)
    parser.add_argument("--mods", type=Path, default=BASE / "mods")
    args = parser.parse_args()
    check_tiers()
    for module in SPECS:
        check_jar(module, args.original, args.mods)

