"""从用户旧包的实际配置和 1.16.5 上游注册资源生成兼容包。"""
from pathlib import Path
import argparse,hashlib,json,re,subprocess,os,tempfile,zipfile

root=Path(__file__).resolve().parent
parser=argparse.ArgumentParser(description=__doc__)
for key in ('original','official','classpath'):
    parser.add_argument('--'+key,type=Path,required=True)
parser.add_argument('--out',type=Path,default=root/'mods')
parser.add_argument('--configs',type=Path,default=root/'staging/config')
parser.add_argument('--javac',type=Path,default=Path('javac'))
args=parser.parse_args()
old=args.original.parent/'config'
assert args.configs.resolve() not in (old.resolve(),(args.official.parent/'config').resolve())
assert args.out.resolve() not in (args.original.resolve(),args.official.resolve())
def text(name):return (old/name).read_text(encoding='utf-8-sig')
def dump(obj):return (json.dumps(obj,ensure_ascii=False,indent=2)+'\n').encode('utf8')
with zipfile.ZipFile(args.original/'SeedDrop-1.0.0-1.10.2.jar') as z:
    assert b'addGrassSeed' in z.read('com/ewyboy/seeddrop/loaders/SeedLoader.class')
with zipfile.ZipFile(args.official/'Seed Drop-1.16.5-2.1.3.jar') as z:
    path='data/seeddrop/loot_modifiers/global_seed_modifier.json'
    modifier=json.loads(z.read(path))
    assert modifier['type']=='seeddrop:seed_drops'
    modifier['type']='jurassic_classic:weighted_grass'
with zipfile.ZipFile(args.official/'similsaxtranstructors-1.16.5-1.0.22.jar') as z:
    assert 'com/vorquel/similsaxtranstructors/SimilsaxRegistry.class' in z.namelist()
data=text('SeedDrop.cfg')
choices=[]
for cn,key in [('小麦种子','wheat_seeds'),('南瓜种子','pumpkin_seeds'),('西瓜种子','melon_seeds'),('甜菜种子','beetroot_seeds'),('胡萝卜','carrot'),('马铃薯','potato'),('毒马铃薯','poisonous_potato')]:
    disabled=re.search(r'B:"Disable '+cn+r' Drops"=(true|false)',data).group(1)
    weight=int(re.search(r'I:"'+cn+r' Drop Chance"=(\d+)',data).group(1))
    if disabled!='true' and weight>0:
        choices.append({'item':'minecraft:'+key,'chance':weight})
uses={k:int(v) for k,v in re.findall(r'I:(basic|advanced)Uses=(\d+)',text('SimilsaxTranstructors.cfg'))}
assert len(uses)==2 and all(0<n<=32767 for n in uses.values())
args.out.mkdir(parents=True,exist_ok=True)
cfg=args.configs/'seeddrop/SeedDrops.json'
cfg.parent.mkdir(parents=True,exist_ok=True)
meta='''modLoader="javafml"
loaderVersion="[36,37)"
license="All Rights Reserved"

[[mods]]
modId="jurassic_classic"
version="1.0.0"
displayName="Jurassic · 草丛和建筑杖"
description="按原整合包的权重表掉落种子，还原原版建筑杖的使用次数。"
'''
for dep,ver in [('minecraft','[1.16.5]'),('seeddrop','[2.1.3]'),('similsaxtranstructors','[1.0.22]')]:
    meta+=f'''
[[dependencies.jurassic_classic]]
modId="{dep}"
mandatory=true
versionRange="{ver}"
ordering="AFTER"
side="BOTH"
'''
# 官方包的版本号有时还带 MC 前缀，按已有包声明校对。
for name,minimum in [('Seed Drop-1.16.5-2.1.3.jar','2.1.3'),('similsaxtranstructors-1.16.5-1.0.22.jar','1.0.22')]:
    with zipfile.ZipFile(args.official/name) as z:
        match=re.search(r'(?im)^Implementation-Version:\s*([^\r\n]+)',z.read('META-INF/MANIFEST.MF').decode())
        good=match[1].strip() if match else None
        meta=meta.replace('['+minimum+']','['+good+']' if good else '[0,)')
cp=args.classpath.read_text(encoding='utf-8-sig').strip()+os.pathsep+str(args.official.resolve()/'*')
with tempfile.TemporaryDirectory(dir=args.out) as tmp:
    d=Path(tmp)
    limits=d/'Limits.java'
    limits.write_text('package local.classic;\nfinal class Limits { static final int BASIC=%d, ADVANCED=%d; }\n'%(uses['basic'],uses['advanced']),encoding='utf8')
    subprocess.run([args.javac,'-J-Duser.language=en','-encoding','UTF-8','-proc:none','-source','8','-target','8','-cp',cp,'-d',d,limits,*sorted((root/'src').glob('*.java'))],check=True)
    jar=d/'Jurassic-Classic-1.16.5-1.0.0.jar'
    with zipfile.ZipFile(jar,'w',zipfile.ZIP_DEFLATED)as z:
        for p in sorted(d.rglob('*.class')):z.write(p,p.relative_to(d).as_posix())
        z.writestr(path,dump(modifier))
        z.writestr('pack.mcmeta',dump({'pack':{'pack_format':6,'description':'Jurassic 1.16.5 · 原版掉落权重'}}))
        z.writestr('META-INF/mods.toml',meta.encode('utf8'))
    with zipfile.ZipFile(jar) as z:assert z.testzip()==None and 'local/classic/Classic.class'in z.namelist()
    print('掉落',len(choices),'种，建筑杖',uses,hashlib.sha256(jar.read_bytes()).hexdigest())
    jar.replace(args.out/jar.name)
    cfg.write_bytes(dump({'dropConfig':choices}))
