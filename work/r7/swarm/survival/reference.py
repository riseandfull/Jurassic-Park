"""只读旧实例和联测包，列出实际资源与游戏配置并提取对照源码。"""
from pathlib import Path
import json,zipfile,sys,subprocess,os,re,shutil
here=Path(__file__).resolve().parent
work=here.parents[2]
old=Path(r'D:/Minecraft/Hello Minecraft Launcher/Jurassic/.minecraft')
new=work/'rig7'
inventory=json.loads((work/'r7/inventory.json').read_text('utf-8-sig'))
keys={4:'pam',7:'water',19:'cook',58:'tan'}
def jars(i):
 data=inventory[i-1]
 return [old/'mods'/data['原文件']]+[new/'mods'/k for k in data['部署文件']]
def scan(i):
 for n,path in enumerate(jars(i)):
  with zipfile.ZipFile(path) as z:
   files=z.namelist()
   models=[f.split('/')[-1][:-5] for f in files if '/models/item/' in f and f.endswith('.json')]
   blocks=[f.split('/')[-1][:-5] for f in files if '/blockstates/' in f and f.endswith('.json')]
   classes=[f[:-6] for f in files if f.endswith('.class') and '$' not in f]
   recipes=[f for f in files if '/recipes/' in f and '/advancements/' not in f and f.endswith('.json')]
   print(keys[i],n,path.name,'模型',len(models),'方块',len(blocks),'顶层类',len(classes),'配方文件',len(recipes))
   d=here/'reference';d.mkdir(exist_ok=True)
   for name,values in [('items',models),('blocks',blocks),('classes',classes),('recipes',recipes)]:
    (d/f'{keys[i]}{n}_{name}.txt').write_text('\n'.join(sorted(values)),encoding='utf-8')
def extract(i,version):
 jar=jars(i)[version];out=here/'reference'/f'{keys[i]}{version}'
 out.mkdir(exist_ok=True,parents=True)
 if not jar.name.isascii():
  local=out/'source.jar'
  shutil.copyfile(jar,local)
  jar=local
 args=[os.environ.get('JAVA8',r'E:/All_Java/jdk1.8.0_261/bin/java.exe'),'-Xmx512m','-jar',str(work/'cfr.jar'),str(jar),'--outputdir',str(out),'--silent','true','--caseinsensitivefs','true']
 with (out/'反编译.log').open('wb') as log:subprocess.run(args,cwd=here,stdout=log,stderr=subprocess.STDOUT,check=True)
 assert any(out.rglob('*.java'))
 print('已对照',jar.name,len(list(out.rglob('*.java'))),flush=True)
if __name__=='__main__':
 if sys.argv[1:]:
  for arg in sys.argv[1:]:extract(*map(int,arg.split('/')))
 else:
  for key in keys:scan(key)
