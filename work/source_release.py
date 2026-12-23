"""生成移植源码包。可在项目目录运行 python work/source_release.py --test 进行全量离线复建。"""
from pathlib import Path
import argparse, json, hashlib, tempfile, shutil, zipfile, sys, subprocess, os

W = Path(__file__).resolve().parent
SRC = W / 'sourcerelease'
OUT = W / 'r7' / '交付候选' / 'Jurassic-1.16.5-本地移植源码与复建工具.zip'
prefixes = ['pamhc2foodextended', 'corail_recycler', 'Immersive-Vehicles', 'CyclopsCore',
            'MTS-Official', 'WaterStrainer', 'Ambience']
commit = '69c362c41e7cd797a051fed185065e68939e96f4'
def sha(b): return hashlib.sha256(b).hexdigest()
def db(b): return json.dumps(b,ensure_ascii=False,indent=2).encode('utf8')
def digest(p): return sha(p.read_bytes())
def canonical(p):
    with zipfile.ZipFile(p) as z:
        keys=sorted(n for n in z.namelist() if not n.endswith('/') or n.startswith('shaders/world'))
        return sha(db([[k,sha(z.read(k))] for k in keys]))
def jsonfile(p): return json.loads((W/p).read_text('utf-8-sig'))
def pick(groups,prefix):
    files=[p for group in groups for p in (W/group/'mods').glob(prefix+'*.jar')]
    assert len(files)==1,files
    return files[0]
def fix_reader():
    code=(W/'fix.py').read_text('utf8')
    code=code[code.index("dump(g/'resourcepacks/"):]
    code=code.replace("p=next((g/'mods').glob(prefix+'*.jar'))","orig,=[i for i in raw.glob(prefix+'*.jar')]\n p=g/'mods'/orig.name")
    code=code.replace(" orig=next((W/x/'mods'/p.name) for x in ['a','b'] if (W/x/'mods'/p.name).is_file())","")
    assert 'deploy()' not in code and 'W/' not in code and 'orig,=' in code
    return (SRC/'fix_header.py').read_text('utf8')+code
def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--test',action='store_true')
    parser.add_argument('--snapshot',action='store_true',help='仅在封存测试候选时保存对应源码')
    parser.add_argument('--only',nargs='+')
    args=parser.parse_args()
    data={}
    for d in ['a/ports','b/ports','sh/ports','sh/shader-src','jc/src','local/src','aa/ports','r7/swarm/flight/src','r7/swarm/survival/src','r7/swarm/menu/placecompat/src','r7/swarm/lights/src','r7/swarm/classic/src','r7/swarm/tconstruct/src','r7/swarm/tools/src','r7/swarm/forest/src']:
        for p in sorted((W/d).rglob('*')):
            if p.is_file() and p.suffix in {'.java','.py','.json','.md','.txt','.js'} and p.name!='compilecp.txt':
                data[p.relative_to(W).as_posix()]=p.read_bytes()
    for f in ['jc/build.py','jc/classic_recipes.py','local/build.py','aa/Mapper.java','aa/build.py','aa/patch.py','qa/Smoke.java']:
        data[f]=(W/f).read_bytes()
    for f in ['rebuild.py','README.md']:
        data[f]=(SRC/f).read_bytes()
    for name in ['b/ports/zh16/tconstruct.zip','r7/keydefaults.json','r7/swarm/menu/mapdefaults.py',
                 'r7/swarm/survival/build.py','r7/swarm/survival/Sprites.java','r7/swarm/survival/farm.json',
                 'r7/swarm/flight/build.py','r7/swarm/menu/placecompat/build.py','r7/swarm/lights/build.py','r7/swarm/lights/LightProof.java','r7/swarm/lights/light-log.xml','r7/swarm/classic/build.py','r7/swarm/tconstruct/build.py','r7/swarm/tconstruct/resources.py','r7/swarm/tconstruct/old_materials.py','r7/swarm/tconstruct/Atlas.java','r7/swarm/tools/build.py','r7/swarm/forest/build.py']:
        data[name]=(W/name).read_bytes()
    # 构建器可拆分成本组多个 Python 模块，连同各模块一起归档。参考源码提取工具只在开发时使用。
    for group in ('tconstruct','forest','tools','flight','survival','classic','lights','menu/placecompat'):
        for f in sorted((W/'r7/swarm'/group).glob('*.py')):
            if f.name not in ('reference.py','inspect.py','test.py','audit.py'):
                data[f.relative_to(W).as_posix()]=f.read_bytes()
    for f in (W/'r7/swarm/survival/config').rglob('*'):
        if f.is_file() and f.suffix in ('.toml','.txt'):data[f.relative_to(W).as_posix()]=f.read_bytes()
    for f in ['r7/ShaderProof.java','r7/shader_layout_audit.py','r7/bloom_proof.py']:
        data[f]=(W/f).read_bytes()
    for f in (W/'rig7/config/sereneseasons/seasons.toml', W/'rig7/config/waterstrainer/waterstrainer.toml'):
        data['defaults/'+f.relative_to(W/'rig7').as_posix()]=f.read_bytes()
    data['fix.py']=fix_reader().encode('utf8')
    from r7.source_pair_release import paired_sources
    paired=paired_sources(data,strict=args.snapshot or args.test)
    build=jsonfile('r7/last_game_build.json')
    data['候选版本.json']=db({'候选摘要':build['编号'],'来源':paired,'测试源码':build['测试源码']})
    # AA 在独立目录内只读取已校验的 JEI 和映射。避免匹配到其他启动器下不同版本的 MCP。
    def edit(file,a,b):
        s=data[file].decode('utf8')
        if a not in s:raise ValueError((file,a))
        data[file]=s.replace(a,b).encode('utf8')
    edit('aa/build.py',"next(libs.glob('de/oceanlabs/mcp/mcp_config/1.16.5-*/*mappings.txt'))","Path(os.environ['JURASSIC_MCP'])")
    edit('aa/build.py',"next(Path('../b/mods').glob('jei*.jar'))","Path(os.environ['JURASSIC_JEI'])")
    edit('sh/shader-src/scan.py',"p=pathlib.Path(r'D:","p=pathlib.Path(os.environ.get('JURASSIC_OLD_SHADERS',r'D:")
    edit('sh/shader-src/scan.py',r".minecraft\shaderpacks')",r".minecraft\shaderpacks'))")
    for file in ['sh/shader-src/build.py','sh/shader-src/gpu.py']:
        lines=data[file].decode('utf8').splitlines()
        for i,line in enumerate(lines):
            for prefix,key in [('game=','JURASSIC_INSTANCE'),('alt=','JURASSIC_SEUS')]:
                if line.startswith(prefix):
                    lines[i]=line.replace('Path(',f"Path(os.environ.get('{key}',") + ')'
            if line.startswith('client='):
                lines[i]="client=pathlib.Path(os.environ.get('JURASSIC_CLIENT',game/'Jurassic-1.16.5.jar'))"
            if line.startswith('stages='):
                left,right=line.split('pathlib.Path(',1)
                raw,suffix=right.split(')',1)
                lines[i]=left+"pathlib.Path(os.environ.get('JURASSIC_OPTIFINE',"+raw+"))"+suffix
        data[file]=('\n'.join(lines)+'\n').encode('utf8')
    # 参数默认值的本机清单不打包。运行时按 sh/ports/libraries.json 的完整顺序生成。
    edit('a/ports/build.py',"base/'compilecp.txt'","base.parent.parent/'compilecp.txt'")
    edit('a/ports/README.md','## 复建','## 复建\n\n总包默认由根目录 rebuild.py 动态生成 compilecp.txt。如要分别构建，请把下文 --cp 改为该次生成文件的绝对路径。')
    candidates={v['file']:v for f in ['a/report.json','b/report.json'] for r in jsonfile(f) for v in r['files']}
    inputs={}
    for pre in prefixes:
        p=pick(['a','b'],pre)
        item=candidates[p.name]
        assert item['sha256']==digest(p)
        ident=item['url'].split('/')[-1]
        inputs[p.name]={'sha256':digest(p),'page':item['url'],'url':f'https://mediafilez.forgecdn.net/files/{ident[:-3]}/{int(ident[-3:])}/{p.name}'}
    deps={}
    for pre in ['baubles-','CookingForBlockheads','jei-','forestry-','gravestone-','placeableitems-','pamhc2crops-']:
        p=pick(['a','b'],pre)
        deps[pre]={'file':p.name,'sha256':digest(p),'page':candidates.get(p.name,{}).get('url','')}
    for pre in ['Immersive-Vehicles-','MTS-Official-','SereneSeasons-','ToughAsNails-','WaterStrainer-','TConstruct-','dynamiclights-','Seed Drop-','similsaxtranstructors-','Mantle-','prefab-','whats-that-slot-','MineMenu-']:
        p,=(W/'rig7/mods').glob(pre+'*.jar')
        page='https://www.curseforge.com/minecraft/mc-mods/serene-seasons/files/4537666' if pre=='SereneSeasons-' else candidates.get(p.name,{}).get('url','')
        deps[pre]={'file':p.name,'sha256':digest(p),'page':page}
    m='https://repo.maven.apache.org/maven2/'
    aa={'aa.zip':{'url':f'https://codeload.github.com/Ellpeck/ActuallyAdditions/zip/{commit}',
                  'commit':commit,'sha256':'6d17a1e23535432c528d171b6166c1e2f82a6043f198f8faa617f3eb16b6cd04',
                  'tree':'d3a00632ae3478aa07c4ba4e2df5a6810d37c1c53bd14ea3becd2e2507863c3f'}}
    for k,url in [('moj.txt','https://piston-data.mojang.com/v1/objects/374c6b789574afbdc901371207155661e0509e17/client.txt'),
                  ('annotations.jar',m+'org/jetbrains/annotations/23.0.0/annotations-23.0.0.jar'),
                  ('jsr305.jar',m+'com/google/code/findbugs/jsr305/3.0.2/jsr305-3.0.2.jar')]:
        aa[k]={'url':url,'sha256':digest(W/'aa'/k)}
    from base import g as installed,nm as name_of_game
    data['inputs.json']=db({'patches':inputs,'mods':deps,'aa':aa,'client_sha256':digest(installed/(name_of_game+'.jar')),
        'mcp':{'file':'de/oceanlabs/mcp/mcp_config/1.16.5-20210115.111550/mcp_config-1.16.5-20210115.111550-mappings.txt',
               'sha256':'8e6553b5c9136c83edae0d5eb1094a01b1a9c929b4cddf26e7c58dd664b88be8'}})
    # 取自本轮通过隔离联测的同一套成品，开发目录可能同时存在多版同名 JAR。
    rig=W/'rig7'
    refs={}
    groups={
        'a': ('mods','Jurassic-*-local-*.jar',9),
        'b': ('mods','jurassic_*.jar',7),
        'sh':('mods','*-1.16.5-local-1.0.jar',6),
        'jc':('mods','JurassiCraft-LocalPort-*.jar',1),
        'local':('mods','*-LocalPort-1.16.5-0.2.0.jar',3),
        'aa': ('mods','ActuallyAdditions*.jar',1),
        'flight': ('mods','Jurassic-MFS-*.jar',1),
        'survival':('mods','Jurassic-survival-*.jar',1),
        'placecompat':('mods','Jurassic-Placeable-*.jar',1),
        'fixes':('resourcepacks','Jurassic-Fixes*.zip',1),
        'shaders':('shaderpacks','*.zip',75),
    }
    if any((rig/'mods').glob('Jurassic-Forestry-*.jar')):groups['forest']=('mods','Jurassic-Forestry-*.jar',1)
    if any((rig/'mods').glob('Jurassic-Utilities-*.jar')):groups['tools']=('mods','Jurassic-Utilities-*.jar',1)
    if any((rig/'mods').glob('Jurassic-tconstruct-*.jar')):groups['tconstruct']=('mods','Jurassic-tconstruct-*.jar',1)
    if any((rig/'mods').glob('Jurassic-Classic-*.jar')):groups['classic']=('mods','Jurassic-Classic-*.jar',1)
    if any((rig/'mods').glob('Jurassic-Lights-*.jar')):groups['lights']=('mods','Jurassic-Lights-*.jar',1)
    seen=set()
    for name,(subdir,pattern,count) in groups.items():
        targets=sorted((rig/subdir).glob(pattern))
        assert len(targets)==count, (name,len(targets),[p.name for p in targets])
        assert all(p.name not in seen for p in targets)
        seen.update(p.name for p in targets)
        refs[name]={p.name:{'sha256':digest(p),'entries':canonical(p)}for p in targets}
    refs['fixes_extra']={n:{'sha256':digest(rig/'mods'/n),'entries':canonical(rig/'mods'/n)} for n in inputs}
    data['reference.json']=db(refs)
    qa=W/'r7/qa-frozen'
    if qa.exists():
        tests=jsonfile('r7/last_game_build.json')['测试源码']
        for name,expected in tests.items():
            val=(qa/name).read_bytes()
            assert sha(val)==expected,name
            data['qa/'+name]=val
    else:
        for q in (W/'qa').glob('*.java'):data['qa/'+q.name]=q.read_bytes()
    for n in ['说明.md','classes/META-INF/mods.toml','classes/pack.mcmeta']:data['qa/'+n.removeprefix('classes/')]=(W/'qa'/n).read_bytes()
    for name,content in data.items():
        if name.endswith('.py'):compile(content,name,'exec')
        if name.endswith('.json'):json.loads(content)
    data['sources.sha256']=''.join(sha(b)+'  '+k+'\n' for k,b in sorted(data.items())).encode()
    if args.snapshot and args.test:raise ValueError('快照与解包回放应分开运行')
    dest=W/'r7/builds'/(build['编号']+'-src.zip') if args.snapshot else SRC/'source.zip'
    tmp=dest.with_suffix('.writing')
    with zipfile.ZipFile(tmp,'w') as z:
        for key,blob in sorted(data.items()):
            z.writestr(zipfile.ZipInfo(key,(2026,12,18,0,0,0)),blob,compress_type=zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(tmp) as z:assert z.testzip() is None
    tmp.replace(dest)
    with zipfile.ZipFile(dest) as z:
        if args.snapshot:
            print('已留存本次配对源码',dest.name,len(data),'项',digest(dest))
            return
        if args.test:
            sandbox=Path(tempfile.mkdtemp(prefix='t',dir=SRC))
            print('解包测试',sandbox,flush=True)
            z.extractall(sandbox)
            cache=sandbox/'cache'
            cache.mkdir()
            for f in inputs: shutil.copyfile(pick(['a','b'],f[:-4]),cache/f)
            for f in aa:
                src=SRC/('23.0.0.jar' if f=='annotations.jar' else f)
                if not src.is_file():src=W/'aa'/f
                shutil.copyfile(src,cache/f)
            command=[sys.executable,'-B',sandbox/'rebuild.py','--offline','--upstream',W/'sh/upstream','--out',sandbox/'R','--verify','--game',W/'rig7']
            if args.only:command.extend(['--only',*args.only])
            subprocess.run(command,cwd=sandbox,check=True)
    OUT.parent.mkdir(exist_ok=True)
    pending=OUT.with_suffix('.writing')
    shutil.copyfile(dest,pending)
    if args.test and not args.only:
        stamp={'候选摘要':build['编号'],'源码SHA256':digest(dest),'复建目录':str(sandbox/'R'),
               '检查记录SHA256':digest(sandbox/'R/checks.json')}
        (W/'r7/verified_release.json').write_bytes(db(stamp))
    pending.replace(OUT)
    print('已归档',OUT,len(data),'项',OUT.stat().st_size,'字节',digest(OUT))
if __name__=='__main__':main()

