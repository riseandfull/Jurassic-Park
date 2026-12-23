"""按已编译的 SHA256 组合固化本组版本。每个目录自包含成品、测试和配置，最后更新入口清单。"""
from pathlib import Path
import argparse,hashlib,io,json,os,re,zipfile
root=Path(__file__).resolve().parents[1]
parser=argparse.ArgumentParser()
parser.add_argument('area',choices=['tconstruct','survival','world'])
parser.add_argument('--stage',action='store_true',help='使用独立候选构建，供主代理直接同步')
parser.add_argument('--candidate',action='store_true',help='只写入候选记录，不改变本轮实测的版本入口')
parser.add_argument('--expect',required=True,help='预期 JAR 的 SHA256 前缀，不少于八位')
a=parser.parse_args()
folder=(root/a.area).resolve()
if folder.parent!=root:raise SystemExit('源码目录不在预期项目中')
release=(folder/'release').resolve()
if release.parent!=folder:raise SystemExit('交付目录不在本组路径内')
def sha(raw):return hashlib.sha256(raw).hexdigest()
def source_snapshot(data):
 # 白名单排除反编译参考、缓存、编译产物与游戏实例。所有条目都相对 work/。
 work=root.parents[1]
 if a.area=='world':
  base=work/'local'
  files=[base/'build.py',base/'src/AmbienceFix.js',folder/'WorldPortChecks.java']
  files+=sorted(p for p in (base/'src').rglob('*.java') if p.parts[:len(base.parts)]==base.parts)
 else:
  base=folder
  inputs=['build.py','Sprites.java','farm.json','SurvivalChecks.java'] if a.area=='survival' else [
   'build.py','Atlas.java','old_materials.py','resources.py','gadgets.py','workshop.py','TinkerChecks.java']
  files=[base/name for name in inputs]
  files+=sorted((base/'src').rglob('*.java'))
  files+=[base/name for name in data if name.startswith('config/')]
 sources={}
 for path in sorted(files):
  is_world_qa=a.area=='world' and path.resolve()==folder/'WorldPortChecks.java'
  if not path.is_file() or (not is_world_qa and base not in path.resolve().parents):raise SystemExit('源码缺失或越界 '+str(path))
  entry=path.relative_to(work).as_posix()
  payload=path.read_bytes()
  entrykey=path.name if is_world_qa else path.relative_to(base).as_posix()
  if entrykey in data and data[entrykey]!=payload:raise SystemExit('归档与待发布版本不一致 '+entry)
  sources[entry]=payload
 stream=io.BytesIO()
 with zipfile.ZipFile(stream,'w') as archive:
  for name,raw in sorted(sources.items()):
   info=zipfile.ZipInfo(name,(2020,1,1,0,0,0))
   archive.writestr(info,raw,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
 raw=stream.getvalue()
 with zipfile.ZipFile(io.BytesIO(raw)) as archive:
  if archive.testzip() or any(archive.read(name)!=payload or (work/name).read_bytes()!=payload for name,payload in sources.items()):
   raise SystemExit('源码归档校验失败或写入过程中源码变化')
 return {'source.zip':raw,'source.zip.sha256':(sha(raw)+'  source.zip\n').encode('ascii')}
def pack():
 out=folder/('reference/stage' if a.stage else 'mods')
 if a.area=='world':
  jars=sorted(out.glob('*-LocalPort-1.16.5-*.jar'))
  qa=folder/'WorldPortChecks.java'
 else:
  jars=[out/('Jurassic-'+a.area+'-1.16.5-1.0.0.jar')]
  qa=folder/('TinkerChecks.java' if a.area=='tconstruct' else 'SurvivalChecks.java')
 if not jars:raise SystemExit('未发现候选文件')
 sources=[(j,j.name) for j in jars]+[(qa,qa.name)]
 if a.area=='survival':
  for name in ['config/toughasnails/thirst.toml','config/waterstrainer/waterstrainer_loottables.txt']:
   sources.append((folder/name,name))
 data={name:path.read_bytes() for path,name in sources}
 if any(sha(data[name])!=sha(path.read_bytes()) for path,name in sources):raise SystemExit('读取时源文件有变化，请重新核对后再保存')
 code=sha(data[jars[0].name])
 if not re.fullmatch('[0-9a-fA-F]{8,64}',a.expect) or not code.startswith(a.expect.lower()):raise SystemExit('候选与静态编译记录不匹配，未更新入口')
 key='-'.join([sha(data[j.name])[:12] for j in jars]+[sha(data[qa.name])[:8]])
 dest=(release/key).resolve()
 if dest.parent!=release:raise SystemExit('目标目录越界')
 manifest={'group':a.area,'directory':key,'qa':qa.name,'jars':[j.name for j in jars],
           'config':[n for n in data if n.startswith('config/')],
           'sha256':{name:sha(raw) for name,raw in data.items()},
           'bytes':{name:len(raw) for name,raw in data.items()}}
 encoded=(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n').encode()
 snapshot=source_snapshot(data)
 for name,raw in [*data.items(),('manifest.json',encoded),*snapshot.items()]:
  path=(dest/name).resolve()
  if dest not in path.parents:raise SystemExit('文件位置越界')
  path.parent.mkdir(parents=True,exist_ok=True)
  if not path.exists():
   with path.open('xb') as stream:stream.write(raw)
  if sha(path.read_bytes())!=sha(raw):raise SystemExit('不可变版本冲突 '+str(path))
 temp=release/('manifest.'+str(os.getpid())+'.tmp')
 temp.write_bytes(encoded)
 temp.replace(release/('candidate.json' if a.candidate else 'manifest.json'))
 print(a.area,key,','.join(data),'source.zip',sha(snapshot['source.zip']))
if __name__=='__main__':pack()
