"""三个移植模组独立构建，不接触正式交付和联测目录。"""
from pathlib import Path
import os,sys,runpy,subprocess,zipfile,json
out=Path(__file__).resolve().parent
work=out.parents[2]
stage=out/'reference/stage'
stage.mkdir(parents=True,exist_ok=True)
os.environ['LOCAL_PORT_OUT']=str(stage)
args=sys.argv[1:] or ['totemic','immersive','sonar']
sys.argv=[str(work/'local/build.py')]
task=runpy.run_path(sys.argv[0])
for key in args:
 if key=='qa':
  subprocess.run([task['compiler'],'-encoding','UTF-8','-proc:none','-cp',task['cp']+';'+str(stage/'*')+';'+str(work/'qa/classes'),'-d',str(out),str(work/'qa/Checks.java'),str(out/'WorldPortChecks.java')],check=True)
  print('世界组独立 QA 编译通过')
  continue
 task[key]()
 jar=task[key].__globals__['jar']
 with zipfile.ZipFile(jar) as z:
  assert len(z.namelist())==len(set(z.namelist()))
  files=[n for n in z.namelist() if n.endswith('.json')]
  for n in files:json.loads(z.read(n))
  print('JSON 检查通过',len(files),'个。')
