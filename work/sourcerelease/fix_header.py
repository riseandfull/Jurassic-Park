"""隔离重建资源与 7 个补丁。只接受新建的输出目录，绝不写回游戏。"""
import re, json, hashlib, zipfile, argparse, shutil
from pathlib import Path
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--raw',required=True,type=Path)
parser.add_argument('--pack',required=True,type=Path)
parser.add_argument('--out',required=True,type=Path)
args=parser.parse_args()
raw=args.raw.resolve()
g=args.out.resolve()
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def dump(p,v):
 p.parent.mkdir(parents=True,exist_ok=True)
 p.write_text(json.dumps(v,ensure_ascii=False,indent=2),encoding='utf8')
if g.exists() or any((p/'.minecraft').is_dir() or p.name.lower()=='.minecraft' for p in (g,*g.parents)):
 raise SystemExit('请指定游戏目录以外尚未创建的独立输出路径。')
inputs=json.loads((Path(__file__).parent/'inputs.json').read_bytes())
for n,inf in inputs['patches'].items():
 if sha(raw/n)!=inf['sha256']:raise SystemExit('补丁原件校验失败 '+n)
if {p.name for p in raw.glob('*.jar')}!=set(inputs['patches']):raise SystemExit('原件目录只能放入指定的 7 个未修改 JAR。')
(g/'mods').mkdir(parents=True)
(g/'resourcepacks').mkdir()
shutil.copyfile(args.pack,g/'resourcepacks/Jurassic-Fixes-1.16.5.zip')

