"""逐文件备份当前的 0.6.0 交付，排除账号、皮肤及存档。可在沙盒副本演练替换与回退。"""
import zipfile,sys,json,os,shutil,collections,subprocess
from pathlib import Path
from checkpoint import W,ROOT,DEST,enc,safeput,digest,sha
from release7 import R,B,G,PROD,V,SUB,FOLDER,baseline,config,read,hashfile,inpath,file_set,make_plan
DOCS=['校验整合包.py',*[V+'-'+n for n in ['迁移清单.json','本地移植源码与复建工具.zip','升级总结.md','升级手册.html']]]
def archive(records,base,destination,docs):
 expected={}
 for key,rec in records.items():
  if rec['原始'] is not None:
   p=inpath(base,key)
   assert hashfile(p)==rec['原始'],key
   expected['游戏/'+key]=p
 for name in DOCS:
  p=docs/name
  assert p.is_file() and digest(p)==digest(B/'outputs'/name),name
  expected['记录/'+name]=p
 destination.parent.mkdir(exist_ok=True,parents=True)
 data={name:digest(p)for name,p in expected.items()}
 if not destination.exists():
  tmp=destination.with_suffix('.zip.writing')
  with zipfile.ZipFile(tmp,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=3)as z:
   for key,src in expected.items():
    z.writestr(zipfile.ZipInfo(key,(2026,12,18,0,0,0)),src.read_bytes(),compress_type=zipfile.ZIP_STORED if src.suffix in ('.jar','.zip') else zipfile.ZIP_DEFLATED)
   z.writestr(zipfile.ZipInfo('原件哈希.json',(2026,12,18,0,0,0)),enc(data))
  verify(tmp,data)
  tmp.replace(destination)
 verify(destination,data)
 print('回退归档',len(expected),'个原件',destination.name,digest(destination)[:16],destination.stat().st_size)
 return data
def verify(p,data=None):
 with zipfile.ZipFile(p)as z:
  assert z.testzip() is None
  saved=json.loads(z.read('原件哈希.json'))
  if data is not None:assert data==saved
  assert set(z.namelist())==set(saved)|{'原件哈希.json'}
  assert len(z.namelist())==1+len(saved)
  for k,h in saved.items():
   assert sha(z.read(k))==h and '..'not in k and k.startswith(('游戏/','记录/')),k
def mirror_backup(plan):
 assert plan['实例']==str(PROD)
 baseline()
 records=plan['变更']
 name='回退包-0.6.0-'+sha(enc({k:r['原始'] for k,r in records.items()}))[:12]+'.zip'
 first=ROOT/'outputs'/name
 second=DEST/'升级记录'/name
 data=archive(records,PROD,first,DEST/'升级记录')
 if not second.exists():safeput(second,first.read_bytes())
 assert digest(first)==digest(second)
 verify(second,data)
 info={'名称':name,'SHA256':digest(first),'原件数':len(data),'追踪文件':len(plan['变更'])}
 safeput(R/'backup_release.json',enc(info))
 print('双盘哈希核对成功')
 return info
def simulate():
 make_plan()
 prod=read(R/'release_dry.json')
 import tempfile
 # 独立目录只保留本次变更和必要的运行标识。保留演练现场便于复查。
 temp=Path(tempfile.mkdtemp(prefix='sim-',dir=FOLDER)).resolve()
 source=temp/'stage'
 root=temp/V
 game=root/SUB
 baseline()
 game.mkdir(parents=True)
 ref=prod['变更']
 for k,r in ref.items():
  if r['原始']is not None:
   p=inpath(game,k)
   p.parent.mkdir(exist_ok=True,parents=True)
   shutil.copy2(inpath(PROD,k),p)
   assert hashfile(p)==r['原始']
 files=file_set(False)
 settings=config(False)
 for k,r in ref.items():
  if r['新版'] is not None:
   data=settings[k]if k in settings else files[k].read_bytes()
   assert sha(data)==r['新版']
   safeput(inpath(source/'文件',k),data)
 prod.update({'用途':'演练','实例':str(game),'保留':{},'游戏文件':{k:v for k,v in prod['游戏文件'].items()if k in ref}})
 safeput(source/'清单.json',enc(prod))
 docs=root/'升级记录'
 docs.mkdir(parents=True)
 for name in DOCS:shutil.copy2(B/'outputs'/name,docs/name)
 arc=docs/'回退演练.zip'
 archive(ref,game,arc,docs)
 info={'名称':arc.name,'SHA256':digest(arc)}
 make_kit(source,docs,info)
 print('演练目录',source)
 safeput(R/'simulate_release.json',enc({'暂存':str(source),'运行目录':str(game)}))
def make_kit(source,docs,archive_info):
 target=docs/'回退到0.6.0'
 plan=read(source/'清单.json')
 assert (docs/archive_info['名称']).is_file()and digest(docs/archive_info['名称'])==archive_info['SHA256']
 entry={'计划':plan,'备份':archive_info}
 safeput(target/'变更清单.json',enc(entry))
 safeput(target/'回退.ps1',(R/'rollback_release.ps1').read_bytes())
 safeput(target/'替换.ps1',(R/'swap_release.ps1').read_bytes())
def ready(source):
 assert source.resolve().parent==FOLDER.resolve()
 plan=read(source/'清单.json')
 assert plan['用途']=='封存'and plan['实例']==str(PROD)
 backup=mirror_backup(plan)
 for docs in [ROOT/'outputs',DEST/'升级记录']:make_kit(source,docs,backup)
if __name__=='__main__':
 if len(sys.argv)==2 and sys.argv[1]=='--simulate':simulate()
 elif len(sys.argv)==3 and sys.argv[1]=='--ready':ready(Path(sys.argv[2]))
 elif len(sys.argv)==2 and sys.argv[1]=='--backup':
  make_plan()
  mirror_backup(read(R/'release_dry.json'))
 else:raise SystemExit('指定 --backup 或 --simulate 或 --ready 暂存路径')
