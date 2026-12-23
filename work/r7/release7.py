"""从本轮受测实例准备文件差异和哈希。默认只作预演，不修改正式运行目录。"""
from pathlib import Path
import argparse,datetime,hashlib,io,json,os,subprocess,sys,tomllib,zipfile,collections
from checkpoint import W,ROOT,DEST,enc,safeput,digest,sha
from shader_layout_audit import layout
R=W/'r7'
B=W/'baseline06'
G=W/'rig7'
V='Jurassic-1.16.5'
SUB='.minecraft/versions/'+V
PROD=DEST/SUB
OLD=DEST.with_name('Jurassic')
FOLDER=R/'发布'
REFERENCE=R/'release_baseline06.json'
CONFIG=['config/'+n for n in [
 'colossalchests-common.toml','similsaxtranstructors.toml','seeddrop/SeedDrops.json',
 'dynamiclights.cfg','dynamiclights_droppeditems.cfg','dynamiclights_selflight.cfg','jurassiclights-client.json',
 'jei-client.toml','waterstrainer/waterstrainer.toml','waterstrainer/waterstrainer_loottables.txt',
 'sereneseasons/seasons.toml','toughasnails/thirst.toml','jurassicraft-common.toml']]
MAPS=['journeymap/config/6.0/journeymap.'+k+'.config' for k in ['minimap','minimap2','fullmap','core','waypoint']]
# 只对会自动升级的数据建立回退副本。不搬运账号、客户端 ID、个人皮肤或缓存。
AUTO=['CustomSkinLoader/CustomSkinLoader.json','CustomSkinLoader/Core/CustomSkinLoader-Common.jar',
      'config/mtsconfig.json','config/jei/ingredient-list-mod-sort-order.ini','config/jei/recipe-category-sort-order.ini',
      'config/actuallyadditions-common.toml','config/totemic-client.toml','config/immcraft-common.toml','optionsshaders.txt','optionsof.txt','modules.cfg']
AUTO+=['config/'+n for n in ['AppleCore.cfg','InvTweaks.cfg','InvTweaksRules.txt','InvTweaksTree.txt','SpiceOfLife.cfg',
 'SpiceOfLife/example-food-group.json','apple_shields-common.toml','bullseye-common.toml','durabilityshow.properties',
 'graves-common.toml','recipehandler-common.toml','sereneseasons/biome_info.json','sereneseasons/fertility.toml',
 'shear-common.toml','simplycaterpillar-common.toml','vc-client.toml','veinminer.properties','forestry-common.toml']]
def read(p):return json.loads(p.read_text(encoding='utf-8-sig'))
def inpath(root,rel):
 path=(root/rel).resolve()
 if root.resolve()not in path.parents or path!=root.resolve()/rel or '..' in Path(rel).parts:raise ValueError(rel)
 return path
def hashfile(p):
 if p.is_file():return digest(p)
 if p.exists():raise ValueError('目标不是普通文件 '+str(p))
 return None
def baseline():
 assert PROD.is_dir() and PROD.resolve()!=G.resolve()
 ref=read(B/'outputs'/(V+'-迁移清单.json'))
 assert len(ref['部署模组'])==65
 existing={p.name for p in (PROD/'mods').glob('*.jar')}
 if existing!=set(ref['部署模组']):raise RuntimeError('正式目录已有不同模组，请先核对 '+repr(existing^set(ref['部署模组'])))
 base={k[len(SUB)+1:]:x['SHA256']for k,x in ref['锁定文件'].items()if k.startswith(SUB+'/')}
 for k,h in base.items():
  if hashfile(inpath(PROD,k))!=h:raise RuntimeError('已变动的原交付文件 '+k)
 for key in ['options.txt',*CONFIG,*MAPS,*AUTO]:
  base[key]=hashfile(inpath(PROD,key))
 if not REFERENCE.exists():
  for key in ['options.txt','optionsshaders.txt','modules.cfg']:
   assert base[key]==digest(B/key),key
  safeput(REFERENCE,enc(base))
 else:
  before=read(REFERENCE)
  changed=sorted(k for k,h in before.items()if k in base and h!=base[k])
  if changed:raise RuntimeError('已变动的用户文件或程序，不能直接覆盖 '+repr(changed))
  if set(base)-set(before):safeput(REFERENCE,enc({**before,**base}))
 return base
def options():
 txt=(PROD/'options.txt').read_text('utf-8-sig')
 existing={s.split(':',1)[0] for s in txt.splitlines()if ':'in s}
 opts=read(R/'keydefaults.json')
 for k,v in opts.items():
  if k not in existing:txt=txt.rstrip('\r\n')+'\n'+k+':'+v+'\n'
 assert 'lang:zh_cn'in txt and 'file/Jurassic-Fixes-1.16.5.zip'in txt
 return txt.encode('utf8')
def config(check):
 maps=FOLDER/'地图'
 subprocess.run([sys.executable,'-X','utf8',R/'swarm/menu/mapdefaults.py','--original',OLD/'.minecraft','--current',PROD,'--out',maps],check=True,stdout=subprocess.DEVNULL)
 result={'options.txt':options()}
 for name in MAPS:
  data=(maps/name).read_bytes()
  if check:
   def cfg(b):
    t=b.decode('utf8')
    return json.loads(t[t.index('{'):])
   assert cfg(data)==cfg((G/name).read_bytes()),name
  result[name]=data
 for name in CONFIG:
  path=G/name
  if not check and (R/'swarm/survival'/name).is_file():path=R/'swarm/survival'/name
  data=path.read_bytes()
  text=data.decode('utf8')
  if name.endswith('.toml'):tomllib.loads(text)
  if name.endswith(('.json','.cfg')):json.loads(text)
  for expected in {
   'colossalchests-common.toml':['maxSize = 11'],
   'similsaxtranstructors.toml':['advanced = 64','basic = 16'],
   'jei-client.toml':['CreativeTabSearchMode = "REQUIRE_PREFIX"'],
   'seasons.toml':['sub_season_duration = 5'],
   'waterstrainer.toml':['idle_time = 20','durability_strainer_survivalist = 180','durability_strainer_survivalist_solid = 1080','durability_strainer_survivalist_reinforced = 8640'],
   'thirst.toml':['exhaustion_threshold = 4.0'],
   'jurassicraft-common.toml':['dinosaurSpawning = false','requireOppositeSex = true','fossilGeneration = true']
  }.get(path.name,[]):assert expected in text,(name,expected)
  result[name]=data
 return result
def file_set(strict):
 # 只允许通过分组编译和实机试验的文件。禁止把 QA、存档、调试按键和用户贴图放入交付。
 files={p.relative_to(G).as_posix():p for p in (G/'mods').glob('*.jar')if p.name!='JC-QA.jar'}
 assert len(files)==74 and all('jc-qa'not in k.lower() and 'jurassic-skin-'not in k.lower()for k in files)
 assert hashfile(files['mods/CustomSkinLoader_Universal-15.2.jar'])=='043d0828483746391209f948d36bed8d14b86b7aece87dca83e60fec6d802a6c'
 assert 'mods/JurassiCraft-LocalPort-1.16.5-0.7.0.jar'in files
 files['resourcepacks/Jurassic-Fixes-1.16.5.zip']=(G if strict else W/'b')/'resourcepacks/Jurassic-Fixes-1.16.5.zip'
 sh=G if strict else R/'shader-stage'
 layout(sh,'shaderui-s01-75')
 files.update({p.relative_to(sh).as_posix():p for p in (sh/'shaderpacks').glob('*.zip')})
 assert len(files)==150
 if strict:
  build=read(R/'last_game_build.json')['游戏文件']
  assert all(hashfile(p)==build[key]for key,p in files.items())
  for key,p in files.items():
   with zipfile.ZipFile(p)as z:
    assert not z.testzip() and not any(n.startswith('local/test/')for n in z.namelist()),key
  lang=read(R/'lang_verify_audit-rig.json')
  assert not lang['格式不一致'] and not lang['缺项']
  report=read(R/'shader_report.json')
  assert report['三场景通过包数']==75 and len(report['实测'])==225
  assert all(r['SHA256']==build['shaderpacks/'+r['文件']]and r['通过'] for r in report['实测'])
 return files
def make_plan(seal=False):
 base=baseline()
 files=file_set(seal)
 configs=config(seal)
 changed={}
 for k,v in files.items():
  h=digest(v)
  if h!=base.get(k):changed[k]=(h,v)
 for k,b in configs.items():
  h=sha(b)
  if h!=base.get(k):changed[k]=(h,b)
 old={'mods/'+p.name for p in (PROD/'mods').glob('*.jar')}-files.keys()
 assert old=={'mods/CustomSkinLoader_ForgeV1-14.28.jar','mods/JurassiCraft-LocalPort-1.16.5-0.6.0.jar'}
 plan={k:{'原始':base.get(k),'新版':h} for k,(h,v) in sorted(changed.items())}
 for k in sorted(old):plan[k]={'原始':base[k],'新版':None}
 for k in AUTO:
  if k not in plan:plan[k]={'原始':base.get(k),'新版':None,'启动时生成':True}
 report={'用途':'封存'if seal else '预演','实例':str(PROD),'原版':'0.6.0','版本':'0.7.0','变更':plan,
         '保留':{k:h for k,h in base.items() if k not in plan},'游戏文件':{k:digest(v)for k,v in files.items()}}
 if seal:
  label='0.7.0-'+sha(enc(report))[:16]
  stage=FOLDER/label
  for k,(h,v)in changed.items():
   dst=inpath(stage/'文件',k)
   if hashfile(dst)!=h:safeput(dst,v.read_bytes()if isinstance(v,Path)else v)
   assert hashfile(dst)==h
  safeput(stage/'清单.json',enc(report))
  print('暂存',stage)
 else:safeput(R/'release_dry.json',enc(report))
 print('通过基线和目标检查',len(files),'个交付归档。变更',len(changed),'移出',len(old),'单独追踪启动时的变化',len(AUTO))
 for category,x in sorted(collections.Counter(k.split('/')[0] for k in changed).items()):print(category,x)
if __name__=='__main__':
 ap=argparse.ArgumentParser(description=__doc__)
 ap.add_argument('--seal',action='store_true',help='已有完整实测和哈希后写入独立的发布暂存目录')
 args=ap.parse_args()
 make_plan(args.seal)
