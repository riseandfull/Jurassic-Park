from scan import *
M=json.load(open('manifest.json',encoding='utf8'))
G=json.load(open('gl-test.json',encoding='utf8'))
opt=next(pathlib.Path('mods').glob('OptiFine*.jar'))
assert zipfile.ZipFile(opt).testzip() is None
M.update({'游戏':'Minecraft Java 1.16.5','光影加载器':{'文件':opt.name,'SHA256':hashlib.sha256(opt.read_bytes()).hexdigest(),'版本页':'https://optifine.net/downloads','下载入口':'https://optifine.net/adloadx?f=OptiFine_1.16.5_HD_U_G8.jar','备注':'官网标注 Forge 36.1.0。下载 SHA-256 与用户 PCL 缓存相同，ZIP CRC 校验通过。'},'迁移说明':[
'原 .minecraft/shaderpacks 84 项。与外层光影包相比，另有 Robobo1221s V6.1 High/Extreme 两项。Octacapic med.rar 与 Chocapic13 v3-med 的着色器内容完全一致。共 83 种不同内容。',
'新版正式发行包按质量档合并。Chocapic13 V9 单独解开五档，并从 High 派生无摇摆设置，沿用原 Ultra 质量选择。旧 BSL High 和 Extreme 合并到可调节的新 BSL，Continuum 的两个档位合并到 2.0.5。旧档位和光照风格可能改变。',
'Continuum 2.1 正式版需 Focal Engine，采用支持 OptiFine 的 2.0.5 版，并将使用 switch、flat varying 等语法的入口统一为 GLSL 4.30 compatibility，需要支持此配置的驱动。参考 https://continuum.graphics/faq/ 。',
'BSL 的 gbuffers_basic 使用 GLSL 1.30 以支持 flat varying。Sildur 修正末地 fogColor 预处理条件。Triliton 修正顶点和片段着色器的 texcoord 宽度。RRe36 更新 1.16.5 方块名及作物映射。',
'SEUS Renewed 官方下载页面要求确认新的许可条款，未代替用户同意。标准与普通 Ultra 采用本机 SEUS v11.0 源码移植，其他特色版本分别适配。SEUS v10.1cjtztjy 中另附旧 Sildurs 1.6.2 压缩包，已从副本中移除，独立 Sildur 系列已升级。保留作者和原许可，仅供本机自用。',
'其余旧包采用本机副本移植，依据目标客户端的 blockstates、物品模型和 pamhc2crops 重建 295 项方块与 14 项手持物品别名，修复 GLSL 输入、纹理中心、保留字、顶点/片段接口及午夜色表访问。原程序未实现对应效果的方块不会自动获得新特效。映射规则见 OptiFine G8 的 doc/shaders.txt。',
'原包内容指纹按包内路径排序，对路径 UTF-8 和对应原始内容逐项串接计算 SHA-256。部署 SHA256 针对 ZIP 整个文件。'],
'编译测试':{'环境':G['设备'],'方法':'在本机隐藏 OpenGL 兼容上下文中，采用默认设置递归展开 include，添加 MC_VERSION=11605 等宏，编译有版本声明的标准入口并按路径配对链接。排除单独的库片段和 OptiFine 不加载的 Distant Horizons 扩展程序。','局限':'独立编译无法验证游戏中纹理绑定、模组方块显示、所有非默认开关及不同显卡上的输出效果。未逐包在游戏内验证。','总包数':len(G['包']),'编译阶段':sum(t['stages'] for t in G['包'].values()),'链接程序':sum(t['programs'] for t in G['包'].values())}})
assert set(G['包'])==set(M['部署包'])
for n,t in G['包'].items():
 assert not t['errors'] and t['programs']>0
 item=M['部署包'][n];assert item['部署SHA256']==hashlib.sha256(pathlib.Path('shaderpacks',n).read_bytes()).hexdigest()
 item['OpenGL测试']={'编译通过':t['stages'],'链接通过':t['programs']}
pathlib.Path('report.json').write_text(json.dumps(M,ensure_ascii=False,indent=2),encoding='utf8')
