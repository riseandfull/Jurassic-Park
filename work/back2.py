from base import *
b=W/'baseline05';b.mkdir(exist_ok=True)
stage=W/'trial'
for group in ['jc/src','a/ports','b/ports','local/src','sh/ports','qa/classes']:
 if not (b/group).exists():shutil.copytree(W/group,b/group)
for name in ['jc/build.py','local/build.py','qa/Smoke.java','release.py','guide.md','manual.py','source_release.py','tests.json','registry.json','check.py']:
 if not (b/name).exists():shutil.copy2(W/name,b/name)
if not (b/'outputs').exists():shutil.copytree(W.parent/'outputs',b/'outputs')
if not (b/'mods').exists():shutil.copytree(g/'mods',b/'mods')
for group in ['config','defaultconfigs','resourcepacks','shaderpacks','mods','ambience_music']:
 if not (stage/group).exists():shutil.copytree(g/group,stage/group)
for f in ['options.txt','optionsshaders.txt','modules.cfg',nm+'.json']:
 if not (stage/f).exists():shutil.copy2(g/f,stage/f)
for name in ['run','register']:
 t=(W/(name+'.py')).read_text('utf8').replace('from base import *',"from base import *\ng=W/'trial'")
 (W/(name+'2.py')).write_text(t,encoding='utf8')
print('备份',len(list((b/'mods').glob('*.jar'))))

