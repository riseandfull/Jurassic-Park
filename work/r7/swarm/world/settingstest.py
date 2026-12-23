"""在组内临时目录检验沉浸制作配置的初次迁移、越界修正、重载和条件配方。"""
from pathlib import Path
import json,os,shutil,subprocess,sys,tempfile,zipfile
root=Path(__file__).resolve().parent
work=root.parents[2]
javac=Path(os.environ.get('JAVAC8',r'E:\All_Java\jdk1.8.0_261\bin\javac.exe'))
path=root/'reference/stage'
if '--candidate' in sys.argv or '--release' in sys.argv:
    manifest=json.loads((root/'release'/('candidate.json' if '--candidate' in sys.argv else 'manifest.json')).read_bytes())
    path=root/'release'/manifest['directory']
jar=next(path.glob('ImmersiveCraft-*.jar'))
with zipfile.ZipFile(jar) as archive:
    recipe=json.loads(archive.read('data/immcraft/recipes/rock.json'))
    assert recipe==dict(type='minecraft:crafting_shapeless',ingredients=[dict(item='minecraft:cobblestone')],
                        conditions=[dict(type='immcraft:rock_recipe')],result=dict(item='immcraft:rock',count=9))
old=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\config\immcraft.cfg')
cp=str(jar)+os.pathsep+(work/'compilecp.txt').read_text('utf-8-sig').strip()
with tempfile.TemporaryDirectory(dir=root/'reference') as tmp:
    cfg=Path(tmp)/'config'/'immcraft.cfg'
    cfg.parent.mkdir()
    # 独立 JVM 不加载 ModLauncher 的游戏日志格式化器。
    (Path(tmp)/'log4j2.xml').write_text('<Configuration><Appenders><Console name="console"><PatternLayout pattern="%m%n"/></Console></Appenders><Loggers><Root level="warn"><AppenderRef ref="console"/></Root></Loggers></Configuration>','utf8')
    subprocess.run([str(javac),'-encoding','UTF-8','-proc:none','-cp',cp,'-d',tmp,str(root/'ImmersiveSettingsCheck.java')],cwd=tmp,check=True)
    for mode in ['empty','old','custom','broken']:
        if mode=='old':shutil.copyfile(old,cfg)
        if mode=='custom':
            cfg.write_text('general {\nB:allowRightClickPlacement=false\nB:worldgen=false\nB:rockRecipe=false\nS:rockDamage=7.25\nS:leavesDropSticksChance=0\nD:maxRenderDistance=10\n}\nextra {\nB:worldgen=true\n}\n','utf8')
        if mode=='broken':
            cfg.write_text('general {\nB:rockRecipe=wrong\nS:rockDamage=1e10\nD:leavesDropSticksChance=11\nS:maxRenderDistance=-2\n}\n','utf8')
        before=cfg.read_bytes() if cfg.exists() else None
        subprocess.run([str(javac.with_name('java.exe')),'-cp',tmp+os.pathsep+cp,'local.heritage.ImmersiveSettingsCheck',mode],cwd=tmp,check=True)
        assert (cfg.read_bytes() if cfg.exists() else None)==before
