from pathlib import Path
p=Path("work/a/ports/README.md")
s=p.read_text('utf-8-sig').replace("旧版单独配置页和开关动画未移植。","Shift+H 设置位置和颜色，重登确认配置仍在。").replace("会话中最多保留六个标记，换世界清除。未移植旧版标记列表和传送功能。","O 打开当前维度列表，记录写入道具，最多六个。传送需权限并检查落点。").replace("喷漆器右键在六种配色间切换。","喷漆器右键在六种配色间切换，副手持染料可指定颜色。铁砧将喷漆器改名为 #RRGGBB 可以指定 RGB 色值。").replace("原版多航点录制、精细姿态控制、自由调色与独立的模块配置面板尚未恢复。","装好路径或移动模块，主手已配对遥控器、副手纸。右键方块追加航点，潜行右键方块撤销末点。对空右键依次巡航，潜行对空右键清空。最多 32 点，巡航时不自动开采。精细姿态控制和独立模块面板仍有差异。").replace("空手右键查看，潜行空手右键逆序卸载","空手右键打开分页手术面板，点选部件回收，潜行空手右键逆序卸载。拆机械眼前先取下附属部件")
p.write_text(s,encoding='utf8')
p=Path("work/b/ports/README.md")
s=p.read_text('utf-8-sig').replace("旧命令与设置界面未移植。","Ctrl 加重音键打开模式界面。/veinminer mode 可选择 pressed、released、disabled、sneak、no_sneak，auto 对应 pressed。管理员可以用 radius、per_tick、blocklimit 调整参数，用 blocklist 或 toollist 配置工具类别和注册名。配置写在 config/veinminer.properties。").replace("单人驾驶，不搭载小动物。","潜行右键可装卸牵绳小动物一只，没有可装卸动物时打开 9 格货舱。")
p.write_text(s,encoding='utf8')
p=Path('work/sourcerelease/README.md')
s=p.read_text('utf-8-sig')
s+='''

## 第二轮复建记录

JurassiCraft 0.6.0 与另八个 JAR 共同更新。其余八个沿用原文件名，区分修订时比较 reference.json 内各条目内容指纹。安装时须移出 0.5.0 版 JurassiCraft，测试组件不得进入正式目录。

优先回归实验台三排槽、返还光盘、退料与漏斗方向，飞船非首格货物，带路径模块的无人机写入路径及 RGB，机械眼有附属时拒绝移除，野牛和 Baykok 仪式，以及自然生成的石块和枯枝。测试要分别覆盖新世界和同一世界重新载入。游戏内加速测试只证明状态切换，另需验证耗时、控制键及服务端权限。
'''
p.write_text(s,encoding='utf8')

