from pathlib import Path
import shutil
p=Path('shader-src')
for n in ('scan.py','sources.json'):shutil.copyfile(n,p/n)
s=Path('build.py').read_text('utf8')
s=s.replace("up=pathlib.Path('upstream')","up=pathlib.Path(os.environ.get('JURASSIC_UPSTREAM','upstream'))\ngame=pathlib.Path(r'D:\\Minecraft\\Hello Minecraft Launcher\\Jurassic-1.16.5\\.minecraft\\versions\\Jurassic-1.16.5')").replace("client=pathlib.Path(r'D:\\Minecraft\\Plain Craft Launcher 2\\.minecraft\\versions\\1.16.5-Forge_36.2.42\\1.16.5-Forge_36.2.42.jar')","client=game/'Jurassic-1.16.5.jar'").replace("pathlib.Path('../a/mods')","(game/'mods')")
s=s.replace(" for f in up.glob('*.zip'):",''' out.mkdir(exist_ok=True)
 for name,info in versions.items():
  f=up/name
  if not f.is_file() or hashlib.sha256(f.read_bytes()).hexdigest()!=info['sha256']:raise SystemExit('上游文件缺失或已变化 '+str(f))
 for name in list(versions):
  f=up/name''')
(p/'build.py').write_text(s,encoding='utf8')
s=Path('gpu.py').read_text('utf8').replace("pathlib.Path('shaders.txt').read_text(encoding='latin1')","zipfile.ZipFile(pathlib.Path(r'D:\\Minecraft\\Hello Minecraft Launcher\\Jurassic-1.16.5\\.minecraft\\versions\\Jurassic-1.16.5\\mods\\OptiFine_1.16.5_HD_U_G8.jar')).read('doc/shaders.txt').decode('latin1')")
(p/'gpu.py').write_text(s,encoding='utf8')
