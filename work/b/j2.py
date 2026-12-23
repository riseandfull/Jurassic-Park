from cf import *
import subprocess,io,csv
mp={}
for n in ('methods.csv','fields.csv'):
 with open(n) as f:
  for r in csv.reader(f):mp[r[0]]=r[1]
cp=Path('../compilecp.txt').read_text(encoding='utf-8-sig').strip()
if True:
 r=requests.get('https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_stable/29-1.10.2/mcp_stable-29-1.10.2.zip')
 z=zipfile.ZipFile(io.BytesIO(r.content))
 for s in z.read('fields.csv').decode().splitlines():
  if s.split(',')[0] in ['field_151015_O','field_151121_aF','field_150443_bT','field_151042_j','field_151040_l','field_151055_y','field_151008_G','field_151044_h']:print(s)
names=sys.argv[1:] or '''item.Item item.Item$Properties item.ItemStack item.ItemGroup item.Items item.ItemUseContext item.ArrowItem item.Food item.HoeItem item.ShearsItem item.AxeItem item.PickaxeItem item.ShovelItem item.UseAction item.ItemTier block.Block block.Blocks block.AbstractBlock$AbstractBlockState block.CropsBlock block.NetherWartBlock block.WallTorchBlock block.IGrowable entity.Entity entity.LivingEntity entity.player.PlayerEntity entity.player.ServerPlayerEntity entity.player.PlayerInventory entity.projectile.AbstractArrowEntity entity.projectile.ArrowEntity entity.projectile.ProjectileEntity world.World world.server.ServerWorld server.management.PlayerInteractionManager util.math.BlockPos util.math.BlockRayTraceResult util.math.RayTraceResult util.Direction util.ActionResult util.FoodStats util.ActionResultType util.text.StringTextComponent util.text.TranslationTextComponent nbt.CompoundNBT nbt.ListNBT client.Minecraft client.settings.KeyBinding client.entity.player.ClientPlayerEntity tags.BlockTags tags.ITag state.State net.minecraftforge.event.entity.player.PlayerInteractEvent$RightClickItem net.minecraftforge.event.entity.player.PlayerEvent net.minecraftforge.event.entity.player.ItemTooltipEvent net.minecraftforge.event.entity.living.LivingEntityUseItemEvent net.minecraftforge.event.world.BlockEvent$BreakEvent net.minecraftforge.event.entity.ProjectileImpactEvent$Arrow net.minecraftforge.common.ForgeHooks net.minecraftforge.common.Tags$Blocks net.minecraftforge.common.ToolType net.minecraftforge.fml.network.simple.SimpleChannel net.minecraftforge.fml.network.NetworkRegistry net.minecraftforge.fml.network.NetworkEvent$Context net.minecraftforge.fml.network.PacketDistributor net.minecraftforge.fml.client.registry.ClientRegistry net.minecraftforge.event.TickEvent$PlayerTickEvent net.minecraftforge.event.TickEvent$ClientTickEvent net.minecraftforge.event.ForgeEventFactory net.minecraftforge.common.util.BlockSnapshot net.minecraftforge.common.extensions.IForgeItemStack net.minecraftforge.common.extensions.IForgeBlockState net.minecraftforge.common.extensions.IForgePlayer net.minecraftforge.registries.DeferredRegister'''.split()
names=[n if n.startswith('net.') else 'net.minecraft.'+n for n in names]
out=subprocess.run(["javap","-classpath",cp,"-p",*names],capture_output=True)
print(out.stderr.decode(errors='replace')[:500])
Path("j").mkdir(exist_ok=True)
for block in re.split('Compiled from "[^"]+"\r?\n',out.stdout.decode(errors='replace')):
 if not block.strip():continue
 match=re.search(r'(?:enum|interface|class) (?:\w+\.)+([\w$]+)',block)
 if not match:print('no match',block[:100]);continue
 txt=re.sub(r'(\b(?:field|func)_\d+_\w+)',lambda m:m[0]+'_'+mp[m[0]] if m[0] in mp else m[0],block)
 txt=re.sub(r'net\.minecraft(?:forge)?\.(?:[a-z]+\.)+','',txt)
 Path('j',match[1]+'.txt').write_text(txt)

