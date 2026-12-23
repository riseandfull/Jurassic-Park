# 本机光影适配脚本

在此目录运行，所有输出都在当前目录中生成。脚本读取旧版 Jurassic 中的 84 项内容、用户另一实例已有的 SEUS v11、迁移版 Minecraft 1.16.5 客户端及 Pam’s HarvestCraft 2 Crops。机器路径可在 scan.py 和 build.py 中核对。OptiFine G8 的宏定义由 gpu.py 直接从新实例的 JAR 获取。

- scan.py 扫描原光影。Octacapic med.rar 使用 Windows 的 tar.exe 读取。包内着色器和 Chocapic13 v3-med 逐字节一致。
- sources.json 列出 14 个上游光影的官网或发布链接、下载地址与 SHA-256。复建时在同级 upstream 目录按清单键名存放原始 ZIP。Chocapic13 V9 的五档需从作者的合集解出，Triliton V8 文件名去掉颜色格式符，Continuum 在官方页面选择 2.0.5。也可以设置环境变量 JURASSIC_UPSTREAM 指向原件目录。上游原件未在源码目录重复打包。
- 用 Python 3.12 执行 python -B build.py，产生 shaderpacks 和 manifest.json。GLSL 修复、目标版本方块名映射和原版适配见 build.py。复建实测 75 个 ZIP 与首次生成的内容逐字节一致。
- 在安装 PyOpenGL 和 glfw 的 Python 环境中执行 python -B gpu.py。脚本开设不可见的 OpenGL 兼容窗口，模拟本次 Intel 驱动、1.16.5、普通及高光贴图开启等宏，输出 gl-test.json。若更换显卡或 MC 版本，先改 gpu.py 的宏与路径，再校验。只验证有版本声明的程序入口，不直接编译作为 include 使用的片段和 Distant Horizons 扩展。
- 本次两轮各验证 3,640 个阶段、1,820 个程序，编译与链接均通过。OpenGL 4.6 环境不代表所有显卡表现，尤其 Continuum 使用 GLSL 4.30 compatibility。还需按主世界、下界、末地分别测试水面、火焰、手持光源、作物、阴影、雨天及模组方块。原版选中档位对应 Chocapic13_V9_Ultra.zip。
- 下次升级先更新 OptiFine 与光影官方版本，再更新方块、物品和作物资源名，按新版 API 复查顶点属性、宏、GLSL 版本及 varying 类型。仅供本机个人使用，保留原作者及原有许可。
