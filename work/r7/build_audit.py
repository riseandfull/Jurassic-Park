"""比较复建与测试通过的各条目，不依赖 ZIP 时间戳。"""
from pathlib import Path
import zipfile,hashlib,json,sys,collections
W=Path(__file__).resolve().parents[1]
log=(W/'r7'/sys.argv[1]).read_text(encoding="utf-8-sig",errors='replace')
test=Path(next(x.split(' ',1)[1]for x in log.splitlines() if x.startswith('解包测试 ')))
for f in (test/'R/result').glob('*/*'):
 orig=W/'rig7'/f.parent.name/f.name
 if not (orig.is_file()and f.suffix in ('.jar','.zip')):continue
 if hashlib.sha256(f.read_bytes()).digest()==hashlib.sha256(orig.read_bytes()).digest():continue
 with zipfile.ZipFile(orig) as q,zipfile.ZipFile(f) as z:
  keys1=set(k for k in q.namelist()if not k.endswith('/') or k.startswith('shaders/world'))
  keys2=set(k for k in z.namelist()if not k.endswith('/') or k.startswith('shaders/world'))
  diff=sorted(k for k in keys1&keys2 if q.read(k)!=z.read(k))
  if not diff and keys1==keys2:continue
  print(f.name,'少',len(keys1-keys2),'多',len(keys2-keys1),'差异',len(diff),collections.Counter(Path(k).suffix for k in diff),diff[:2])
