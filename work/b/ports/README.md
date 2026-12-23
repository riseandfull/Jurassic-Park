# Jurassic 的七个本地兼容模组与修复包

这些文件针对个人原包的 Minecraft 1.10.2 → 1.16.5 升级制作。九项旧模组功能合成七个 Forge 模组。它们由本地适配代码和从原实例读取的资源构建，未经原作者发布。原素材归各自权利人所有。再次分发前需单独核对许可。原始文件、来源、替换文件及摘要见升级清单。

## 操作与差异

以下为移植实现范围。静态校验通过不代表所有操作均已在游戏内逐一测试。中文名称可用于在 JEI 中检索，模组 ID 可用于检索注册项。

| 文件前缀 | 原模组 | 用法与限制 |
| --- | --- | --- |
| jurassic_field | Harvester Scythe | 右键收割并补种 3×3 范围内成熟作物，耐久 1000。仅处理 CropsBlock，以免误破坏其他可生长方块。 |
| jurassic_field | Torch Arrows | 煤或木炭、木棍和羽毛合成四支。用弓射击墙面或地面放置火把，不能放置时掉落火把。沿用原版箭实体和渲染，由服务端处理命中。 |
| jurassic_field | VeinMiner | 生存模式按住 Tab 上方重音键挖掘。每块搜索相邻 26 格，半径 20，最多 101 格，每刻 10 格。工具和方块按新标签匹配，Ctrl 加重音键打开模式界面。/veinminer mode 可选择 pressed、released、disabled、sneak、no_sneak，auto 对应 pressed。管理员可以用 radius、per_tick、blocklimit 调整参数，用 blocklist 或 toollist 配置工具类别和注册名。配置写在 config/veinminer.properties。 |
| jurassic_diet | The Spice of Life | 前 6 餐保护，保存最近 12 餐。恢复倍率为 max(0, 1 − 同种进食次数 / 12) 的 min(8, 食物饥饿恢复值) 次方，恢复值四舍五入，进食时间随倍率降低而增加。食物日记右键在聊天栏查阅。午餐袋和午餐盒分别用前 3 和 6 格，每格最多放 2 份。潜行右键开合，合上时右键存取，打开时右键自动挑选食物。跳跃或疾跑可能洒落食物。未迁移旧分页、食物分组、命令和开盒外观，也不提供通用 AppleCore 接口。 |
| jurassic_tools | Frankenstein Items | 120 把镐、120 把斧与 20 把剑，按原混材数据生成。按配方顺序放置材料。镐使用独立配方序列化器，严格区分左右顺序。采用独立注册名和标签页。 |
| jurassic_ribbons | TwinTails | 头部穿戴 8 色发圈，染料改色，保留原模型与纹理。增益开关已迁至 config/jurassic_ribbons-common.toml 的 TwinTailsEffects 键，沿用原包默认关闭设置。 |
| jurassic_gods | Gods' Weapons | 模组 ID 为 godweapons，58 项物品、59 条配方、19 页配方书。戒指放副手，风暴锤瞄准方块右键召雷。夜视持续时间延至 210 刻以减少闪烁，临时结冰会自然融化。旧版未注册的铁砧未移植。 |
| jurassic_flight | ViesCraft 0.2.9b | 模组 ID 为 vc，保留 4 个物品、4 条配方、4 项进度和 41 段飞艇模型，螺旋桨可旋转。手持 vc:item_viesdenburg 潜行右键投出，落地生成 vc:viesdenburg。右键登艇，W/S 进退，A/D 转向，空格上升，X 下降，近地后潜行下艇。高空下艇会摔落。潜行右键可装卸牵绳小动物一只，没有可装卸动物时打开 9 格货舱。落水或熔岩损毁时爆炸不破坏地形。 |
| jurassic_creed | MineCreed 1.9 | 模组 ID 为 minecreed，62 项物品（含 32 件护甲和 2 个页签图标）、55 条配方。右键收放袖剑，潜行右键切换袖枪、钩刃和幻影剑，紧靠墙壁右键用钩刃攀爬。弩、枪和幻影剑消耗对应弹药。保留药剂、背刺、飞刀和战斧投掷，原版投射实体的外观与回收行为有差异。旧测试方块未部署。 |

## 存档与下次迁移

- 原包的 twintails:hairBand 元数据 0 到 7 依次对应新 ID jurassic_ribbons:hairband_white、hairband_red、hairband_blue、hairband_yellow、hairband_cyan、hairband_pink、hairband_black、hairband_brown，均使用 jurassic_ribbons 命名空间。该模组自身没有旧玩家背包转换器。
- 暗钢矿沿用 godweapons:dark_steel_ore，在非下界与非末地的普通生物群系 Y10 至 25 每区块尝试 15 次，每脉大小 4。注册名相同不保证跨越 1.13 的旧数字 ID 与 metadata 自动转换。应对副本做旧注册表映射并比较转换前后数量，抽查旧矿脉，再去新区块核对生成。
- 下次升级先检查是否已有对应的新版本，避免新旧实现重复注册。以本次实际用到的 ID、NBT、配方与存档清单作为回归基线，先试空白世界再试存档副本。重点复查物品收放、菜单存取、车辆上下艇与跨区块同步、食物历史重登持久化、连锁挖掘权限、发圈模型和暗钢矿生成。
- 本次 Java 代码使用 Forge 1.16.5 的 SRG 成员名。更高版本需按目标映射重新核对成员签名、事件注册、网络通信、物品栏和世界生成接口。资源包格式也应跟随目标版本。不要直接改版本号投用。

## 本地复建

在本文件所在目录运行 PowerShell 7。原始模组目录需要保留旧 JAR 原文件名。使用 Python 3.12.10 标准库和 JDK 21.0.5 的 javac，编译参数包含 -proc:none -source 8 -target 8。classpath-relative.txt 保存本次 Forge 36.2.42 的 62 项类路径顺序，包含 Forge client、universal 和 Minecraft SRG 客户端。下面例子中的库目录为本次机器上的真实来源，可替换为备齐这些文件的其他目录。

~~~powershell
$libs = 'D:\Minecraft\Plain Craft Launcher 2\.minecraft\libraries'
$old = 'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft\mods'
$paths = Get-Content .\classpath-relative.txt | ForEach-Object { Join-Path $libs $_ }
$paths | ForEach-Object { if (-not (Test-Path -LiteralPath $_)) { throw "缺少依赖 $_" } }
Set-Content -Path .\compilecp.txt -Value ($paths -join ';') -Encoding utf8NoBOM
python .\build.py --classpath .\compilecp.txt --original $old --out .\rebuilt
python -X utf8 .\verify.py --dir .\rebuilt --report .\rebuilt\verification.json
~~~

build.py 可额外指定 --javac 指向编译器，--only 可跟一个或多个目录名 field、diet、tools、ribbons、gods、flight、creed。verify.py 默认检查全部七个文件，加 --reference 指向已有模组目录可逐字节核对。不要使用 Python 的 -O 参数，脚本中的断言用于校验生成结果。

## 资源修复与验证记录

Jurassic-Fixes-1.16.5.zip 使用资源包格式 6，修复 Placeable Items 木锄模型、Dynamic Lights 水与空气资源、Forestry 基因树苗和椰子模型，补充林业中文和回收站翻译。椰子引用 Pam 的树木模组贴图，需保留相关模组。重建时在下列命令中用实际 1.16.5 模组目录替换 $mods，目录里需包含 placeableitems-4.5.1.jar、forestry-1.16.5-6.0.14.jar 和 corail_recycler-1.16.5-5.2.1.jar。脚本不改动 JAR。若旧版回收站 JAR 内的中文 JSON 本身语法错误，单独覆盖同名语言资源仍可能留下错误日志，须使用已修正的兼容构建。

~~~powershell
python .\fixes.py --mods $mods --out .\rebuilt
python -X utf8 .\verify.py --dir .\rebuilt --pack .\rebuilt\Jurassic-Fixes-1.16.5.zip
~~~

本目录 verification.json 记录无缓存重编译的 SHA-256 与文件统计。七个 JAR 均与本次移植产物逐字节相同，ZIP 校验、JSON 解析、mods.toml 读取、Java 8 字节码版本、本命名空间物品模型的纹理路径及配方成品模型引用检查通过。修复包通过 ZIP 与 JSON 检查。这些检查不能覆盖运行时事件、实际游戏平衡或多人联机。

