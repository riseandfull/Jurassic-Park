"""从用户提供的旧包纹理和已安装的官方 API 构建独立的匠魂兼容层。"""
from pathlib import Path
import argparse,hashlib,json,os,shutil,subprocess,tempfile,zipfile
from resources import generate
base=Path(__file__).resolve().parent
work=base.parents[2]
parser=argparse.ArgumentParser()
parser.add_argument('--original',type=Path,default=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\mods'))
parser.add_argument('--official',type=Path,default=work/'rig7/mods')
parser.add_argument('--classpath',type=Path,default=work/'compilecp.txt')
parser.add_argument('--qa',action='store_true')
parser.add_argument('--stage',action='store_true',help='仅暂存候选，暂不同步公共回归测试')
args=parser.parse_args()
mods=base/('reference/stage' if args.stage else 'mods');mods.mkdir(exist_ok=True,parents=True)
out=mods/'Jurassic-tconstruct-1.16.5-1.0.0.jar'
cp=args.classpath.read_text(encoding='utf-8-sig').strip()
def required(folder,pattern):
 result=list(folder.glob(pattern))
 if len(result)!=1:raise RuntimeError(f'在 {folder} 需要唯一 {pattern}，找到 {result}')
 return result[0]
tcon=required(args.official,'TConstruct-1.16.5-3.3.4.335.jar')
mantle=required(args.official,'Mantle-1.16.5-*.jar')
legacy=required(args.original,'TConstruct-Mod-1.10.2.jar')
jei=required(args.official,'jei-1.16.5-*.jar')
cp+=';'+str(tcon)+';'+str(mantle)+';'+str(jei)
javac=os.environ.get('JAVAC8',r'E:\All_Java\jdk1.8.0_261\bin\javac.exe')
java=os.environ.get('JAVA8',str(Path(javac).with_name('java.exe')))
def compile_java(dest,src,path):
 dest.mkdir(exist_ok=True,parents=True)
 subprocess.run([javac,'-J-Duser.language=en','-encoding','UTF-8','-proc:none','-cp',path,'-d',str(dest),*map(str,src)],check=True)
with tempfile.TemporaryDirectory(dir=base) as folder:
 tmp=Path(folder)
 dest=tmp/'classes'
 compile_java(dest,sorted((base/'src').glob('*.java')),cp)
 with zipfile.ZipFile(legacy) as old,zipfile.ZipFile(tcon) as current:
  generate(dest,old,current,tmp)
 helpers=tmp/'helpers'
 compile_java(helpers,[base/'Atlas.java'],cp)
 subprocess.run([java,'-Djava.awt.headless=true','-cp',str(helpers),'Atlas',str(tmp),str(legacy),str(tcon)],check=True)
 if args.qa:
  compile_java(tmp/'qa',[work/'qa/Checks.java',base/'TinkerChecks.java'],str(dest)+';'+cp)
 entries={p.relative_to(dest).as_posix():p.read_bytes() for p in dest.rglob('*') if p.is_file()}
 with zipfile.ZipFile(tmp/'atlas.zip') as atlas:
  for key in atlas.namelist():
   if key in entries:raise RuntimeError('重复图层 '+key)
   entries[key]=atlas.read(key)
 with zipfile.ZipFile(tmp/'mod.jar','w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as jar:
  for key,value in sorted(entries.items()):
   if key.endswith('.json'):json.loads(value)
   info=zipfile.ZipInfo(key,(2020,1,1,0,0,0))
   jar.writestr(info,value,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
 with zipfile.ZipFile(tmp/'mod.jar') as jar:
  if jar.testzip():raise RuntimeError('归档校验失败')
 if args.qa and not args.stage:
  shutil.copyfile(base/'TinkerChecks.java',work/'qa/TinkerChecks.java')
 (tmp/'mod.jar').replace(out)
 print(out.name,out.stat().st_size,hashlib.sha256(out.read_bytes()).hexdigest())
