# Jurassic 1.16.5 本地移植源码与复建工具

本包面向这份 1.10.2 原包及本次的 Forge 36.2.42 升级实例，用来独立重建本地适配的 27 个模组、7 份上游 JAR 补丁、1 份中文与模型修复包、环境音资源目录和 75 个光影压缩包。它保留本次改动的源码和构建流程。原包、游戏、库、映射、第三方模组和光影原件均不随本包分发。各素材与源码沿用原作者许可，仅用于本机个人兼容升级。

## 快速开始

先把压缩包完整解到游戏目录以外的短路径。以下命令在解包后的顶层用 PowerShell 运行。需要 Windows、Python 3.11 或更高版本、JDK 8、JDK 21 和系统的 tar.exe。推荐 Python 3.12 与 64 位 JDK。主构建脚本只用 Python 标准库。用 JDK 8 编译 Forge SRG 代码，以避开新版编译器解析部分旧参数注解的问题。JDK 21 负责 Actually Additions 的 ASM 映射工具及打包，也用 -source 8 -target 8 按原编译配置复建 b 组中的六个模组。飞船在修复渲染器后改用 JDK 8 构建。

~~~powershell
python -B .\rebuild.py --help
python -B .\rebuild.py --only a b sh jc local --verify
~~~

第二条命令只需原包、新实例、JDK 8 和 JDK 21，复建 26 个本地模组。若原包路径或 Java 目录另有安排，按下例传入实际路径。脚本的默认路径就是本次升级所用位置。只重建一组时也可使用下列参数。

~~~powershell
$paths = @(
  '--old', 'D:\Minecraft\Hello Minecraft Launcher\Jurassic\.minecraft',
  '--minecraft', 'D:\Minecraft\Hello Minecraft Launcher\Jurassic-1.16.5\.minecraft',
  '--instance', 'Jurassic-1.16.5',
  '--jdk8', 'E:\All_Java\jdk1.8.0_261',
  '--jdk21', 'E:\All_Java\JDK_21'
)
python -B .\rebuild.py @paths --only aa --verify
python -B .\rebuild.py @paths --only fixes --verify
~~~

完整复建需要下文的原始光影，尤其是 Continuum 与 SEUS。将 14 个上游原件放入本目录的 upstream，准备好 SEUS 所在目录。其余外部依赖可以自动获取，也可以放在 cache 后加 --offline。

~~~powershell
python -B .\rebuild.py @paths --verify --upstream '.\upstream' --seus 'D:\Minecraft\Hello Minecraft Launcher\冰与火冒险科技\shaderpacks'
~~~

每次执行新建 build-年月日-时分秒 目录。可用 --out 指定其他尚不存在的独立目录。工作区包含中间产物、下载文件、日志和映射，实际结果在 result。运行不会启动游戏或改写实例。请勿直接把整个 result 覆盖到游戏中，它只收集本次构建的部分。若中断，可保留原工作区排错并用 --only 在新目录重试。缓存也可通过 --cache 指向已有的原件目录。

## 各组与依赖

| 参数 | 目录 | 用途 |
| --- | --- | --- |
| a | a/ports | 9 个模组，含 AppleCore、无人机、义体、自动钻机等。编译时另需 Baubles 和 Cooking for Blockheads。 |
| b | b/ports | 7 个模组，含野外工具、饮食、拼接工具、双马尾、神兵、飞船与刺客服装。gods.json 和 creed.json 为配方转换输入。 |
| sh | sh/ports | 6 个模组，含指南书、配方冲突、箭矢、整理、墓碑与基因工业。另需 JEI、GraveStone 与 Forestry。 |
| jc | jc/src | JurassiCraft 核心及实验室等内容。构建脚本从原包提取并处理素材。 |
| local | local/src | ImmersiveCraft、SonarCore 和 Totemic。 |
| aa | aa | Actually Additions。锁定作者源码，应用 patch.py，按 1.16.5 映射编译再回写 SRG 名。 |
| fixes | b/ports/fixes.py 与 fix.py | 修复林业中文、物品展示和动态光源模型等，并对七份原件逐一修补。仅创建独立输出目录，保留旧版环境音乐的关闭设置。 |
| shaders | sh/shader-src | 检查原光影和下载版，转换方块 ID、修补 GLSL，生成清单。 |

其余辅助文件包括 qa/Smoke.java、sh/ports/Verify.java 与 b/ports/verify.py。Smoke.java 是开发阶段的冒烟测试参考，会操作测试世界和实体，未加入构建产物，也不会自动执行。各组的 README.md 说明了行为差异、操作与已知局限。

## 输入来源及校验

- sh/ports/libraries.json 包含 59 个相对于新实例 libraries 的路径和 SHA-256。构建时按顺序生成 work/compilecp.txt，前四项是 Forge client、universal、主 JAR 和 Minecraft SRG 客户端。请勿把前几项重排。inputs.json 另列编译模组、补丁原件下载链接及 SHA-256。游戏和模组只读。
- Actually Additions 固定为 [作者的 1.16 分支提交 69c362c](https://github.com/Ellpeck/ActuallyAdditions/commit/69c362c41e7cd797a051fed185065e68939e96f4)。cache 下的 4 项分别为 [aa.zip](https://codeload.github.com/Ellpeck/ActuallyAdditions/zip/69c362c41e7cd797a051fed185065e68939e96f4)、[moj.txt](https://piston-data.mojang.com/v1/objects/374c6b789574afbdc901371207155661e0509e17/client.txt)、[jsr305.jar](https://repo.maven.apache.org/maven2/com/google/code/findbugs/jsr305/3.0.2/jsr305-3.0.2.jar) 和 [annotations.jar](https://repo.maven.apache.org/maven2/org/jetbrains/annotations/23.0.0/annotations-23.0.0.jar)。缓存缺少时从上述地址获取。GitHub 可能改变 ZIP 封装，校验时同时检查提交 ID 与去掉最外层目录后的所有原文件内容。其余文件按 inputs.json 的 SHA-256 核对。MCP 映射读取安装 Forge 时生成的 1.16.5-20210115.111550-mappings.txt。映射和生成的 dev.jar 只作个人编译使用。
- 七个上游补丁的对象为 Pam’s HarvestCraft 2 Food Extended、Corail Recycler、Immersive Vehicles、CyclopsCore、MTS Official Pack、Water Strainer 和 Ambience。修复脚本需要最初的未修改 JAR。若升级实例中已打补丁，脚本会从 cache 查找或从清单中的 ForgeCDN 下载原件。下载遇限时请依照 inputs.json 的 page 链接取回同版本文件并保留文件名。不存在二次修补已经部署文件的操作。
- 光影原件的文件名、发布页、下载地址及哈希见 sh/shader-src/sources.json。优先读取 --upstream，其次检查新实例中的同名文件。缺失时可按清单下载。Continuum 2.0.5 须从作者页面按原许可取得并放入 upstream。SEUS-v11.0.zip 取自本机另一实例，--seus 应指向其父目录。旧版 RAR 通过 tar.exe 读取。执行 --only shaders 后，GPU 验证可进入当次 work/shader-src 再执行 python -B gpu.py。该可选检查需安装 glfw 与 PyOpenGL，移动实例后设置 JURASSIC_OPTIFINE 为 OptiFine G8 的实际路径。详见光影目录的说明。

## 如何判断结果

sources.sha256 逐项记录源码和配置指纹。reference.json 记录原始构建的整包哈希，以及按内部路径排序后由文件名和字节哈希生成的内容指纹。--verify 开启时先检查源码，最后要求每项与基准相容。七份补丁另与当前部署的同名文件核对。checks.json 将结果标成「整包一致」「内部文件一致」或「内容变化」。JAR 时间戳、ZIP 目录顺序和压缩参数可能造成整包哈希变化。只有第三类表示实际内容存在差异。这个检查不会证明所有游戏机制均经过实测。

自行修改后可暂时省略 --verify，先比较 checks.json，再用新世界逐项核验。升级至下一版时建议按新版工具链替换 libraries.json、映射与 Forge API，优先查询各上游的新版本。特别检查渲染器注册时机、客户端与服务端边界、NBT 持久化、配方注册名和事件是否重复结算。保存原版世界及当前可启动实例，再测试世界读写与客户端渲染。


## 第二轮复建记录

JurassiCraft 0.6.0 与另九个 JAR 共同更新。其余九个沿用原文件名，区分修订时比较 reference.json 内各条目内容指纹。安装时须移出 0.5.0 版 JurassiCraft，测试组件不得进入正式目录。

优先回归实验台三排槽、返还光盘、退料与漏斗方向，飞船非首格货物，带路径模块的无人机写入路径及 RGB，机械眼有附属时拒绝移除，工业蜂箱交配、升级和暂停，野牛和 Baykok 仪式，以及自然生成的石块和枯枝。测试要分别覆盖新世界和同一世界重新载入。游戏内加速测试只证明状态切换，另需验证耗时、控制键及服务端权限。
