"""按已安装模组反查当前类的公开接口和 SRG 名称，供测试用。"""
from pathlib import Path
import sys,re,subprocess,zipfile,json,os
W=Path(__file__).resolve().parents[1]
out=W/'r7'/'inspect'
out.mkdir(exist_ok=True)
cp=(W/'compilecp.txt').read_text(encoding='utf8').strip()+';'+str(W/'rig7/mods/*')
java=Path(r'E:\All_Java\jdk1.8.0_261\bin\javap.exe')
classes={}
for p in (W/'rig7/mods').glob('*.jar'):
 with zipfile.ZipFile(p) as z:
  for k in z.namelist():
   if not k.endswith('.class'):continue
   cls=k.split('/')[-1][:-6]
   classes.setdefault(cls,[]).append(k[:-6].replace('/','.'))
names=sys.argv[1:]
if not names:names='BouncingBallsItems BouncingBallItem ItemBouncingBall BouncingBall EnderBouncingBall EggBouncingBall SlimeBouncingBall FireResistantBouncingBall PrismarineBouncingBall SnowBouncingBall DynamicLights PlayerSelfLightSource DroppedItemsLightSource DynamicLightSourceContainer Frequency TileEnderChest TileEnderTank EnderStorageManager ItemEnderPouch EnderItemStorage TileUncolossalChest TileColossalChest ChestMaterial ColossalChest ChestWall Interface ItemUpgradeTool BlockRecycler TileRecycler ItemDisk RecyclerMenu ItemSimilsax GrassDrops DropEntry DropConfig SlotQueryGenerator ScreenSlotActions SlotQueryController MenuItemStacks WhatsThatSlot'.split()
todo=[]
for x in names:
 if '.'in x:todo.append(x)
 elif x in classes:todo.extend(classes[x])
 else:print(x,'未匹配')
for i in range(0,len(todo),12):
 batch=todo[i:i+12]
 res=subprocess.run([java,'-J-Dfile.encoding=UTF-8','-J-Duser.language=en','-classpath',cp,'-c','-p',*batch],stdout=subprocess.PIPE,stderr=subprocess.STDOUT).stdout.decode('utf8','replace')
 for chunk in re.split(r'(?m)(?=^Compiled from )',res):
  if not chunk.strip():continue
  m=re.search(r'(?m)^.*?\b(?:class|interface|enum) ([\w$.]+)',chunk)
  if not m:print(chunk[:95]);continue
  name=m[1]
  text=re.sub(r'(\b[a-z][\w$]*/)+(?=[A-Z])','',chunk)
  text=re.sub(r'(\b[a-z][\w$]*\.)+(?=[A-Z])','',text)
  (out/(name+'.txt')).write_text(text,encoding='utf8')
  (out/(name+'.api')).write_text('\n'.join(line for line in text.splitlines() if re.match(r'^  [^ ]',line)),encoding='utf8')
print('已检查',len(todo),'类')

