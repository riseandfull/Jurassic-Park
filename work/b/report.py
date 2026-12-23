from grab import *
slugs[6]='harvester-scythe'
slugs[28]='viescraft-airships'
src=json.loads(Path('src.json').read_text())
src['forestry']+='/tree/dev-1.16.5'
missing={
 1:'bowtieler 的 Frankenstein Items 未列 1.16.5，原包元数据误写 Example Mod，已按类名 com.shirtandtieler.frankenitems 核实身份。',
 2:'原作者 bdew 的公开发行止于 1.12.2。需要适配 Forestry 6、BdLib 和新版注册机制。',
 3:'原作者 NuclearHexagon 的 godweapons 未找到可核验的 1.16.5 发行文件。避免误用同名武器模组。',
 4:'FireBall1725 和 FusionLord 的 Graves 无 1.16.5 文件。与另一个 GraveStone Mod 是两个不同项目。',
 6:'原版最高 1.10.2，原包所列源码链接已失效。按本地字节码及资源迁移。',
 7:'原作者 McJty 的 1.12 分支之后未列 1.16.5。',
 8:'原项目仅到 1.12.x。第三方 Inventory Tweaks Renewed 为重制，并未声明可移植旧排序规则。',
 11:'原版 MalisisCore 仅到 1.12.2，当前已下载的升级包没有声明依赖该库。',
 13:'未找到 castielq 的 MineCreed 1.16.5。MableToast 的 Mine Creed 为其他项目。',
 20:'原版 Sonar Core 发布到 1.12.2，当前已下载的升级包没有声明依赖该库。',
 22:'原版止于 1.12.2，AppleCore 也需迁移。Carrot Edition、Potato Edition 公式不同。',
 23:'ToroCraft 原版最高为 1.12.1，原包 mcmod.info 误写 Torocraft Modpack，以类 net.torocraft.torcharrowsmod 确认。',
 24:'原作者发行版本跳过 1.16.5。',
 26:'原版最高 1.10.x。',
 27:'原作者 Portablejim 的 VeinMiner 仅到 1.12。需移植按键、连锁队列及工具白名单。',
 28:'Vies 的 ViesCraft 在 1.12.2 后直接进入 1.18.2，未列 1.16.5。'
}
def meta(fn):
 return json.loads(Path('meta',fn+'.json').read_text(encoding='utf8'))
report=[]
for i,(orig,slug) in enumerate(zip(getorig(),slugs)):
 has=Path('widget',slug+'.json').is_file()
 cf=widget(slug) if has else {}
 record=dict(original=orig.name,originalSHA256=hashlib.sha256(orig.read_bytes()).hexdigest(),project=cf.get('title',slug),projectURL=cf.get('urls',{}).get('curseforge'),source=src.get(slug),notes=missing.get(i,''),status='pending' if i in missing else 'downloaded')
 if i not in missing:
  fn='forestry-1.16.5-6.0.14.jar' if i==0 else matching(slug)[0]['name']
  record.update(meta(fn))
  if i==0:
   record['notes']='官方开发分支 6.0.14，ModMaven 发布 SHA-512 已核实。包含养蜂、农场、树木、能源、蝴蝶、邮件等模块的类及配方。不保证所有功能完整。'
   record['requiredFiles']=[meta(matching('patchouli')[0]['name'])]
  if i==9:record['requiredFiles']=[meta(matching('common-network')[0]['name'])]
  if i==10:record['notes']='CurseForge 1.16.5 最新正式版 7.8.1.1018，Modrinth 有 7.8.1.1019 测试版。'
  if i==14:record['notes']='文件名含 1.16.4，发布标签明确包括 1.16.5。'
 report.append(record)
Path('report.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf8')
local={
 28:('flight','潜行右键投出飞艇，右键登艇，用 WASD、空格和 X 飞行，潜行离艇。保留四条配方、四项进度、41 段原模型和螺旋桨动画。服务端同步，单人驾驶，落水损毁不破坏地形。'),
 13:('creed','32 件护甲和武器系物品。袖剑右键切换，袖枪、钩刃和幻影剑潜行右键切换。远程武器需配套弹药。投射物使用 1.16.5 原版渲染和物品外观，旧方块测试物未部署。'),
 1:('tools','260 件混合工具，配方按材料原顺序排列。镐头严格区分左右顺序，避免镜像配方互相覆盖。使用独立标签页与注册名。'),
 6:('field','右键收割并补种 3×3 成熟作物，1000 耐久。限制为 CropsBlock，避免误破坏其他可生长方块。'),
 23:('field','用弓发射火把箭，命中墙面或上表面放置，不能放置时掉落火把。使用原版飞箭渲染及服务器命中事件，不破坏其他方块。'),
 27:('field','生存模式按住重音键（Tab 上方）挖掘。限定 26 邻域、半径 20、总数 101、每刻 10 格。按 1.16.5 标签迁移工具/方块许可，未迁移旧命令和设置界面。'),
 22:('diet','6 餐保护，记录最近 12 餐，沿用原包食物衰减与进食时间公式。食物日记右键在聊天栏显示记录。午餐袋/盒潜行右键切换开合，合上时右键存取，打开时右键进食。旧分页界面、分组配置、命令和开放容器模型未迁移。'),
 26:('ribbons','头部穿戴 8 款发圈，用染料换色，增益按钮改为配置项 TwinTailsEffects，按旧包默认关闭。沿用原 OBJ 网格和装备贴图。'),
 3:('gods','保留 godweapons 注册名，暗钢矿生成、合成和冶炼、19 页配方书、武器/戒指/护甲效果。风暴锤瞄准方块右键召雷。夜视持续时间略加长以免闪烁，矿脉按生物群系生成。')
}
for i,(name,desc) in local.items():
 file='jurassic_'+name+'-1.16.5-1.0.0.jar'
 path=Path('mods')/file
 if not path.exists():continue
 report[i].update(status='local_port',file=file,sha256=hashlib.sha256(path.read_bytes()).hexdigest(),portSource='ports/src/jurassic/'+name,notes=desc,originalNotes=missing[i],modIds=[({'gods':'godweapons','flight':'vc','creed':'minecreed'}.get(name,'jurassic_'+name))],dependencies=['forge [36.2.0,37)','minecraft [1.16.5]'])
for rec in report:
 rec.update(original_sha256=rec['originalSHA256'],title=rec['project'],note=rec['notes'],files=[])
 if 'file' in rec:
  for f in [rec]+rec.get('requiredFiles',[]):
   rec['files'].append(dict(file=f['file'],sha256=f['sha256'],url=f.get('url',f.get('portSource','')),release=f.get('track','local'),published=f.get('date','2026-12-18'),target='1.16.5'))
Path('report.json').write_text(json.dumps(report,ensure_ascii=False,indent=2),encoding='utf8')

