from base import *
sys.path.insert(0,str(W/'deps'))
from collections import Counter
import zlib,io,nbtlib,numpy as np
p=src/'.minecraft/saves/tianqi~'
level=nbtlib.load(p/'level.dat')
reg={int(a['V']):str(a['K']) for a in level['FML']['Registries']['minecraft:blocks']['ids']}
seen=np.zeros(4096,np.int64);ent=Counter();tile=Counter();errs=[];chunks=0
for path in sorted(p.rglob('*.mca')):
 r=path.read_bytes()
 for i in range(0,min(4096,len(r)),4):
  adr=int.from_bytes(r[i:i+3],'big')*4096
  if not adr:continue
  length=int.from_bytes(r[adr:adr+4],'big')
  try:
   b=zlib.decompress(r[adr+5:adr+4+length],wbits=47)
   d=nbtlib.File.parse(io.BytesIO(b))['Level']
   for sec in d.get('Sections',[]):
    ids=np.frombuffer(sec['Blocks'],dtype=np.uint8).astype(np.int32)
    if 'Add' in sec:
     extra=np.frombuffer(sec['Add'],dtype=np.uint8).astype(np.int32)
     ids[::2]|=(extra&15)<<8;ids[1::2]|=(extra>>4)<<8
    seen[:]+=np.bincount(ids,minlength=4096)
   ent.update(str(x['id']) for x in d.get('Entities',[]) if 'id' in x)
   tile.update(str(x['id']) for x in d.get('TileEntities',[]) if 'id' in x)
   chunks+=1
  except Exception as e:errs.append([path.name,i,str(e)[:70]])
counts=Counter({reg.get(i,'?'+str(i)):int(x) for i,x in enumerate(seen) if x})
mods=Counter()
for k,v in counts.items():mods[k.split(':')[0]]+=v
print(chunks,len(errs),mods,ent.most_common(10),tile.most_common(12),flush=True)
dump(W/'world.json',{'只读来源':str(p),'levelSHA1':sha(p/'level.dat'),'区块':chunks,'读取异常':errs,'各命名空间方块数':dict(mods.most_common()),'方块':dict(counts.most_common()),'实体':dict(ent.most_common()),'方块实体':dict(tile.most_common()),'单人背包物品ID':[str(i['id']) for i in level['Data']['Player']['Inventory']]})
