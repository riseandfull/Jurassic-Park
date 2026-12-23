import subprocess,pathlib,zipfile,csv,io,requests,re,sys
from base import W
file=W/'snap.zip'
if not file.exists():
 r=requests.get('https://maven.minecraftforge.net/de/oceanlabs/mcp/mcp_snapshot/20210309-1.16.5/mcp_snapshot-20210309-1.16.5.zip',timeout=25);r.raise_for_status();file.write_bytes(r.content)
z=zipfile.ZipFile(file)
maps={row['searge']:row['name'] for k in ['methods','fields'] for row in csv.DictReader(io.StringIO(z.read(k+'.csv').decode()))}
cp=(W/'compilecp.txt').read_text('utf8')
classes={}
for file in cp.split(';'):
 if 'forge-' in file or 'srg.jar' in file or 'eventbus-' in file:
  for n in zipfile.ZipFile(file).namelist():
   if n.endswith('.class'):classes.setdefault(n.rsplit('/',1)[-1][:-6],n[:-6].replace('/','.'))
a=sys.argv[1:] or 'EntityType EntityType$Builder LivingEntity Entity MobEntity CreatureEntity AgeableEntity AnimalEntity MonsterEntity WolfEntity CowEntity ChickenEntity PlayerEntity EntityClassification GlobalEntityTypeAttributes AttributeModifierMap$MutableAttribute Attributes SwimGoal WaterAvoidingRandomWalkingGoal LookAtGoal LookRandomlyGoal PanicGoal NearestAttackableTargetGoal HurtByTargetGoal MeleeAttackGoal TemptGoal FollowParentGoal BreedGoal ItemStack Item SpawnEggItem ItemUseContext Block BlockState BlockItem AbstractBlock$Properties AbstractBlock ItemGroup Item$Properties ItemEntity Ingredient Ingredient$IItemList Items Blocks Material World ServerWorld ClientWorld CompoundNBT PlayerInventory EntityRendererManager MobRenderer LivingRenderer EntityRenderer EntityModel Model ModelRenderer MatrixStack ResourceLocation IVertexBuilder BiomeLoadingEvent Feature OreFeatureConfig OreFeatureConfig$FillerBlockType ConfiguredFeature WorldGenRegion Placement TopSolidRangeConfig GenerationStage$Decoration SoundEvent SoundEvents BlockPos Minecraft MainMenuScreen Screen WorldSelectionScreen CreateWorldScreen IntegratedServer MinecraftServer KeyBinding GameSettings ActionResultType ActionResult Food$Builder Food Registry DeferredRegister ForgeRegistries ForgeSpawnEggItem RenderingRegistry EntityAttributeCreationEvent ForgeHooks WorldSettings DimensionGeneratorSettings Difficulty GameRules GameType WorldType IResourceManager IResource EntitySize EntityDataManager DataSerializers RenderType RenderTypeLookup'.split()
(W/'api').mkdir(exist_ok=True)
for i in range(0,len(a),35):
 names=[classes[k] for k in a[i:i+35] if k in classes]
 result=subprocess.run(['javap','-classpath',cp,'-protected',*names],capture_output=True).stdout.decode(errors='replace')
 for seg in result.split('Compiled from "')[1:] if 'Compiled from "' in result else re.split('编译自',result):
  m=re.search(r'(?:class|interface|enum) ([\w.$]+)',seg)
  if not m:continue
  k=m.group(1).split('.')[-1]
  result=re.sub(r'(?:\w+\.)+(\w+)',r'\1',seg)
  result=re.sub(r'(?:field|func)_\w+',lambda g:g[0]+':'+maps.get(g[0],'?'),result)
  (W/'api'/(k+'.txt')).write_text(result,encoding='utf8')
print([k for k in a if not (W/'api'/(k+'.txt')).exists()])
