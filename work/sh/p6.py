from pathlib import Path
s=Path('ports/rebuild.py').read_text(encoding='utf8')
s=s.replace("A.add_argument('--gravestone'", """A.add_argument('--forestry',type=Path,default=next((P.parent.parent/'b/mods').glob('forestry-*.jar'),None))
A.add_argument('--gravestone'""")
s=s.replace(" data={'META-INF",''' if id=='gendustry':
  meta+=\'\'\'[[dependencies.gendustry]]
modId="forestry"
mandatory=true
versionRange="[6.0.14,7)"
ordering="AFTER"
side="BOTH"
\'\'\'
 data={'META-INF''')
s=s.replace("  proc=subprocess.run",'''  if id=='gendustry':
   assert args.forestry and args.forestry.is_file(),'请用 --forestry 指定 Forestry 6.0.14'
   cp+=';'+str(args.forestry)
  proc=subprocess.run''')
s=s.replace("  if id=='inventorytweaks':",'''  if id=='gendustry':
   from gendustry_assets import generate
   generate(z,data,serial,model)
  if id=='inventorytweaks':''')
s=s.replace("(args.out.parent/'mods-report.json')",'''rows.append(pack('gendustry','Gendustry','Gendustry','bdew','Gendustry*.jar','使用 Forestry 6.0.14 蜜蜂 API。恢复基因样本、模板、双等位基因刻印、完整模板雄蜂复制、公开无附加条件的突变组合，以及加速下方模块上方蜂箱的工业模块。可接 FE 或右键红石粉供电。','以机器双手交互替代旧 GUI。采样不消耗原蜜蜂。刻印只处理单只未交配蜜蜂。工业模块依赖实际林业蜂箱。未重制全套升级卡、其他物种、液体处理线、配方参数、物流接口及旧世界转换。'))
(args.out.parent/'mods-report.json')''')
Path('ports/rebuild.py').write_text(s,encoding='utf8')
