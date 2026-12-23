"""只读核查交接基线。--local 额外核对原工作站的构建和联测材料。"""
import argparse
import hashlib
import json
import subprocess
import sys
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
W = ROOT / "work"
R = W / "r7"
BUILD = "851a2c80f1bbb2a7c641"
ARCHIVE = R / "builds" / (BUILD + "-src.zip")
DIGEST = "96ddb5a6616464a3852dd95eee90dcd6532feb40d585a4db8c8bd6ef81316648"
GROUPS = ("aa", "forest", "survival", "tconstruct", "world")


def read(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def require(ok, message):
    if not ok:
        raise SystemExit("校验未通过：" + str(message))


def sha(data):
    return hashlib.sha256(data).hexdigest()


def baseline():
    require(len(read(R / "inventory.json")) == 62, "原包条目数")
    require(sha(ARCHIVE.read_bytes()) == DIGEST, ARCHIVE)
    with ZipFile(ARCHIVE) as z:
        require(z.testzip() is None, "封存源码 CRC")
        manifest = z.read("sources.sha256").decode("utf8").splitlines()
        require(len(manifest) == 443, "封存清单数量")
        for line in manifest:
            digest, name = line.split("  ", 1)
            require(sha(z.read(name)) == digest, name)
            # 只检查开发源码没有漏交。工作树允许领先于历史候选。
            if "/" in name and not name.startswith("defaults/"):
                if name in {"qa/META-INF/mods.toml", "qa/pack.mcmeta"}:
                    name = name.replace("qa/", "qa/classes/")
                require((W / name).is_file(), name)
        require(z.read("inputs.json") == (ROOT / "handoff/inputs.json").read_bytes(), "依赖清单")
        require(json.loads(z.read("候选版本.json"))["候选摘要"] == BUILD, "候选摘要")
    require(read(R / "builds" / (BUILD + ".json"))["编号"] == BUILD, "游戏清单")
    for group in GROUPS:
        current = read(R / "swarm" / group / "release/manifest.json")
        if "versions" in current:
            ident = current["latest"]
            item = next(v for v in current["versions"] if v["version"] == ident)
            qa, expected = Path(item["qa"]).name, item["qa_sha256"]
        else:
            ident = current["directory"]
            qa = current["qa"]
            expected = current["sha256"][qa]
        copies = (W / "qa", R / "swarm" / group, R / "paired", R / "qa-frozen")
        require(any((d / qa).is_file() and sha((d / qa).read_bytes()) == expected for d in copies),
                f"{group} 缺少与清单配对的 {qa}")
        print(group, ident)
    evidence = read(ROOT / "handoff/last-run.json")
    runs = evidence["进程"]
    require(evidence["候选摘要"] == BUILD and len(runs) == 9, "历史场次")
    require(sum(r["返回"] for r in runs) == 35, "进世界次数")
    for r in runs:
        require(r["结束码"] == 0 and r["返回"] == len(r["场景"].split("+")), r["日志"])
        require(r["失败"] == ["AA_PHANTOM FAILURE java.lang.AssertionError: 忽略不合法维度名"] * r["返回"], r["日志"])
    if (ROOT / ".git").exists():
        names = subprocess.check_output(["git", "ls-files", "-z"], cwd=ROOT).decode("utf8")
        for name in names.lower().split("\0"):
            require(not name.endswith((".jar", ".class", ".log", ".jar.part")) and
                    "/saves/" not in "/" + name and not name.startswith(("work/rig7/", "outputs/")), name)
    print("交接材料通过。原包 62 项，封存记录 443 项。历史第十四批仍有 35 次 AA_PHANTOM 失败。", flush=True)
    return runs


def local(runs):
    hmcl = Path(r"D:\Minecraft\Hello Minecraft Launcher")
    required = [hmcl / "Jurassic/.minecraft", hmcl / "Jurassic-1.16.5/.minecraft/versions/Jurassic-1.16.5/mods",
                Path(r"E:\All_Java\jdk1.8.0_261\bin\javac.exe"), Path(r"E:\All_Java\JDK_21\bin\javac.exe"),
                W / "compilecp.txt", W / "rig7/mods", W / "pid.json", W / "aa/ActuallyAdditions-1.16"]
    if (W / "compilecp.txt").exists():
        required.extend(Path(p) for p in (W / "compilecp.txt").read_text("utf-8-sig").strip().split(";") if p)
    missing = [str(p) for p in required if not p.exists()]
    require(not missing, "缺少本机环境，请看 docs/交接文档.md\n" + "\n".join(missing[:10]))
    for r in runs:
        p = W / r["日志"]
        require(p.exists() and sha(p.read_bytes()) == r["SHA256"], p)
    subprocess.run([sys.executable, "-B", "-X", "utf8", "work/r7/pair_release.py"], cwd=ROOT, check=True)
    print("本机环境、历史日志摘要和五组配对校验通过。没有启动游戏。")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--local", action="store_true", help="仅在完整工作站运行")
    args = parser.parse_args()
    records = baseline()
    if args.local:
        local(records)
