"""只读验收存档。按 1.16.5 的每个 long 独立填充规则还原完整区块内天然矿层和相关方块。"""
from pathlib import Path
from collections import Counter,defaultdict
import io,zlib,sys,json,re,hashlib
from checkpoint import W,safeput,enc
sys.path.insert(0,str(W/'deps'))
import nbtlib
import numpy as np
def scan(scene,dim='region'):
 assert re.fullmatch('[a-z0-9_-]+',scene) and dim in ('region','DIM-1/region','DIM1/region')
 root=W/'rig7/saves'/('QA_Jurassic_1165_07_'+scene)
 level=root/'level.dat'
 assert level.is_file()
 info=nbtlib.load(level)
 assert int(info['Data']['DataVersion'])==2586
 stats=defaultdict(Counter);status=Counter();chunks=set()
 for path in sorted((root/dim).glob('*.mca')):
  raw=path.read_bytes()
  if not raw:continue
  for i in range(1024):
   offset=int.from_bytes(raw[4*i:4*i+3],'big')*4096
   if not offset:continue
   n=int.from_bytes(raw[offset:offset+4],'big')
   assert 0<n<=(raw[4*i+3]*4096-4) and raw[offset+4]==2,(path,i,n)
   data=nbtlib.File.parse(io.BytesIO(zlib.decompress(raw[offset+5:offset+4+n])))
   if 'Level' not in data:continue
   chunk=data['Level']
   state=str(chunk.get('Status','?'))
   status[state]+=1
   if state!='full':continue
   key=int(chunk['xPos']),int(chunk['zPos'])
   assert key not in chunks
   chunks.add(key)
   for section in chunk.get('Sections',()):
    if 'Palette' not in section:continue
    pal=[str(o['Name']) for o in section['Palette']]
    keep={j:key for j,key in enumerate(pal) if key.startswith(('jurassicraft:','jurassic_tconstruct:','actuallyadditions:black_quartz_ore','tconstruct:cobalt_ore','minecraft:diamond_ore','minecraft:coal_ore'))}
    if not keep:continue
    base=int(section['Y'])*16
    if len(pal)==1:
     for y in range(base,base+16):stats[pal[0]][y]+=256
     continue
    bits=max(4,(len(pal)-1).bit_length())
    step=64//bits
    packed=np.asarray(section['BlockStates'],dtype=np.uint64)
    assert len(packed)==(4096+step-1)//step,(len(packed),len(pal))
    blocks=((packed[:,None]>>np.arange(0,bits*step,bits,dtype=np.uint64))&((1<<bits)-1)).ravel()[:4096]
    assert int(blocks.max())<len(pal)
    for j,key in keep.items():
     counts=np.count_nonzero((blocks==j).reshape((16,256)),axis=1)
     for y,k in enumerate(counts):
      if k:stats[key][base+y]+=int(k)
 result={k:{'总量':sum(c.values()),'最低':min(c),'最高':max(c),'各高度':dict(sorted(c.items()))}for k,c in sorted(stats.items())if c}
 doc={'隔离存档':scene,'区块状态':status,'完整区块数':len(chunks),'维度':dim,'存档SHA256':hashlib.sha256(level.read_bytes()).hexdigest(),'方块计数':result}
 target=W/'r7'/('ore_audit-'+scene+'-'+dim.replace('/','-')+'.json')
 safeput(target,enc(doc))
 print(scene,dim,'完整区块',len(chunks),'物种层',sum('deposit_' in k for k in result))
 for k,v in result.items():
  if v['最低']<130:print(k,v['总量'],v['最低'],v['最高'])
 return doc
if __name__=='__main__':
 for key in sys.argv[1:]:scan(*key.split(':'))
