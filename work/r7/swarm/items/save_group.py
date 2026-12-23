"""按组冻结已验证的本地扩展与相应 QA，离线复建后逐个比对。"""
from pathlib import Path
from hashlib import sha256
import argparse, json, subprocess, sys, tempfile, zipfile

swarm=Path(__file__).resolve().parents[1]
work=swarm.parents[1]
roles={
    'flight':('flight','FlightChecks.java',['mfsuikey2']),
    'menu':('menu/placecompat','PlaceChecks.java',['placeui4','menuui2']),
    'items':('items','ItemPortChecks.java',['itemui2','fieldui1']),
    'tools':('tools','UtilityChecks.java',['utilityui4','menuui4'])
}
ports=['creed','field','flight','gods','ribbons','tools']
def check(data):
    return sha256(data).hexdigest()

def freeze(group,args):
    where,runner,scenes=roles[group]
    host=swarm/group
    release=host/'release'
    root=swarm/where
    source=work/'b/ports' if group=='items' else root
    files={}
    def add(name,path):
        files[name]=path.read_bytes()
    add('build.py',source/'build.py')
    add('qa/'+runner,work/'qa'/runner)
    if group=='items':
        for f in ['gods.json','creed.json']:add(f,source/f)
        for kind in ports:
            for f in (source/'src/jurassic'/kind).glob('*.java'):add(f.relative_to(source).as_posix(),f)
    else:
        for f in (source/'src').iterdir():
            if f.suffix in ('.java','.py','.json'):add('src/'+f.name,f)
    if group in ('menu','tools'):
        add('qa/MenuChecks.java',work/'qa/MenuChecks.java')
    if group=='menu':
        add('mapdefaults.py',host/'mapdefaults.py')
    jars=[]
    for jar in sorted((root/'mods').glob('*.jar')):
        key='mods/'+jar.name
        add(key,jar)
        if args.verify_current:
            assert files[key]==(args.official/jar.name).read_bytes(),'联测版本并非工作版 '+key
        with zipfile.ZipFile(jar) as z:
            assert z.testzip() is None and 'META-INF/mods.toml' in z.namelist()
        jars.append(key)
    assert len(jars)==(6 if group=='items' else 1)
    qa='qa/'+runner
    # 用独立临时目录验证归档源码确实可以构建成这些 JAR。原包及联测目录均为只读。
    with tempfile.TemporaryDirectory(dir=host) as temp:
        folder=Path(temp)
        for name,data in files.items():
            if name in jars:continue
            path=folder/name
            path.parent.mkdir(parents=True,exist_ok=True)
            path.write_bytes(data)
        command=[sys.executable,'-X','utf8',str(folder/'build.py'),'--original',str(args.original),
                 '--classpath',str(work/'compilecp.txt'),'--out',str(folder/'mods'),'--javac',args.javac]
        if group=='items':command.extend(['--only',*ports])
        else:command.extend(['--official',str(args.official)])
        subprocess.run(command,check=True)
        for key in jars:
            assert files[key]==(folder/key).read_bytes(),'复建结果不匹配 '+key
        subprocess.run([args.javac,'-encoding','UTF-8','-proc:none','-source','8','-target','8','-Xlint:-options',
                        '-classpath',(work/'compilecp.txt').read_text(encoding='utf-8-sig').strip(),
                        '-d',str(folder/'classes'),str(work/'qa/Checks.java'),*map(str,(folder/'qa').glob('*.java'))],check=True)
    sig={k:check(v) for k,v in sorted(files.items())}
    stamp=check(b''.join(files[k] for k in jars))[:12]+'-'+sig[qa][:12]
    if group in ('menu','tools'):stamp+='-'+sig['qa/MenuChecks.java'][:8]
    record={'directory':stamp,'qa':qa,'jars':jars,'config':[],'sha256':sig,'测试场景':scenes}
    if group=='items':record['构建选项']=['--only',*ports]
    if group in ('menu','tools'):record['附加测试']='qa/MenuChecks.java'
    encoded=(json.dumps(record,ensure_ascii=False,indent=2)+'\n').encode('utf-8')
    for k,v in {**files,'manifest.json':encoded}.items():
        target=release/stamp/k
        target.parent.mkdir(parents=True,exist_ok=True)
        if target.exists():
            assert target.read_bytes()==v,'已冻结版本不可写入其他内容 '+k
        else:
            target.write_bytes(v)
    pending=release/'manifest.json.part'
    pending.write_bytes(encoded)
    pending.replace(release/'manifest.json')
    print('已封存',group,stamp,len(jars),'个 JAR',flush=True)

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--original',required=True,type=Path)
    parser.add_argument('--official',required=True,type=Path)
    parser.add_argument('--javac',default='javac')
    parser.add_argument('--verify-current',action='store_true')
    parser.add_argument('--only',nargs='+',choices=list(roles))
    args=parser.parse_args()
    for group in args.only or roles:freeze(group,args)
