"""只读检查原实例内对两个通用库的引用，不读取世界、账号或联网配置。"""
from pathlib import Path
import argparse
import collections
import zipfile
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--original", type=Path, required=True, help="原实例的 mods 目录")
args = parser.parse_args()
results = [collections.Counter(), collections.Counter()]
patterns = ((b"com/hea3ven/tools/commonutils", b"com.hea3ven.tools.commonutils", b"h3nt-commonutils"),
            (b"net/malisis/core", b"net.malisis.core", b"malisiscore"))
jars = list(args.original.rglob("*.jar"))
for f in sorted(jars):
    with zipfile.ZipFile(f) as z:
        for n in z.namelist():
            if not n.endswith((".class", ".info", ".MF", ".json", ".cfg")):
                continue
            data = z.read(n).lower()
            for check, counts in zip(patterns, results):
                if any(word in data for word in check):
                    counts[f.relative_to(args.original).as_posix()] += 1
print("已检查原包 JAR 数", len(jars))
for name, counts in zip(("h3nt-commonutils", "MalisisCore"), results):
    print(name, dict(counts))

