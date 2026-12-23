"""按内容核对并更新测试实例，避免读到各路尚未打包完成的模组。"""
import io,zipfile,json,sys,hashlib
from pathlib import Path
from checkpoint import W,ROOT,safeput,digest
rig=W/'rig7'
if (W/'pid.json').exists() and (W/'r7/run_state.json').exists():
 log=Path(json.loads((W/'pid.json').read_text(encoding='utf-8-sig'))['log']).name
 status=json.loads((W/'r7/run_state.json').read_text(encoding='utf-8-sig')).get(log,{})
 if status.get('进程') and status.get('结束码') is None and not status.get('已中断'):
  raise SystemExit('前次联测没有结束记录，请先核实游戏已结束')
files={}
for mask in ['jc/mods/JurassiCraft-LocalPort-1.16.5-0.7.0.jar','r7/swarm/tools/mods/Jurassic-Utilities-*.jar','r7/swarm/classic/mods/Jurassic-Classic-*.jar','a/mods/Jurassic-drones-*.jar','a/mods/Jurassic-cyberware-*.jar','a/mods/Jurassic-shear-*.jar','r7/swarm/flight/mods/Jurassic-MFS*.jar','r7/swarm/items/mods/jurassic_flight-*.jar','sh/mods/Gendustry-*.jar','sh/mods/InventoryTweaks-*.jar','r7/swarm/menu/placecompat/mods/Jurassic-Placeable-*.jar','r7/swarm/lights/mods/Jurassic-Lights-*.jar']:
 f,=W.glob(mask)
 data=f.read_bytes()
 with zipfile.ZipFile(io.BytesIO(data)) as z:
  assert not z.testzip() and z.getinfo('META-INF/mods.toml')
 files[rig/'mods'/f.name]=data
# 从修正了显式维度目录的光影复建结果同步。不复制任何启动选项或临时测试文件。
shader_root=W/'r7/shader-stage'
if (shader_root/'manifest.json').is_file():
 table=json.loads((shader_root/'manifest.json').read_text(encoding='utf8'))['部署包']
 assert len(table)==75 and set(table)=={p.name for p in (rig/'shaderpacks').glob('*.zip')}
 from shader_layout_audit import layout
 layout(shader_root,'shaderui-s01-75')
 for name,src in table.items():
  path=shader_root/'shaderpacks'/name
  assert digest(path)==src['部署SHA256'],name
  if digest(rig/'shaderpacks'/name)!=src['部署SHA256']:
   with zipfile.ZipFile(path)as z:assert not z.testzip()
   files[rig/'shaderpacks'/name]=path.read_bytes()
cfg='config/jei-client.toml'
files[rig/cfg]=(W/'r7/swarm/tools/staging'/cfg).read_bytes()
cfg='config/seeddrop/SeedDrops.json'
files[rig/cfg]=(W/'r7/swarm/classic/staging'/cfg).read_bytes()
for cf in (W/'r7/swarm/lights/staging/config').glob('*'):
 if cf.suffix in ('.cfg','.json'):files[rig/'config'/cf.name]=cf.read_bytes()
pack=W/'b/resourcepacks/Jurassic-Fixes-1.16.5.zip'
packdata=pack.read_bytes()
with zipfile.ZipFile(io.BytesIO(packdata)) as z:
 assert not z.testzip() and json.loads(z.read('pack.mcmeta'))['pack']['pack_format']==6
files[rig/'resourcepacks'/pack.name]=packdata
for rel,pairs in {
 'colossalchests-common.toml':[('maxSize = 20','maxSize = 11')],
 'similsaxtranstructors.toml':[('advanced = 128','advanced = 64'),('basic = 32','basic = 16')]
}.items():
 target=rig/'config'/rel
 text=target.read_text(encoding='utf8')
 for default,old in pairs:
  assert default in text or old in text
  text=text.replace(default,old)
 files[target]=text.encode('utf8')
from pair_release import collect,INDEX
paired,payload=collect()
for key,data in payload.items():
 assert key not in files
 files[key]=data
files[INDEX]=json.dumps(paired,ensure_ascii=False,indent=2).encode('utf8')
f=rig/'options.txt'
options=f.read_text(encoding='utf-8-sig')
for cf in (W/'r7/swarm/menu/staging/journeymap/config/6.0').glob('journeymap.*.config'):
 files[rig/'journeymap/config/6.0'/cf.name]=cf.read_bytes()
for key,value in json.loads((W/'r7/keydefaults.json').read_text(encoding='utf8')).items():
 if key+':' not in options:options=options.rstrip()+'\n'+key+':'+value+'\n'
files[f]=options.encode('utf8')
for f,d in files.items():
 h=hashlib.sha256(d).hexdigest()
 if f.is_file() and digest(f)==h:continue
 safeput(f,d)
 print(f.name,h[:12])

