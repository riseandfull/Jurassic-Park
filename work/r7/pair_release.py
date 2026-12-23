"""将协作目录的已封存版本按 SHA256 配对。避免构建与测试在写入途中交错。"""
from checkpoint import W,digest,sha,enc,safeput
import json,zipfile,io,re
from pathlib import Path
R=W/'r7'
G=W/'rig7'
INDEX=R/'paired_state.json'
GROUPS={'forest':'ForestPortChecks.java','aa':'ActuallyChecks.java','survival':'SurvivalChecks.java','tconstruct':'TinkerChecks.java','world':'WorldPortChecks.java'}
def read(f):return json.loads(f.read_text(encoding='utf-8-sig'))
def collect():
 docs={}
 files={}
 for group,qa in GROUPS.items():
  folder=R/'swarm'/group/'release'
  meta=read(folder/'manifest.json')
  if 'latest'in meta and 'directory'in meta:
   assert meta['latest']==meta['directory'],group
  if 'versions'in meta:
   ident=meta['latest']
   row,=[r for r in meta['versions']if r['version']==ident]
   jar=row['jar']
   meta={'qa':row['qa'],'jars':[jar],'config':[],'sha256':{jar:row['jar_sha256'],row['qa']:row['qa_sha256']}}
  else:ident=meta['directory']
  assert Path(ident).name==ident and ident not in ('.','..')
  root=(folder/ident).resolve()
  assert folder.resolve()in root.parents
  assert Path(meta['qa']).name==qa and meta['jars']
  record={'目录':ident,'测试源码':qa,'测试哈希':meta['sha256'][meta['qa']],'运行':{}}
  for key in [meta['qa'],*meta['jars'],*meta['config']]:
   path=(root/key).resolve()
   assert root in path.parents
   data=path.read_bytes()
   stamp=sha(data)
   assert stamp==meta['sha256'][key],key
   if key==meta['qa']:
    target=R/'paired'/qa
   else:
    if key in meta['jars']:
     assert key.endswith('.jar') and 'JC-QA'not in key
     name='mods/'+Path(key).name
     with zipfile.ZipFile(io.BytesIO(data))as z:
      assert not z.testzip() and 'META-INF/mods.toml'in z.namelist()
    else:
     assert key in ['config/waterstrainer/waterstrainer_loottables.txt','config/toughasnails/thirst.toml']
     name=key
    target=G/name
    assert target.is_file() and G.resolve() in target.resolve().parents
    record['运行'][name]=stamp
   assert target not in files
   files[target]=data
  docs[group]=record
 return docs,files
def paired_qa():
 result={f.name:f for f in (W/'qa').glob('*.java')}
 if INDEX.exists():
  records=read(INDEX)
  for group,rec in records.items():
   name=GROUPS[group]
   test=R/'paired'/name
   assert digest(test)==rec['测试哈希']and rec['测试源码']==name,(name,'本次封存测试不匹配')
   for rel,h in rec['运行'].items():
    if rel.startswith('mods/'):assert digest(G/rel)==h,(group,rel)
   result[name]=test
 return dict(sorted(result.items()))
if __name__=='__main__':
 rows,files=collect()
 for g,m in rows.items():print(g,m['目录'],len(m['运行']))
 print('已核对',len(files),'个配对文件，未改动游戏目录。')
