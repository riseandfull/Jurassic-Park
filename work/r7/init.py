"""为第七版创建不可变起始快照和独立测试目录。"""
from pathlib import Path
import sys,shutil,hashlib
W=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(W))
from base import *
b=W/'baseline06'; b.mkdir(exist_ok=True)
assert g.resolve()==out.resolve()/'.minecraft/versions'/nm
for group in ['jc/src','a/ports','b/ports','local/src','sh/ports','qa/classes','sourcerelease/README.md','sourcerelease/rebuild.py','aa/patch.py','aa/build.py','qa/Smoke.java','qa/说明.md','jc/build.py','local/build.py','release.py','source_release.py','guide.md','manual.py','check.py','tests.json','registry.json','sh/mods-report.json','a/report.json','b/report.json','register2.py','run2.py','round6.json']:
 p=b/group
 if not p.exists():
  p.parent.mkdir(exist_ok=True,parents=True)
  if (W/group).is_file():shutil.copy2(W/group,p)
  else:shutil.copytree(W/group,p)
if not (b/'outputs').exists():shutil.copytree(W.parent/'outputs',b/'outputs')
if not (b/'mods').exists():shutil.copytree(g/'mods',b/'mods')
ref=load(next((b/'outputs').glob('*.json')))
for name,r in ref['部署模组'].items():assert hashlib.sha256((b/'mods'/name).read_bytes()).hexdigest()==r['SHA256'],name
assert len(list((b/'mods').glob('*.jar')))==65
for f in ['options.txt','optionsshaders.txt','modules.cfg',nm+'.json']:
 if not (b/f).exists():shutil.copy2(g/f,b/f)
stage=W/'rig7';stage.mkdir(exist_ok=True)
for group in ['config','defaultconfigs','resourcepacks','shaderpacks','ambience_music']:
 if not (stage/group).exists():shutil.copytree(g/group,stage/group)
for f in ['options.txt','optionsshaders.txt','modules.cfg',nm+'.json']:
 if not (stage/f).exists():shutil.copy2(b/f,stage/f)
mods=stage/'mods';mods.mkdir(exist_ok=True)
for jar in (b/'mods').glob('*.jar'):
 if jar.name.startswith('JurassiCraft-LocalPort'):continue
 if not (mods/jar.name).exists():shutil.copy2(jar,mods/jar.name)
r=(b/'run2.py').read_text(encoding='utf-8-sig').replace("W/'trial'","W/'rig7'").replace("args.insert(1,'-Djurassic.test=true')","args[1:1]=['-Djurassic.test=true','-Djurassic.scenario='+os.environ.get('JP_CASE','default')]")
(W/'run7.py').write_text(r,encoding="utf8")
if not (W/'r7/inventory.json').exists():
 dump(W/'r7/inventory.json',[{**{k:a[k] for k in ['项目','原文件','部署文件','去向']},'旧说明':a['说明'],'新说明':None,'验收':[]} for a in ref['原始模组迁移表']])
p=W/'jc/build.py'
p.write_text(p.read_text('utf-8-sig').replace('0.6.0','0.7.0'),encoding='utf8')
print('基线',len(ref['部署模组']),'测试目录',str(stage))
