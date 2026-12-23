"""保留六个官方模组，离线生成整合包的工具操作兼容层。"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
import zipfile

root=Path(__file__).resolve().parent
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--original',required=True,type=Path)
parser.add_argument('--official',required=True,type=Path)
parser.add_argument('--classpath',required=True,type=Path)
parser.add_argument('--out',type=Path,default=root/'mods')
parser.add_argument('--configs',type=Path,default=root/'staging/config')
parser.add_argument('--javac',default='javac')
args=parser.parse_args()
files={}
config=args.official.parent/'config'
original=args.original.parent/'config'
if args.configs.resolve() in [config.resolve(),original.resolve()] or args.out.resolve() in [args.official.resolve(),args.original.resolve()]:
    parser.error("请使用独立暂存目录")
args.configs.mkdir(parents=True,exist_ok=True)
args.out.mkdir(parents=True,exist_ok=True)

def check(path,entry):
    with zipfile.ZipFile(path) as jar:
        if entry not in jar.namelist():
            parser.error("找不到预期类 "+str(path)+" "+entry)
    return str(path)

for file,entry in [('Just-Enough-Items-Mod-1.10.2.jar','mezz/jei/JustEnoughItems.class'),
        ('WTS-1.0.0.jar','net/gegy1000/wts/WhatsThatSlot.class'),
        ('Prefab-Mod-1.10.2.jar','com/wuest/prefab/Prefab.class')]:
    check(args.original/file,entry)
libs=[check(args.official/name,entry) for name,entry in [
    ('baubles-1.8.7.1-1.16.5.jar','lazy/baubles/api/BaublesAPI.class'),
    ('MineMenu-1.16.4-1.8.7.jar','dmillerw/menu/gui/menu/ClickActionScreen.class'),
    ('jei-1.16.5-7.8.1.1018.jar','mezz/jei/search/ElementPrefixParser.class'),
    ('prefab-1.6.5.17.jar','com/wuest/prefab/structures/items/ItemStartHouse.class'),
    ('whats-that-slot-forge-1.2.2+1.16.5.jar','dev/gegy/whats_that_slot/query/SlotQuery.class')]]
old_jei=(original/'JEI/jei.cfg').read_text(encoding='utf-8-sig')
old_prefab=(original/'prefab.cfg').read_text(encoding='utf-8-sig')
if not re.search(r'B:prefixRequiredForCreativeTabSearch=true',old_jei) or not re.search(r'I:"Maximum Starting House Size"=16',old_prefab):
    parser.error("旧包的配置已改变，请复核旧版初始房尺寸与创意标签搜索")
# 其余 JEI 配置和用户自定义值按原样保留。
path=config/'jei-client.toml'
toml=path.read_text(encoding='utf-8-sig') if path.is_file() else '[search]\n'
key='CreativeTabSearchMode'
if not re.search(r'(?m)^[ \t]*'+key+r'\s*=',toml):
    if not re.search(r'(?m)^\[search\]',toml):
        toml+='\n[search]\n'
    toml=re.sub(r'(?m)^\[search\]', '[search]\n\t'+key+' = "REQUIRE_PREFIX"',toml,count=1)
else:
    toml=re.sub(r'(?m)^([ \t]*'+key+r'\s*=\s*)"DISABLED"',r'\1"REQUIRE_PREFIX"',toml,count=1)
(args.configs/'jei-client.toml').write_bytes(toml.encode('utf-8'))

def encode(data):
    return (json.dumps(data,ensure_ascii=False,indent=2)+'\n').encode('utf-8')

meta='''modLoader="javafml"
loaderVersion="[36,)"
license="本地整合包适配"
[[mods]]
modId="jurassicutilities"
version="1.0.0"
displayName="经典工具操作"
description="使用原作者正式版补回自定义房屋、槽位快捷查询、创意标签搜索，修复轮盘编辑和玩家重生时的饰品栏崩溃。"
'''
for mod,side in [('prefab','BOTH'),('jei','CLIENT'),('whats_that_slot','CLIENT'),('minemenu','CLIENT'),('baubles','CLIENT'),('baublesinterface','CLIENT')]:
    meta+='''[[dependencies.jurassicutilities]]
modId="'''+mod+'''"
mandatory=true
versionRange="[0,)"
ordering="AFTER"
side="'''+side+'''"
'''
files['META-INF/mods.toml']=meta.encode()
files['pack.mcmeta']=encode({'pack':{'pack_format':6,'description':'经典工具操作'}})
files['META-INF/MANIFEST.MF']=b'Manifest-Version: 1.0\r\nMixinConfigs: jurassicutilities.mixins.json\r\n\r\n'
files['jurassicutilities.mixins.json']=encode({'required':True,'minVersion':'0.8','package':'jurassic.utilities.wheel',
    'compatibilityLevel':'JAVA_8','client':['WheelText','WheelActions','WheelEntry','WheelFile','BaublesOverlay'],'injectors':{'defaultRequire':1}})
wheel={
    "Delete": "删除",
    "Action": "设置动作",
    "Command": "命令",
    "Keybind": "按键",
    "Enter a title, then configure using the options below": "输入标题，再选择图标和动作",
    "Modifying Menu Item #": "编辑轮盘项 #",
    "Clipboard": "复制到剪贴板",
    "Send": "发送",
    "Select a key": "选择按键",
    "Toggle": "切换开关",
    "Press": "按一次",
    "Item: ": "物品　",
    "Select a Slot": "选择物品栏位置",
    "Enter a command": "输入命令",
    "Pick an item": "选择物品",
    "Enter a category": "输入分类名称",
    "Click Action: Command": "点击时执行命令",
    "Click Action: KeyBinding": "点击时触发按键",
    "Click Action: Use Item": "点击时使用物品",
    "Click Action: Category": "点击时打开分类",
    "Select an Icon:": "选择图标",
    "Pick an Item:": "选择物品",
    "Select a Key:": "选择按键",
    "Use Item": "使用物品",
    "Category": "分类"
}
titles={
    'minemenu.radialMenu.title':('轮盘菜单','Radial Menu'),
    'minemenu.actionScreen.title':('轮盘动作','Menu Action'),
    'minemenu.itemScreen.title':('轮盘项','Menu Item'),
    'minemenu.iconScreen.title':('选择图标','Pick Icon'),
    'minemenu.keyScreen.title':('选择按键','Pick Key'),
    'minemenu.action.command':('命令','Command'),
    'minemenu.action.category':('分类','Category'),
    'minemenu.menuItem.title':('标题','Title'),
    'minemenu.pickIcon.search':('搜索物品，输入 .inv 查看背包','Search items or enter .inv to show inventory'),
    'Command copied to clipboard':('命令已复制到剪贴板','Command copied to clipboard')
}
for locale,label in [('zh_cn','查看槽位可用品'),('en_us','Check Slot')]:
    lang={'key.jurassicutilities.slot':label}
    lang.update({'jurassicutilities.wheel.'+k:(v if locale=='zh_cn' else k) for k,v in wheel.items()})
    lang.update({k:v[0 if locale=='zh_cn' else 1] for k,v in titles.items()})
    files['assets/jurassicutilities/lang/'+locale+'.json']=encode(lang)
with tempfile.TemporaryDirectory(dir=root) as tmp:
    cp=os.pathsep.join([*libs,args.classpath.read_text(encoding='utf-8-sig').strip()])
    subprocess.run([args.javac,'-encoding','UTF-8','-proc:none','-source','8','-target','8','-Xlint:-options',
            '-classpath',cp,'-d',tmp,*map(str,sorted((root/'src').glob('*.java')))],check=True)
    for file in Path(tmp).rglob('*.class'):
        files[file.relative_to(tmp).as_posix()]=file.read_bytes()
target=args.out/'Jurassic-Utilities-1.16.5-1.0.0.jar'
with zipfile.ZipFile(target,'w') as out:
    for name,value in sorted(files.items()):
        out.writestr(zipfile.ZipInfo(name,(2020,1,1,0,0,0)),value,compress_type=zipfile.ZIP_DEFLATED,compresslevel=9)
print(target.name,hashlib.sha256(target.read_bytes()).hexdigest())
