"""预检本轮拟切换的光影，禁止以维度目录丢失的旧包继续生成无效结果。"""
from pathlib import Path
import re,zipfile
def layout(g,case):
 match=re.fullmatch(r'shaderui-s([0-9]+)-([0-9]+)',case)
 if not match:return
 first,end=map(int,match.groups())
 files=sorted((g/'shaderpacks').glob('*.zip'),key=lambda p:p.name.encode('utf-16-be'))
 assert 1<=first<=end<=len(files)==75
 for file in files[first-1:end]:
  with zipfile.ZipFile(file)as z:
   dims={m[1]for key in z.namelist()if(m:=re.match(r'^(shaders/world-?\d+/)',key))}
   if not dims.issubset(z.namelist()):raise SystemExit('光影维度目录尚未修正，先重新装入已复建的候选包。'+file.name)
if __name__=='__main__':layout(Path(__file__).resolve().parents[1]/'rig7','shaderui-s01-75')
