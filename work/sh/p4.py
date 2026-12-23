from pathlib import Path
s=Path('ports/rebuild.py').read_text(encoding='utf8')
s=s.replace("  if id=='bullseye':",'''  if id=='inventorytweaks':
   for lang,caption in [('zh_cn','整理背包或箱子'),('en_us','Sort inventory or chest')]:
    data[f'assets/inventorytweaks/lang/{lang}.json']=serial({'invtweaks.key.sort':caption})
  if id=='bullseye':''')
s=s.replace("(args.out.parent/'mods-report.json')",'''rows.append(pack('inventorytweaks','InventoryTweaks','InventoryTweaks','Jimeo Wan, Kobata, Inventory Tweaks contributors','InventoryTweaks*.jar','按现有规则 D LOCKED 锁定快捷栏。背包和普通箱子中按 R 或中键按类别整理。箱子右上角依次是按行、按列、按注册名整理。Ctrl+Shift+左键转移同类物品。主手用尽或损坏后补充同类物品。','不解析旧版数字 ID 规则树及自定义快捷键组合，不处理任意第三方容器。若 JEI 抢占 R，使用中键或重新绑定按键。'))
(args.out.parent/'mods-report.json')''')
Path('ports/rebuild.py').write_text(s,encoding='utf8')
