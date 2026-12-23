"""在 Forge 1.16.5 SRG 类路径上构建。只从原整合包本地读取用户已有的贴图。"""
from pathlib import Path
import argparse, json, hashlib, subprocess, tempfile, zipfile, os, runpy
BASE=Path(__file__).resolve().parent
p=argparse.ArgumentParser()
p.add_argument("--classpath",type=Path,default=BASE.parent.parent/"compilecp.txt",help="包含 SRG 客户端、Forge client/universal 及库的类路径文件")
p.add_argument("--original",type=Path,required=True,help="原整合包的 .minecraft/mods 目录")
p.add_argument("--out",type=Path,default=BASE.parent/"mods")
p.add_argument("--javac",default="javac")
p.add_argument("--only",nargs="+",help="指定要重建的目录名，默认全部")
opts=p.parse_args()
opts.out.mkdir(parents=True,exist_ok=True)
cp=opts.classpath.read_text(encoding="utf-8-sig").strip()
def build(folder,modid,title,description,items,lang,recipes,extra=None,authors="",binary=None):
    if opts.only and folder not in opts.only:return
    src=sorted((BASE/'src'/'jurassic'/folder).glob('*.java'))
    if not src:return
    data=dict(binary or {})
    diet=runpy.run_path(str(BASE/'src/jurassic/diet/pack.py')) if folder=='diet' else None
    with tempfile.TemporaryDirectory(dir=BASE.parent) as tmp:
        subprocess.run([opts.javac,"-encoding","UTF-8","-proc:none","-source","8","-target","8","-Xlint:-options","-classpath",cp,"-d",tmp,*(diet['api'](BASE) if diet else []),*map(str,src)],check=True)
        for f in Path(tmp).rglob("*.class"):
            if diet and 'squeek' in f.relative_to(tmp).parts:continue
            data[f.relative_to(tmp).as_posix()]=f.read_bytes()
    data["META-INF/mods.toml"]=f'''modLoader="javafml"
loaderVersion="[36,37)"
license="Personal compatibility build - see README"
[[mods]]
modId="{modid}"
version="1.0.0"
displayName="{title}"
authors="Jurassic 本地移植"
credits="{authors}"
description="""{description}"""
[[dependencies.{modid}]]
modId="forge"
mandatory=true
versionRange="[36.2.0,37)"
ordering="NONE"
side="BOTH"
[[dependencies.{modid}]]
modId="minecraft"
mandatory=true
versionRange="[1.16.5]"
ordering="NONE"
side="BOTH"
'''.encode()
    def js(name,obj):
        data[name]=json.dumps(obj,ensure_ascii=False,separators=(',',':')).encode('utf8')
    js("pack.mcmeta",{"pack":{"pack_format":6,"description":title}})
    for k,(orig,texture,zh,en,parent) in items.items():
        with zipfile.ZipFile(opts.original/orig) as z:
            data[f"assets/{modid}/textures/item/{k}.png"]=z.read(texture)
        js(f"assets/{modid}/models/item/{k}.json",{"parent":"minecraft:item/"+parent,"textures":{"layer0":modid+":item/"+k}})
        lang["item."+modid+"."+k]=(zh,en)
    for i,locale in enumerate(["zh_cn","en_us"]):
        js(f"assets/{modid}/lang/{locale}.json",{k:v[i] for k,v in lang.items()})
    for k,(pattern,materials,count) in recipes.items():
        material=lambda x:{"tag":x[1:]} if x.startswith('#') else {"item":"minecraft:"+x}
        recipe={"result":{"item":modid+":"+k,"count":count}}
        if pattern:recipe.update(type="minecraft:crafting_shaped",pattern=pattern,key={a:material(b) for a,b in materials.items()})
        else:recipe.update(type="minecraft:crafting_shapeless",ingredients=[material(x) for x in materials])
        js(f"data/{modid}/recipes/{k}.json",recipe)
    for name,value in (extra or {}).items():js(name,value)
    if diet:diet['pack'](data,opts.original)
    out=opts.out/(({"godweapons":"jurassic_gods","vc":"jurassic_flight","minecreed":"jurassic_creed"}.get(modid,modid))+"-1.16.5-1.0.0.jar")
    with zipfile.ZipFile(out,"w") as z:
        for name,blob in sorted(data.items()):
            zi=zipfile.ZipInfo(name,(2026,12,18,0,0,0))
            z.writestr(zi,blob,compress_type=zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(out) as z:
        assert z.testzip()==None
        for n in z.namelist():
            if n.endswith('.json'): json.loads(z.read(n))
            if n.endswith('.class'):assert int.from_bytes(z.read(n)[6:8],'big')==52
    print(out.name,len(data),hashlib.sha256(out.read_bytes()).hexdigest())
field_assets={}
if not opts.only or "field" in opts.only:
    with zipfile.ZipFile(opts.original/'torcharrows-1.10.2-1.jar') as archive:
        texture='textures/entity/projectiles/torch_arrow.png'
        field_assets['assets/jurassic_field/'+texture]=archive.read('assets/torcharrowsmod/'+texture)
build("field","jurassic_field","Jurassic · 野外工具","收割镰刀、火把箭与连锁采矿。本地兼容版。",
    {"harvest_scythe":("Harvester-Scythe-Mod-1.10.2.jar","assets/harvestscythe/textures/items/harvestScythe.png","收割镰刀","Harvesting Scythe","handheld"),
     "torch_arrow":("torcharrows-1.10.2-1.jar","assets/torcharrowsmod/textures/items/torch_arrow.png","火把箭","Torch Arrow","generated")},
    {"jurassic_field.scythe.tip":("右键收获并补种 3×3 范围内的成熟作物","Right-click to harvest and replant mature crops in a 3x3 area"),
     "jurassic_field.scythe.other":("可收割可可、甜浆果、下界疣和成熟的瓜茎","Also harvests cocoa, sweet berries, nether wart and mature stems"),
     "entity.jurassic_field.torch_arrow":("火把箭","Torch Arrow"),
     "jurassic_field.torch.tip":("用弓发射，命中地面或墙面放置火把","Shoot at the ground or a wall to place a torch"),
     "key.jurassic_field.vein":("连锁采矿（按住）","Vein mining (hold)")},
    {"harvest_scythe":([" i ","  i","si "],{"i":"iron_ingot","s":"iron_sword"},1),
     "torch_arrow":(["c","s","f"],{"c":"#minecraft:coals","s":"stick","f":"feather"},4)},
    {"data/minecraft/tags/items/arrows.json":{"replace":False,"values":["jurassic_field:torch_arrow"]}},
    authors="JorVa / ToroCraft / Portablejim",binary=field_assets)
def dietitem(texture,zh,en):
    return ("The-Spice-Of-Life-Mod-1.10.2.jar","assets/spiceoflife/textures/items/"+texture+".png",zh,en,"generated")
build("diet","jurassic_diet","Jurassic · 饮食多样性","沿用整合包的食物递减公式、食物日记与午餐容器。本地兼容版。",
    {"food_journal":dietitem("bookfoodjournal","食物日记","Food Journal"),
     "lunch_bag":dietitem("lunchbag","午餐袋","Lunch Bag"),
     "lunch_box":dietitem("lunchbox","午餐盒","Lunch Box")},
    {"jurassic_diet.recent":("最近 12 餐吃过 %s 次 · 营养 %s%% · 恢复 %s 点饥饿值","%s of last 12 meals · %s%% nutrition · %s hunger"),
     "jurassic_diet.change":("已吃腻，请换种食物。","Try a different food."),
     "jurassic_diet.journal":("累计 %s 餐，最近食物（新到旧）","%s meals, newest first"),
     "jurassic_diet.storage":("%s · 前 %s 格可用，每格 2 份","%s · First %s slots, 2 per slot"),
     "jurassic_diet.open":("已打开 · %s 格 · 右键进食，跳跃可能洒落","Open · %s slots · Right-click to eat, jumping can spill food"),
     "jurassic_diet.closed":("已合上 · %s 格 · 右键存取食物","Closed · %s slots · Right-click to manage food"),
     "jurassic_diet.help":("潜行右键切换开合","Sneak and right-click to toggle"),
     "jurassic_diet.contains":("  %s × %s","  %s × %s")},
    {"food_journal":(None,["wheat","paper"],1),
     "lunch_bag":(["p p"," p "],{"p":"paper"},1),
     "lunch_box":(["i i"," i "],{"i":"heavy_weighted_pressure_plate"},1)},
    authors="squeek502")
import itertools
parts={"w":"#minecraft:planks","s":"cobblestone","i":"iron_ingot","g":"gold_ingot","d":"diamond","S":"stick"}
zh={"w":"木","s":"石","i":"铁","g":"金","d":"钻"}
items={};recipes={};extra={}
for n in (2,3):
    for combo in itertools.product('wsigd',repeat=n):
        if len(set(combo))==1:continue
        code=''.join(combo)
        patterns={"sword":[code[1],code[0],"S"]} if n==2 else {"axe":[code[1:],code[0]+"S"," S"],"pickaxe":[code," S "," S "]}
        for shape,pattern in patterns.items():
            name=code+'_'+shape
            label=''.join(zh[x] for x in code)+'拼接'+{"sword":"剑","axe":"斧","pickaxe":"镐"}[shape]
            items[name]=("Frankenstein-Items-Mod-1.10.2.jar","assets/frankenitems/textures/items/"+name+".png",label,code.upper()+" "+shape.title(),"handheld")
            keys={k:parts[k] for k in sorted(set(code+"S"))}
            if shape!="pickaxe":recipes[name]=(pattern,keys,1)
            else:
                extra['data/jurassic_tools/recipes/'+name+'.json']={
                    'type':'jurassic_tools:ordered_pickaxe','pattern':pattern,
                    'key':{k:{"tag":v[1:]} if v.startswith("#") else {"item":"minecraft:"+v} for k,v in keys.items()},
                    'result':{'item':'jurassic_tools:'+name}}
assert len(items)==260 and len(recipes)==140 and len(extra)==120
for shape in ('pickaxe','axe','sword'):
    extra[f'data/forge/tags/items/tools/{shape}s.json']={'replace':False,'values':['jurassic_tools:'+n for n in items if n.endswith('_'+shape)]}
build("tools","jurassic_tools","Jurassic · 拼接工具","五种材料按不同顺序组成 260 件混合工具。本地兼容版。",
      items,{"itemGroup.jurassic_tools":("拼接工具","Mixed Tools")},recipes,extra,authors="ShirtAndTieler / bowtieler")

def ribbons():
    import struct
    original="TwinTails-Mod-1.10.2.jar"
    items={};recipes={};extra={};binary={}
    colors={"white":"白","red":"红","blue":"蓝","yellow":"黄","cyan":"青","pink":"粉","black":"黑","brown":"棕"}
    with zipfile.ZipFile(opts.original/original) as z:
        for color,cn in colors.items():
            k="hairband_"+color
            items[k]=(original,"assets/twintails/textures/items/"+k+".png",cn+"色双马尾发圈",color.title()+" Hairband","generated")
            recipes[k]=([" w ","wsw"," w "],{"w":color+"_wool","s":"#forge:slimeballs"},1)
            extra["data/jurassic_ribbons/recipes/dye_"+color+".json"]={"type":"minecraft:crafting_shapeless",
                "ingredients":[{"tag":"jurassic_ribbons:hairbands"},{"tag":"forge:dyes/"+color}],"result":{"item":"jurassic_ribbons:"+k}}
            binary["assets/jurassic_ribbons/textures/models/twintails_"+color+".png"]=z.read("assets/twintails/textures/models/twintails_"+color+".png")
            # 旧 OBJ 以正上方为 Y 轴，原渲染先后绕 Y 和 X 各转 180 度，V 轴反向。
            vectors={"v":[],"vt":[],"vn":[]}; vertices=[]
            for row in z.read("assets/twintails/models/twintails_"+color+".obj").decode().splitlines():
                fields=row.split()
                if not fields:continue
                key=fields[0]
                if key in vectors:vectors[key].append(tuple(map(float,fields[1:])))
                if key=="f":
                    indices=fields[1:]
                    if len(indices)==3:indices.append(indices[-1])
                    assert len(indices)==4
                    for coord in indices:
                        i,t,n=(int(j)-1 for j in coord.split('/'))
                        x,y,zz=vectors["v"][i];u,v=vectors["vt"][t][:2];nx,ny,nz=vectors["vn"][n]
                        vertices.append(struct.pack(">8f",-x,-y,zz,u,1-v,-nx,-ny,nz))
            assert len(vertices)%4==0 and len(vertices)>0
            binary["jurassic/ribbons/"+color+".mesh"]=struct.pack(">i",len(vertices))+b"".join(vertices)
    extra["data/jurassic_ribbons/tags/items/hairbands.json"]={"replace":False,"values":["jurassic_ribbons:"+k for k in items]}
    build("ribbons","jurassic_ribbons","Jurassic · 双马尾发圈","八种发圈、换色合成和可选增益。本地兼容版。",
          items,{"jurassic_ribbons.red":("可选增益为速度 II、跳跃提升 II","Optional effects: Speed II and Jump Boost II"),
                 "jurassic_ribbons.blue":("可选增益为水下呼吸 II、力量 II","Optional effects: Water Breathing II and Strength II"),
                 "jurassic_ribbons.yellow":("可选增益为抗性提升 II、抗火 II","Optional effects: Resistance II and Fire Resistance II"),
                 "jurassic_ribbons.hint":("在模组配置中开启，联机由服务器决定","Enable in mod settings. The server controls multiplayer effects.")},
          recipes,extra,authors="Hea3veN",binary=binary)
if not opts.only or "ribbons" in opts.only:ribbons()

def gods():
    original='Gods-Weapons-Mod-1.10.2.jar'
    items={};binary={};extra={}
    zh='风之精华 光之精华 暗之精华 火之精华 防御精华 力量精华 速度精华 水之精华 指环 风之戒 光之戒 暗之戒 火之戒 防御之戒 力量之戒 速度之戒 水之戒 灵魂 冰之魂 金之魂 绿宝石之魂 火之魂 水晶 钻石水晶 绿宝石水晶 黄金水晶 金魂水晶 寒冰水晶 灵魂水晶 冰霜水晶 恶魔水晶 北风神之剑 风暴之锤 钻石锤 誓约之剑 亡灵克星之剑 冥王之剑 恶魔之剑 阿波罗之弓 风暴锤头 钻石锤头 誓约剑刃 冥王剑刃 钻石锤柄 战神胸甲 强化铁胸甲 强化铁靴 赫尔墨斯飞靴 单只强化铁靴 单只赫尔墨斯飞靴 黑曜石棒 烈焰棒芯 暗钢 诅咒钢 神圣黄金 绿宝石弦 黄金羽毛 众神武器配方书'.split()
    with zipfile.ZipFile(opts.original/original) as z:
        en={k[5:-5]:v for line in z.read('assets/godweapons/lang/en_US.lang').decode().splitlines() if line.startswith('item.') for k,v in [line.split('=',1)]}
        assert len(zh)==len(en)==58
        for label,(k,v) in zip(zh,en.items()):
            items[k]=(original,'assets/godweapons/textures/items/'+k+'.png',label,v,'handheld' if k.endswith(('_sword','_hammer')) else 'generated')
        for path in z.namelist():
            if path.endswith('.png') and ('/gui/book/' in path or '/models/armor/' in path):
                binary[path]=z.read(path)
            if '/models/item/apollo_bow' in path and path.endswith('.json'):
                bow=json.loads(z.read(path).decode().replace('godweapons:items/','godweapons:item/'))
                # 1.16 的 pulling 只有 0 和 1，三段动画由 pull 的拉弦进度区分。
                for stage in bow.get('overrides',[]):
                    stage['predicate']['pulling']=1
                extra[path]=bow
            if '/items/apollo_bow_pulling_' in path and path.endswith('.png'):
                binary[path.replace('/items/','/item/')]=z.read(path)
        binary['assets/godweapons/textures/block/dark_steel_ore.png']=z.read('assets/godweapons/textures/blocks/dark_steel_ore.png')
    extra['assets/godweapons/blockstates/dark_steel_ore.json']={'variants':{'':{'model':'godweapons:block/dark_steel_ore'}}}
    extra['assets/godweapons/models/block/dark_steel_ore.json']={'parent':'minecraft:block/cube_all','textures':{'all':'godweapons:block/dark_steel_ore'}}
    extra['assets/godweapons/models/item/dark_steel_ore.json']={'parent':'godweapons:block/dark_steel_ore'}
    for t in ('items','blocks'):
        extra[f'data/forge/tags/{t}/ores.json']={'replace':False,'values':['godweapons:dark_steel_ore']}
        extra[f'data/forge/tags/{t}/ores/dark_steel.json']={'replace':False,'values':['godweapons:dark_steel_ore']}
    extra['data/forge/tags/items/ingots/dark_steel.json']={'replace':False,'values':['godweapons:dark_steel']}
    extra['data/godweapons/loot_tables/blocks/dark_steel_ore.json']={'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'godweapons:dark_steel_ore'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]}
    recipes=json.loads((BASE/'gods.json').read_text(encoding='utf8'))
    assert set(recipes)-{'r_iron_boots_pair'}==set(items)
    for name,recipe in recipes.items():extra[f'data/godweapons/recipes/{name}.json']=recipe
    tips={
        'air_ring':('副手 · 跳跃提升 V','Off hand · Jump Boost V'),
        'light_ring':('副手 · 夜视 X','Off hand · Night Vision X'),
        'dark_ring':('副手 · 隐身 X','Off hand · Invisibility X'),
        'fire_ring':('副手 · 抗火 X','Off hand · Fire Resistance X'),
        'defense_ring':('副手 · 抗性提升 V','Off hand · Resistance V'),
        'power_ring':('副手 · 力量 V','Off hand · Strength V'),
        'speed_ring':('副手 · 速度 X','Off hand · Speed X'),
        'water_ring':('副手 · 水下呼吸 X','Off hand · Water Breathing X'),
        'ares':('穿戴 · 力量 V、抗火 V、抗性提升 II','Worn · Strength V, Fire Resistance V and Resistance II'),
        'hermes':('穿戴 · 速度 XX','Worn · Speed XX'),
        'storm_hammer':('主手 · 抗性 II、跳跃与速度 V。瞄准方块右键召雷。','Main hand · Resistance II, Jump Boost and Speed V. Right-click a block to call lightning.'),
        'oath_sword':('主手 · 缓慢 V','Main hand · Slowness V'),
        'hades_sword':('主手 · 抗火、跳跃提升、速度 V','Main hand · Fire Resistance, Jump Boost and Speed V'),
        'boreas_sword':('主手 · 夜视、速度、跳跃、水下呼吸 III，凝结脚下的水和熔岩。','Main hand · Night Vision, Speed, Jump Boost and Water Breathing III. Freezes water and lava below you.')}
    build("gods","godweapons","Jurassic · 众神武器","基于 NuclearHexagon 的 4.5 版移植，保留原注册名。本地兼容版。",
          items,{"block.godweapons.dark_steel_ore":("暗钢矿石","Dark Steel Ore"),"itemGroup.godweapons":("众神武器","Gods' Weapons"),
          **{'godweapons.tip.'+name:pair for name,pair in tips.items()}},{},extra,authors="NuclearHexagon",binary=binary)
if not opts.only or "gods" in opts.only:gods()

def flight():
    original="ViesCraft-0.2.9b-mc1.10.2.jar"
    names={"airship_balloon":("飞艇气囊","Airship Balloon"),"airship_engine":("飞艇引擎","Airship Engine"),
           "airship_ignition":("飞艇点火器","Airship Ignition"),"item_viesdenburg":("维斯登堡飞艇","Viesdenburg")}
    items={k:(original,"assets/vc/textures/items/"+k+".png",zh,en,"generated") for k,(zh,en) in names.items()}
    recipes={"airship_balloon":(["RLR","L#L","RLR"],{"L":"leather","R":"rabbit_hide","#":"string"},1),
             "airship_engine":(["IBI","P#P","IBI"],{"P":"piston","I":"iron_ingot","B":"iron_bars","#":"redstone_block"},1),
             "airship_ignition":(["IBI","D#D","IGI"],{"I":"iron_ingot","G":"gold_ingot","D":"diamond","B":"iron_bars","#":"magma_block"},1)}
    extra={'data/vc/recipes/item_viesdenburg.json':{'type':'minecraft:crafting_shaped','pattern':['LBL','E#E','LIL'],
           'key':{k:{"item":v} for k,v in {"B":"vc:airship_balloon","E":"vc:airship_engine","I":"vc:airship_ignition","L":"minecraft:lead","#":"minecraft:minecart"}.items()},
           'result':{"item":"vc:item_viesdenburg"}}}
    lang={"vc.launch":("潜行右键投出，落地展开飞艇。右键飞艇登艇。","Sneak and throw the kit. Right-click the airship to board."),
          "vc.fly":("W/S 前后，A/D 转向，空格上升，X 下降，R 货舱，潜行离艇","W/S thrust, A/D turn, Space ascend, X descend, R cargo, sneak to dismount"),
          "vc.tip.balloon":("§6加工过的皮革制成的耐用气囊。","§6Processed leather makes a durable balloon."),
          "vc.tip.engine":("§3据说燃料效率高达 200%% 的蒸汽引擎。","§3A steampunk engine said to deliver 200%% fuel efficiency!"),
          "vc.tip.ignition":("§3飞艇的心脏，点火后就能飞越区块。","§3The heart of the airship! Travel across chunks in minutes."),
          "vc.cargo":("飞艇货舱","Airship cargo"),"vc.category":("飞艇驾驶","Airship Controls"),
          "itemGroup.tabViesCraftItems":("维斯登堡飞艇","ViesCraft Items"),
          "entity.vc.enchantedebonheart":("待展开的飞艇","Airship kit"),
          "entity.vc.viesdenburg":("维斯登堡飞艇","Viesdenburg")}
    for i,pair in enumerate([("前进","Move forward"),("后退","Move back"),("左转","Turn left"),("右转","Turn right"),("上升","Ascend"),("下降","Descend"),("打开货舱","Open cargo hold")]):
        lang['vc.move'+str(i)]=pair
    for k,zh,en,desc,eng in [('create','巧手工匠','Tinkering at its finest!','合成维斯登堡飞艇','Craft an airship.'),
                            ('pilot','突破音障','Breaking the Sound Barrier!','驾驶飞艇','Pilot an airship.'),
                            ('water','迫降水面','Setting sail on the S.S. Fail!','乘坐飞艇落水','Crash an airship into water.'),
                            ('lava','葬身熔岩','Lost it all to lava!','乘坐飞艇触碰熔岩','Crash an airship into lava.')]:
        lang['vc.goal.'+k]=(zh,en)
        lang['vc.goal.'+k+'.desc']=(desc,eng)
        ident='achievements/achievement_airship_'+('airborn' if k=='pilot' else k)
        items[ident]=(original,'assets/vc/textures/items/'+ident+'.png',zh,en,'generated')
        goal={'display':{'title':{'translate':'vc.goal.'+k},'description':{'translate':'vc.goal.'+k+'.desc'},
              'icon':{'item':'vc:'+ident},'frame':'challenge' if k in ('water','lava') else 'task','show_toast':True,'announce_to_chat':False,'hidden':False},
              'criteria':{'goal':{'trigger':'minecraft:impossible'}}}
        if k=='create':
            goal['display']['background']='minecraft:textures/gui/advancements/backgrounds/stone.png'
        else:goal['parent']='vc:flight/create' if k=='pilot' else 'vc:flight/pilot'
        extra['data/vc/advancements/flight/'+k+'.json']=goal
    tex='assets/vc/textures/models/viesdenburg.png'
    tab='textures/gui/container/creative_inventory/tab_viescraft.png'
    with zipfile.ZipFile(opts.original/original) as z:
        binary={tex:z.read(tex),'assets/vc/'+tab:z.read('assets/minecraft/'+tab)}
    build("flight","vc","Jurassic · 维斯登堡飞艇","依据 ViesCraft 0.2.9b 移植，保留原物品名。本地兼容版。",
          items,lang,recipes,extra,authors="Viesis",binary=binary)
if not opts.only or "flight" in opts.only:flight()
def creed():
    original='minecreed-1.9-MC-1.10.jar'
    items={};binary={};extra={}
    zh='武器栏 护甲栏 注射器 枪管 幻影袖剑飞镖 药剂 阿泰尔之剑 普通剑 船长之剑 爱德华的双剑 法式弯刀 圣殿骑士剑 匕首 布鲁图匕首 袖剑（收起） 袖剑 袖枪 袖枪（收起） 钩刃 钩刃（收起） 幻影剑（收起） 幻影剑（袖剑） 幻影剑（发射） 飞刀 战斧 毒剂 弩 弩矢 子弹 炸弹'.split()
    for character in ['阿泰尔','艾吉奥','启示录','布鲁图','康纳','爱德华','亚诺','谢伊']:
        for piece in ['兜帽','胸甲','护腿','靴子']: zh.append(character+piece)
    with zipfile.ZipFile(opts.original/original) as z:
        en={k[5:-5]:v for line in z.read('assets/minecreed/lang/en_US.lang').decode().splitlines() if line.startswith('item.') for k,v in [line.split('=',1)]}
        assert len(zh)==len(en)==62
        for label,(k,v) in zip(zh,en.items()):
            items[k.lower()]=(original,'assets/minecreed/textures/items/'+k+'.png',label,v,'handheld' if 'sword' in k.lower() else 'generated')
        for i,suffix in enumerate('abc',1):
            name='crossbow'+suffix
            items[name]=(original,'assets/minecreed/textures/items/'+name+'.png','弩（拉弦阶段 '+str(i)+'）','Crossbow stage '+str(i),'generated')
        tab='textures/gui/container/creative_inventory/tab_assassincraft.png'
        binary['assets/minecreed/'+tab]=z.read('assets/minecraft/'+tab)
        binary['assets/minecreed/textures/block/blocktest.png']=z.read('assets/minecreed/textures/blocks/blocktest.png')
        extra['assets/minecreed/blockstates/blocktest.json']={'variants':{'':{'model':'minecreed:block/blocktest'}}}
        extra['assets/minecreed/models/block/blocktest.json']={'parent':'minecraft:block/cube_all','textures':{'all':'minecreed:block/blocktest'}}
        extra['assets/minecreed/models/item/blocktest.json']={'parent':'minecreed:block/blocktest'}
        extra['data/minecreed/loot_tables/blocks/blocktest.json']={'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'minecreed:blocktest'}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]}
        for path in z.namelist():
            if path.startswith('assets/minecreed/textures/entity/model') and path.endswith('.png'):binary[path]=z.read(path)
            if '/textures/models/armor/textures/armor/' in path and path.endswith('.png'):
                binary[path.replace('/textures/models/armor/textures/armor/','/textures/models/armor/')]=z.read(path)
            if path.startswith('assets/minecreed/models/item/') and path.endswith('.json') and not path.endswith('blocktest.json'):
                obj=json.loads(z.read(path).decode().replace('minecreed:items/','minecreed:item/').replace('builtin/generated','item/generated'))
                obj['textures']={k:v.lower() for k,v in obj['textures'].items()}
                extra[path.lower()]=obj
            if '/items/crossbow' in path and path.endswith('.png'):
                binary[path.replace('/items/','/item/')]=z.read(path)
    recipes=json.loads((BASE/'creed.json').read_text(encoding='utf8'))
    assert len(recipes)==55 and set(recipes).issubset(items)
    for name,recipe in recipes.items():extra[f'data/minecreed/recipes/{name}.json']=recipe
    projectiles={f'entity.minecreed.{k}':items[k][2:4] for k in ('mcthrowingknife','mctomahawk','mcpoison','mcmedicine','mcbolt','mcbullet','mcphantombladedarts','mcbomb')}
    build("creed","minecreed","Jurassic · 袖剑与护甲","基于 MineCreed 1.9 的武器和装备移植。本地兼容版。",
          items,{**projectiles,"block.minecreed.blocktest":("测试方块","Test Block"),
          "itemGroup.minecreed.weapontab":("袖剑与武器","MineCreed Weapons"),"itemGroup.minecreed.armortab":("刺客护甲","MineCreed Armor"),
          "minecreed.ammo":("蓄力发射 · 弹药为%s","Hold to fire · Ammo %s"),"minecreed.switch":("右键切换收放","Right-click to toggle"),
          "minecreed.throw":("右键投掷，落地后可捡回","Throw with right-click. Recover after landing."),
          "minecreed.poison":("右键投掷，命中后附加五种负面效果","Throw with right-click to inflict five effects."),
          "minecreed.medicine":("饥饿时右键恢复 20 点生命，返还空针筒并解除","Use when hungry to heal 20 HP, recover the syringe and cure"),
          "minecreed.effects":("中毒、凋零、饥饿、缓慢、虚弱","Poison, Wither, Hunger, Slowness and Weakness"),
          "minecreed.stealth":("与目标同向时可发动背刺","Strike while facing the same direction for an assassination."),
          "minecreed.mode":("潜行右键切换形态","Sneak and right-click to switch mode"),"minecreed.hook":("贴墙右键攀爬，疾跑增强跃升。近战可拉近目标。","Climb against a wall. Sprint to climb higher or hit to pull a target.")},
          {},extra,authors="castielq",binary=binary)
if not opts.only or "creed" in opts.only:creed()
