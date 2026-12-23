from scan import *
import subprocess
for f in sorted((p.parent/'mods').glob('*.jar')):
 if not re.search('GuideBook|NoMoreRecipe|Bullseye',f.name):continue
 d=read_original(f)
 print(f.name,[k for k in d if k.endswith('.class')][:55],d.get('mcmod.info',b'').decode('utf8',errors='replace')[:500])
 print([k for k in d if k.endswith('en_US.lang') or k.endswith('zh_CN.lang')])
 subprocess.run([r'E:\All_Java\JDK_21\bin\java.exe','-jar','../cfr.jar',str(f),'--outputdir','srcold','--silent','true'])
