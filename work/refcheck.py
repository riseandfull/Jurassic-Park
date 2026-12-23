"""验证归档的源文件、复建目标内容、可选的实际复建记录。运行时只读。"""
from pathlib import Path
from source_release import canonical,digest,OUT,W
import argparse,zipfile,json,hashlib,sys
def check(bundle,game,results=None):
 with zipfile.ZipFile(bundle) as z:
  assert z.testzip() is None and len(set(z.namelist()))==len(z.namelist())
  data=json.loads(z.read('reference.json'))
  assert set(data['fixes_extra'])==set(json.loads(z.read('inputs.json'))['patches'])
  checks=z.read('sources.sha256').decode().splitlines()
  entries=set()
  for line in checks:
   expected,name=line.split('  ',1)
   assert hashlib.sha256(z.read(name)).hexdigest()==expected,name
   entries.add(name)
  assert entries==set(z.namelist())-{'sources.sha256'}and len(entries)==len(checks)
 expected={}
 for group,files in data.items():
  assert not (set(files)&set(expected)),group
  expected.update(files)
 byname={p.name:p for root in ['mods','resourcepacks','shaderpacks'] for p in (game/root).iterdir() if p.is_file()}
 exact=0
 content=0
 for name,r in expected.items():
  p=byname[name]
  if digest(p)==r['sha256']:exact+=1
  else:
   assert canonical(p)==r['entries'],name
   content+=1
 if results:
  audit=json.loads((results/'checks.json').read_text('utf-8-sig'))
  assert set(audit)==set(expected),set(audit)^set(expected)
  for n,r in expected.items():
   f=results/'result'/byname[n].parent.name/n
   assert audit[n]['entries']==r['entries']==canonical(f),n
   assert audit[n]['sha256']==digest(f)and audit[n]['比对']in ('整包一致','内部文件一致'),n
  print('本次复建检查',len(audit),'项，实际输出逐项相符')
 print('已归档',len(checks),'个源码及依赖记录。目标',len(expected),'项，整包一致',exact,'项，内部归档一致',content,'项。')
 return dict(源码条目=len(checks),复建目标=len(expected),整包一致=exact,内部一致=content,归档SHA256=digest(bundle))
if __name__=='__main__':
 ap=argparse.ArgumentParser(description=__doc__)
 ap.add_argument('--bundle',type=Path,default=OUT)
 ap.add_argument('--game',type=Path,default=W/'rig7')
 ap.add_argument('--results',type=Path,help='完整离线复建的 R 目录，含 checks.json')
 args=ap.parse_args()
 check(args.bundle,args.game,args.results)
