"""冻结同一版工业蜂箱、构建源码和游戏验收代码。供联测和复建时指定版本。"""
from pathlib import Path
from hashlib import sha256
import json, zipfile

root=Path(__file__).resolve().parent
qa=root.parents[3]/'qa'/'GendustryChecks.java'
release=root/'release'
def digest(data):
    return sha256(data).hexdigest()

def inputs():
    ports=root.parents[3]/'sh/ports'
    files=[ports/'rebuild.py',ports/'gendustry_assets.py',*sorted(ports.glob('Gendustry*.java'))]
    # 共享语言文件按哈希引用公共归档。若将来译文改变，随新快照额外冻结变更文件。
    common=json.loads((root/'language/manifest.json').read_text(encoding='utf-8'))
    for name,expected in common.items():
        assert digest((root/'language'/name).read_bytes())==expected, '公共语言资源变化 '+name
        if digest((ports/name).read_bytes())!=expected:files.append(ports/name)
    return {'ports/'+f.name:f.read_bytes() for f in files}

def save(jar,check,files,note):
    with zipfile.ZipFile(jar) as z:assert z.testzip() is None
    bundle={**files,'mods/'+jar.name:jar.read_bytes(),'qa/GendustryChecks.java':check}
    jarHash=digest(bundle['mods/'+jar.name])
    qaHash=digest(check)
    name=jarHash[:12]+'-'+qaHash[:12]
    folder=release/name
    for path,data in sorted(bundle.items()):
        file=folder/path
        file.parent.mkdir(parents=True,exist_ok=True)
        if file.exists():
            assert file.read_bytes()==data, '该版本已冻结，文件不一致 '+path
        else:
            file.write_bytes(data)
    entry={'version':name,'jar':'mods/'+jar.name,'jar_sha256':jarHash,'qa':'qa/GendustryChecks.java','qa_sha256':qaHash,
           'scenes':['geneui'],'说明':note,
           'files':{path:digest(data) for path,data in sorted(bundle.items())}}
    manifest=folder/'manifest.json'
    if manifest.exists():
        old=json.loads(manifest.read_text(encoding='utf-8'))
        assert old['files']==entry['files']
        entry=old
    else:manifest.write_text(json.dumps(entry,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    versions=[json.loads(p.read_text(encoding='utf-8')) for p in sorted(release.glob('*/manifest.json'))]
    index={'latest':name,'versions':[{k:v for k,v in item.items() if k!='files'} for item in versions]}
    (release/'manifest.json').write_text(json.dumps(index,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    print('已冻结',name)

if __name__=='__main__':
    import sys
    if len(sys.argv)<2:raise SystemExit('请附简体中文版本说明。')
    jar,=(root.parents[3]/'sh/mods').glob('Gendustry*.jar')
    save(jar,qa.read_bytes(),inputs(),sys.argv[1])
