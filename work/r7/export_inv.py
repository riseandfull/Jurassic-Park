from pathlib import Path
import sys
sys.path.insert(0,'work/deps')
import nbtlib
mc=Path(sys.argv[1])
src=mc/'config'
dest=Path("work/sh/ports/inventory")
dest.mkdir(exist_ok=True)
ids=nbtlib.load(mc/'saves'/'tianqi~'/'level.dat')['FML']['Registries']['minecraft:items']['ids']
(dest/'names.txt').write_text(''.join(f"{int(k['V'])}={k['K']}\n" for k in sorted(ids,key=lambda s:int(s['V']))),encoding='utf-8')
for f in ['InvTweaks.cfg','InvTweaksRules.txt','InvTweaksTree.txt']:
 data=(src/f).read_text(encoding='utf-8-sig')
 if f.endswith('.cfg'):
  data='# Jurassic 背包整理，兼容原包快捷键名称，组合用 +，多个组合用逗号分隔。\n'+'\n'.join(s for s in data.splitlines() if s and not s.startswith(('#','version=')))+'\n'
 elif f.endswith('Rules.txt'):
  data="""# 背包区域 A、B、C 各有九格。D 为快捷栏，1 到 9 从左向右。
# LOCKED 固定常规整理位置，FROZEN 禁止规则调动。每行一条规则。
# 例如 D1 sword、A edibleFood、1 ironPickaxe、A1-C4 blocks、B2 35-14。
# 在区域后加 r 倒序，矩形加 v 按列。切换方案时使用名称单独成行，末尾加英文冒号。
# 支持关键词、旧包数字编号、注册名、#标签与 AUTOREFILL 关键词。操作前自动重读修改。
"""+'\n'.join(x for x in data.splitlines() if x and x[0] not in '#|=')+'\n'
 (dest/(f+'.txt' if f.endswith('cfg') else f)).write_text(data,encoding='utf-8')
print(len(ids),[p.name for p in dest.iterdir()])

