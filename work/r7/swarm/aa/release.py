"""一同封存通过本地编译的实用拓展成品与同版测试。"""
import datetime, hashlib, json, pathlib, sys, zipfile
base=pathlib.Path(__file__).resolve().parent
root=base.parents[3]
release=base/'release'
if sys.argv[1]=='--promote':
    # 只核验已封存的文件，避免当前工作树中新一版的改动进入待联测的旧版。
    directory=sys.argv[2]
    if pathlib.Path(directory).name!=directory or not directory.startswith('v'):
        raise SystemExit('请传入已封存的版本目录名')
    path=release/directory
    manifest=json.loads((path/'manifest.json').read_text(encoding='utf8'))
    assert manifest['directory']==directory and manifest['group']=='aa'
    assert manifest['qa']=='ActuallyChecks.java' and len(manifest['jars'])==1
    for name in manifest['jars']+[manifest['qa']]:
        assert pathlib.Path(name).name==name
        data=(path/name).read_bytes()
        assert hashlib.sha256(data).hexdigest()==manifest['sha256'][name]
        assert len(data)==manifest['bytes'][name]
    for name in manifest['jars']+['ports.zip']:
        with zipfile.ZipFile(path/name) as z:
            assert z.testzip() is None
            print(name,len(z.namelist()),'CRC 通过')
    manifest['latest']=directory
    tmp=release/'manifest.json.tmp'
    tmp.write_text(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n',encoding='utf8')
    tmp.replace(release/'manifest.json')
    print('已发布',directory)
    raise SystemExit()
version=int(sys.argv[1])
jar,=(base/'mods').glob('*.jar')
qa=root/'work/qa/ActuallyChecks.java'
checked=base/'checks/local/test/ActuallyChecks.class'
if checked.stat().st_mtime_ns < max(jar.stat().st_mtime_ns,qa.stat().st_mtime_ns):
    raise SystemExit('请先执行 checks.ps1 重新编译此版本与 QA')
with zipfile.ZipFile(jar) as z:
    assert z.testzip() is None
data={x.name:x.read_bytes() for x in (jar,qa)}
sha={name:hashlib.sha256(b).hexdigest() for name,b in data.items()}
target=release/('v%d-'%version+sha[jar.name][:12]+'-'+sha[qa.name][:8])
manifest=dict(group='aa',directory=target.name,latest=target.name,qa=qa.name,jars=[jar.name],config=[],sha256=sha,bytes={k:len(v) for k,v in data.items()})
target.mkdir(parents=True,exist_ok=True)
for name,contents in data.items():
    f=target/name
    if f.is_file():
        assert f.read_bytes()==contents,name
    else:
        f.write_bytes(contents)
    assert hashlib.sha256(f.read_bytes()).hexdigest()==sha[name]
if not (target/'ports.zip').is_file():
    ports=root/'work/aa/ports'
    with zipfile.ZipFile(target/'ports.zip','w',zipfile.ZIP_DEFLATED) as z:
        for src in sorted(ports.rglob('*')):
            if src.is_file() and '__pycache__' not in src.parts:
                z.write(src,src.relative_to(ports.parent))
document=json.dumps(manifest,ensure_ascii=False,indent=2)+'\n'
for path in (target,release):
    # 批次冻结期间保留现行清单。候选目录仍有普通 manifest.json，主代理可直接按目录取用。
    name='candidate.json' if path==release and '--candidate' in sys.argv else 'manifest.json'
    tmp=path/(name+'.tmp')
    tmp.write_text(document,encoding='utf-8')
    tmp.replace(path/name)
print(document)
