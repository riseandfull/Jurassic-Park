import json
from pathlib import Path
p=Path("work/r7/inventory.json")
rows=json.loads(p.read_text(encoding="utf-8-sig"))
row=rows[39]
row["新说明"]="新增 59 种化石和 59 种新鲜骨骼、按时代分布的矿层、21 条植物培养线、9 台设备界面、多路测序与孵化、自动管道、三张唱片和十一幅壁画。恢复七种恐龙的成长、性别、觅食、群居、指令、驮包、遗骸、扑击与喷毒，沿用旧骨骼动作、中文物种手册和六项进度。保留原本地实验线兼容，未注册的旧杂交种不生成。旧档跨大版本没有自动转换。"
row["验收"]=["隔离世界新建并重读。7×7 加速加工、21 条植物线、骨骼、地层、壁画、战利品、车座、喂食、攻击、存读、多路设备阻塞及孵化器与手册界面通过。未逐帧对比全部动作和长期 AI。","binoui1 run683393469278600.log 重载后原实验室确实遮挡视线，独立空中通道中可以看见猎物，DINO_ATTACK 和 DINO_LIFE 通过。"]
p.write_text(json.dumps(rows,ensure_ascii=False,indent=2),encoding="utf8")
print(row["项目"])
