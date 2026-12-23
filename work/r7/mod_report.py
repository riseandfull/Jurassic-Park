"""按实际模组与材质内容汇总可续接的第七轮专项，光影单列，不混入模组通过数。"""
import sys,re,hashlib,datetime,json,collections
from pathlib import Path
import test_release as tests
from release7 import R,W,read,enc,safeput
TITLES={
    'labui':'侏罗纪实验室、JEI 与退料','parkui':'恐龙成长、避险、园区和中文','forestportui':'林业职业、农场和村民交易',
    'tinkerui':'匠魂工具、旧机器、双书','aaui':'AA 工具、能量与手册','aaextra':'AA 附属交互','aamachines':'AA 整机接口','aajei':'AA 配方查询与跳书',
    'menuui':'轮盘与飞艇按键、菜单存取','utilityui':'工具与按键兼容','survivalui':'饮食、季节、净水与口渴','lightui':'手持和落地动态光',
    'storageui':'上游储物、实用设备和本地皮肤','mfsuikey':'飞行模拟器与驾驶按键','forestui':'林业界面','placeui':'物品摆放','binoui':'望远镜书签与重读',
    'guideui':'恐龙手册','worldui':'图腾、沉浸工艺、野牛','sortui':'背包整理','drillui':'掘进机','droneui':'无人机',
    'clinicui':'义体诊疗与手术','geneui':'基因工业与 JEI','graveui':'墓碑','bookui':'指南书、箭矢','switchui':'多结果配方',
    'foodui':'食物与营养','shearui':'剪毛','shieldui':'苹果盾','durui':'耐久显示','itemui':'物品交互','fieldui':'野外工具'}
assert set(TITLES)==set(tests.FAMILIES)-{'shaderui'}
def fmt(s):return str(s).replace('|','｜').replace('\n',' ')
def gather():
    current=read(R/'last_game_build.json')
    ident=current['编号']
    game=tests.gameplay(current)
    sign=hashlib.sha256(enc(dict(sorted(game.items())))).hexdigest()
    rows=[r for r in tests.readruns() if r['组'] in TITLES]
    prev={};same={};pending={};last=None;repeat=[]
    for x in rows:
        k=x['组']
        if x['与候选模组和材质相同']:
            same[k]=x
            if x['本次通过'] and last and last['本次通过'] and last['场景']==x['场景'] and last['日志']==x['日志']:
                repeat.append(x['场景'])
        elif not(x['检查失败']or x['运行错误'])and x['退出码']==0 and x['返回']and x['停止']:prev[k]=x
        last=x
    for name,r in read(R/'run_state.json').items():
        if r.get('结束码')is not None or r.get('候选摘要')!=ident:continue
        for scene in r['场景'].split('+'):
            k=re.sub('[0-9]+$','',scene)
            if k in TITLES:pending[k]=('已中断，需重跑'if r.get('已中断')else '未收到退出码',name)
    checklist=[]
    for k,label in TITLES.items():
        row=same.get(k,{})
        errors=list(dict.fromkeys(row.get('检查失败',[])+row.get('运行错误',[])+row.get('缺少标记',[])))
        status='通过' if row.get('本次通过') else '需修复或复核' if row else '待测'
        log=row.get('日志','')
        if k in pending:status,log=pending[k]
        if row and (not row['返回']or not row['停止']or row['退出码']!=0):errors.append('返回或退出异常')
        if row and not row.get('与候选测试代码相同'):errors.append('测试源码另有更新')
        checklist.append({'组':k,'专项':label,'状态':status,'当前日志':log,'标记':len(row.get('成功标记',[])),
            '失败或补核':errors,'以前无错误的日志':prev.get(k,{}).get('日志',''),'场景':row.get('场景','')})
    return {'候选':ident,'实际模组与材质SHA256':sign,'通过':sum(1 for x in checklist if x['状态']=='通过'),'总数':len(TITLES),
            '连续重读':repeat,'专项':checklist,'仍需核查':[x['组'] for x in checklist if x['状态']!='通过']}
def render(a):
    q=a['专项']
    text=['**用户指定先补齐模组。光影排在模组之后。**','',
         f"当前候选 §{a['候选']}§，同版模组专项通过 **{a['通过']}/{a['总数']}**。重复进入同一世界并通过的场景为 "+('、'.join(a['连续重读'])or'暂无')+'。','',
         '只有实际模组和材质哈希相同、测试世界正常返回、进程完整退出、关键标记齐全且没有未分类运行错误，才计入当前通过数。末列保留不同版本的历史线索。专项不等于原模组总数，彼此有交叉。','',
         '## 当前失败与复查','']
    issues=[x for x in q if x['失败或补核']]
    if not issues:text.append('当前完成的进程中未见待复核断言。未退出和未运行的组仍待检查。')
    for x in issues:text.extend(['- '+x['组']+'　'+fmt(v) for v in x['失败或补核']])
    text+=['','## 逐组进度','','|场景前缀|专项|当前进度|不同成功标记|本版日志|旧版无错误日志|','|---|---|---|---:|---|---|']
    for x in q:text.append('| '+' | '.join(fmt(x[k])or'—'for k in ['组','专项','状态','标记','当前日志','以前无错误的日志'])+' |')
    text+=['','## 下次恢复','',
      '1. 查工作目录 work/r7/run_state.json、work/pid.json 和最后一份日志。核实隔离进程是否还在运行。绝不同时开两份测试游戏。',
      '2. 按第 02 页及表格优先处理失败、被中断、未运行的模组。启动前复核最新分组封存和已选配对。当前正在运行的进程使用自己的冻结版本。',
      '3. 用 python -X utf8 work/r7/mod_report.py 刷新命令行检查。需要同步两盘时跑 memory_report.py，连同源代码和候选成品一起备份则运行 checkpoint.py。',
      '4. 查看 work/r7/paired_state.json 获取已测分组编号。每次更新候选都以新哈希核验，旧版无错误标志只供定位问题。']
    return '\n'.join(text)
if __name__=='__main__':
    a=gather()
    safeput(R/'mod_report.json',enc(a))
    print('候选',a['候选'],'通过',a['通过'],'/',a['总数'],'连续重读',a['连续重读'])
    print('待核查',' '.join(a['仍需核查']))
    for x in a['专项']:
        if x['失败或补核']:print(x['组'],x['失败或补核'][:4])
    if '--strict'in sys.argv and (a['仍需核查']or not a['连续重读']):sys.exit(1)

