from pathlib import Path
w=Path("work")
p=w/'sh/ports/README.md'
s=(w/'beforeHive/README.md').read_text('utf-8-sig')
s=s.replace('机器不保存待处理物品','除工业蜂箱外，机器不保存待处理物品').replace('工业蜂箱模块需要实际的林业蜂箱，原生气候、花源和产出空间条件仍有效。现版未重建旧界面、其他物种、全部升级卡、液体处理线、旧配方参数、管道自动化和旧档转换。','''工业蜂箱可独立运行。仍由林业检查花源、气候和产出空间。旧界面、其他物种、液体处理线、旧配方参数、其他机器自动化和旧档转换尚有差异。

### 独立工业蜂箱

- 空手右键进入 27 格容器，潜行查看电量。第 1 格放一只公主蜂或蜂王，第 2 格放雄蜂，第 3 至 9 格放升级卡，下面两排存放产物。漏斗从上方送蜂、侧面送卡、下方提取产物。红石信号暂停作业。空箱仍支持给正上方林业蜂箱加速。
- 增产、开花每张倍率为 1.2，最多八张。短寿每张将寿命除以 1.5，领地每张扩大至 1.5 倍，这两种最多四张。加湿、除湿、升温和降温每张调整 0.25，最多八张。其余卡每种只生效一张。
- 密封、照明、模拟日照、自动补蜂、花粉筛、稳定、抑花及下界、沙漠、平原、丛林、针叶林、海洋环境共 13 种单张卡。多个环境同时安装时按上述环境顺序取第一个。花粉筛仅接收林业树木花粉。自动补蜂从产物区回填空位。
- 工作刻基础消耗 8 FE，按原包 upgrades.cfg 逐项乘能耗系数后向上取整。升级卡使用旧纹理，工作台配方为本地适配。卡的入口可在 JEI 查看。''')
p.write_text(s,encoding='utf8')
p=w/'sourcerelease/README.md'
s=p.read_text('utf-8-sig').replace('另八个','另九个').replace('其余八个','其余九个').replace('野牛和 Baykok 仪式','工业蜂箱交配、升级和暂停，野牛和 Baykok 仪式')
p.write_text(s,encoding='utf8')
p=w/'guide.md'
s=p.read_text('utf-8-sig').replace('九个文件','十个文件').replace('九个 JAR','十个 JAR').replace('九个旧文件','十个旧文件').replace('回退包-0.5.0.zip','回退包-0.5.0-十项.zip')
if '**工业蜂箱**' not in s:s=s.replace('## 实测内容与范围','''- **工业蜂箱**　可独立工作。空手右键打开 27 格蜂箱，首格放一只公主蜂或蜂王，第二格放雄蜂，右边七格放升级卡。下两排是产物。上方输入蜂、侧面输入卡、下方提取。红石粉右键充电或接 FE，红石信号暂停。空箱可给上方林业蜂箱加速。21 种卡的叠加和限制见源码包 §sh/ports/README.md§。

## 实测内容与范围''')
p.write_text(s,encoding='utf8')
p=w/'release.py'
s=p.read_text('utf-8-sig')
if 'JC_QA HIVE OK' not in s:s=s.replace("['JC_QA RUBBLE OK'", "['JC_QA HIVE OK','JC_QA RUBBLE OK'")
p.write_text(s,encoding='utf8')
