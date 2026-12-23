from pathlib import Path
import json,hashlib,collections,sys
root=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\mods')
def data(s):return json.loads(Path('cf',s+'.json').read_text('utf8'))
def sha(f):return hashlib.sha256(f.read_bytes()).hexdigest()
def fileinfo(s):
 d=data(s);f=next(a for a in d['files'] if '1.16.5' in a['versions'] and Path('mods',a['name']).is_file())
 p=Path('mods',f['name']);assert p.stat().st_size==f['filesize']
 return dict(file=p.name,sha256=sha(p),url=f['url'],project=d['id'],file_id=f['id'],release=f['type'],published=f['uploaded_at'],target='1.16.5')
report=[]
def mod(prefix,s,mode='同项目',note='',source='',new=None):
 f,=[f for f in root.rglob('*.jar') if f.name.startswith(prefix)]
 d=data(s) if s else None
 files=[] if mode=='待移植' else [fileinfo(i) for i in (new or s).split()]
 report.append(dict(original=f.relative_to(root).as_posix(),original_sha256=sha(f),project=d['urls']['project'] if d else None,title=d['title'] if d else 'h3nt-commonutils',status=mode,note=note,source=('https://github.com/'+source if source else ''),files=files))
mod('[1.10.2]','245437','待移植','公开文件跳过 1.16.5，需重写钻机方块、界面、区块加载和挖掘逻辑。','The-Fireplace-Minecraft-Mods/Simply-Caterpillar')
mod('[不再有','stimmedcow-nomorerecipeconflict','待移植','原项目最后发行版支持 1.12.2，需重写合成菜单与网络同步。','MinecraftIsTooEasy/NoMoreRecipeConflict')
mod('[丰收','pams-harvestcraft','官方拆分','Pam 将项目拆成四个组件。文件名含 1.16.3，全部明确标注支持 Forge 1.16.5。',new='pams-harvestcraft-2-food-core pams-harvestcraft-2-crops pams-harvestcraft-2-trees pams-harvestcraft-2-food-extended')
mod('[更多剪','more-shearables','待移植','原项目最后发行版支持 1.12.2。')
mod('[合成指南','guide-book','待移植','Creysys 原作无 1.16.5，gigaherz 的 Guidebook 是另一项目。','Creysys/GuideBook')
mod('[环境','ambience-music-mod','同源移植','Ambience Extras 基于 Vazkii 公开源码，当前提供 1.16.5 Alpha。原音乐配置为关闭，音乐文件夹为空。','viniciusgf2/Ambience','ambience-extras')
mod('[滤水','water-strainer',note='文件名标有 1.16.3，作者标注支持 Forge 1.16.5。')
mod('ActuallyAdd','actually-additions','待移植','上游发行文件跳过 1.16.5，需重写注册、方块实体、能源和世界生成。','Ellpeck/ActuallyAdditions')
mod('Apple-Shields','apple-shields-mod','待移植','原版最高支持 1.11.2。','vadis365/AppleShields')
mod('AppleCore','applecore','待移植','原项目最高支持 1.12.2，AppleSkin 仅覆盖显示功能，无法提供原 API。','squeek502/AppleCore')
mod('Baubles-','baubles','同源移植','Baubles Reborn 及同作者界面模块，保留饰品栏，未保留原版矿工戒指。','lazyMods/Baubles','baubles-reborn baubles-interface')
mod('BdLib','bdlib',new='bdlib scalable-cats-force')
mod('Binocular','binocular','待移植','原项目最高支持 1.12.2。')
mod('Bouncing','bouncing-balls',new='bouncing-balls bouncing-balls-api')
mod('Bullseye','247395','待移植','原项目最高支持 1.12.2。','Glitchfiend/Bullseye')
mod('CodeChickenCore','codechicken-core-1-8','官方合并','作者已将本项目并入 CodeChickenLib，与其共用一个文件。',new='codechicken-lib-1-8')
mod('CodeChickenLib','codechicken-lib-1-8')
mod('ColossalChests','colossal-chests')
mod('CookingFor','cooking-for-blockheads')
mod('Custom-Drones','customdrones','待移植','原项目最高支持 1.10.2，调色板为其私有配置，需配合无人机功能迁移。','nekomeowww/CustomDrones')
mod('CustomSkin','customskinloader',note='15.1 首次启动缺少 IFakeIResourceManager 类，回退 14.28 ForgeV1 版。')
mod('cyberware','cyberware','待移植','原作最高 1.11.2，其他移植也未发布 1.16.5。','Flaxbeard/Cyberware')
mod('Cyclops','cyclops-core')
mod('Durability Show','durability-show','待移植','原项目最高 1.12。')
mod('Dynamic-Lights','dynamic-lights',note='若同时使用 OptiFine，请避免重复启用两套动态光源。')
mod('Ender-Storage','ender-storage-1-8')
mod('Experience-Rings','experience-rings','待移植','原项目最高 1.11。')
mod('Flight-Simulator','minecraft-flight-simulator','官方后继','MFS 原作者明确转向 MTS，现更名为 Immersive Vehicles。附官方飞机等载具内容包。','DonBruce64/MinecraftTransportSimulator','minecraft-transport-simulator transport-simulator-official-vehicle-set')
mod('h3nt-commonutils',None,'待移植','TwinTails 的 h3nt-commonutils 依赖，原文件无独立 mod ID。')
patches=Path('ports/patches.json')
if patches.exists():
 for prefix, info in json.loads(patches.read_text('utf8')).items():
  r,=[r for r in report if r['original'].startswith(prefix)];p=Path('mods',info[0])
  if p.exists(): r.update(status='本地移植',note=info[1],files=[dict(file=p.name,sha256=sha(p),target='1.16.5',url=None)])
Path('report.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),'utf8')
print(len(report),collections.Counter(i['status'] for i in report))


