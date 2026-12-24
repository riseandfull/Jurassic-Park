"""云端读取第十四批模组清单，或从原件重做七个补丁。无需 JDK 和本机实例。"""
import argparse
import hashlib
import json
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path
from zipfile import ZipFile

HERE = Path(__file__).resolve().parent
LOCK = json.loads((HERE / "cloud-mods.json").read_bytes())
FILES = LOCK["文件"]
PACK = "resourcepacks/Jurassic-Fixes-1.16.5.zip"


def sha(data):
    return hashlib.sha256(data).hexdigest()


def check_file(path, expected):
    if not path.is_file() or sha(path.read_bytes()) != expected:
        raise SystemExit(f"缺失或原件 SHA-256 不符：{path}")


def audit(root, kinds):
    errors = 0
    exact = 0
    equivalent = 0
    for name, item in FILES.items():
        if item["分类"] not in kinds:
            continue
        path = root / name
        if not path.is_file():
            print("缺少", name)
        elif sha(path.read_bytes()) == item["sha256"]:
            exact += 1
            continue
        elif "entries" in item:
            with ZipFile(path) as z:
                names = sorted(n for n in z.namelist() if not n.endswith("/") or n.startswith("shaders/world"))
                pairs = [[n, sha(z.read(n))] for n in names]
            if sha(json.dumps(pairs, ensure_ascii=False, indent=2).encode()) == item["entries"]:
                equivalent += 1
                print("内部文件一致，外层归档不同", name)
                continue
            print("内部文件不符", name)
        else:
            print("原件不符", name)
        errors += 1
    known = set(FILES)
    for f in (root / "mods").glob("*.jar"):
        if "mods/" + f.name not in known:
            errors += 1
            print("清单外模组", f.name)
    print(f"逐字节一致 {exact}，仅内容一致 {equivalent}，异常 {errors}")
    if errors:
        raise SystemExit(1)


def patch(raw, out, pack):
    archive = HERE.parent / "work/r7/builds" / (LOCK["候选"] + "-src.zip")
    check_file(archive, "96ddb5a6616464a3852dd95eee90dcd6532feb40d585a4db8c8bd6ef81316648")
    check_file(pack, FILES[PACK]["sha256"])
    if out.exists():
        raise SystemExit("请指定不存在的新输出目录")
    with tempfile.TemporaryDirectory() as scratch:
        temp = Path(scratch)
        with ZipFile(archive) as z:
            for n in ("fix.py", "inputs.json"):
                (temp / n).write_bytes(z.read(n))
        original = temp / "original"
        original.mkdir()
        for name, item in json.loads((temp / "inputs.json").read_bytes())["patches"].items():
            check_file(raw / name, item["sha256"])
            shutil.copyfile(raw / name, original / name)
        built = temp / "fixed"
        subprocess.run([sys.executable, "-B", "-X", "utf8", temp / "fix.py", "--raw", original,
                        "--pack", pack, "--out", built], cwd=temp, check=True)
        audit(built, {"修补", "资源"})
        out.mkdir(parents=True)
        for folder in ("mods", "resourcepacks"):
            shutil.copytree(built / folder, out / folder)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    modes = parser.add_subparsers(dest="mode", required=True)
    verify = modes.add_parser("check", help="检查解压后的目录")
    verify.add_argument("root", type=Path)
    verify.add_argument("--ports", action="store_true", help="只核对 35 个移植版与修复资源包")
    fix = modes.add_parser("patch", help="从已下载的七个原件和已知资源包离线生成修补版")
    fix.add_argument("raw", type=Path)
    fix.add_argument("out", type=Path)
    fix.add_argument("--pack", type=Path, default=HERE / "Jurassic-Fixes-1.16.5.zip")
    args = parser.parse_args()
    if args.mode == "patch":
        patch(args.raw, args.out, args.pack)
    else:
        audit(args.root, {"移植", "资源"} if args.ports else {"移植", "资源", "修补", "上游"})
