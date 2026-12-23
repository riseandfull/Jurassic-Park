from base import *
base=W/'baseline05/mods'
testing=W/'trial/mods'
active=g/'mods'
def hashof(f):
 with f.open('rb') as fh:return hashlib.file_digest(fh,'sha256').hexdigest()
a={i.name:i for i in base.glob('*.jar')}
b={i.name:i for i in testing.glob('*.jar') if i.name!='JC-QA.jar'}
assert len(a)==len(b)==65 and set(a)==set(i.name for i in active.glob('*.jar'))
assert len(set(a)-set(b))==1
changes=[]
for name,f in sorted(b.items()):
 old=name.replace('JurassiCraft-LocalPort-1.16.5-0.6.0','JurassiCraft-LocalPort-1.16.5-0.5.0')
 oldhash=hashof(a[old])
 assert hashof(active/old)==oldhash,old
 newhash=hashof(f)
 if oldhash!=newhash:
  with zipfile.ZipFile(f) as z:
   assert z.testzip()==None and 'META-INF/mods.toml' in z.namelist()
  changes.append(dict(本轮文件=name,旧文件=old,SHA256=newhash,原SHA256=oldhash))
assert len(changes)==9
target=out/'升级记录/回退包-0.5.0.zip'
dump(W/'round6.json',changes)
if not target.exists():
 with zipfile.ZipFile(target,'x',compression=zipfile.ZIP_DEFLATED) as z:
  for item in changes:z.write(base/item["旧文件"],'mods/'+item["旧文件"])
  z.write(W/'round6.json','九项变更.json')
  for path in (W/'baseline05/outputs').iterdir():
   if path.suffix in ('.md','.json','.zip'):z.write(path,'第一轮说明/'+path.name)
  z.writestr('回退说明.txt','退出游戏并备份存档。按九项变更.json 移出新版本的九项，在原模组目录放回本压缩包 mods 中的对应九项，禁止两个 JurassiCraft 共存。仅建议恢复升级前的存档。此包仅限本机恢复。'.encode('utf-8-sig'))
with zipfile.ZipFile(target) as z:
 assert not z.testzip()
 for i in changes:assert hashlib.sha256(z.read('mods/'+i['旧文件'])).hexdigest()==i['原SHA256']
print('共',len(changes),'个更新，已校验回退包',target.stat().st_size)
