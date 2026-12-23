"""只读对照用的临时源码，不纳入交付构建。"""
from pathlib import Path
import sys,subprocess,os
base=Path(__file__).resolve().parent
work=base.parents[2]
inputs={'old':Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\mods\TConstruct-Mod-1.10.2.jar'),'new':next((work/'rig7/mods').glob('TConstruct*.jar'))}
for key in (sys.argv[1:] or inputs.keys()):
 path=base/'reference'/key
 path.mkdir(parents=True,exist_ok=True)
 args=[os.environ.get('JAVA8',r'E:/All_Java/jdk1.8.0_261/bin/java.exe'),'-Xmx1024m','-jar',str(work/'cfr.jar'),str(inputs[key]),'--outputdir',str(path),'--silent','true','--caseinsensitivefs','true']
 with (path/'反编译.log').open('wb') as log:
  subprocess.run(args,cwd=base,stdout=log,stderr=subprocess.STDOUT,check=True)
 print(key,len(list(path.rglob('*.java'))),'个文件',flush=True)
