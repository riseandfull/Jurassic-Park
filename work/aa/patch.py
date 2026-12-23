from pathlib import Path
import json
base=Path(__file__).resolve().parent/'ActuallyAdditions-1.16/src/main'
f=base/'java/de/ellpeck/actuallyadditions/mod/network/PacketHandler.java'
s=f.read_text('utf8').replace('PlayerEntity player = context.getSender(); //ActuallyAdditions.PROXY.getCurrentPlayer();','PlayerEntity player = Minecraft.getInstance().player;')
f.write_text(s,encoding='utf8')
a=base/'resources/assets/actuallyadditions'
def put(k,v):
 p=a/k;p.parent.mkdir(parents=True,exist_ok=True)
 p.write_text(json.dumps(v,indent=2),encoding='utf8')
put('blockstates/bio_reactor.json',{'variants':{'':{'model':'actuallyadditions:block/bio_reactor'}}})
put('models/block/tiny_torch.json',json.loads((a/'models_old/block/block_tiny_torch.json').read_text('utf8').replace(':blocks/block_tiny_torch',':block/tiny_torch')))
for n,t in [('booklet','item/booklet'),('crate_keeper','items_old/item_crate_keeper')]:
 put('models/item/'+n+'.json',{'parent':'minecraft:item/generated','textures':{'layer0':'actuallyadditions:'+t}})
f=base/'java/de/ellpeck/actuallyadditions/mod/data/PlayerData.java'
f.write_text(f.read_text('utf8').replace('WorldData.get((ServerWorld) player.getCommandSenderWorld())','WorldData.get(player.getCommandSenderWorld())'),encoding='utf8')
f=base/'java/de/ellpeck/actuallyadditions/mod/data/WorldData.java'
s=f.read_text('utf8')
if 'clientMirror' not in s:
 s=s.replace('    public static WorldData get(World world) {','''    // 客户端只缓存这个世界的同步副本，存盘仍由逻辑服务端负责。
    private static final java.util.Map<World, WorldData> clientMirror = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    public static WorldData get(World world) {
        if (!(world instanceof ServerWorld)) return clientMirror.computeIfAbsent(world, w -> new WorldData());''')
 f.write_text(s,encoding='utf8')
for parent in [a,base.parent/'generated/resources/assets/actuallyadditions']:
 for model in (parent/'models').rglob('*.json'):
  text=model.read_text('utf8')
  if '"#missing"' not in text:continue
  info=json.loads(text);tex=info.get('textures',{})
  fallback=next((k for k in ['base','particle','side','texture','0','all','front'] if k in tex and tex[k]!='#missing'),None)
  if fallback:model.write_text(text.replace('"#missing"','"#'+fallback+'"'),encoding='utf8')
f=base/'java/de/ellpeck/actuallyadditions/mod/misc/special/SpecialRenderInit.java'
f.write_text(f.read_text('utf8').replace('new ThreadSpecialFetcher();','// 旧版装饰名单链接失效，本机跳过非必要的联网请求。'),encoding='utf8')
