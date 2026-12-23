"""构建原实例内置材质/中文修复包，不修改下载的 JAR。"""
from collections import defaultdict
import argparse, hashlib, json, re, zipfile
from pathlib import Path
p=argparse.ArgumentParser()
p.add_argument('--mods',type=Path,required=True,help='目标实例的 mods 目录')
p.add_argument('--out',type=Path,required=True,help='目标 resourcepacks 目录')
args=p.parse_args()
args.out.mkdir(parents=True,exist_ok=True)
docs={'pack.mcmeta':{'pack':{'pack_format':6,'description':'Jurassic 1.16.5 · 中文手册、弹跳球、建筑工具与模型修复'}}}
# 修复同一模型中粒子路径多出的斜杠。材质由原模组提供。
with zipfile.ZipFile(args.mods/'placeableitems-4.5.1.jar') as z:
    path='assets/placeableitems/models/block/hoe/wooden_hoe_1.json'
    model=json.loads(z.read(path))
    assert model['textures']['particle']=='placeableitems:/block/hoe/wooden_hoe'
    model['textures']['particle']=model['textures']['0']
    docs[path]=model
# 发光空气和水通过游戏内隐形方块及流体渲染，只需要空模型和粒子贴图。
for name,particle in [('lit_air','minecraft:block/glass'),('lit_water','minecraft:block/water_still')]:
    docs[f'assets/dynamiclights/blockstates/{name}.json']={'variants':{'':{'model':'dynamiclights:block/'+name}}}
    docs[f'assets/dynamiclights/models/block/{name}.json']={'textures':{'particle':particle},'elements':[]}
docs['assets/dynamiclights/lang/zh_cn.json']={'block.dynamiclights.lit_air':'发光空气','block.dynamiclights.lit_water':'发光水'}
def parse(raw):
    return {k.strip():v.strip() for line in raw.decode('utf-8-sig').splitlines() if '=' in line and not line.lstrip().startswith('#') for k,v in [line.split('=',1)]}
def signature(v):
    return sorted(re.findall(r'%(?:[0-9]+\$)?[a-zA-Z]|%%',v))
with zipfile.ZipFile(args.mods/'forestry-1.16.5-6.0.14.jar') as z:
    docs['assets/forestry/models/item/sapling_ge.json']=json.loads(z.read('assets/forestry/models/item/sapling.json'))
    # 林业没有单独的椰子贴图，直接引用已装的潘马斯树木模组。本包不复制这张贴图。
    docs['assets/forestry/models/item/fruit_coconut.json']={'parent':'minecraft:item/generated','textures':{'layer0':'pamhc2trees:item/coconutitem'}}
    # 林业中文由同一套脚本同时供给手册插件和资源包，避免旧资源包覆盖新版占位符。
    import sys
    sys.path.insert(0,str(Path(__file__).resolve().parents[2]/'sh/ports'))
    from forestry_locale import generate_locale
    result=generate_locale(Path(z.filename),{},lambda a:a)
    result.update({'block.forestry.sapling_ge':'树苗','item.forestry.sapling_ge':'树苗','item.forestry.fruit_coconut':'椰子','for.trees.grammar.sapling.type':'树苗'})
    docs['assets/forestry/lang/zh_cn.json']=result
    print('林业译名',len(result))
with zipfile.ZipFile(args.mods/'corail_recycler-1.16.5-5.2.1.jar') as z:
    en=json.loads(z.read('assets/corail_recycler/lang/en_us.json'))
    translations=[
        '1.2.0','回收站','回收手册','右键查看配方','钻石碎片','下界合金粒','钢制圆盘','钻石圆盘','下界合金圆盘','回收站需要圆盘才能运行',
        '已添加配方','添加配方失败','导出成功','导出失败','已移除配方','移除配方失败','找到 %d 条配方','回收手册','无效的模组 ID',
        '所有配方均已存在或无效','已为模组 %2$s 添加 %1$d 条配方','回收','全部取出','自动','发现配方','移除',
        '允许自动化','发现配方按钮无需二级权限','仅使用配置目录下 user_defined_recipes 文件中的自定义回收配方',
        '允许消耗书本提取物品附魔','允许消耗书本拆分附魔书的附魔','回收时损失一半材料的概率','启用回收站音效','回收一件物品所需时间',
        '闲置一段时间后停止自动回收','回收站','了解回收站的基本功能','循环利用','合成一台回收站','不可或缺的圆盘','合成一张钻石圆盘',
        '初次回收','回收站运转正常！','琳琅满目的配方','打开回收手册']
    assert len(en)==len(translations)
    assert list(en)[20]=='corail_recycler.message.discover_mod.success'
    docs['assets/corail_recycler/lang/zh_cn.json']=dict(zip(en,translations))
    print('回收站译名',len(translations))
balls={'itemGroup.bouncingballs':'弹跳球','bouncingballs.hovertext.dynamite.warning':'警告！此弹跳球会产生爆炸','bouncingballs.hovertext.prismarine':'在水中能弹得更高','bouncingballs.hovertext.fireresistant':'弹跳时免疫火焰伤害'}
ids='white orange magenta lightblue yellow lime pink gray lightgray cyan purple blue brown green red black egg snow dynamite slime clay redstone glowstone gold iron diamond prismarine ender obsidian quartz emerald netherite netherstar'.split()
names='白色 橙色 品红色 淡蓝色 黄色 黄绿色 粉红色 灰色 淡灰色 青色 紫色 蓝色 棕色 绿色 红色 黑色 鸡蛋 雪 炸弹 史莱姆 黏土 红石 萤石 金质 铁质 钻石 海晶石 末影 黑曜石 石英 绿宝石 下界合金 下界之星'.split()
assert len(ids)==len(names)==33
balls.update({'item.bouncingballs.'+k:v+'弹跳球' for k,v in zip(ids,names)})
docs['assets/bouncingballs/lang/zh_cn.json']=balls
docs['assets/bouncingballs_api/lang/zh_cn.json']={'bouncingballs_api.hovertext.water_floating':'浮在水面','bouncingballs_api.hovertext.lava_floating':'浮在熔岩表面','bouncingballs_api.hovertext.consumes':'消耗'}
wands={}
for tier,title in [('basic','基础建筑杖'),('advanced','高级建筑杖')]:
    key='item.similsaxtranstructors.transtructor_'+tier
    wands[key]=title
    wands[key+'.tooltip']='沿任意方向延伸相同的方块'
docs['assets/similsaxtranstructors/lang/zh_cn.json']=wands
# 匠魂手册含六个用 .lang 保存的章节索引和两份结构数据，原样放入材质包。
third=Path(__file__).resolve().parent/'zh16/tconstruct.zip'
assert hashlib.sha256(third.read_bytes()).hexdigest()=='cf2602741aa18d4ebec051a634b7d82d44e562c3141625fba1204c3fea4e9128'
with zipfile.ZipFile(third) as z:
    assert len(z.namelist())==395
    extras={k:z.read(k) for k in z.namelist()}
with zipfile.ZipFile(next(args.mods.glob('TConstruct-*.jar'))) as z:
    for k in extras:assert k.replace('zh_cn','en_us') in z.namelist(),k
    base=json.loads(z.read('assets/tconstruct/lang/en_us.json'))
    trans=json.loads(extras['assets/tconstruct/lang/zh_cn.json'])
    def slots(s):return sorted((int(idx or i+1),typ) for i,(idx,typ) in enumerate(re.findall(r'%(?:([0-9]+)\$)?([sdif])',s)))
    assert set(base)==set(trans) and all(slots(base[k])==slots(trans[k])for k in base)
# 本地修正百分号转义，避免按格式串渲染时无法显示数值。
trans['material.tconstruct.vine.encyclopedia']=trans['material.tconstruct.vine.encyclopedia'].replace('75%的','75%%的')
extras['assets/tconstruct/lang/zh_cn.json']=json.dumps(trans,ensure_ascii=False,indent=2).encode('utf8')
extras['CFPA-Minecraft-Mod-Language-Package.txt']=Path(__file__).with_name('zh16').joinpath('CFPA.txt').read_bytes()
# 只补入本机英文语言表中存在的键，优先保留作者已附带的中文。
langdir=Path(__file__).with_name('zh16')
credit=json.loads((langdir/'cfpa-extra-credit.json').read_text(encoding='utf8'))
cfpa=json.loads((langdir/'cfpa-extra.json').read_text(encoding='utf8'))
local=json.loads((langdir/'local.json').read_text(encoding='utf8'))
assert set(credit)==set(cfpa)
notes=['整合包附加简体中文资源','以下译文取自 CFPAOrg 与 Minecraft-Mod-Language-Package 贡献者。','按已安装版本筛选语言键，合并入对应的 zh_cn.json。下列部分遵循 CC BY-NC-SA 4.0。','https://creativecommons.org/licenses/by-nc-sa/4.0/','其余译名由本次本地适配补充。其他资源归原作者所有。']
for mod,table in cfpa.items():
    assert len(table)==credit[mod]['补入']
    notes.extend(['',mod+'　'+str(len(table))+' 条',credit[mod]['源'],'原件 SHA-256 '+credit[mod]['原件SHA256']])
extras['CFPA-1.16-Translations.txt']=('\n'.join(notes)+'\n').encode('utf8')
for group in (cfpa,local):
    for mod,table in group.items():
        dest=docs.setdefault('assets/'+mod+'/lang/zh_cn.json',{})
        assert not set(dest).intersection(table),mod
        dest.update(table)
bees=docs['assets/forestry/lang/zh_cn.json']
for mode in ('hard','hardcore','insane'):
    key='for.beemode.'+mode+'.desc'
    bees[key]=re.sub(r'(?<!%)%(?!%)','%%',bees[key])
docs['assets/cookingforblockheads/lang/zh_cn.json']['waila.cookingforblockheads:toast_progress']='烘烤中（%s %%）'
print('附加中文',sum(len(a)for a in cfpa.values()),'本地补译',sum(len(a)for a in local.values()))
out=args.out/'Jurassic-Fixes-1.16.5.zip'
with zipfile.ZipFile(out,'w') as z:
    for path,b in sorted(extras.items()):z.writestr(zipfile.ZipInfo(path,(2026,12,19,0,0,0)),b,compress_type=zipfile.ZIP_DEFLATED)
    for path,val in sorted(docs.items()):
        info=zipfile.ZipInfo(path,(2026,12,18,0,0,0))
        z.writestr(info,json.dumps(val,ensure_ascii=False,indent=2).encode('utf-8'),compress_type=zipfile.ZIP_DEFLATED)
with zipfile.ZipFile(out) as z:
    assert z.testzip() is None
    for n in z.namelist():
        if n.endswith(('.json','.mcmeta')):json.loads(z.read(n))
print(out,hashlib.sha256(out.read_bytes()).hexdigest())
