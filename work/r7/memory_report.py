"""从工作状态、逐项验收、实际 JAR 和测试日志，生成可独立接续的中文记忆。"""
import datetime,hashlib,json,os,re,sys
from pathlib import Path
W=Path(__file__).resolve().parents[1]
R=W/'r7'
ROOT=W.parent
OLD=Path(r'D:\Minecraft\Hello Minecraft Launcher\Jurassic')
NEW=OLD.with_name('Jurassic-1.16.5')
GAME=NEW/'.minecraft/versions/Jurassic-1.16.5'
DEST=[ROOT/'outputs'/'开发记忆',NEW/'升级记录'/'开发记忆']
SOURCE=R/'记忆'
def read(p):
 return json.loads(p.read_text('utf-8-sig'))
def save(p,b):
 if isinstance(b,str):b=b.replace('§','\x60').encode('utf8')
 p.parent.mkdir(parents=True,exist_ok=True)
 tmp=p.with_name(p.name+f'.writing-{os.getpid()}')
 with tmp.open('wb') as f:
  f.write(b);f.flush();os.fsync(f.fileno())
 assert tmp.read_bytes()==b
 tmp.replace(p)
def dump(x):return json.dumps(x,ensure_ascii=False,indent=2).encode('utf8')
def digest(p):
 with p.open('rb') as f:return hashlib.file_digest(f,'sha256').hexdigest()
def clean(s):return str(s).strip().replace('|','｜').replace('\n',' ')
def files(d):return {p.name:digest(p) for p in sorted(d.glob('*.jar')) if p.name.lower()!='jc-qa.jar'}
def logs():
 out=[]
 index=read(R/'run_state.json') if (R/'run_state.json').exists()else{}
 for f in sorted(W.glob('run*.log'),key=lambda p:p.stat().st_mtime):
  data=f.read_text(encoding='utf8',errors='replace')
  record=index.get(f.name,{})
  if 'JC_QA ' not in data and not record:continue
  match=re.search('QA_Jurassic_1165_07_([a-zA-Z0-9_-]+)',data)
  if not match and not record:continue
  scenes=list(re.finditer(r'(?m)^.*?JC_QA SCENE ([a-z0-9_-]+)\s*$',data))
  names=[m[1] for m in scenes] or [record.get('场景') or match[1]]
  sections=[m.start()for m in scenes]or[0]
  for n,case in enumerate(names):
   excerpt=data[sections[n] if n else 0:sections[n+1] if n+1<len(names) else len(data)]
   marks=[s.split('JC_QA ',1)[1]for s in excerpt.splitlines()if 'JC_QA ' in s]
   success=sorted(set(m.split()[0]for m in marks if re.match('^[A-Z0-9_]+ .*OK$',m)))
   fails=sorted(set(m.split()[0] for m in marks if ' FAILURE' in m))
   if '/FATAL]' in excerpt:fails.append('FATAL')
   out.append(dict(场景=case,候选摘要=record.get('候选摘要'),日志=f.name,段=n+1,退出码=record.get('结束码'),记录时间=datetime.datetime.fromtimestamp(f.stat().st_mtime).astimezone().isoformat(timespec='seconds'),通过=success,失败=fails,返回='JC_QA RETURN OK' in excerpt,停止='Stopping!' in data))
 return out
def make():
 s=read(R/'progress_state.json')
 rows=read(R/'inventory.json');assert len(rows)==62
 live=files(GAME/'mods');rig=files(W/'rig7/mods');base=files(W/'baseline06/mods')
 staged=sorted(k for k,v in rig.items()if live.get(k)!=v)
 removed=sorted(k for k in live if k not in rig)
 changed=sorted(k for k in set(live)|set(base) if base.get(k)!=live.get(k))
 now=datetime.datetime.now().astimezone().isoformat(timespec='seconds')
 tests=logs()
 latest={}
 for rec in tests:
  latest[rec['场景']]=rec
 log=Path(read(W/'pid.json')['log']).name
 record=next((r for r in reversed(tests) if r['日志']==log),None)
 current=log+'，'+('已记录返回菜单及停止' if record and record['返回'] and record['停止'] else '可能仍在运行或已中断，请查进程与日志末尾')
 if record and record['退出码'] is not None:current=log+'，进程已退出，返回码 '+str(record['退出码'])
 if record and record['失败']:current+='，其中未通过 '+', '.join(record['失败'])
 if record and record['场景']:current=record['场景']+'，'+current
 progress={int(k):v for k,v in s['进行中'].items()}
 done=[];active=[];official=[];checks=[]
 for i,row in enumerate(rows,1):
  evidence=row['验收'] if isinstance(row['验收'],list)else[row['验收']]
  if i in progress:status='继续处理';active.append(i)
  elif row['新说明'] and evidence:status='已核对' if i in (35,42,43) else '已完成本阶段';done.append(i)
  else:status='已装，待专项核对';official.append(i)
  names=list(row['部署文件'])
  if i==58:names+=sorted(k for k in rig if k.lower().startswith('sereneseasons-') and k not in names)
  if i==28:names+=sorted(k for k in rig if k.lower().startswith('jurassic-mfs-') and k not in names)
  where='依赖内置或已退役' if not names else '测试包与正式包一致' if all(k in rig and rig[k]==live.get(k) for k in names) else '仅测试实例有新版' if all(k in rig for k in names) else '需核对文件'
  checks.append(dict(序号=i,项目=row['项目'],原文件=row['原文件'],方式=row['去向'],阶段=status,文件核对=where,候选文件=names,功能=row['新说明']or row['旧说明'] or '已配套目标版本。尚未逐项验证全部玩法。',验收=evidence,后续=progress.get(i,'')))
 pages=['00 从这里继续.md','01 已完成与验证.md','02 未完成和下一步.md','03 原包62项对照.md','04 游戏测试记录.md','05 恢复与交付.md','06 同版模组专项.md']
 docs={}
 def page(n,title,body):
  docs[pages[n]]='# '+title+'\n\n更新于 '+now+'　·　'+'　'.join('['+k[:2]+k[3:-3]+']('+k.replace(' ','%20')+')' for k in pages if k!=pages[n])+'\n\n'+body.strip()+'\n'
 import mod_report
 mods=mod_report.gather()
 page(6,'同版模组专项',mod_report.render(mods))
 def listing(ids):return '、'.join(str(i)+' '+rows[i-1]['项目']for i in ids)or '无'
 page(0,'Jurassic 1.16.5 续接入口',f"""
**{s.get('优先级','先完成模组。')}**

## 现在做到哪里

本版按实际模组和材质检查，专项通过 {mods['通过']}/{mods['总数']}。第 06 页逐组列出本版失败、待测和已通过结果。

{s['当前阶段']}

{s['最近结论']}

| 进度 | 数量 | 如何理解 |
| --- | ---: | --- |
| 本阶段已完成或已核对 | {len(done)} | 逐项结论与证据见 01，含依赖核查 |
| 补功能或复测中 | {len(active)} | 逐项缺口见 02 |
| 已配套，待专项核对 | {len(official)} | 已有目标版本，不能据此认定全部玩法通过 |
| 原包合计 | {len(rows)} | 按原包条目计数，包含合并与拆分 |

最近启动记录为 §{current}§。日志中的返回菜单标志不能代替检查各项断言。

正式目录现有 {len(live)} 个 JAR，隔离候选有 {len(rig)} 个（排除测试插件）。按 SHA-256 比对，候选中有 {len(staged)} 个文件新增或不同。正式目录相对本轮起点有 {len(changed)} 个 JAR 名称或内容变化。**以此文件的交付状态和实际哈希为准。**

## 接续时先做什么

1. 读 02 的清单和最近一份测试记录，核对工作区里的更新。若中断后已经有新日志，优先以新日志为准。
2. 工作根目录是 §{ROOT}§。进度源在 §work/r7/progress_state.json§、§work/r7/inventory.json§ 与 §work/r7/swarm§。最近开发笔记见 §work/r7/进度.md§ 末尾，前文旧时限与历史计划只作参考。
3. {s['下一步'][0]}
4. 最新安全备份名称见相邻 §开发检查点/最新.txt§。工作目录通常比备份更新，恢复方法见 05。
 
## 原始目标

保留个人原包，完整升级模组、材质和光影到 Minecraft 1.16.5。优先用上游合适版本，缺少的功能按原包恢复。需要实际游戏验证、后续可复建源码、中文升级总结和防中断记录。
""")
 evidence=[]
 for i in done:
  row=checks[i-1]
  evidence+=['## '+str(i)+'　'+row['项目'],row['功能'],'\n'.join('- '+str(e)for e in row['验收'])]
 page(1,'已完成与验证','以下按本轮已有证据归档。旧记录中的功能限制仍需保留，最新修改还要通过最终整包回归。各项是否已部署见 03。\n\n'+'\n\n'.join(evidence))
 work=['## 接下来按优先级处理']+[f'{i}. {v}' for i,v in enumerate(s['下一步'],1)]
 work+=['','## 仍在处理的功能','']
 for i in active:
  r=checks[i-1];work+=['### '+str(i)+'　'+r['项目'],'',r['后续'],'']
  if r['验收']:work+=['已验证的部分包括 '+' '.join(r['验收']),'']
 work+=['## 已配套但没有独立完成结论','',listing(official),'','## 协作与交接','']
 for name,what in s['分工'].items():work.append('- §'+name+'§　'+what)
 work+=['','这些是任务归属。额度中断会结束运行中的协作进程，重启后先核对是否仍在运行。','']
 for note in sorted((R/'swarm').glob('*/进度.md')):
  lines=[s for s in note.read_text('utf-8-sig',errors='replace').splitlines() if s.strip() and not s.startswith('#')]
  if lines:work+=['### '+note.parent.name,'','原始记录位于 §'+note.relative_to(W).as_posix()+'§。最新一段如下。','',lines[-1],'']
 page(2,'未完成和下一步','\n'.join(work))
 table=['| 编号 | 原模组 | 阶段 | 实际文件 | 处理方式 |','| ---: | --- | --- | --- | --- |']
 for x in checks:table.append('| '+str(x['序号'])+' | '+' | '.join(clean(x[k])for k in ['项目','阶段','文件核对','方式'])+' |')
 table+=['','## 逐项对应的文件','']
 for x in checks:
  table+=['### '+str(x['序号'])+'　'+x['项目'],'','旧文件 §'+x['原文件']+'§','',('候选文件 '+'、'.join('§'+k+'§' for k in x['候选文件'])) if x['候选文件'] else '无单独成品。','',x['功能'],'']
  if x['后续']:table+=['待处理　'+x['后续'],'']
 page(3,'原包 62 项对照','按原包文件编号保持顺序。文件一致指该条目对应的 JAR，配置、资源和玩法须分别验收。\n\n'+'\n'.join(table))
 results=['最近启动记录为 §'+current+'§。','',
 '以下直接读取工作目录的游戏日志。通过列是记录为 OK 的不同标记数，含界面与步骤。历史失败会保留，同一场景以最新同条件复测为准。部分主菜单、旧轮次和不含场景名的日志未列入。','',
 '| 场景 | 本地时间 | 通过 | 失败标记 | 返回与停止 | 进程码 | 日志 |','| --- | --- | ---: | --- | --- | ---: | --- |']
 for t in reversed(tests):
  results.append('| '+t['场景']+' | '+t['记录时间'][5:19].replace('T',' ')+' | '+str(len(t['通过']))+' | '+(', '.join(t['失败'])or '无')+' | '+('均已记录' if t['返回'] and t['停止'] else '缺标志')+' | '+(str(t['退出码']) if t['退出码'] is not None else '—')+' | §'+t['日志']+'§'+(' · 第 '+str(t['段'])+' 段' if t['段']>1 else '')+(' · '+t['候选摘要'] if t.get('候选摘要') else '')+' |')
 page(4,'游戏测试记录','\n'.join(results))
 recover=['## 目录和保护范围','',f'- 旧包 §{OLD}§',f'- 正式实例 §{GAME}§',f'- 测试实例 §{W/"rig7"}§',f'- 本轮起点 §{W/"baseline06"}§','']
 recover+=['- '+a for a in s['约束']]
 recover+=['','## 手动保存和校验','', '在工作根目录的 PowerShell 中运行以下命令。保存时会重新生成记忆、写入独立源码 ZIP 和按 SHA-256 去重的已编译本地模块。正常情况下两处的校验统计应完全相同。','',
 '§§§powershell','python -X utf8 work/r7/checkpoint.py "本轮已完成的功能与测试"','python -X utf8 work/r7/checkpoint.py --verify','§§§','',
 '工作区记录和新版升级记录各有一份。查看两处 §开发检查点/最新.txt§，按同名 JSON 清单定位源码和模块。只在工作区损坏时解压到新目录，核对内容后再按需恢复。保留比检查点更新的成果。不要把 §.jar.part§ 或测试模块整体复制到正式实例。','',
 '这份备份保护已落盘的项目代码、记录和本地构建。尚未写盘的内容、个人世界、账号、官方原包、依赖缓存与全部原始日志不在快照内。若保存过程中断，仍可按上一个通过校验的检查点恢复。','',
 '## 继续构建','', '开发工具参数见 §work/r7/env.txt§，游戏测试入口是 §work/run7.py§ 和 §work/qa/Smoke.java§。先检查 §work/pid.json§ 所记进程与日志。只运行一个游戏测试实例。各协作目录的 §进度.md§ 记录独立编译方式，主工作区统一拷贝并比对 JAR。','',
 '整合各组已完成的结论使用 §python -X utf8 work/r7/merge_report.py forest aa survival tconstruct world§。在更新 §progress_state.json§ 后执行手动保存。正式复建入口为 §work/source_release.py --test§，应按最新组别校准输入及输出清单。','',
 '## 正式交付核对','',f'- 候选和正式版相比，有 {len(staged)} 个新增或不同的文件。'+('、'.join('§'+n+'§'for n in staged) if staged else ''),f'- 正式版独有 {len(removed)} 个文件。'+('、'.join('§'+n+'§'for n in removed) if removed else ''),f'- 本轮正式包起点与当前正式目录的差异共 {len(changed)} 项。','- 需要单独核对配置、资源和着色器，生成回退包，校验无测试插件，完成实际启动和退出。']
 page(5,'恢复与交付','\n'.join(recover))
 obj={'同版模组专项':mods,'记录时间':now,'工作区':str(ROOT),'正式实例':str(GAME),'当前进度':s,'统计':{'已完成本阶段或已核对':len(done),'继续处理':len(active),'待专项核对':len(official)},'逐项':checks,'测试':tests,'最近启动日志':log,'正式模块SHA256':live,'隔离候选SHA256':rig,'正式目录与起点差异':changed}
 docs['工作记忆.json']=dump(obj)
 blobs={k:v.replace('§','\x60').encode('utf8') if isinstance(v,str)else v for k,v in docs.items()}
 for k,v in blobs.items():save(SOURCE/k,v)
 return blobs
def publish():
 for d in DEST:
  for f in sorted(SOURCE.iterdir(),reverse=True):
   if f.is_file() and f.suffix in ('.md','.json'):save(d/f.name,f.read_bytes())
 for p in SOURCE.iterdir():
  if p.suffix in ('.md','.json'):assert all(digest(p)==digest(d/p.name)for d in DEST)
 save(ROOT/'续接入口.md',"""# Jurassic 1.16.5

[Claude 交接文档](docs/交接文档.md)　[提示词](docs/给Claude的提示词.md)

会话中断后先读 [当前进度](work/r7/记忆/00%20从这里继续.md) 和 [剩余任务](work/r7/记忆/02%20未完成和下一步.md)。

[完成记录](work/r7/记忆/01%20已完成与验证.md)　[62 项对照](work/r7/记忆/03%20原包62项对照.md)　[测试结果](work/r7/记忆/04%20游戏测试记录.md)　[恢复与交付](work/r7/记忆/05%20恢复与交付.md)　[当前模组专项](work/r7/记忆/06%20同版模组专项.md)

优先补齐未完成的模组，光影在模组之后。实际代码在 §work§。优先保留比最近检查点更新的文件。旧包、个人存档和测试目录分开。
""")
if __name__=='__main__':
 make();publish()
 state=read(SOURCE/'工作记忆.json')
 print('双份记忆验证成功',state['统计'],'存档测试记录',len(state['测试']))

