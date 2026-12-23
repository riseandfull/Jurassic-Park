"""核查 CustomSkinLoader 适用于 Forge 1.16.5 的上游版本、文件名与 SHA-512。"""
from pathlib import Path
import urllib.request, urllib.parse, json, hashlib, sys, zipfile
root=Path(__file__).resolve().parent
src=root/'skin_versions.json'
def get(url):
    return urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'Jurassic-local-upgrade/1.16.5'}),timeout=25).read()
if '--refresh' in sys.argv or not src.exists():
    q=urllib.parse.urlencode({'loaders':'["forge"]','game_versions':'["1.16.5"]'})
    versions=json.loads(get('https://api.modrinth.com/v2/project/customskinloader/version?'+q))
    assert isinstance(versions,list) and versions
    src.write_text(json.dumps(versions,ensure_ascii=False,indent=2),encoding='utf8')
else:versions=json.loads(src.read_text(encoding='utf8'))
for v in versions[:12]:
    print(v['version_number'],v['id'],v['version_type'],v['date_published'][:10],v['files'][0]['filename'])
    if v['id'] in sys.argv:
        f=next(p for p in v['files'] if p['primary'])
        assert f['url'].startswith('https://cdn.modrinth.com/') and Path(f['filename']).name==f['filename']
        data=get(f['url'])
        assert hashlib.sha512(data).hexdigest()==f['hashes']['sha512']
        target=root/'skin'/f['filename']
        target.parent.mkdir(exist_ok=True)
        target.write_bytes(data)
        with zipfile.ZipFile(target)as z:
            assert z.testzip()==None
            print(target.name,hashlib.sha256(data).hexdigest(),[k for k in z.namelist() if 'IFakeIResourceManager' in k])
