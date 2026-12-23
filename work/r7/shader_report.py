"""按实机日志、装入包的 SHA-256、显卡程序和实拍像素核对每个光影包。只读游戏文件。"""
from pathlib import Path
import io,sys,re,json,datetime,collections
from checkpoint import safeput,enc,sha,digest,W
from PIL import Image
import numpy as np
R=W/'r7'
G=W/'rig7'
DIMS=['DAY','NETHER','END']
def load(p):return json.loads(p.read_text(encoding='utf-8-sig'))
def analyze(raw):
 with Image.open(io.BytesIO(raw)) as im:
  assert im.format=='PNG' and im.width>=300 and im.height>=200
  pixels=np.asarray(im.convert('RGB'))
  dark=(pixels.max(axis=2)<8).mean()
  white=(pixels.min(axis=2)>247).mean()
  gray=pixels@np.array([0.2126,0.7152,0.0722],dtype=np.float32)
  center=gray[im.height//4:-im.height//4,im.width//4:-im.width//4]
  color=(pixels[:,:,0].astype('int32')//8)*1024+(pixels[:,:,1].astype('int32')//8)*32+pixels[:,:,2]//8
  fraction=np.bincount(color.reshape(-1)).max()/color.size
  # 纯色占比与中心方差都参与筛查，暗色场景留给人工判断。
  suspect=bool(fraction>.88 or gray.std()<4 or center.std()<2.5 or dark>.79 or white>.79)
  return {'图片SHA256':sha(raw),'尺寸':[im.width,im.height],'均亮':round(float(gray.mean()),2),'标准差':round(float(gray.std()),2),
    '中央标准差':round(float(center.std()),2),'近黑':round(float(dark),4),'近白':round(float(white),4),'主色占比':round(float(fraction),4),'待目检':suspect}
def checkshot(log,filename):
 src=G/'screenshots'/filename
 dest=R/'shader-evidence'/log.stem/filename
 if not dest.is_file():
  if not src.is_file():return {}
  # 重测时禁止把新图错配到旧日志。使用 Windows 的实际创建时间和退出写入时间。
  if not log.stat().st_ctime-3<=src.stat().st_mtime<=log.stat().st_mtime+3:return {}
  data=src.read_bytes()
  try:res=analyze(data)
  except Exception as err:
   print('图片待检查',filename,str(err)[:100])
   return {}
  safeput(dest,data)
  safeput(dest.with_suffix('.json'),enc(res))
 else:
  res=load(dest.with_suffix('.json'))
  assert digest(dest)==res['图片SHA256']
 return res
def records():
 rows={}
 reports=[]
 logs=load(R/'run_state.json')
 packs=sorted((p.name for p in (G/'shaderpacks').glob('*.zip')),key=lambda n:n.encode('utf-16-be'))
 assert len(packs)==75,len(packs)
 hashes={k:digest(G/'shaderpacks'/k)for k in packs}
 manual=load(R/'shader_report_visual.json')if (R/'shader_report_visual.json').is_file()else{}
 for name,rec in logs.items():
  m=re.fullmatch('shaderui-s([0-9]+)-([0-9]+)',rec['场景'])
  log=W/name
  if not m or rec['结束码'] is None or not log.exists():continue
  a,b=map(int,m.groups())
  build=load(R/'builds'/(rec['候选摘要']+'.json'))['游戏文件']
  txt=log.read_text(encoding='utf8',errors='replace')
  lines=txt.splitlines()
  markers=[s.split('JC_QA ',1)[1]for s in lines if 'JC_QA 'in s]
  issue=collections.defaultdict(list)
  warn=collections.Counter()
  network=collections.Counter()
  active='启动'
  for s in lines:
   if 'JC_QA SWEEP_BEGIN 'in s:active=s.split('JC_QA SWEEP_BEGIN ',1)[1].split(' ',1)[0]
   if 'JC_QA SWEEP_END 'in s:active='切换'
   if 'MTSERROR: Welcome to MTS VERSION:'in s:continue
   # 皮肤披风下载和离线登录不依赖 GPU，也不能抹去，单独保留每批的网络问题。
   if '[minecraft/DownloadingTexture]' in s and "Couldn't download http texture:" in s and 's.optifine.net' in s:
    network['OptiFine 披风服务器不可达']+=1
    continue
   if '[minecraft/Minecraft]' in s and 'Failed to verify authentication' in s:
    network['离线验收账号未通过联网认证']+=1
    continue
   if ('/ERROR]'in s or '/FATAL]'in s or ('JC_QA 'in s and ' FAILURE'in s)
     or re.search(r'GL (?:error|invalid)|(?:error|failed) (?:compiling|linking)|GL_INVALID_|Invalid program|(?:shader|program) (?:compilation|linking) failed|Framebuffer.{0,15}incomplete',s,re.I)):
    issue[active].append(s.split(']: ')[-1][:210])
   if '/WARN]'in s and '[Shaders]'in s:warn[s.split('[Shaders]')[-1].strip()[:154]]+=1
  ok=rec['结束码']==0 and 'Stopping!' in txt and all(z in markers for z in ['SWEEP_LIST OK','SWEEP_RESET OK','SHADER_RETURN OK','RETURN OK'])
  gpu=next((s.split('OpenGL: ',1)[-1] for s in lines if '[OptiFine] OpenGL: 'in s),'未知')
  reports.append({'日志':name,'场景':rec['场景'],'显卡':gpu,'候选摘要':rec['候选摘要'],'退出码':rec['结束码'],'启动并返回默认光影':ok,
    '错误':dict(issue),'警告':dict(warn),'联网提示':dict(network)})
  marks=set(markers)
  for i in range(a,b+1):
   p=packs[i-1]
   key='shaderpacks/'+p
   if build.get(key)!=hashes[p]:continue
   for dim in DIMS:
    code=f'{i:02d}_{dim}'
    shot='QA-sweep-'+code+'.png'
    opened=f'SWEEP_BEGIN {code} {p}'in marks and f'SWEEP_SET_{code} OK'in marks
    programs=next((s.split(' ',2)[2]for s in markers if s.startswith('SWEEP_VIEW '+code+' ')),'')
    programs={k:int(v)for k,v in re.findall('([A-Za-z]+)=([0-9]+)',programs)}
    valid=programs.get('programs',0)>0 and f'SWEEP_PROGRAMS_{code} OK'in marks
    saved=any(s.startswith('SWEEP_SHOT '+code+' ')and s.endswith(shot)for s in markers)
    pic=checkshot(log,shot)if saved else{}
    opinion=manual.get(pic.get('图片SHA256',''),{})
    checked=bool(pic) and (opinion.get('通过',not pic.get('待目检',True)))
    err=issue.get(code,[])+issue.get('启动',[])+issue.get('切换',[])
    dims=next((s.split(" ",2)[2] for s in markers if s.startswith("SWEEP_DIMS "+code+" ")),"")
    rows[code]={'维度与等待':dims,'编号':i,'场景':dim,'文件':p,'SHA256':hashes[p],'日志':name,'候选摘要':rec['候选摘要'],'装入':opened,'程序':programs,
        '程序有效':valid,'渲染错误':err,'截图':shot if pic else None,**pic,'复核':opinion,
        '通过':bool(ok and opened and valid and checked and not err)}
 outcomes=[rows[k]for k in sorted(rows)]
 misses=[f'{i:02d}_{d}'for i in range(1,len(packs)+1)for d in DIMS if f'{i:02d}_{d}'not in rows]
 complete=[p for i,p in enumerate(packs,1)if all(rows.get(f'{i:02d}_{d}',{}).get('通过')for d in DIMS)]
 report={'核查范围':'按 Java 文件名顺序，在 1.16.5 客户端内切换真实光影。每包记录主世界白天、下界、末地各一张实拍。检查退出、文件哈希、OpenGL 有效程序与画面。后处理包可以缺少部分渲染阶段。此结果仅指本机与所测场景。','包数':len(packs),'三场景通过包数':len(complete),'检查数':len(rows),'通过数':sum(x['通过']for x in outcomes),'缺项':misses,'批次':reports,'实测':outcomes}
 safeput(R/'shader_report.json',enc(report))
 for r in reports:print(r['场景'],r['日志'],r['启动并返回默认光影'],'错误',sum(map(len,r['错误'].values())),'警告类型',len(r['警告']))
 print('核到',len(rows),'通过',report['通过数'],'三场景全过',len(complete),'待测',len(misses))
 for k,r in list((k,v)for k,v in rows.items()if not v['通过'])[:18]:
  print(k,r['装入'],r['程序有效'],r['渲染错误'][:1],r.get('均亮'),r.get('标准差'),r.get('主色占比'),r.get('待目检'))
 if '--strict'in sys.argv and len(complete)!=len(packs):sys.exit(1)
if __name__=='__main__':records()
