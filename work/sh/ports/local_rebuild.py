"""在本机已部署的 1.16.5 版本上，重新编译和校验本目录六个独立模组。"""
from pathlib import Path
import argparse,hashlib,json,subprocess,sys,tempfile,tomllib,zipfile
P=Path(__file__).resolve().parent
parse=argparse.ArgumentParser()
parse.add_argument('--minecraft',type=Path,default=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic-1.16.5\.minecraft'),help='已部署版本的 .minecraft 目录')
parse.add_argument('--instance',default='Jurassic-1.16.5')
parse.add_argument('--old',type=Path,default=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\mods'))
parse.add_argument('--jdk',type=Path,default=Path(r'E:\All_Java\jdk1.8.0_261'))
parse.add_argument('--dest',type=Path,default=P/'重建结果')
args=parse.parse_args()
def digest(f):return hashlib.sha256(f.read_bytes()).hexdigest()
lib=args.minecraft/'libraries'
cp=[]
for path,checksum in json.loads((P/'libraries.json').read_bytes()).items():
    f=lib/path
    if not f.is_file() or digest(f)!=checksum:raise SystemExit('依赖缺失或版本已变更 '+str(f))
    cp.append(str(f))
runtime=args.minecraft/'versions'/args.instance/'mods'
deps={'jei':'jei-1.16.5-7.8.1.1018.jar','forestry':'forestry-1.16.5-6.0.14.jar','gravestone':'gravestone-1.16.5-1.0.7.jar'}
out=args.dest.resolve()/'mods'
if out==runtime.resolve() or out==args.old.resolve():raise SystemExit('请将重建结果放到独立目录，防止覆盖游戏中的文件')
out.mkdir(exist_ok=True,parents=True)
javac=args.jdk/'bin/javac.exe'
java=args.jdk/'bin/java.exe'
with tempfile.TemporaryDirectory(dir=out.parent) as work:
    work=Path(work)
    cfg=work/'compilecp.txt';cfg.write_text(';'.join(cp),encoding='utf8')
    cmd=[sys.executable,'-B',P/'rebuild.py','--java',javac,'--classpath',cfg,'--original',args.old,'--out',out]
    for key,name in deps.items():
        jar=runtime/name
        if not jar.is_file():raise SystemExit('缺少 '+str(jar))
        cmd.extend(['--'+key,jar]);cp.append(str(jar))
    subprocess.run(cmd,check=True)
    rows=json.loads((out.parent/'mods-report.json').read_bytes())
    jars=[]
    for row in rows:
        file=out/row['file']
        with zipfile.ZipFile(file) as z:
            assert z.testzip() is None and len(z.namelist())==len(set(z.namelist()))
            assert tomllib.loads(z.read('META-INF/mods.toml').decode())['mods'][0]['modId']==row['id']
            for key in z.namelist():
                if key.endswith('.json'):json.loads(z.read(key))
        assert row['sha256']==digest(file)
        jars.append(str(file))
    subprocess.run([javac,'-encoding','UTF-8','-d',work,P/'Verify.java'],check=True)
    subprocess.run([java,'-Xverify:all','-cp',';'.join([str(work),*cp,*jars]),'Verify',*jars],check=True)
    print('重建与静态验证完成',out)
