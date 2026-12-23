"""1.16.5 Forge 本地适配。JDK 8 编译，从原整合包提取个人使用的物品纹理。
示例见 README.md。无需联网。仅用于自己的游戏实例，勿将编译结果重新分发。
"""
from pathlib import Path
import os,sys,argparse,zipfile,subprocess,tempfile,json,re
base=Path(__file__).resolve().parent
parser=argparse.ArgumentParser(description=__doc__)
parser.add_argument('--old',type=Path,default=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\mods'))
parser.add_argument('--out',type=Path,default=base.parent/'mods')
parser.add_argument('--cp',type=Path,default=base/'compilecp.txt')
parser.add_argument('--javac',default=r'E:\All_Java\jdk1.8.0_261\bin\javac.exe')
prefixes={"xprings":"Rings","durabilityshow":"Durability","binocular":"Binoculars","shear":"Shaver","apple_shields":"Shields","simplycaterpillar":"Drill","drones":"Drones","cyberware":"Cyberware","applecore":"AppleCore"}
parser.add_argument('--only',nargs='+',choices=tuple(prefixes),help='仅构建列出的本地模块，默认全量打包与更新清单')
args=parser.parse_args()
def inputs():
    for path in sorted(base.glob('*.java')):
        if not args.only or any(path.stem.startswith(prefixes[key]) for key in args.only):yield path
    for key,folder in [('applecore','applecore'),('cyberware','cyberapi')]:
        if not args.only or key in args.only:yield from sorted((base/folder).glob('*.java'))
out=args.out;out.mkdir(exist_ok=True,parents=True)
cp=args.cp.read_text('utf-8-sig').strip()+os.pathsep+str(out/'*')
def dump(obj):return json.dumps(obj,ensure_ascii=False,indent=2).encode('utf-8')
patches={}
def pack(mid,cls,original,name,authors,notes):
    if args.only and mid not in args.only:return
    d={}
    jar='Jurassic-'+mid+'-1.16.5-local-1.0.0.jar'
    d['META-INF/MANIFEST.MF']=b'Manifest-Version: 1.0\r\n\r\n'
    meta=f'''modLoader="javafml"
loaderVersion="[36,37)"
license="Private compatibility build - original assets retain their respective licenses"
[[mods]]
modId="{mid}"
version="1.0.0"
displayName="{name} · Jurassic 本地移植"
authors="原作 {authors}，本地适配 Codex"
description="""{notes}"""
'''
    deps=[('forge','[36.2.0,37)'),('minecraft','[1.16.5]')]
    if mid=='xprings':deps.append(('baubles','[1.8.7,)'))
    for dep,v in deps:meta+=f'''[[dependencies.{mid}]]
modId="{dep}"
mandatory=true
versionRange="{v}"
ordering="AFTER"
side="BOTH"
'''
    d['META-INF/mods.toml']=meta.encode('utf-8')
    d['pack.mcmeta']=dump(dict(pack=dict(pack_format=6,description=name+' 1.16.5 本地兼容资源')))
    if mid=='applecore':
        classfiles=list(classes.glob('squeek/applecore/**/*.class'))
        classfiles.append(classes/'net/blay09/mods/cookingforblockheads/compat/AppleCoreAddon.class')
    elif mid=='cyberware':
        classfiles=list(classes.glob('jurassic/local/Cyberware*.class'))+list(classes.glob('flaxbeard/cyberware/api/*.class'))
    else:
        classfiles=classes.glob('jurassic/local/'+cls+'*.class')
    for f in sorted(classfiles):
        d[f.relative_to(classes).as_posix()]=f.read_bytes()
    assert ('squeek/applecore/AppleCore.class' if mid=='applecore' else 'jurassic/local/'+cls+'.class') in d
    p,=[f for f in args.old.glob('*.jar') if f.name.startswith(original)]
    assets='assets/'+mid+'/'
    with zipfile.ZipFile(p) as old:
        lang={'zh_cn':{},'en_us':{}}
        def label(k,cn,en):
            lang['zh_cn'][k]=cn
            lang['en_us'][k]=en
        def item(k,cn,en,texture=None,model=None):
            label('item.'+mid+'.'+k,cn,en)
            if texture:d[assets+'textures/item/'+k+'.png']=old.read(assets+'textures/items/'+texture+'.png')
            d[assets+'models/item/'+k+'.json']=dump(model or {'parent':'minecraft:item/generated','textures':{'layer0':mid+':item/'+k}})
        def iid(x):return x if ':' in x else mid+':'+x
        def ingredient(x):return {'tag':x[1:]} if x.startswith('#') else {'item':iid(x)}
        def recipe(k,pattern,ingredients,output=None,count=1):
            res={'item':iid(output or k),'count':count}
            if pattern:
                body={'type':'minecraft:crafting_shaped','pattern':pattern,'key':{key:ingredient(value) for key,value in ingredients.items()},'result':res}
            else:
                body={'type':'minecraft:crafting_shapeless','ingredients':[{'item':iid(i)} for i in ingredients],'result':res}
            d['data/'+mid+'/recipes/'+k+'.json']=dump(body)
        if mid=='simplycaterpillar':
            for src in old.namelist():
                if src.startswith(assets+'textures/block/') and src.endswith('.png') and not src.endswith('wood_piece.png'):
                    d[src]=old.read(src)
            parts={
                'drillheads':('钻机机头','Drill Head','面朝前进方向放置。右键装燃料，潜行空手右键启停。','Place facing the tunnel. Use to load fuel. Sneak-use empty-handed to toggle.'),
                'drillbase':('基础钻机段','Basic Drill Segment','制作其他组件，也可作连接段。','Craft modules or extend your drill.'),
                'reinforcements':('巷道加固机','Reinforcement Builder','在机头的加固页配置 16 个位置及每面的替换条件。','Set 16 samples and the four replacement rules on the lining tab.'),
                'decoration':('装饰铺设机','Decoration Placer','配置十组 3×3 图案，施工材料放在仓库上半区。','Use ten patterns and supply blocks in the top half of each bank.'),
                'collector':('物品收集器','Item Collector','将机头附近的物品送入每个仓的成品区。','Stores nearby drops in each output bank.'),
                'storage':('钻机储物仓','Drill Storage','每段新增 12 格供料和 12 格成品。','Adds 12 supply and 12 output slots.'),
                'incinerator':('焚烧器','Incinerator','在焚烧页指定 12 种要销毁的成品，带特殊数据的物品保留。','Filters up to twelve item types from output, keeping tagged stacks.')}
            for code,(cn,en,hint,help_) in parts.items():
                label('block.simplycaterpillar.'+code,cn,en);label('drill.tip.'+code,hint,help_)
                m=assets+'models/block/'+code+'.json'
                model=json.loads(old.read(m))
                model['parent']='minecraft:block/block'
                model['textures']['rod']='minecraft:block/oak_planks'
                if code=='storage':model['textures']['chest']='minecraft:block/barrel_side'
                d[m]=dump(model)
                path='simplycaterpillar:block/'+code
                d[assets+'blockstates/'+code+'.json']=dump({'variants':{'facing='+direction:{'model':path,'y':angle} for direction,angle in [('north',180),('south',0),('east',270),('west',90)]}})
                icon={'parent':path}
                if code=='drillheads':icon['display']={key:{'rotation':[12,155,0],'scale':[.3,.3,.3]} for key in ['gui','firstperson_righthand','thirdperson_righthand','firstperson_lefthand','thirdperson_lefthand','ground']}
                d[assets+'models/item/'+code+'.json']=dump(icon)
                d['data/simplycaterpillar/loot_tables/blocks/'+code+'.json']=dump({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'simplycaterpillar:'+code}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
            label('block.simplycaterpillar.drillblades','运转中的钻片','Drill blades')
            d[assets+'blockstates/drillblades.json']=dump({'variants':{'':{'model':'simplycaterpillar:block/drillblades'}}})
            d[assets+'models/block/drillblades.json']=dump({'parent':'minecraft:block/block','textures':{'particle':'minecraft:block/iron_block'},'elements':[]})
            label('drill.chain','紧贴机头后方沿直线排布，最多 16 段。','Attach behind the head in a straight line, up to 16 segments.')
            label('drill.panel','首格燃料 · 余 %s · 进 %s 格','Fuel 1 · %s left · %s m')
            label('drill.started','钻机启动，潜行空手右键停机。','Drill running. Sneak-use to stop.')
            label('drill.stopped','钻机已停止。','Drill stopped.')
            label('drill.busy','请先关闭钻机物品栏。','Close the drill inventory first.')
            label('drill.limit','到达高度或已加载区块边界，钻机已停止。','Drill stopped at build or loaded chunk boundary.')
            label('drill.fuel','燃料不足，请将燃料置于第一格。','Out of fuel. Use the first slot.')
            label('drill.blocked','前方受阻，钻机已停止。','Drill blocked and stopped.')
            recipe('drillbase',['C C','CRC','CPC'],dict(C='minecraft:cobblestone',R='minecraft:redstone',P='minecraft:iron_ingot'))
            recipe('drillheads',['PPP',' D ',' F '],dict(D='drillbase',P='minecraft:oak_planks',F='minecraft:furnace'))
            recipe('reinforcements',[' P ','PDP',' P '],dict(D='drillbase',P='minecraft:piston'))
            recipe('decoration',['PDP'],dict(D='drillbase',P='minecraft:dispenser'))
            recipe('collector',['D','H'],dict(D='drillbase',H='minecraft:hopper'))
            recipe('storage',['PDP'],dict(D='drillbase',P='minecraft:chest'))
            recipe('incinerator',['F','D','P'],dict(D='drillbase',F='minecraft:furnace',P='minecraft:lava_bucket'))
            for code,key,tag in [('drillbase','C','forge:cobblestone'),('drillheads','P','minecraft:planks'),('storage','P','forge:chests/wooden')]:
                filename='data/simplycaterpillar/recipes/'+code+'.json'
                r=json.loads(d[filename]);r['key'][key]={'tag':tag};d[filename]=dump(r)

        if mid=='drones':
            label('entity.drones.drone','无人机','Drone')
            label('block.drones.crafter','无人机工作台','Drone Crafter')
            label('key.drones.camera','切换无人机镜头','Toggle drone camera')
            for index,key in enumerate(['前进','后退','左移','右移','升高','下降','慢速']):label('key.drones.move'+str(index),'无人机'+key,'Drone '+['forward','back','left','right','up','down','slow'][index])
            label('key.categories.drones','无人机','Drones')
            label('drones.tip.drone','对方块右键部署，空手右键管理模块。','Use on a block to deploy. Empty-hand use opens modules.')
            label('drones.tip.module','需要 %s 级或更高芯片，安装到第一行的可用槽。','Requires drone tier %s. Place in an active module slot.')
            label('drones.tip.remote','右键无人机配对，潜行点机体打开控制面板，副手拿指南针可远程打开。','Use on drone to link. Use to switch. Sneak-use to recall.')
            label('drones.tip.painter','右键打开分区喷漆，副手拿染料可快速上色。','Use on drone to cycle colors.')
            label('drones.tip.screw','回收无人机及其物品。','Packs the drone and its inventory.')
            label('drones.unbound','请先与当前维度内的无人机配对。','Link a drone in this dimension first.')
            label('drones.panel','前 %s 格模块 · 电量 %s','Modules %s · Charge %s')
            label('drones.status','%s  电量 %s/%s  机体 %s/%s','%s  Battery %s/%s  Hull %s/%s')
            label('drones.ore','附近矿石  %s','Nearby ore blocks  %s')
            label('drones.scan','附近敌对生物  %s','Nearby hostiles  %s')
            for i,(cn,en) in enumerate([('悬停','Hover'),('跟随','Follow'),('手动飞行','Pilot'),('目标点','Waypoint'),('返航','Return')]):label('drones.mode.'+str(i),cn,en)
            item('drone_flyer','无人机遥控器','Drone Controller','droneFlyer')
            item('drone_screw','无人机拆装器','Drone Screw','droneScrew')
            item('drone_painter','无人机喷漆器','Drone Painter','dronePainter')
            recipe('drone_flyer',[' R ','ECE','III'],dict(R='minecraft:redstone',E='minecraft:ender_pearl',C='chip1',I='minecraft:iron_ingot'))
            recipe('drone_screw',None,['minecraft:iron_ingot','minecraft:gold_ingot','minecraft:redstone','plate1'])
            recipe('drone_painter',None,['minecraft:iron_ingot','minecraft:redstone','minecraft:red_dye','minecraft:green_dye','minecraft:blue_dye'])
            recipe('crafter',None,['minecraft:crafting_table','chip1','case1'])
            for face in ['side','top','bottom']:
                d[assets+'textures/block/crafter_'+face+'.png']=old.read(assets+'textures/blocks/crafter_'+face+'.png')
            d[assets+'blockstates/crafter.json']=dump({'variants':{'':{'model':'drones:block/crafter'}}})
            d[assets+'models/block/crafter.json']=dump({'parent':'minecraft:block/cube_bottom_top','textures':{s:'drones:block/crafter_'+s for s in ['side','top','bottom']}})
            d[assets+'models/item/crafter.json']=dump({'parent':'drones:block/crafter'})
            d['data/drones/loot_tables/blocks/crafter.json']=dump({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'drones:crafter'}]}]})
            for i in range(1,5):
                k=str(i);prev=str(i-1)
                for code,cn,en,texture in [('plate','复合纤维板','Composite Fiber Plate','cfPlate'),('case','无人机外壳','Drone Casing','case'),('core','无人机核心','Drone Core','core'),('chip','无人机芯片','Drone Chip','chip'),('engine','无人机引擎','Drone Engine','engine'),('blank','空白模块','Blank Module','droneModule')]:
                    item(code+k,cn+' Mk.'+k,en+' Mk.'+k,texture+k)
                item('drone'+k,'无人机 Mk.'+k,'Drone Mk.'+k,'droneSpawn')
                metal='minecraft:'+['iron_ingot','gold_ingot','diamond','emerald'][i-1]
                recipe('plate'+k,['III','DED','III'] if i==1 else ['IDI','DED','IDI'],dict(I=metal,E='minecraft:ender_pearl' if i<3 else 'minecraft:ghast_tear',D='minecraft:diamond' if i==1 else 'plate'+prev),count=4)
                recipe('case'+k,['PPP','P P','PPP'],dict(P='plate'+k))
                recipe('core'+k,[' P ','PRP',' P '],dict(P='plate'+k,R='minecraft:blaze_powder'))
                recipe('chip'+k,['P','R','P'],dict(P='plate'+k,R='minecraft:redstone'))
                recipe('engine'+k,['PRP','RCR','PRP'],dict(P='plate'+k,R='minecraft:redstone',C='chip'+k))
                recipe('drone'+k,['ECE','PHP','EPE'],dict(E='engine'+k,C='core'+k,P='case'+k,H='chip'+k))
                recipe('blank'+k,['PP','PP'],dict(P='plate'+k))
                for code,title,extra in [('armor','装甲',['case1',metal]),('weapon','武器',['core1',metal]),('save','节能',[metal,'minecraft:potato']),('mine','采掘',['minecraft:iron_pickaxe','minecraft:stone_shovel'])]:
                    item(code+k,title+'模块 Mk.'+k,code.capitalize()+' Module Mk.'+k,'droneModule'+k)
                    if i>1:extra=[code+prev]+([metal,'minecraft:potato'] if code=='save' else [['','minecraft:golden_pickaxe','minecraft:diamond_pickaxe',metal][i-1]] if code=='mine' else [metal])
                    recipe(code+k,None,['blank'+k]+extra)
            defs=[
                ('inventory',1,'物品仓','chest'),('collect',1,'物品拾取','fishing_rod'),('control',1,'手动驾驶','@drone_flyer'),('path',1,'航点飞行','@drone_flyer @chip1'),('scan',1,'敌情扫描','porkchop leather egg'),('ore',1,'矿物扫描','coal redstone iron_ingot gold_ingot diamond emerald lapis_lazuli'),('shooting',1,'射击','bow ender_eye'),('heat',1,'热能充电','lava_bucket netherrack'),('deflect',1,'弹射物防护','shield feather'),
                ('animals',2,'动物运输','feather slime_ball'),('xp',2,'经验拾取','fishing_rod glass_bottle'),('deposit',2,'箱子卸货','repeater comparator'),('follow',2,'跟随','@drone_flyer lead'),('scan2',2,'增强敌情扫描','@scan rotten_flesh gunpowder bone'),('both_scan',2,'综合扫描','@scan2 @ore'),('solar',2,'太阳能充电','glass_pane glowstone'),('power',2,'混合充电','@heat @solar'),('return',2,'低电返航','@save1 compass'),('deflame',2,'防火','water_bucket soul_sand'),
                ('player',3,'玩家载运','feather slime_ball'),('both_collect',3,'综合拾取','@collect @xp'),('movement',3,'综合飞行','@control @path @follow'),('camera',3,'机载镜头','glass_pane @chip3 redstone'),('deexplosion',3,'防爆','gunpowder ender_eye obsidian'),
                ('transport',4,'综合运输','@inventory @animals @player'),('defense',4,'综合防护','@deflect @deflame @deexplosion')]
            for code,tier,cn,parts in defs:
                item(code,cn+'模块',code.replace('_',' ').title()+' Module','droneModule'+str(tier))
                recipe(code,None,['blank'+str(tier)]+[part[1:] if part.startswith('@') else 'minecraft:'+part for part in parts.split()])

        if mid=='cyberware':
            specs="""cybereyes cybereye 机械眼睛 电量提示和眼部扩展基础
night_vision nightVision 低敏光视觉感应器 提供夜视
underwater_vision underwaterVision 液体折射光校准器 改善水下视野和游速
hud hudLink 辅助信息板 显示机体电量、精华和组件数量
targeting targeting 生物锁定器 高亮附近可见敌对生物
zoom zoom 视距增强器 按住视距增强键放大
cortical_stack corticalStack 经验转换器 死亡后将当前经验存入掉落胶囊
ender_jammer endJammer 末影干扰器 干扰附近末影传送
transmitter consciousnessTransmitter 意识传输器 重生时保留部分经验
contextualizer neuralContextualizer 神经情境处理器 加快工具挖掘速度
matrix matrix 威胁矩阵计算器 耗电闪避部分生物攻击
cyberheart cyberheart 机械血泵 替代心脏，需持续供电
dense_battery capacitor 高密度电容 增加5000电量容量
creative_battery creativeCapacitor 创造电容 持续提供电力
defibrillator defibrillator 小型除颤器 濒死时消耗部件和500电量，恢复最大生命的三分之一
platelets platelets 血小板分派器 至少八成生命时每两秒恢复一点
medkit medkit 干细胞合成器 受伤五秒后修复最后一次实际损伤
coupler coupler 心血管耦合器 每秒发电6点
oxygen oxygen 压缩氧气补给器 储存900点空气，缺氧时补气，呼吸恢复后逐刻充气
hyperoxygenation hyperoxygenation 高氧刺激器 耗电增强陆地疾跑，最多三级
liver_filter liverFilter 胃部过滤器 过滤进食或饮用时新增的不良效果
metabolic metabolicGenerator 新陈代谢发电机 每工作55秒消耗一点饱食度
battery battery 内置电池 增加1200电量容量
adrenaline adrenalPump 肾上腺素泵 生命降到8点以下时消耗150电量，获得30秒速度与力量
solar_skin solarSkin 太阳能皮肤 白天露天发电
spikes subdermalSpikes 硬化皮肤 反弹近战伤害
synth_skin synthSkin 合成皮肤 隐藏机械眼电量提醒
reflexes wiredReflexes 反射神经芯片 提高移动速度
muscles myomerMuscles 强化肌肉 提供力量效果
bone_lacing bonelacing 筋骨 减少所受伤害
bone_flex citrate 韧骨 减少摔落伤害
craft_hands robohand 精细机械手 使用快捷键打开随身工作台
claws blades 可伸缩机械爪 增加空手伤害
mining fist 硬化拳头 加快空手挖掘
jump jumpBoost 腿部强化驱动器 按机械腿数提高跳跃高度，潜行跳跃向前跃进
spurs spurs 马刺 提高坐骑移动速度
left_arm cyberarmLeft 机械左臂 提升挖掘效率
right_arm cyberarmRight 机械右臂 提升近战伤害
left_leg cyberlegLeft 机械左腿 增加移动速度
right_leg cyberlegRight 机械右腿 增加移动速度"""
            for line in specs.splitlines():
                code,texture,cn,effect=line.split(' ',3)
                en=code.replace('_',' ').title()
                item(code,cn,en,texture)
                label('cyberware.effect.'+code,effect,en)
            for code,tex,cn in zip('eyes brain heart lungs stomach skin muscles bones left_arm right_arm left_leg right_leg'.split(),'eyeball brain heart lungs stomach skin muscles bones armLeft armRight leftLeg rightLeg'.split(),'双眼 大脑 心脏 肺 胃 皮肤 肌肉 骨骼 左臂 右臂 左腿 右腿'.split()):
                item('body_'+code,'原生'+cn,'Natural '+code.replace('_',' '),tex)
            for source,dest in [('models/playerMuscles','entity/player_muscles'),('models/playerRobot','entity/player_robot'),('models/skin','entity/skin'),('gui/surgery','gui/surgery'),('gui/hud','gui/hud'),('models/surgeryChamberDoor','entity/chamber_door')]:
                d[assets+'textures/'+dest+'.png']=old.read(assets+'textures/'+source+'.png')
            item('exp_capsule','经验胶囊','Experience Capsule','xpCapsule')
            item('neuropozyne','排斥反应抑制药剂','Neuropozyne','neuropozyne')
            label('death.attack.cyberware.essential','%1$s 的关键部位停止工作','%1$s lost an essential body part')
            label('death.attack.cyberware.essential.player','%1$s 在与 %2$s 战斗时关键部位停止工作','%1$s lost an essential body part while fighting %2$s')
            label('entity.cyberware.cyberzombie','机械僵尸','Cyberzombie')
            label('key.categories.cyberware','机械改造','Cyberware')
            label('key.cyberware.craft','精细机械手工作台','Cybernetic workbench')
            label('key.cyberware.zoom','视距增强','Optical zoom')
            label('cyberware.tip.surgery','紧贴手术台放置。持义体右键安装。','Place next to a chamber. Use an implant to install it.')
            label('cyberware.tip.surgery_chamber','需相邻操作核心。空手潜行右键取出最后一个义体。','Requires an adjacent robosurgeon. Sneak-use empty handed to remove the last part.')
            label('cyberware.tip.charger','输入 Forge Energy 或手持红石充电。','Supply Forge Energy or use redstone to recharge.')
            label('cyberware.essence','精华消耗  %s','Essence cost  %s')
            label('cyberware.eye','需要先安装机械眼睛。','Install cyber eyes first.')
            label('cyberware.drug','抑制排斥反应 5 分钟。','Suppresses rejection for five minutes.')
            label('cyberware.readout','精华 %s  电量 %s/%s  已装 %s 件','Essence %s  Power %s/%s  Installed %s')
            label('cyberware.power','电量 %s/%s','Power %s/%s')
            label('cyberware.pair','请将机械操作核心和手术台紧贴放置。','Place the robosurgeon and chamber next to each other.')
            label('cyberware.reject','安装失败，请检查前置义体、重复部件和剩余精华。','Check requirements, duplicates and remaining essence.')
            d[assets+'textures/entity/cyberzombie.png']=old.read(assets+'textures/models/cyberzombie.png')
            for code,cn,en,top,side,front in [('surgery','机械操作核心','Robosurgeon','chargerTop','chargerSide','robosurgeonScreen'),('surgery_chamber','手术台','Surgery Chamber','surgeryChamberTop','surgeryChamberSideBottom','surgeryChamberFrontTop'),('charger','电力转换充电器','Charger','chargerTop','chargerSide','chargerSide')]:
                label('block.cyberware.'+code,cn,en)
                for tex in [top,side,front]:d[assets+'textures/block/'+tex.lower()+'.png']=old.read(assets+'textures/blocks/'+tex+'.png')
                d[assets+'blockstates/'+code+'.json']=dump({'variants':{'':{'model':'cyberware:block/'+code}}})
                d[assets+'models/block/'+code+'.json']=dump({'parent':'minecraft:block/orientable','textures':{k:'cyberware:block/'+v.lower() for k,v in [('top',top),('side',side),('front',front)]}})
                d[assets+'models/item/'+code+'.json']=dump({'parent':'cyberware:block/'+code})
                d['data/cyberware/loot_tables/blocks/'+code+'.json']=dump({'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'cyberware:'+code}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
            for source in ('surgeryChamberSideTop','surgeryChamberSideBottom','surgeryChamberFrontTop','surgeryChamberFrontBottom','surgeryChamberTop'):
                d[assets+'textures/block/'+source.lower()+'.png']=old.read(assets+'textures/blocks/'+source+'.png')
            variants={}
            for half,tex in [('upper','top'),('lower','bottom')]:
                for opened in (False,True):
                    tag='surgery_chamber_'+half+('_opened' if opened else '')
                    textures={'particle':'#side','cap':'cyberware:block/surgerychambertop','side':'cyberware:block/surgerychamberside'+tex,'face':'cyberware:block/surgerychamberfront'+tex}
                    def wall(a,b,t):return {'from':a,'to':b,'faces':{k:{'texture':'#'+t} for k in ('up','down','north','south','east','west')}}
                    cells=[wall([0,0,1],[1,16,16],'side'),wall([15,0,1],[16,16,16],'side'),wall([1,0,15],[15,16,16],'side')]
                    if half=='upper':cells.append(wall([1,15,1],[15,16,15],'cap'))
                    else:cells.append(wall([1,0,1],[15,1,15],'cap'))
                    if not opened:cells.append(wall([0,0,0],[16,16,1],'face'))
                    else:cells.extend([wall([0,0,0],[1,16,1],'side'),wall([15,0,0],[16,16,1],'side')])
                    d[assets+'models/block/'+tag+'.json']=dump({'parent':'minecraft:block/block','textures':textures,'elements':cells})
                    for rotation,face in enumerate(['north','east','south','west']):
                        variants[f'facing={face},half={half},open={str(opened).lower()}']={'model':'cyberware:block/'+tag,'y':rotation*90}
            d[assets+'blockstates/surgery_chamber.json']=dump({'variants':variants})
            d[assets+'textures/item/surgery_chamber.png']=old.read(assets+'textures/items/surgeryChamber.png')
            d[assets+'models/item/surgery_chamber.json']=dump({'parent':'minecraft:item/generated','textures':{'layer0':'cyberware:item/surgery_chamber'}})
            table='data/cyberware/loot_tables/blocks/surgery_chamber.json'
            loot=json.loads(d[table])
            loot['pools'][0]['conditions'].append({'condition':'minecraft:block_state_property','block':'cyberware:surgery_chamber','properties':{'half':'lower'}})
            d[table]=dump(loot)
            recipe('surgery',['III','IRI','PSA'],dict(I='minecraft:iron_ingot',R='minecraft:redstone_block',P='minecraft:diamond_pickaxe',S='minecraft:diamond_sword',A='minecraft:diamond_axe'))
            surgery_path='data/cyberware/recipes/surgery.json'
            robosurgeon=json.loads(d[surgery_path])
            robosurgeon['conditions']=[{'type':'cyberware:robosurgeon'}]
            d[surgery_path]=dump(robosurgeon)
            recipe('surgery_chamber',['III','IBI','IDI'],dict(I='minecraft:iron_ingot',B='minecraft:iron_block',D='minecraft:iron_door'))
            recipe('charger',['IFI','IRI','III'],dict(I='minecraft:iron_ingot',F='minecraft:iron_bars',R='minecraft:redstone_block'))

        if mid=='xprings':
            for r,t,n in [(2,'小型经验戒指','Lesser Experience Ring'),(5,'经验戒指','Experience Ring'),(12,'大型经验戒指','Greater Experience Ring')]:
                item('xpr'+str(r),t,n,'xpr'+str(r))
            label('xprings.saved','已储存经验量  %s','Stored XP  %s')
            label('xprings.radius','拾取半径  %s 格','Pickup radius  %s blocks')
            label('xprings.use','右键收集经验球，潜行右键存取经验','Use to collect orbs. Sneak-use to store or retrieve XP.')
            label('xprings.transfer','§7潜行右击其他玩家给予经验，空戒有 20% 概率取回对方经验','Sneak-use on a player to give XP. Empty ring has 20% chance to take their XP.')
            with zipfile.ZipFile(next(args.old.glob('Baubles-Mod-*.jar'))) as baubles:
                d[assets+'textures/item/miners_ring.png']=baubles.read('assets/baubles/textures/items/ring.png')
            item('miners_ring','矿工指环',"Miner's Ring")
            d['assets/baubles/lang/zh_cn.json']=dump({'button.displayText':'饰品','keybind.baublesinventory':'打开饰品栏','name.AMULET':'护符','name.RING':'指环','name.BELT':'腰带','name.TRINKET':'饰品','name.HEAD':'头饰','name.BODY':'身体','name.CHARM':'挂饰'})
            recipe('xpr2',['BNB','NGN','BNB'],dict(B='minecraft:experience_bottle',N='minecraft:gold_nugget',G='minecraft:glass_bottle'))
            recipe('xpr5',['IBI','BRB','IBI'],dict(I='xpr2',R='minecraft:iron_ingot',B='minecraft:experience_bottle'))
            recipe('xpr12',['BRB','RIR','BRB'],dict(R='xpr5',I='minecraft:iron_block',B='minecraft:experience_bottle'))
            recipe('bottles',None,['xpr2'],'minecraft:experience_bottle',2)
            for key in ['xpr2','xpr5','xpr12','bottles']:
                path='data/'+mid+'/recipes/'+key+'.json'
                result=json.loads(d[path])
                result['conditions']=[{'type':'xprings:enabled','recipe':key}]
                if key=='bottles':result['type']='xprings:bottles'
                d[path]=dump(result)
        if mid=='durabilityshow':
            label('durabilityshow.info','§7耐久度  %s / %s','§7Durability  %s / %s')
            label('key.durabilityshow.toggle','切换耐久显示，Shift 切换人物，Ctrl 打开设置','Toggle durability overlay')
            label('key.categories.durabilityshow','耐久显示','Durability Show')
        if mid=='binocular':
            item('binocular','双筒望远镜','Binoculars','Binocular')
            d[assets+'textures/gui/overlay.png']=old.read(assets+'textures/items/BinocularBlur.png')
            label('key.categories.binocular','望远镜','Binoculars')
            label('binocular.hint','右键观察，滚轮变焦，P 标记，锁定时 P 或 O 管理标记','Hold use and scroll to zoom. P marks a target. O manages waypoints.')
            for code,cn,en in [('in','放大','Zoom in'),('out','缩小','Zoom out'),('reset','重置倍率','Reset zoom'),('lock','锁定视野','Lock zoom'),('night','夜视','Night vision'),('info','收镜后显示简要信息','Quick information'),('mark','标记或取消目标','Toggle marker'),('book','望远镜标记列表','Waypoints')]:
                label('key.binocular.'+code,cn,en)
            recipe('binocular',['GRG','GBG','GRG'],dict(G='minecraft:glass',R='minecraft:redstone',B='minecraft:redstone_block'))
        if mid=='shear':
            for mob in ('chicken','cow','pig','pigman','rabbit','polarBear'):
                code='polar_bear' if mob=='polarBear' else mob
                d[assets+'textures/entity/'+code+'_sheared.png']=old.read(assets+'textures/entity/'+mob+'Naked.png')
            for loc in lang:
                for line in old.read(assets+'lang/'+loc[:3]+loc[3:].upper()+'.lang').decode('utf-8-sig').splitlines():
                    if not line.startswith('item.'):continue
                    key,value=line.split('=',1);raw=key.split('.')[1]
                    ident=re.sub(r'([A-Z])',r'_\1',raw).lower()
                    if loc=='zh_cn':item(ident,value,value,raw)
                    lang[loc]['item.'+mid+'.'+ident]=value
            for x in old.namelist():
                if '/textures/models/armor/' in x and x.endswith('.png'):d[x]=old.read(x)
            recipe('clipper',['  G',' S ','G  '],dict(G='minecraft:gold_ingot',S='minecraft:shears'))
            for base_name,mat,count in [('pig','pig_skin',2),('polar_bear','polar_bear_hide',1)]:
                recipe(base_name+'_leather',None,[mat]*count,'minecraft:leather')
                for suffix,pattern in [('helmet',['GGG','G G']),('chest',['G G','GGG','GGG']),('legs',['GGG','G G','G G']),('boots',['G G','G G'])]:
                    recipe(base_name+'_'+suffix,pattern,dict(G=mat))
        if mid=='apple_shields':
            item('white_apple','白苹果','White Apple','white_apple')
            item('rf_white_apple','充能白苹果','Energy White Apple','white_apple')
            recipe('white_apple',['bbb','bxb','bbb'],dict(b='#forge:dyes/white',x='minecraft:apple'))
            recipe('rf_white_apple',['brb','rxr','brb'],dict(b='#forge:dyes/white',x='minecraft:apple',r='#forge:dusts/redstone'))
            label('apple_shields.repair','铁砧修理材料  %s','Repair material  %s')
            label('apple_shields.regen','每 %s 秒恢复 %s 点耐久','Every %s seconds restores %s durability')
            label('apple_shields.durability','基础耐久  %s','Base durability  %s')
            label('apple_shields.cost','每点耐久消耗 %s FE','Costs %s FE per durability')
            label('apple_shields.fragile','§c格挡耗尽电量时碎裂','§cBreaks if a block uses the last charge')
            label('apple_shields.charged','用于制作充能苹果盾','Energy shield ingredient')
            label('apple_shields.normal','用于制作白苹果盾','White shield ingredient')
            for snd in ('apple_crunch','apple_splat'):
                key=assets+'sounds/'+snd+'.ogg'
                d[key]=old.read(key)
            sounds=json.loads(old.read(assets+'sounds.json'))
            for key,data in sounds.items():
                data.pop('category',None)
                data['subtitle']='apple_shields.subtitle.'+key
            label('apple_shields.subtitle.apple_crunch','苹果盾挡住攻击','Apple shield blocks')
            label('apple_shields.subtitle.apple_splat','苹果盾碎裂','Apple shield breaks')
            d[assets+'sounds.json']=dump(sounds)
            key=assets+'textures/models/shield_boss_and_handle.png'
            d[key]=old.read(key)
            for typ in ('shield','shield_blocking'):
                key=assets+'models/item/'+typ+'.json'
                model=json.loads(old.read(key))
                model['textures']={'particle':'minecraft:item/apple'}
                d[key]=dump(model)
            for code,cn,en in [('red','红苹果盾','Red Apple Shield'),('golden','金苹果盾','Golden Apple Shield'),('enchanted_golden','附魔金苹果盾','Enchanted Golden Apple Shield'),('white','白苹果盾','iShield'),('rf','充能苹果盾','iShield FE')]:
                k=code+'_apple_shield'
                model=json.loads(old.read(assets+'models/item/'+k+'.json'))
                model['textures']={'particle':'apple_shields:item/white_apple' if code in ('white','rf') else 'minecraft:item/golden_apple' if 'gold' in code else 'minecraft:item/apple'}
                item(k,cn,en,model=model)
                a=dict(A={'white':'white_apple','rf':'rf_white_apple'}.get(code,'minecraft:apple'),I='#forge:ingots/iron')
                gold=code.endswith('golden')
                if gold:a['X']='minecraft:'+code+'_apple'
                recipe(k,['AIA','AXA' if gold else 'AAA',' A '],a)
        for loc,strings in lang.items():d[assets+'lang/'+loc+'.json']=dump(strings)
        if mid=='applecore' and (base/'applecore'/'pack.py').exists():
            __import__('runpy').run_path(str(base/'applecore'/'pack.py'))['pack'](d,old)
    tmp=out/(jar+'.tmp')
    with zipfile.ZipFile(tmp,'w') as zipout:
        for key,value in sorted(d.items()):
            entry=zipfile.ZipInfo(key,(2026,12,18,0,0,0))
            zipout.writestr(entry,value,compress_type=zipfile.ZIP_DEFLATED)
    with zipfile.ZipFile(tmp) as z:
        assert z.testzip() is None
        for key in z.namelist():
            if key.endswith('.json'):json.loads(z.read(key))
    tmp.replace(out/jar)
    patches[original]=[jar,notes]
    print(jar,len(d))
with tempfile.TemporaryDirectory(dir=base) as tmp:
    classes=Path(tmp)
    subprocess.run([args.javac,'-J-Duser.language=en','-J-Dfile.encoding=UTF-8','-proc:none','-encoding','UTF-8','-source','8','-target','8','-cp',cp,'-d',str(classes)]+[str(p) for p in inputs()],check=True)
    pack('xprings','Rings','Experience-Rings','Experience Rings','MrComputerGhost','接入 Baubles Reborn，补回矿工指环。三种经验戒指支持地牢、可选配方、分解、存取与佩戴拾取，保留潜行交互和可配置的随机转移。')
    pack('durabilityshow','Durability','Durability Show','Durability Show','Six-One-Three','双手与盔甲、弓箭计数、盔甲架和旁观模式。H 显隐，Shift+H 切换人物预览，Ctrl+H 或模组菜单调整颜色和位置。')
    pack('binocular','Binoculars','Binocular-','Binocular','Apa','右键观察、滚轮变焦、锁定、夜视、目标识别、测距、方位、时钟与速览。标记按玩家和维度保存，可添加、编辑、移除并前往安全落点。')
    pack('shear','Shaver','[更多剪','More Shearables','Lellson','剪取六类生物、独立外观、掉落、苦力怕互动、两套皮甲与仇恨效果。原实体保留装备，吃草、游泳与计时恢复。')
    pack('apple_shields','Shields','Apple-Shields','Apple Shields','vadis365','五种苹果盾、可食用白苹果、自动修复与铁砧修复。保留原苹果盾模型、格挡姿态和声音，RF 适配 Forge Energy。')
    pack('simplycaterpillar','Drill','[1.10.2]','Simply Caterpillar','The_Fireplace','3×3 自动掘进、燃料、七种组件、储物、收集、焚烧、基础加固和装饰。提供 16 格加固图、10 组装饰、12 项焚烧筛选、分页储物、教程与钻片占位。')
    pack('drones','Drones','Custom-Drones','CustomDrones','WilliamEze','四级无人机、42 种功能模块、控制器、收集与卸货、飞行、运输、采矿、战斗和镜头。部件可混搭，支持 32 个巡航点、分区喷漆、磁吸、悬停卸货、范围防护与原版机体数据读取。')
    pack('cyberware','Cyberware','cyberware','Cyberware','Flaxbeard','手术、充电、40 个义体、精华排异、机械僵尸、经验胶囊与抑制药。手术面板可指定卸载义体。支持供电、原生器官、手术判定、人体部位显示及常用开发接口。')
    pack('applecore','AppleCore','AppleCore-','AppleCore API','squeek502','适配营养和消耗事件、和平/饱食/普通回血与饥饿、蛋糕、骨粉和作物成长，支持 HUD、Shift 食物提示、F3 和 /hunger。旧附属模组须重新编译。')
if not args.only:(base/'patches.json').write_bytes(dump(patches))

