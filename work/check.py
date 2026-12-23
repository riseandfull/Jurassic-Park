"""本机只读校验。可选参数为新实例根目录。"""
from pathlib import Path
import json,hashlib,sys,zipfile
from concurrent.futures import ThreadPoolExecutor

def main():
    folder=Path(__file__).resolve().parent
    report=json.loads((folder/'Jurassic-1.16.5-迁移清单.json').read_text('utf8'))
    base=Path(sys.argv[1] if len(sys.argv)>1 else report['实例根目录']).resolve()
    rows=report['锁定文件']
    version=base/'.minecraft/versions/Jurassic-1.16.5'
    if not version.is_dir():sys.exit('找不到 Jurassic-1.16.5 实例，请核对参数')
    errors=[]
    def check(pair):
        name,info=pair
        p=(base/name).resolve()
        if base not in p.parents or not p.is_file():return '缺失或越界 '+name
        if p.stat().st_size!=info['字节'] or hashlib.sha256(p.read_bytes()).hexdigest()!=info['SHA256']:return '文件变化 '+name
        if p.suffix.lower() in ('.jar','.zip'):
            try:
                with zipfile.ZipFile(p) as z:
                    if z.testzip():return '压缩数据损坏 '+name
            except Exception:return '无法读取压缩包 '+name
    with ThreadPoolExecutor(6) as executor:errors.extend(s for s in executor.map(check,rows.items()) if s)
    for directory,suffix in [('mods','.jar'),('resourcepacks','.zip'),('shaderpacks','.zip')]:
        for p in (version/directory).rglob('*'):
            if p.suffix.lower()==suffix and p.relative_to(base).as_posix() not in rows:errors.append('额外文件 '+p.name)
    mc=base/'.minecraft'
    meta=json.loads((version/'Jurassic-1.16.5.json').read_text('utf8'))
    index=mc/'assets/indexes'/(meta['assets']+'.json')
    objects=set(a['hash'] for a in json.loads(index.read_text('utf8'))['objects'].values())
    def asset(h):
        f=mc/'assets/objects'/h[:2]/h
        if not f.is_file() or hashlib.sha1(f.read_bytes()).hexdigest()!=h:return '游戏资源缺失或变化 '+h
    with ThreadPoolExecutor(6) as executor:errors.extend(s for s in executor.map(asset,objects) if s)
    print(f'检查 {len(rows)} 个锁定文件及 {len(objects)} 个唯一游戏资源，发现 {len(errors)} 项差异。')
    for message in errors:print(message)
    if errors:sys.exit(1)
if __name__=='__main__':main()

