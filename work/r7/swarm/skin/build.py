"""编译 1.16.5 Forge 加载器使用的早期接口查找服务，不重新分发上游类。"""
from pathlib import Path
import argparse, tempfile, subprocess, zipfile,hashlib
base=Path(__file__).resolve().parent
p=argparse.ArgumentParser(description=__doc__)
p.add_argument('--classpath',type=Path,required=True)
p.add_argument('--out',type=Path,default=base/'mods')
p.add_argument('--javac',type=Path,default=Path("javac"))
a=p.parse_args()
a.out.mkdir(exist_ok=True,parents=True)
with tempfile.TemporaryDirectory(dir=a.out) as d:
    tmp=Path(d)
    cp=a.classpath.read_text(encoding='utf-8-sig').strip()
    subprocess.run([a.javac,'-J-Duser.language=en','-encoding','UTF-8','-proc:none','-cp',cp,'-d',tmp,*sorted((base/'src').glob('*.java'))],check=True)
    jar=tmp/'Jurassic-Skin-1.16.5-1.0.0.jar'
    files={'META-INF/MANIFEST.MF':b'Manifest-Version: 1.0\r\nFMLModType: LIBRARY\r\nImplementation-Version: 1.0.0\r\n\r\n',
           'META-INF/services/cpw.mods.modlauncher.api.ITransformationService':b'local.jurassic.skin.EarlyResources\n'}
    files.update({x.relative_to(tmp).as_posix():x.read_bytes() for x in tmp.rglob('*.class')})
    with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED)as z:
        for k,v in sorted(files.items()):z.writestr(zipfile.ZipInfo(k,(2020,1,1,0,0,0)),v,compress_type=zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(jar)as z:assert z.testzip()==None and 'local/jurassic/skin/EarlyResources.class' in z.namelist()
    print(jar.name,hashlib.sha256(jar.read_bytes()).hexdigest())
    jar.replace(a.out/jar.name)
