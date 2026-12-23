package local.heritage;
import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.block.material.PushReaction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.*;
import net.minecraftforge.items.wrapper.*;
import net.minecraft.entity.projectile.SnowballEntity;
import net.minecraft.state.*;
import net.minecraft.world.gen.*;
import net.minecraft.world.gen.feature.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.*;

@Mod("immcraft")
public class ImmersiveCraft {
    static final DeferredRegister<Item> I=DeferredRegister.create(ForgeRegistries.ITEMS,"immcraft");
    static final DeferredRegister<Block> B=DeferredRegister.create(ForgeRegistries.BLOCKS,"immcraft");
    static final DeferredRegister<TileEntityType<?>> T=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,"immcraft");
    static final List<RegistryObject<Block>> benches=new ArrayList<>();
    static final RegistryObject<TileEntityType<Surface>> TYPE=T.register("surface",()->
        TileEntityType.Builder.<Surface>func_223042_a(Surface::new,benches.stream().map(RegistryObject::get).toArray(Block[]::new)).func_206865_a(null));
    static final String[] ids={"workbench","furnace","chest","cupboard","shelf","in_world_placer","in_world_vertical_placer","rock","sticks","workbench_sec","bundle"};
    static final DirectionProperty FACE=HorizontalBlock.field_185512_D;
    static final BooleanProperty PAIR=BooleanProperty.func_177716_a("paired"),LIT=BooleanProperty.func_177716_a("burning");
    static final RegistryObject<Item> SAW=I.register("saw",ImmersiveCraft::tool),CHISEL=I.register("chisel",ImmersiveCraft::tool);
    static Item tool(){return new ToolItem(3,1,ItemTier.STONE,Collections.emptySet(),new Item.Properties().func_200916_a(ItemGroup.field_78040_i));}
    static RegistryObject<Block> rock,sticks,secondary;
    static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.ENTITIES,"immcraft");
    static final RegistryObject<EntityType<Pebble>> PEBBLE=ENTITIES.register("immcraft_rock",()->EntityType.Builder.<Pebble>func_220322_a(Pebble::new,EntityClassification.MISC).func_220321_a(.25f,.25f).func_233606_a_(7).func_233608_b_(5).func_206830_a("immcraft:immcraft_rock"));
    public static class Pebble extends SnowballEntity {
        Pebble(EntityType<? extends Pebble> t,World w){super(t,w);}
        @Override protected Item func_213885_i(){return rock.get().func_199767_j();}
        @Override public net.minecraft.network.IPacket<?> func_213297_N(){return net.minecraftforge.fml.network.NetworkHooks.getEntitySpawningPacket(this);}
    }
    static Surface surface(World w,BlockPos q){TileEntity te=w.func_175625_s(q);return te instanceof Surface?(Surface)te:null;}
    static void info(PlayerEntity p,String msg){p.func_146105_b(new StringTextComponent(msg),true);}
    static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(ForgeRegistries.FEATURES,"immcraft");
    static final RegistryObject<Rubble> RUBBLE=FEATURES.register("rubble",Rubble::new);
    static ConfiguredFeature<?,?> scatter;
    void setup(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e){
        e.enqueueWork(()->{
            net.minecraftforge.common.crafting.CraftingHelper.register(new ImmersiveCraftSettings.RockRecipe());
            scatter=net.minecraft.util.registry.Registry.func_218322_a(net.minecraft.util.registry.WorldGenRegistries.field_243653_e,new ResourceLocation("immcraft:rubble"),RUBBLE.get().func_225566_b_(NoFeatureConfig.field_236559_b_));
        });
    }
    void biome(net.minecraftforge.event.world.BiomeLoadingEvent e){
        if(e.getCategory()!=Biome.Category.NETHER&&e.getCategory()!=Biome.Category.THEEND)
            e.getGeneration().getFeatures(GenerationStage.Decoration.VEGETAL_DECORATION).add(()->scatter);
    }
    static final class Rubble extends Feature<NoFeatureConfig>{
        Rubble(){super(NoFeatureConfig.field_236558_a_);}
        public boolean func_241855_a(ISeedReader w,ChunkGenerator gen,Random rng,BlockPos origin,NoFeatureConfig cfg){
            if(!ImmersiveCraftSettings.WORLDGEN.get())return false;
            boolean changed=false;
            for(int layer=0;layer<3;layer++)for(int i=0;i<rng.nextInt(layer==1?30:10);i++){
                int x=origin.func_177958_n()+rng.nextInt(16),z=origin.func_177952_p()+rng.nextInt(16);
                int y=w.func_201676_a(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z);
                if(layer==2){
                    y--;
                    while(y>1&&!w.func_175623_d(new BlockPos(x,y,z)))y--;
                    while(y>1&&w.func_175623_d(new BlockPos(x,y-1,z)))y--;
                }
                if(y<2||y>=255)continue;
                BlockPos pos=new BlockPos(x,y,z);
                if(!w.func_175623_d(pos))continue;
                Block ground=w.func_180495_p(pos.func_177977_b()).func_177230_c();
                if(ground!=Blocks.field_150346_d&&ground!=Blocks.field_196658_i&&(layer==1||ground!=Blocks.field_150348_b))continue;
                if(layer==1){
                    int top=y+1;
                    while(top<Math.min(256,y+16)&&w.func_175623_d(new BlockPos(x,top,z)))top++;
                    if(top>=Math.min(256,y+16)||!(w.func_180495_p(new BlockPos(x,top,z)).func_177230_c() instanceof LeavesBlock))continue;
                    changed|=w.func_180501_a(pos,sticks.get().func_176223_P().func_206870_a(Pile.COUNT,1+rng.nextInt(6)).func_206870_a(FACE,Direction.func_176731_b(rng.nextInt(4))),2);
                }else changed|=w.func_180501_a(pos,rock.get().func_176223_P().func_206870_a(FACE,Direction.func_176731_b(rng.nextInt(4))),2);
            }
            return changed;
        }
    }
    static class Stone extends BlockItem {
        Stone(Block b){super(b,new Item.Properties().func_200916_a(ItemGroup.field_78026_f));}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand h){
            ItemStack st=p.func_184586_b(h);
            if(!w.field_72995_K){
                SnowballEntity shot=new Pebble(PEBBLE.get(),w);
                shot.func_212361_a(p);shot.func_70107_b(p.func_226277_ct_(),p.func_226280_cw_()-.1,p.func_226281_cx_());
                shot.func_213884_b(st);shot.getPersistentData().func_74757_a("ImmRock",true);
                shot.func_234612_a_(p,p.field_70125_A,p.field_70177_z,0,1.5f,1);
                if(!w.func_217376_c(shot))return ActionResult.func_226251_d_(st);
                w.func_184148_a(null,p.func_226277_ct_(),p.func_226278_cu_(),p.func_226281_cx_(),SoundEvents.field_187797_fA,SoundCategory.NEUTRAL,.5f,.4f/(w.field_73012_v.nextFloat()*.4f+.8f));
                if(!p.field_71075_bZ.field_75098_d)st.func_190918_g(1);
            }
            return ActionResult.func_233538_a_(st,w.field_72995_K);
        }
    }
    void impact(net.minecraftforge.event.entity.ProjectileImpactEvent.Throwable e){
        net.minecraft.entity.projectile.ThrowableEntity shot=e.getThrowable();
        if(!(shot instanceof SnowballEntity)||shot.field_70170_p.field_72995_K||!shot.getPersistentData().func_74767_n("ImmRock"))return;
        float damage=ImmersiveCraftSettings.DAMAGE.get().floatValue();
        if(damage>0&&e.getRayTraceResult() instanceof EntityRayTraceResult)
            ((EntityRayTraceResult)e.getRayTraceResult()).func_216348_a().func_70097_a(DamageSource.func_76356_a(shot,shot.func_234616_v_()),damage);
        shot.func_70106_y();e.setCanceled(true);
    }
    static final class Pile extends Station{
        static final IntegerProperty COUNT=IntegerProperty.func_177719_a("sticks",1,64);
        Pile(){super(8);func_180632_j(field_176227_L.func_177621_b().func_206870_a(COUNT,4).func_206870_a(LIT,false));}
        @Override public boolean isBurning(BlockState s,IBlockReader w,BlockPos p){return s.func_177229_b(LIT);}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(COUNT,LIT,FACE);}
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            ItemStack st=p.func_184586_b(hand);
            int count=s.func_177229_b(COUNT);
            if(st.func_77973_b()==Items.field_151033_d&&!s.func_177229_b(LIT)){
                if(!w.field_72995_K){
                    w.func_175656_a(pos,s.func_206870_a(LIT,true));
                    w.func_205220_G_().func_205360_a(pos,this,600);
                    st.func_222118_a(1,p,user->user.func_213334_d(hand));
                }
            }else if(st.func_77973_b()==rock.get().func_199767_j()&&count==1&&!s.func_177229_b(LIT)){
                if(!w.field_72995_K&&w.func_217377_a(pos,false)){
                    if(!p.field_71075_bZ.field_75098_d)st.func_190918_g(1);
                    Block.func_180635_a(w,pos,new ItemStack(Items.field_151049_t));
                }
            }else if(st.func_77973_b()==Items.field_151055_y&&count<64){
                if(!w.field_72995_K){
                    int n=p.func_225608_bj_()?Math.min(64-count,st.func_190916_E()):1;
                    w.func_175656_a(pos,s.func_206870_a(COUNT,count+n));
                    if(!p.field_71075_bZ.field_75098_d)st.func_190918_g(n);
                }
            }else if(st.func_190926_b()&&!s.func_177229_b(LIT)){
                if(!w.field_72995_K&&w.func_217377_a(pos,false))give(p,new ItemStack(Items.field_151055_y,count));
            }else return ActionResultType.PASS;
            return ActionResultType.func_233537_a_(w.field_72995_K);
        }
        @Override public List<ItemStack> func_220076_a(BlockState s,net.minecraft.loot.LootContext.Builder ctx){
            return Collections.singletonList(new ItemStack(Items.field_151055_y,s.func_177229_b(COUNT)));
        }
        @Override public void func_225534_a_(BlockState s,net.minecraft.world.server.ServerWorld w,BlockPos pos,Random r){
            if(!s.func_177229_b(LIT))return;
            int n=s.func_177229_b(COUNT);
            if(n==1)w.func_217377_a(pos,false);
            else {w.func_175656_a(pos,s.func_206870_a(COUNT,n-1));w.func_205220_G_().func_205360_a(pos,this,600);}
        }
    }


    public ImmersiveCraft(){
        ImmersiveCraftSettings.init();
        for(int i=0;i<ids.length;i++){
            final int id=i;
            RegistryObject<Block> obj=B.register(ids[id],()->id==8?new Pile():id==0?new Bench():id==1?new Furnace():new Station(id));
            if(i<7||i==8||i==9)benches.add(obj);
            if(i==9)secondary=obj;
            if(id==7)rock=obj;else if(id==8)sticks=obj;
            I.register(ids[i],()->id==7?new Stone(obj.get()):new BlockItem(obj.get(),new Item.Properties().func_200916_a(ItemGroup.field_78026_f)));
        }
        net.minecraftforge.eventbus.api.IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        I.register(bus);B.register(bus);T.register(bus);FEATURES.register(bus);ENTITIES.register(bus);ImmersiveCraftWorld.init();
        bus.addListener(this::setup);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(this::biome);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,this::impact);
        if(FMLEnvironment.dist==Dist.CLIENT)ImmersiveCraftView.init(bus);
    }
    static void give(PlayerEntity p,ItemStack stack){
        if(!stack.func_190926_b()&&!p.field_71071_by.func_70441_a(stack))p.func_71019_a(stack,false);
    }
    static boolean same(ItemStack a,ItemStack b){return a.func_77969_a(b)&&ItemStack.func_77970_a(a,b);}
    static final class Bench extends Station{
        Bench(){super(0);func_180632_j(func_176223_P().func_206870_a(PAIR,false));}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(FACE,PAIR);}
    }
    static final class Furnace extends Station{
        Furnace(){super(1);func_180632_j(func_176223_P().func_206870_a(LIT,false));}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(FACE,LIT);}
    }
    static class Station extends Block{
        final int kind;
        static AbstractBlock.Properties properties(int k){
            AbstractBlock.Properties p=AbstractBlock.Properties.func_200945_a(k==1||k==7?Material.field_151576_e:Material.field_151575_d)
                .func_200948_a(k==7||k==8?.15f:2,3).func_235838_a_(s->(k==1||k==8)&&s.func_177229_b(LIT)?14:0).func_226896_b_();
            if(k==5||k==6||k==7||k==8||k==10)p.func_200942_a();return p;
        }
        Station(int kind){super(properties(kind));this.kind=kind;}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(FACE);}
        @Override public boolean hasTileEntity(BlockState s){return kind!=7&&kind!=10;}
        @Override public TileEntity createTileEntity(BlockState s,IBlockReader w){return hasTileEntity(s)?new Surface():null;}
        @Override public PushReaction func_149656_h(BlockState s){return kind==7?PushReaction.DESTROY:PushReaction.BLOCK;}
        @Override public BlockState func_196258_a(BlockItemUseContext c){
            Direction d=c.func_195992_f().func_176734_d();
            if(kind==6&&c.func_196000_l().func_176740_k()!=Direction.Axis.Y)d=c.func_196000_l();
            BlockState st=func_176223_P().func_206870_a(FACE,d);
            if(kind==0){
                BlockPos q=c.func_195995_a().func_177972_a(d.func_176735_f());
                if(c.func_195999_j()==null||!ImmersiveCraftWorld.empty(c.func_195991_k(),c.func_195999_j(),q,d))return null;
                return st.func_206870_a(PAIR,true);
            }
            if(kind==9)return null;
            return st;
        }
        @Override public void func_180633_a(World w,BlockPos p,BlockState st,LivingEntity who,ItemStack stack){
            if(kind!=0||!st.func_177229_b(PAIR))return;
            Direction d=st.func_177229_b(FACE);BlockPos q=p.func_177972_a(d.func_176735_f());
            if(w.func_175623_d(q))w.func_175656_a(q,secondary.get().func_176223_P().func_206870_a(FACE,d));
        }
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos p,ISelectionContext c){
            if(kind==7||kind==8){
                double inset=kind==7?3.2:1.6;
                return Block.func_208617_a(inset,0,inset,16-inset,6.4,16-inset);
            }
            if(kind==5)return Block.func_208617_a(0,0,0,16,3,16);
            if(kind==3||kind==4||kind==6){
                int r=kind==6?3:8;
                switch(s.func_177229_b(FACE)){
                    case SOUTH:return Block.func_208617_a(0,0,0,16,16,r);
                    case NORTH:return Block.func_208617_a(0,0,16-r,16,16,16);
                    case WEST:return Block.func_208617_a(16-r,0,0,16,16,16);
                    default:return Block.func_208617_a(0,0,0,r,16,16);
                }
            }
            return Block.func_208617_a(0,0,0,16,kind==2?15:16,16);
        }
        @Override public void func_196243_a(BlockState st,World w,BlockPos p,BlockState replacement,boolean moving){
            if(st.func_177230_c()!=replacement.func_177230_c()&&!w.field_72995_K){
                Surface te=surface(w,p);
                if(te!=null)for(ItemStack stack:te.slots)if(!stack.func_190926_b())Block.func_180635_a(w,p,stack);
                if(kind==9||kind==0&&st.func_177229_b(PAIR)){
                    Direction f=st.func_177229_b(FACE);
                    BlockPos q=p.func_177972_a(kind==9?f.func_176746_e():f.func_176735_f());
                    BlockState other=w.func_180495_p(q);
                    if(kind==9&&other.func_177230_c()==benches.get(0).get()&&other.func_177229_b(PAIR)&&other.func_177229_b(FACE)==f)w.func_175655_b(q,true);
                    else if(kind==0&&other.func_177230_c()==secondary.get()&&other.func_177229_b(FACE)==f)w.func_217377_a(q,false);
                }
            }
            super.func_196243_a(st,w,p,replacement,moving);
        }
        @Override public boolean func_196260_a(BlockState st,IWorldReader w,BlockPos p){
            if(kind<5||kind>8)return super.func_196260_a(st,w,p);
            Direction f=kind==6?st.func_177229_b(FACE):Direction.UP;
            BlockPos support=p.func_177972_a(f.func_176734_d());
            return w.func_180495_p(support).func_224755_d(w,support,f);
        }
        @Override public void func_220069_a(BlockState st,World w,BlockPos p,Block changed,BlockPos neighbor,boolean moving){
            if(w.field_72995_K||kind<5||kind>8)return;
            // 展示物由方块实体归还。石子和枯枝走常规掉落以保留剩余数量。
            if(!func_196260_a(st,w,p))w.func_175655_b(p,kind==7||kind==8);
        }
        @Override public void func_180655_c(BlockState st,World w,BlockPos p,Random r){
            if((kind!=1&&kind!=8)||!st.func_177229_b(LIT))return;
            Direction d=st.func_177229_b(FACE);double scale=kind==1?.51:0;
            double x=p.func_177958_n()+.5+d.func_82601_c()*scale,z=p.func_177952_p()+.5+d.func_82599_e()*scale;
            double y=p.func_177956_o()+.24;
            if(r.nextInt(24)==0)w.func_184134_a(x,y,z,kind==1?SoundEvents.field_187652_bv:SoundEvents.field_187643_bs,SoundCategory.BLOCKS,.8f,.5f+r.nextFloat()*.5f,false);
            for(int i=0;i<4;i++)w.func_195594_a(i==0?ParticleTypes.field_197594_E:ParticleTypes.field_197631_x,x+(r.nextFloat()-.5)*.32,y+r.nextFloat()*.15,z+(r.nextFloat()-.5)*.32,0,.01,0);
        }
        @Override public ActionResultType func_225533_a_(BlockState st,World w,BlockPos p,PlayerEntity pl,Hand hand,BlockRayTraceResult hit){
            if(kind==7&&pl.func_184586_b(hand).func_190926_b()){
                if(!w.field_72995_K&&w.func_217377_a(p,false))give(pl,new ItemStack(rock.get()));return ActionResultType.SUCCESS;
            }
            if(kind==7||kind==10)return ActionResultType.PASS;
            if(w.field_72995_K)return ActionResultType.SUCCESS;
            Surface te=surface(w,p);if(te==null)return ActionResultType.FAIL;
            te.use(pl,hand,hit);return ActionResultType.CONSUME;
        }
    }
    public static class Surface extends TileEntity implements ITickableTileEntity,ISidedInventory {
        final NonNullList<ItemStack> slots=NonNullList.func_191197_a(16,ItemStack.field_190927_a);
        int burn,cook,schema,fireDelay;
        boolean open;
        float lid,previous;
        Surface(){super(TYPE.get());}
        int kind(){Block b=func_195044_w().func_177230_c();return b instanceof Station?((Station)b).kind:-1;}
        boolean paired(){return kind()==0&&func_195044_w().func_177229_b(PAIR);}
        boolean canOpen(){return kind()!=2&&kind()!=3||open;}
        @Override public double func_145833_n(){return ImmersiveCraftSettings.rangeSquared();}
        @Override public AxisAlignedBB getRenderBoundingBox(){return new AxisAlignedBB(field_174879_c).func_186662_g(1);}
        @Override public CompoundNBT func_189515_b(CompoundNBT n){
            super.func_189515_b(n);n.func_74768_a("Burn",burn);n.func_74768_a("Cook",cook);n.func_74768_a("schema",schema);n.func_74757_a("open",open);
            n.func_74768_a("Version",2);return ItemStackHelper.func_191282_a(n,slots);
        }
        @Override public void func_230337_a_(BlockState s,CompoundNBT n){
            super.func_230337_a_(s,n);burn=n.func_74762_e("Burn");cook=n.func_74762_e("Cook");schema=n.func_74762_e("schema");open=n.func_74767_n("open");
            slots.clear();ItemStackHelper.func_191283_b(n,slots);
            if(n.func_74762_e("Version")<2&&(s.func_177230_c()==benches.get(5).get()||s.func_177230_c()==benches.get(6).get())){
                slots.set(0,slots.get(4));slots.set(4,ItemStack.field_190927_a);
            }
        }
        @Override public CompoundNBT func_189517_E_(){return func_189515_b(new CompoundNBT());}
        @Override public SUpdateTileEntityPacket func_189518_D_(){return new SUpdateTileEntityPacket(field_174879_c,0,func_189517_E_());}
        @Override public void onDataPacket(NetworkManager manager,SUpdateTileEntityPacket pkt){func_230337_a_(func_195044_w(),pkt.func_148857_g());}
        void sync(){
            func_70296_d();BlockState st=func_195044_w();field_145850_b.func_184138_a(field_174879_c,st,st,3);
        }
        static int cell(double v,int count){return MathHelper.func_76125_a((int)(v*count),0,count-1);}
        int slot(BlockRayTraceResult hit){
            Direction d=func_195044_w().func_177229_b(FACE);Vector3d v=hit.func_216347_e();
            double x=v.field_72450_a-field_174879_c.func_177958_n()-.5,y=v.field_72448_b-field_174879_c.func_177956_o(),z=v.field_72449_c-field_174879_c.func_177952_p()-.5;
            double u=.5+x*d.func_82599_e()-z*d.func_82601_c(),q=.5+x*d.func_82601_c()+z*d.func_82599_e();
            boolean front=hit.func_216354_b()==d,top=hit.func_216354_b()==Direction.UP;
            switch(kind()){
                case 0:return !top?-1:paired()?cell(u,2)+2*cell(1-q,2):cell(u,3)+3*cell(q,3);
                case 1:return front?(y<.5?1:u<.5?0:2):top?cell(u,3):-1;
                case 2:return top?cell(u,4)+4*cell(q,3):-1;
                case 3:case 4:return !front||u<.04||u>.96||y<.04||y>.96?-1:cell((u-.04)/.92,4)+4*cell((y-.04)/.92,4);
                case 5:return top?cell(u,2)+2*cell(1-q,2):-1;
                case 6:return front?cell(u,2)+2*cell(1-y,2):-1;
                case 9:return !top?-1:u>=.6&&q<=.4?0:u<.55&&q>=.2&&q<=.8?1:-1;
            }
            return -1;
        }
        boolean canStore(int index,ItemStack held){
            if(!func_94041_b(index,held))return false;
            ItemStack stored=slots.get(index);return stored.func_190926_b()||same(held,stored)&&stored.func_190916_E()<stored.func_77976_d();
        }
        void store(int index,ItemStack held,int count,PlayerEntity player){
            ItemStack s=slots.get(index);int add=Math.min(count,held.func_77976_d()-s.func_190916_E());
            if(add<=0)return;
            if(s.func_190926_b()){ItemStack copy=held.func_77946_l();copy.func_190920_e(add);slots.set(index,copy);}
            else s.func_190917_f(add);
            if(!player.field_71075_bZ.field_75098_d)held.func_190918_g(add);
            if(kind()==9)schema=0;
            sync();
        }
        void toggle(){
            open=!open;field_145850_b.func_184133_a(null,field_174879_c,open?SoundEvents.field_187657_V:SoundEvents.field_187651_T,SoundCategory.BLOCKS,.5f,.9f+field_145850_b.field_73012_v.nextFloat()*.1f);sync();
        }
        void use(PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            int index=slot(hit),k=kind();ItemStack held=p.func_184586_b(hand);
            if((k==2||k==3)&&(!open||index<0)){toggle();return;}
            if(k==1&&held.func_77973_b()==Items.field_151033_d){
                if(burn<=0&&ignite()){
                    held.func_222118_a(1,p,e->e.func_213334_d(hand));
                    field_145850_b.func_184133_a(null,field_174879_c,SoundEvents.field_187649_bu,SoundCategory.BLOCKS,1,1);
                }else info(p,burn>0?"熔炉正在燃烧":"请先往下层放燃料");
                return;
            }
            if(k==0&&!paired()&&p.func_225608_bj_()&&held.func_190926_b()){
                if(!craft(p))info(p,"当前摆放没有对应配方");sync();return;
            }
            if(k==9&&index==1){
                info(p,ImmersiveCraftRecipe.current(this).ingredients(this,p,true));return;
            }
            if(index<0){info(p,k==1?"正面左上放原料，右上取产物，下层放燃料。用打火石点火":k==9?"上方靠右放锯或凿，左侧取成品":"对准存放格右击，潜行一次存取一件");return;}
            ItemStack slot=slots.get(index);boolean single=p.func_225608_bj_();
            if(!held.func_190926_b()&&canStore(index,held)){
                store(index,held,single||k==0&&!paired()?1:held.func_190916_E(),p);
            }else if(!slot.func_190926_b()){
                ItemStack out=slot.func_77979_a(single?1:slot.func_190916_E());
                if(held.func_190926_b())p.func_184611_a(hand,out);else give(p,out);
                if(k==9)schema=0;
                if(k==1&&index==0&&slot.func_190926_b())cook=0;
                if((k==5||k==6)&&func_191420_l()){field_145850_b.func_217377_a(field_174879_c,false);return;}
                sync();
            }else if(k==1)info(p,"正面左上原料、右上成品、下层燃料，打火石点火");
            else if(k==9)info(p,"此处只能放锯子或凿子");
        }
        boolean craft(PlayerEntity p){
            CraftingInventory grid=new CraftingInventory(new Container(null,-1){
                public boolean func_75145_c(PlayerEntity pl){return false;}
            },3,3);
            for(int i=0;i<9;i++)grid.func_70299_a(i,slots.get(i).func_77946_l());
            Optional<ICraftingRecipe> found=field_145850_b.func_199532_z().func_215371_a(IRecipeType.field_222149_a,grid,field_145850_b);
            if(!found.isPresent())return false;
            ItemStack result=found.get().func_77572_b(grid);
            if(result.func_190926_b())return false;
            net.minecraftforge.common.ForgeHooks.setCraftingPlayer(p);
            NonNullList<ItemStack> rem;
            try{rem=found.get().func_179532_b(grid);}finally{net.minecraftforge.common.ForgeHooks.setCraftingPlayer(null);}
            for(int i=0;i<9;i++){
                ItemStack s=slots.get(i);if(!s.func_190926_b())s.func_190918_g(1);
                if(s.func_190926_b())slots.set(i,rem.get(i));else give(p,rem.get(i));
            }
            give(p,result);return true;
        }
        @Override public int func_70302_i_(){
            switch(kind()){
                case 0:return paired()?4:9;
                case 1:return 3;
                case 2:return 12;
                case 3:case 4:return 16;
                case 5:case 6:return 4;
                case 9:return 1;
                default:return 0;
            }
        }
        @Override public boolean func_191420_l(){for(ItemStack slot:slots)if(!slot.func_190926_b())return false;return true;}
        @Override public ItemStack func_70301_a(int i){return i>=0&&i<func_70302_i_()?slots.get(i):ItemStack.field_190927_a;}
        @Override public ItemStack func_70298_a(int i,int amount){
            ItemStack out=ItemStackHelper.func_188382_a(slots,i,amount);if(!out.func_190926_b())changed(i);return out;
        }
        @Override public ItemStack func_70304_b(int i){
            ItemStack out=ItemStackHelper.func_188383_a(slots,i);if(!out.func_190926_b())changed(i);return out;
        }
        @Override public void func_70299_a(int i,ItemStack stack){
            if(i<0||i>=func_70302_i_())return;
            if(kind()==1&&i==0&&!same(stack,slots.get(i)))cook=0;
            slots.set(i,stack);changed(i);
        }
        @Override public void func_174888_l(){slots.clear();changed(0);}
        @Override public boolean func_70300_a(PlayerEntity p){return p.func_70092_e(field_174879_c.func_177958_n()+.5,field_174879_c.func_177956_o()+.5,field_174879_c.func_177952_p()+.5)<=64;}
        void changed(int i){
            if(field_145850_b==null||func_145837_r())return;
            if(kind()==9)schema=0;
            if(kind()==1&&i==0&&slots.get(0).func_190926_b())cook=0;
            sync();
        }
        @Override public boolean func_94041_b(int i,ItemStack stack){
            if(i<0||i>=func_70302_i_()||stack.func_190926_b())return false;
            if(kind()==9)return stack.func_77973_b()==SAW.get()||stack.func_77973_b()==CHISEL.get();
            if(kind()==1){
                if(i==1)return ForgeHooks.getBurnTime(stack,IRecipeType.field_222150_b)>0;
                return i==0&&smelting(stack).isPresent();
            }
            return true;
        }
        @Override public int[] func_180463_a(Direction d){
            if(kind()==1&&d!=null)return new int[]{d==Direction.DOWN?2:d==Direction.UP?1:0};
            if(kind()==0&&d!=null&&d!=Direction.UP)return new int[0];
            int[] out=new int[func_70302_i_()];for(int i=0;i<out.length;i++)out[i]=i;return out;
        }
        @Override public boolean func_180462_a(int i,ItemStack stack,Direction d){return func_94041_b(i,stack);}
        @Override public boolean func_180461_b(int i,ItemStack stack,Direction d){return kind()!=1||i==2||i==1&&stack.func_77973_b()==Items.field_151133_ar;}
        final Map<Direction,LazyOptional<IItemHandler>> handlers=new HashMap<>();
        @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side){
            if(cap==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY&&!func_145837_r()&&kind()!=8){
                return handlers.computeIfAbsent(side,d->LazyOptional.of(()->d==null?new InvWrapper(this):new SidedInvWrapper(this,d))).cast();
            }
            return super.getCapability(cap,side);
        }
        @Override public void invalidateCaps(){
            super.invalidateCaps();handlers.values().forEach(LazyOptional::invalidate);handlers.clear();
        }
        Optional<FurnaceRecipe> smelting(ItemStack stack){
            return field_145850_b.func_199532_z().func_215371_a(IRecipeType.field_222150_b,new Inventory(stack.func_77946_l()),field_145850_b);
        }
        void lighting(boolean on){
            BlockState st=func_195044_w();
            if(st.func_177229_b(LIT)!=on)field_145850_b.func_175656_a(field_174879_c,st.func_206870_a(LIT,on));
        }
        boolean ignite(){
            ItemStack fuel=slots.get(1);int ticks=ForgeHooks.getBurnTime(fuel,IRecipeType.field_222150_b);
            if(ticks<=0)return false;
            ItemStack rest=fuel.getContainerItem();fuel.func_190918_g(1);burn=ticks;
            if(fuel.func_190926_b())slots.set(1,rest);
            else if(!rest.func_190926_b())Block.func_180635_a(field_145850_b,field_174879_c,rest);
            lighting(true);sync();return true;
        }
        void furnace(){
            if(burn<=0){lighting(false);return;}
            boolean dirty=false;
            ItemStack raw=slots.get(0),product=slots.get(2);
            if(raw.func_190926_b())cook=0;
            else{
                FurnaceRecipe recipe=smelting(raw).orElse(null);
                if(recipe==null) cook=0;
                else {
                    ItemStack result=recipe.func_77572_b(new Inventory(raw.func_77946_l()));
                    if(!result.func_190926_b()&&(product.func_190926_b()||same(product,result)&&product.func_190916_E()+result.func_190916_E()<=product.func_77976_d())){
                        if(++cook>=recipe.func_222137_e()){
                            cook=0;raw.func_190918_g(1);
                            if(product.func_190926_b())slots.set(2,result.func_77946_l());else product.func_190917_f(result.func_190916_E());
                            dirty=true;
                        }
                    }
                }
            }
            burn--;func_70296_d();
            if(burn==0&&!ignite()){lighting(false);dirty=true;}
            if(dirty||burn%20==0)sync();
        }
        @Override public void func_73660_a(){
            World w=field_145850_b;if(w==null)return;
            int k=kind();
            if(w.field_72995_K){
                if(k==2||k==3){previous=lid;lid=open?Math.min(1,lid+.12f):Math.max(0,lid-.12f);}
                return;
            }
            if(k==1)furnace();
            if(k==8&&func_195044_w().func_177229_b(LIT)&&--fireDelay<=0){
                if(fireDelay==0)ImmersiveCraftWorld.spread((ServerWorld)w,field_174879_c,w.field_73012_v);
                fireDelay=30+w.field_73012_v.nextInt(10);
            }
            if((k==5||k==6)&&func_191420_l())w.func_217377_a(field_174879_c,false);
        }
    }
}
