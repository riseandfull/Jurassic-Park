"""从授权的本地整合包复建移植内容。输出到独立新目录，不启动游戏。"""
from pathlib import Path, PurePosixPath
from datetime import datetime
import argparse,hashlib,zipfile,shutil,subprocess,os,sys,json,urllib.request,io
ROOT=Path(__file__).resolve().parent
def read(p):return json.loads(p.read_bytes())
def serialize(v):return json.dumps(v,ensure_ascii=False,indent=2).encode('utf8')
def digest(b):return hashlib.sha256(b).hexdigest()
def checked(path,expected):
    if not path.is_file() or digest(path.read_bytes())!=expected:
        raise SystemExit('文件缺失或 SHA-256 不符 '+str(path))
    return path
if not __debug__:raise SystemExit('请使用未开启 -O 优化的 Python，以保留构建脚本中的校验。')
if sys.version_info < (3,11):raise SystemExit('需要 Python 3.11 或更高版本，推荐 3.12。')
tasks=['aa','a','b','sh','jc','local','flight','survival','placecompat','lights','classic','tconstruct','tools','forest','fixes','shaders']
p=argparse.ArgumentParser(description=__doc__)
P=Path(r'D:\Minecraft\Hello Minecraft Launcher')
p.add_argument('--old',type=Path,default=P/'Jurassic/.minecraft',help='原 1.10.2 的 .minecraft')
p.add_argument('--minecraft',type=Path,default=P/'Jurassic-1.16.5/.minecraft',help='新 1.16.5 的 .minecraft')
p.add_argument('--instance',default='Jurassic-1.16.5')
p.add_argument('--game',type=Path,help='可选的 1.16.5 实例目录，含 mods 和 shaderpacks。默认使用启动器的版本目录')
p.add_argument('--jdk8',type=Path,default=Path(r'E:\All_Java\jdk1.8.0_261'))
p.add_argument('--jdk21',type=Path,default=Path(r'E:\All_Java\JDK_21'))
p.add_argument('--cache',type=Path,default=ROOT/'cache',help='AA 的 4 个文件与待修补的 7 个原版 JAR')
p.add_argument('--upstream',type=Path,default=ROOT/'upstream',help='14 个上游光影原件')
p.add_argument('--seus',type=Path,default=P/'冰与火冒险科技/shaderpacks',help='SEUS-v11.0.zip 所在目录')
p.add_argument('--out',type=Path,default=ROOT/('build-'+datetime.now().strftime('%Y%m%d-%H%M%S')))
p.add_argument('--only',nargs='+',choices=tasks,default=tasks,help='只重建指定组，可用空格分隔多组')
p.add_argument('--offline',action='store_true',help='禁止下载缺少的 AA 依赖、原版 JAR 和光影原件')
p.add_argument('--verify',action='store_true',help='要求归档源码与本次复建的每个文件均符合基准清单')
args=p.parse_args()
out=args.out.resolve()
old=args.old.resolve()
mc=args.minecraft.resolve()
game=(args.game or mc/'versions'/args.instance).resolve()
mods=game/'mods'
lib=mc/'libraries'
cache=args.cache.resolve()
up=args.upstream.resolve()
seus=args.seus.resolve()
if out.exists() or any(out.is_relative_to(d) for d in [old.parent,mc.parent,seus,game]) or any(
    (d/'.minecraft').is_dir() or d.name.casefold()=='.minecraft' for d in [out,*out.parents]):
    raise SystemExit('请指定游戏目录以外尚未创建的输出目录。')
if args.verify:
    for line in (ROOT/'sources.sha256').read_text('utf8').splitlines():
        h,filename=line.split('  ',1)
        checked(ROOT/filename,h)
out.mkdir(parents=True)
tmp=out/'work'
tmp.mkdir()
result=out/'result'
build=result/'mods'
build.mkdir(parents=True)
env=os.environ.copy()
env.update(TEMP=str(tmp),TMP=str(tmp),TMPDIR=str(tmp),PYTHONDONTWRITEBYTECODE='1',PYTHONUTF8='1',
           JAVAC8=str(args.jdk8.resolve()/'bin/javac.exe'),JDK21=str(args.jdk21.resolve()/'bin'))
def run(script,*argv):
    subprocess.run([sys.executable,'-B',str(script),*map(str,argv)],env=env,cwd=script.parent,check=True)
def download(name,info,target,sources):
    dest=target/name
    dest.parent.mkdir(parents=True,exist_ok=True)
    for folder in sources:
        f=folder/name
        if f.is_file() and (name=='aa.zip' or digest(f.read_bytes())==info['sha256']):
            shutil.copyfile(f,dest)
            return dest
    url=info.get('url',info.get('下载',''))
    if args.offline or not url or url.endswith('/downloads'):
        raise SystemExit(f'请先准备 {sources[0]/name}，来源 {url}')
    candidates=[url]
    if 'mediafilez.forgecdn.net' in url:candidates.append(url.replace('mediafilez','edge'))
    for u in candidates:
        try:
            print('获取',u,flush=True)
            req=urllib.request.Request(u,headers={'User-Agent':'Jurassic-local-rebuild/1.0'})
            with urllib.request.urlopen(req,timeout=90) as r:blob=r.read()
            if name.startswith('Chocapic13_V9_'):
                with zipfile.ZipFile(io.BytesIO(blob)) as z:
                    blob=next(z.read(n) for n in z.namelist() if n.endswith('.zip') and digest(z.read(n))==info['sha256'])
            if name!='aa.zip' and digest(blob)!=info['sha256']:raise ValueError('SHA-256 不符')
            dest.write_bytes(blob)
            return dest
        except Exception as ex:print('获取失败',str(ex)[:170])
    raise SystemExit(f'请按清单把未修改的原件保存为 {sources[0]/name}，再指定新的 --out。')
cfg=read(ROOT/'inputs.json')
refs=read(ROOT/'reference.json')
def dep(prefix):
    v=cfg['mods'][prefix]
    return checked(mods/v['file'],v['sha256'])
cp=tmp/'compilecp.txt'
if set(args.only)-{'fixes','shaders'}:
    paths=[str(checked(lib/n,h)) for n,h in read(ROOT/'sh/ports/libraries.json').items()]
    cp.write_text(';'.join(paths),encoding='utf8')
    if not Path(env['JAVAC8']).is_file():raise SystemExit('请用 --jdk8 指定 JDK 8 根目录。')
    if set(args.only)&{'aa','b','flight','placecompat','lights','tools','forest'} and not (Path(env['JDK21'])/'javac.exe').is_file():raise SystemExit('请用 --jdk21 指定 JDK 21 根目录。')
    print('通过依赖检查',len(paths),'项',flush=True)
def unpack_aa():
    aa=tmp/'aa'
    shutil.copytree(ROOT/'aa',aa)
    for n,info in cfg['aa'].items():download(n,info,aa,[cache])
    with zipfile.ZipFile(aa/'aa.zip') as z:
        info=cfg['aa']['aa.zip']
        if z.comment.decode()!=info['commit']:raise SystemExit('Actually Additions 提交不符。')
        h=hashlib.sha256()
        target=aa/'ActuallyAdditions-1.16'
        for name in sorted(z.namelist()):
            if name.endswith('/'):continue
            key=name.split('/',1)[1]
            f=(target/PurePosixPath(key)).resolve()
            if not f.is_relative_to(target) or '\\' in key or ':' in key:raise SystemExit('上游源码路径异常。')
            data=z.read(name)
            h.update(key.encode()+data)
            if key.startswith(('src/','LICENSE')):
                f.parent.mkdir(parents=True,exist_ok=True)
                f.write_bytes(data)
        if h.hexdigest()!=info['tree']:raise SystemExit('Actually Additions 文件内容变化，请核对上游提交。')
    env['JURASSIC_MCP']=str(checked(lib/cfg['mcp']['file'],cfg['mcp']['sha256']))
    env['JURASSIC_JEI']=str(dep('jei-'))
    run(aa/'patch.py')
    run(aa/'build.py')
def make_fixes():
    raw=tmp/'pristine'
    for n,v in cfg['patches'].items():download(n,v,raw,[cache,mods])
    for pre in ['forestry-','placeableitems-','TConstruct-']:dep(pre)
    run(ROOT/'b/ports/fixes.py','--mods',mods,'--out',tmp/'pack')
    run(ROOT/'fix.py','--raw',raw,'--pack',tmp/'pack/Jurassic-Fixes-1.16.5.zip','--out',tmp/'fixed')
    shutil.copytree(tmp/'fixed',result,dirs_exist_ok=True)
def make_shaders():
    stage=tmp/'shader-src'
    shutil.copytree(ROOT/'sh/shader-src',stage)
    dep('pamhc2crops-')
    if not (seus/'SEUS-v11.0.zip').is_file():raise SystemExit('请用 --seus 指定含 SEUS-v11.0.zip 原件的目录。')
    sources=read(stage/'sources.json')
    for n in sorted(sources,key=lambda s:'Continuum' not in s):
        download(n,sources[n],tmp/'upstream',[up,game/'shaderpacks'])
    # 隔离游戏仅持有 mods。光影的方块清单来自与它同版本的客户端，先核对原件。
    client=game/(args.instance+'.jar')
    if not client.is_file():client=mc/'versions'/args.instance/(args.instance+'.jar')
    checked(client,cfg['client_sha256'])
    env.update(JURASSIC_UPSTREAM=str(tmp/'upstream'),JURASSIC_INSTANCE=str(game),
               JURASSIC_CLIENT=str(client),JURASSIC_OLD_SHADERS=str(old/'shaderpacks'),
               JURASSIC_SEUS=str(seus))
    run(stage/'build.py')
    shutil.copytree(stage/'shaderpacks',result/'shaderpacks')
    shutil.copyfile(stage/'manifest.json',out/'shaders.json')
def entry_hash(path):
    with zipfile.ZipFile(path) as z:
        keys=sorted(n for n in z.namelist() if not n.endswith('/') or n.startswith('shaders/world'))
        return digest(serialize([[k,digest(z.read(k))] for k in keys]))
def verify(name,path,base):
    actual=digest(path.read_bytes())
    entries=entry_hash(path)
    if actual==base['sha256']:status='整包一致'
    elif entries==base['entries']:status='内部文件一致'
    else:status='内容变化'
    report[name]={'sha256':actual,'entries':entries,'比对':status}
    print(status,name,flush=True)
    (out/'checks.json').write_bytes(serialize(report))
report={}
for group in dict.fromkeys(args.only):
    print('正在复建',group,flush=True)
    src=tmp/group
    folder=src/'mods'
    if group=='a':
        shutil.copytree(ROOT/'a/ports',src/'ports')
        folder.mkdir()
        for key in ['baubles-','CookingForBlockheads']:shutil.copy(dep(key),folder)
        run(src/'ports/build.py','--old',old/'mods','--out',folder,'--cp',cp,'--javac',env['JAVAC8'])
    elif group=='b':
        env['JURASSIC_APPLECORE_SRC']=str(ROOT/'a/ports/applecore')
        shutil.copytree(ROOT/'b/ports',src/'ports')
        # 本批物品模组使用 JDK 21 的 Java 8 目标模式，原包 API 针对 Forge 36 编译。
        run(src/'ports/build.py','--original',old/'mods','--out',folder,'--classpath',cp,
            '--javac',Path(env['JDK21'])/'javac.exe','--only',*'field diet tools ribbons gods creed flight'.split())
    elif group=='sh':
        shutil.copytree(ROOT/'sh/ports',src/'ports')
        run(src/'ports/rebuild.py','--original',old/'mods','--out',folder,'--classpath',cp,'--java',env['JAVAC8'],
            '--forestry',dep('forestry-'),'--gravestone',dep('gravestone-'),'--jei',dep('jei-'))
    elif group in ('jc','local'):
        shutil.copytree(ROOT/group,src)
        if group=='local':folder=tmp/'extra/mods'
        run(src/'build.py',old/'mods'/('JurassiCraft-2.0.2-1.10.2.jar' if group=='jc' else ''),cp,*([dep('jei-')] if group=='jc' else []))
    elif group in ('flight','placecompat','survival','lights','classic','tconstruct','tools','forest'):
        # 飞机、物品摆放和生存组只读取用户的原包及本机官方依赖，产物写到隔离目录。
        folder=tmp/'r7/swarm'/group/'mods'
        src=folder.parent
        shutil.copytree(ROOT/'r7/swarm'/('menu/placecompat' if group=='placecompat' else group),src)
        keys={'forest':['forestry-'],'flight':['Immersive-Vehicles-','MTS-Official-'],'placecompat':['placeableitems-'],
              'tconstruct':['TConstruct-','Mantle-','jei-'],'tools':['jei-','prefab-','whats-that-slot-','MineMenu-','baubles-'],'classic':['Seed Drop-','similsaxtranstructors-'],'lights':['dynamiclights-'],'survival':['ToughAsNails-','SereneSeasons-','WaterStrainer-','CookingForBlockheads']}
        for pre in keys[group]:dep(pre)
        extra=[] if group in ('survival','tconstruct') else ['--out',folder,'--javac',Path(env['JDK21'])/'javac.exe']
        if group=='classic':extra=['--out',folder,'--javac',env['JAVAC8']]
        if group in ('lights','classic','tools'):extra.extend(['--configs',result/'config'])
        run(src/'build.py','--original',old/'mods','--official',mods,'--classpath',cp,*extra)
    elif group=='aa':
        unpack_aa()
        folder=tmp/'extra/mods'
    elif group=='fixes':
        make_fixes()
        folder=result/'resourcepacks'
        for name in cfg['patches']:
            verify(name,build/name,refs['fixes_extra'][name])
    elif group=='shaders':
        make_shaders()
        folder=result/'shaderpacks'
    for name,base in refs[group].items():
        path=folder/name
        if group not in ('fixes','shaders'):shutil.copyfile(path,build/name)
        verify(name,path,base)
if 'survival' in args.only:
    shutil.copytree(ROOT/'defaults',result,dirs_exist_ok=True)
    shutil.copytree(ROOT/'r7/swarm/survival/config',result/'config',dirs_exist_ok=True)
if 'flight' in args.only:
    shutil.copyfile(ROOT/'r7/keydefaults.json',out/'新增默认按键.json')
    if (old/'journeymap/config/5.2').exists() and (game/'journeymap/config/6.0').exists():
        run(ROOT/'r7/swarm/menu/mapdefaults.py','--original',old,'--current',game,'--out',result)
changes=[k for k,v in report.items() if v['比对']=='内容变化']
print('完成',len(report),'项，内容变化',len(changes),'项，结果位于',result)
if changes and args.verify:raise SystemExit('与基准结果不同 '+', '.join(changes))
