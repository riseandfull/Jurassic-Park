from base import *
p=W/'guide.md'
s=p.read_text('utf-8-sig')
if '| 工业蜂箱 |' not in s:s=s.replace('| 载具与部件 |','''| 工业蜂箱 | 放入公主蜂和雄蜂，检查红石暂停、密封、照明和三张增产卡的 1.728 倍修饰值。加速调用 320 刻后出现蜂王，电量从 64,000 变为 61,300 FE。重新进入世界后原位置仍是 §forestry:bee_queen_ge§。尚未覆盖每种花源、所有升级组合和整代产蜜。 |
| 载具与部件 |''')
if 'qa/说明.md' not in s:s=s.replace('## 下一次升级怎么继续','''## 下一次升级怎么继续

本轮变更的十个 JAR 各自的前后文件名和 SHA-256 在 JSON 的 §本轮修订§ 中。部分本地移植沿用文件名，不能只比较文件名。110 项离线复建逐项核对内容，最后调整工业蜂箱后又单独复建了含它的六个文件。验收源码及独立运行说明见源码包 §qa/Smoke.java§ 和 §qa/说明.md§。测试会改变试验世界，禁止放在日常实例里运行。''')
p.write_text(s,encoding='utf8')
log=Path(load(W/'pid.json')['log'])
assert log.name not in ['run579044371802400.log','run579146757477100.log']
dump(W/'tests.json',dict(世界新建="run579044371802400.log",世界重载="run579146757477100.log",交付包启动=log.name))

