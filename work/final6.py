from base import *
dest=W.parent/'outputs'
def same(a,b):return hashlib.sha256(a.read_bytes()).digest()==hashlib.sha256(b.read_bytes()).digest()
for f in dest.iterdir():
 if f.suffix=='.lnk':continue
 assert same(f,out/'升级记录'/f.name),f
data=load(next(dest.glob('*.json')))
assert len(data['本轮修订'])==10
for row in data['本轮修订']:
 assert data['部署模组'][row['本轮文件']]['SHA256']==row['SHA256']
assert len(data['部署模组'])==65 and len(data['原始模组迁移表'])==62
assert not any((g/'saves').glob('QA_Jurassic*'))
with zipfile.ZipFile(next(dest.glob('*.zip'))) as z:
 assert not z.testzip()
 print([n for n in z.namelist() if n.startswith("qa/")])
 assert b'HIVE OK' in z.read('qa/Smoke.java')
 assert 'class Apiary' in z.read('sh/ports/Gendustry.java').decode('utf8')
for suffix in ['*.md','*.html']:
 s=next(dest.glob(suffix)).read_text('utf8')
 for name in ['回退包-0.5.0-十项.zip','0.6.0','独立工作','蜂王','升级卡','27 格','喷漆器','野牛舞']:assert name in s,name
 for old in ['0.5.0.jar','单人驾驶，不搭载','旧版存盘坐标列表与传送功能未移植','未完整移植野牛','旧式多槽实验界面']:assert old not in s,old
print('交付文档一致，源码归档与十项模组散列通过')
