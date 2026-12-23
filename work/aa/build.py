from pathlib import Path
import csv,os,sys,subprocess,zipfile,re,shutil,argparse,tempfile
options=argparse.ArgumentParser()
options.add_argument('--out',type=lambda p:Path(p).resolve())
args=options.parse_args()
base=Path(__file__).resolve().parent;os.chdir(base)
cp=Path('../compilecp.txt').read_text('utf8').strip().split(';')
libs=Path(cp[0]).parents[4]
JDK=os.environ.get('JAVAC8',r'E:\All_Java\jdk1.8.0_261\bin\javac.exe')
jdk21=Path(os.environ.get('JDK21',r'E:\All_Java\JDK_21\bin'))
def run(*args):
 subprocess.run(list(map(str,args)),check=True)
def buildmap():
 tsrg=next(libs.glob('de/oceanlabs/mcp/mcp_config/1.16.5-*/*mappings.txt'))
 classes={};raw={};names={}
 for s in tsrg.read_text('utf8').splitlines():
  v=s.split()
  if not s.startswith('\t'):owner=v[0];classes[owner]=v[1]
  else:raw[owner,v[0],v[1] if len(v)==3 else '']=v[-1]
 mo=Path('moj.txt').read_text('utf8').splitlines()
 for s in mo:
  if s.endswith(':'):
   a,b=s[:-1].split(' -> ');names[a]=b.replace(".","/")
 primitives=dict(zip('void byte char double float int long short boolean'.split(),'VBCDFIJSZ'))
 def sig(t):
  if t.endswith('[]'):return '['+sig(t[:-2])
  return primitives.get(t,'L'+names.get(t,t.replace('.','/'))+';')
 with open('map.tsv','w',encoding='utf8') as f:
  for s in mo:
   if s.startswith('#'):continue
   if s.endswith(':'):owner=s[:-1].split(' -> ')[1].replace(".","/");continue
   left,obf=s.strip().split(' -> ');ret,method=left.split(' ')
   desc=''
   if '(' in method:
    method,args=method[:-1].split('(')
    desc='('+''.join(sig(t) for t in args.split(',') if t)+')'+sig(ret.split(':')[-1])
   key=raw.get((owner,obf,desc))
   if key and key.startswith(('func_','field_')):
    desc=re.sub(r'L([^;]+);',lambda g:'L'+classes.get(g[1],g[1])+';',desc)
    f.write('\t'.join((classes[owner],key,method,desc))+'\n')
asm=';'.join(['.']+[x for x in cp if 'asm-' in x])
def remap(mode,to,*src):
 run(jdk21/'java.exe','-cp',asm,'Mapper',mode,to,*src)
if not Path('dev.jar').exists():
 buildmap()
 run(jdk21/'javac.exe','-proc:none','-cp',asm,'Mapper.java')
 remap('dev','dev.jar',*cp[:4],next(Path('../b/mods').glob('jei*.jar')))
src=Path('ActuallyAdditions-1.16/src')
dst=(args.out or Path('../extra/mods'))/'ActuallyAdditions-1.16.5-1.1.52-local.jar'
dst.parent.mkdir(exist_ok=True,parents=True)
# 始终从干净目录编译，隔离静态修补层与上游源码副本，避免残留旧 class。
stage=tempfile.TemporaryDirectory(prefix='aa_',dir=dst.parent.parent)
tmp=Path(stage.name)
out=tmp/'out'
out.mkdir()
sys.dont_write_bytecode=True
from ports.restore import prepare
files,extra=prepare(src,tmp)
(tmp/'files.txt').write_text('\n'.join('"'+p.as_posix()+'"' for p in files),encoding='utf8')
dep=';'.join(['dev.jar','jsr305.jar','annotations.jar']+cp[4:])
with open(tmp/'errors.txt','w') as f:
 r=subprocess.run([JDK,'-J-Duser.language=en','-J-Xmx3G','-proc:none','-Xmaxerrs','400','-encoding','UTF-8','-cp',dep,'-d',out,'@'+str(tmp/'files.txt')],stdout=f,stderr=f)
if r.returncode:
 print((tmp/'errors.txt').read_text(errors='replace')[:8000]);sys.exit(r.returncode)
run(jdk21/'jar.exe','cf',tmp/'raw.jar','-C',out,'.')
remap('back',tmp/'prod.jar',tmp/'raw.jar','dev.jar')
# 完整生成并验证后再替换，避免联测期间复制到半个压缩包。
assembled=tmp/dst.name
with zipfile.ZipFile(assembled,'w',zipfile.ZIP_DEFLATED) as z:
 z.writestr('META-INF/MANIFEST.MF','Manifest-Version: 1.0\r\nImplementation-Title: Actually Additions\r\nImplementation-Version: 1.1.52-local\r\n\r\n')
 with zipfile.ZipFile(tmp/'prod.jar') as c:
  for f in c.namelist():z.writestr(f,c.read(f))
 for n,b in sorted(extra.items()):z.writestr(n,b)
 for d in [src/'main/resources',src/'generated/resources']:
  for f in d.rglob('*'):
   n=f.relative_to(d).as_posix()
   if f.is_file() and not n.startswith('.cache') and n not in z.NameToInfo:z.write(f,n)
 for f in src.parent.glob('LICENSE*'):z.write(f,f.name)
with zipfile.ZipFile(assembled) as z:
 bad=z.testzip()
 if bad:raise ValueError("AA 资源完整性检查失败 "+bad)
assembled.replace(dst)
print(dst,dst.stat().st_size)
stage.cleanup()
