from base import *
sys.path.insert(0,str(W/'deps'))
from collections import Counter
import zlib,io,nbtlib,numpy as np
p=src/'.minecraft/saves/tianqi~'
level=nbtlib.load(p/'level.dat')
reg={int(a['V']):str(a['K']) for a in level['FML']['Registries']['minecraft:blocks']['ids']}
seen=np.zeros(65536,np.int64);chunks=0
for path in sorted(p.rglob('*.mca')):
 r=path.read_bytes()
 for i in range(0,min(4096,len(r)),4):
  adr=int.from_bytes(r[i:i+3],'big')*4096
  if not adr:continue
  length=int.from_bytes(r[adr:adr+4],'big')
  b=zlib.decompress(r[adr+5:adr+4+length],wbits=47)
  d=nbtlib.File.parse(io.BytesIO(b))['Level']
  for sec in d.get('Sections',[]):
   ids=np.frombuffer(sec['Blocks'],dtype=np.uint8).astype(np.int32)
   for key,shift in [('Add',12),('Data',0)]:
    if key=='Add':ids<<=4
    if key not in sec:continue
    extra=np.frombuffer(sec[key],dtype=np.uint8).astype(np.int32)
    ids[::2]|=(extra&15)<<shift;ids[1::2]|=(extra>>4)<<shift
   bins=np.bincount(ids);seen[:len(bins)]+=bins
  chunks+=1
data=[{'原ID':i,'原名':reg.get(i,'?'+str(i)),'各metadata数量':{str(j):int(n) for j,n in enumerate(group) if n}} for i,group in enumerate(seen.reshape(4096,16)) if sum(group)]
baseline=load(W/'world.json')
assert all(sum(row['各metadata数量'].values())==baseline['方块'][row['原名']] for row in data)
assert chunks==baseline['区块']
dump(W/'metabase.json',data)
print(chunks,len(data))

