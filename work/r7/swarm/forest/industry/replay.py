"""独立复建已封存的 Gendustry，不调用其他模组构建，也不改变原封存。"""
import argparse
import ast
from hashlib import sha256
import json
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import zipfile

BASE=Path(__file__).resolve().parent
RELEASE=BASE/'release'
LANGUAGE=BASE/'language'

def sha(path):
    return sha256(path.read_bytes()).hexdigest()

def load(path):
    return json.loads(path.read_text(encoding='utf-8-sig'))

def gendustry_only(path):
    # 保留原参数与 pack 函数，只取末尾的 Gendustry 构建调用。原构建入口按 SHA-256 固定。
    source=path.read_text(encoding='utf-8-sig')
    tree=ast.parse(source)
    rows=next(item for item in tree.body if isinstance(item,ast.Assign)
              and any(isinstance(name,ast.Name) and name.id=='rows' for name in item.targets))
    calls=[c for c in ast.walk(tree) if isinstance(c,ast.Call) and isinstance(c.func,ast.Name)
           and c.func.id=='pack' and c.args and isinstance(c.args[0],ast.Constant)
           and c.args[0].value=='gendustry']
    if len(calls)!=1:
        raise ValueError('未找到唯一的 Gendustry 构建调用')
    return '\n'.join(source.splitlines()[:rows.lineno-1])+'\n'+ast.get_source_segment(source,calls[0])+'\n'

def verify(args,version):
    frozen=RELEASE/version['version']
    entry=load(frozen/'manifest.json')
    if any(entry.get(k)!=v for k,v in version.items()):
        raise ValueError('封存版本与索引不符 '+version['version'])
    for name,expected in entry['files'].items():
        if sha(frozen/name)!=expected:
            raise ValueError('封存源文件变化 '+name)
    if sha(frozen/entry['qa'])!=entry['qa_sha256']:
        raise ValueError('验收源不匹配')
    with tempfile.TemporaryDirectory(dir=BASE,prefix='replay-') as stage:
        stage=Path(stage)
        ports=stage/'ports'
        out=stage/'mods'
        shutil.copytree(frozen/'ports',ports)
        for name,expected in load(LANGUAGE/'manifest.json').items():
            if not (ports/name).exists():
                if sha(LANGUAGE/name)!=expected:
                    raise ValueError('归档中文资源变化 '+name)
                shutil.copy2(LANGUAGE/name,ports/name)
        main=ports/'only.py'
        main.write_text(gendustry_only(ports/'rebuild.py'),encoding='utf-8')
        subprocess.run([sys.executable,'-B','-X','utf8',str(main),'--out',str(out),
                        '--classpath',str(args.classpath),'--java',str(args.java),
                        '--jei',str(args.jei),'--forestry',str(args.forestry),
                        '--original',str(args.original)],check=True)
        rebuilt=stage/entry['jar']
        if sha(rebuilt)!=entry['jar_sha256']:
            raise ValueError('复建包和原包 SHA-256 不一致')
        with zipfile.ZipFile(rebuilt) as jar:
            if jar.testzip() is not None:
                raise ValueError('压缩包校验不通过')
            for name in jar.namelist():
                if name.endswith('.json'):
                    json.loads(jar.read(name))
                elif name.endswith('.class') and jar.read(name)[6:8]!=bytes([0,52]):
                    raise ValueError('不是 Java 8 字节码 '+name)
        if args.out:
            target=args.out/entry['version']/rebuilt.name
            target.parent.mkdir(parents=True,exist_ok=True)
            if target.exists():
                if sha(target)!=entry['jar_sha256']:
                    raise ValueError('输出目录有其他成品，未覆盖 '+str(target))
            else:
                shutil.copy2(rebuilt,target)
        print('复建与封存一致',entry['version'],flush=True)

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    for key in ['classpath','java','jei','forestry','original']:
        parser.add_argument('--'+key,type=Path,required=True)
    parser.add_argument('--version',default='latest',help='输入配对号，或使用 latest、all')
    parser.add_argument('--out',type=Path,help='可选的独立输出目录，默认只校验')
    args=parser.parse_args()
    index=load(RELEASE/'manifest.json')
    selected=index['latest'] if args.version=='latest' else args.version
    versions=[v for v in index['versions'] if selected in ('all',v['version'])]
    if not versions:
        raise ValueError('未找到指定的配对号')
    for version in versions:
        verify(args,version)
