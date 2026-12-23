from cf import *
import subprocess
def inspect(i):
 z=zipfile.ZipFile(getorig()[i]);classes=[n for n in z.namelist() if n.endswith('.class')]
 print(i,len(classes),[n.split('/')[-1] for n in classes[:16]],len([n for n in z.namelist() if n.endswith('.png')]),[n for n in z.namelist() if n.endswith('.lang')][:5])
for i in [1,3,4,7,8,13,20,24,26,28]:inspect(i)
def decompile(i):
 subprocess.run(['java','-jar','../cfr.jar',str(getorig()[i]),'--silent','true','--outputdir','localsrc/'+str(i)],check=True)
with cf.ThreadPoolExecutor(3) as pool:list(pool.map(decompile,[1,3,13,26]))
