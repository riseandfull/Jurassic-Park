"""为本次实际装入的成品取相应组的源码。隔离联测进行期间，各组可继续开发。"""
from pathlib import Path,PurePosixPath
import hashlib,json,zipfile
R=Path(__file__).resolve().parent
W=R.parent

def read(path):return json.loads(path.read_text(encoding='utf-8-sig'))
def hashdata(data):return hashlib.sha256(data).hexdigest()
def unpack(path):
    with zipfile.ZipFile(path) as z:
        assert z.testzip()is None
        blobs={}
        for key in z.namelist():
            if key.endswith('/'):continue
            assert key not in blobs and key==PurePosixPath(key).as_posix() and not PurePosixPath(key).is_absolute()
            assert '..' not in PurePosixPath(key).parts and ':' not in key and '\\' not in key
            blobs[key]=z.read(key)
    return blobs

def paired_sources(data,groups=None,build=None,strict=True):
    if groups is None:groups=read(R/'paired_state.json')
    if build is None:build=read(R/'last_game_build.json')
    summaries={}
    for group,record in groups.items():
        ver=record['目录']
        assert Path(ver).name==ver and ver not in ('.','..')
        root=R/'swarm'/group/'release'/ver
        f=read(root/'manifest.json')
        if build:
            assert build['测试源码'][record['测试源码']]==record['测试哈希'],group
            for name,h in record['运行'].items():
                if name.startswith('mods/'):assert build['游戏文件'][name]==h,name
        if group=='aa':
            prefix='aa/ports/'
            archive=root/'ports.zip'
            src={'aa/'+k:v for k,v in unpack(archive).items()}
        elif group=='forest':
            prefix='r7/swarm/forest/'
            assert f['version']==ver
            src={}
            for key,digest in f['files'].items():
                if key!='build.py'and not key.startswith('src/'):continue
                assert root.resolve() in (root/key).resolve().parents
                b=(root/key).read_bytes()
                assert digest==hashdata(b),key
                src[prefix+key]=b
        elif group in ('world','tconstruct','survival'):
            prefix='local/' if group=='world' else 'r7/swarm/'+group+'/'
            archive=root/'source.zip'
            if not archive.exists() and not strict:
                print('旧批缺少独立配对源码，仅使用工作目录',group,ver)
                continue
            expected=archive.with_name('source.zip.sha256').read_text(encoding='utf-8-sig').split()[0]
            assert expected==hashdata(archive.read_bytes()),archive
            src=unpack(archive)
            # 世界组代码在 local，部分批次把配套测试独立放到协作组目录。仅移出确切同名且哈希匹配的测试。
            for key in sorted({prefix+record['测试源码'],'r7/swarm/'+group+'/'+record['测试源码']}):
                test=src.pop(key,None)
                if test is not None:assert hashdata(test)==record['测试哈希'],(group,key)
        else:raise ValueError(group)
        assert src and all(k.startswith(prefix) and Path(k).suffix in {'.py','.java','.json','.txt','.js','.md','.toml','.cfg'} for k in src),group
        if group!='aa':assert prefix+'build.py' in src,group
        for key in list(data):
            if key.startswith(prefix):del data[key]
        data.update(src)
        summaries[group]={'封存':ver,'文件数':len(src),'源码摘要':hashdata(json.dumps([(k,hashdata(v)) for k,v in sorted(src.items())],ensure_ascii=False).encode('utf-8'))}
    return summaries

if __name__=='__main__':
    from pair_release import collect
    docs,_=collect()
    for group,x in paired_sources({},docs,{}).items():
        print(group,x['封存'],x['文件数'],x['源码摘要'][:12])

