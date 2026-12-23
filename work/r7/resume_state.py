"""确认上一场隔离联测已随会话意外终止。只记中断，绝不代填成功退出码或结束任何进程。"""
from checkpoint import W,safeput,enc
from pathlib import Path
import sys,json,datetime,subprocess,time
def load(p):return json.loads(p.read_text(encoding='utf-8-sig'))
def resume():
 pid=load(W/'pid.json')
 logs=W/'r7/run_state.json'
 rows=load(logs)
 log=Path(pid['log'])
 assert log.parent.resolve()==W.resolve()and log.exists()
 rec=rows[log.name]
 if rec.get('结束码') is not None or rec.get('已中断'):return
 assert rec['进程']==pid['pid']
 script=r"""$ErrorActionPreference='Stop'
 $process=Get-CimInstance Win32_Process | Where-Object {($_.Name -in 'java.exe','javaw.exe' -and ($_.CommandLine -match 'rig7' -or $_.ProcessId -eq PIDNUM)) -or ($_.Name -eq 'python.exe' -and $_.CommandLine -match '(game_batch|run7)\.py')}
 if ($process){exit 1}
 """.replace('PIDNUM',str(int(rec['进程'])))
 subprocess.run(['powershell.exe','-NoProfile','-Command',script],check=True,creationflags=subprocess.CREATE_NO_WINDOW)
 assert time.time()-log.stat().st_mtime>90,'刚结束的日志，等写入方先记录'
 rec.update(已中断=True,中断说明='进程已不在，日志没有退出码。须重跑，禁止计入成功。',复核时间=datetime.datetime.now().astimezone().isoformat(timespec='seconds'))
 if rec['场景'].startswith('shaderui'):
  cfg=W/'rig7/optionsshaders.txt'
  if cfg.read_text('ascii').strip()=='shaderPack=Chocapic13_V9_Ultra.zip':safeput(cfg,b'shaderPack=OFF\n')
 safeput(logs,enc(rows))
 print(log.name,rec['场景'],'确认为中断，退出码留空')
if __name__=='__main__':resume()
