package jurassic.display;

import java.util.*;
import me.ferdz.placeableitems.block.PlaceableItemsBlock;
import me.ferdz.placeableitems.init.PlaceableItemsMap;
import me.ferdz.placeableitems.tileentity.StackHolderTileEntity;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.loot.*;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.*;
import net.minecraft.state.*;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.*;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

/** 在新版 Placeable Items 自己的摆放表中补回旧物品。按键和权限沿用其原有处理。 */
@Mod(ClassicDisplay.ID)
public final class ClassicDisplay {
    static final String ID="jurassicdisplay";
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,ID);
    static final DeferredRegister<TileEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,ID);
    static final List<RegistryObject<Block>> displays=new ArrayList<>();
    static final IntegerProperty TURN=IntegerProperty.func_177719_a("turn",0,7),BITES=IntegerProperty.func_177719_a("bites",0,6);
    static final IntegerProperty KIND=IntegerProperty.func_177719_a("kind",1,14),POSE=IntegerProperty.func_177719_a("pose",0,11);
    static final IntegerProperty TIME=IntegerProperty.func_177719_a("time",0,63),ANGLE=IntegerProperty.func_177719_a("angle",0,31);
    static final BooleanProperty HANGING=BooleanProperty.func_177716_a("hanging"),LIT=BooleanProperty.func_177716_a("lit");
    static final DirectionProperty FACE=DirectionProperty.func_177712_a("facing",d->true);
    static final int[] OLD_FACING={6,1,0,7,2,5,4,3};
    static final String[] TIPS={"","fire_resistance","healing","invisibility","leaping","night_vision","poison",
        "regeneration","slowness","strength","swiftness","water_breathing","weakness","tipped","harming"};
    static final RegistryObject<TileEntityType<Stored>> TILE=TILES.register("placed_item",()->
        TileEntityType.Builder.<Stored>func_223042_a(Stored::new,displays.stream().map(RegistryObject::get).toArray(Block[]::new)).func_206865_a(null));
    public ClassicDisplay(){
        Servings.register();
        Decor.register();
        food("golden_apple",4,2.4f,3,10);food("enchanted_golden_apple",4,2.4f,3,10);
        food("cod",2,.2f,0,3);food("cooked_cod",5,1.2f,0,3);
        food("salmon",2,.2f,0,3);food("cooked_salmon",6,1.6f,0,3);
        food("pufferfish",1,.2f,2,9);food("tropical_fish",1,.2f,3,4);
        for(String key:new String[]{"arrow","spectral_arrow"})displays.add(BLOCKS.register(key,()->new Display(key)));
        displays.add(BLOCKS.register("tipped_arrow",Tipped::new));
        displays.add(BLOCKS.register("compass",Compass::new));displays.add(BLOCKS.register("clock",Clock::new));
        displays.add(BLOCKS.register("stick",()->new Rod("stick")));displays.add(BLOCKS.register("blaze_rod",Blaze::new));
        net.minecraftforge.eventbus.api.IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);TILES.register(bus);bus.addListener(ClassicDisplay::setup);
    }
    static void food(String name,int amount,float saturation,int edge,int height){
        displays.add(BLOCKS.register(name,()->new Meal(name,amount,saturation,edge,height)));
    }
    static void setup(FMLCommonSetupEvent e){
        e.enqueueWork(()->{
            for(RegistryObject<Block> entry:displays){
                Display block=(Display)entry.get();
                PlaceableItemsMap.instance().put(block.source,block);
            }
            Servings.setup();
            Decor.setup();
            Attraction.setup();
        });
    }
    @Mod.EventBusSubscriber(modid=ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class View {
        @SubscribeEvent public static void setup(FMLClientSetupEvent e){
            e.enqueueWork(()->{for(RegistryObject<Block> b:displays)RenderTypeLookup.setRenderLayer(b.get(),RenderType.func_228643_e_());});
        }
    }
    public static final class Stored extends StackHolderTileEntity {
        public Stored(){super(TILE.get());}
    }
    static class Display extends PlaceableItemsBlock {
        final Item source;
        final String name;
        Display(String name){
            super(AbstractBlock.Properties.func_200945_a(Material.field_151594_q).func_226896_b_()
                .func_235838_a_(s->s.func_177230_c() instanceof Blaze&&s.func_177229_b(LIT)?15:s.func_177230_c() instanceof Decor.Magma?10:0));
            this.name=name;
            source=Objects.requireNonNull(ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft",name)));
            setShape(box(1,0,1,15,4,15));
        }
        @Override public Item func_199767_j(){return source;}
        @Override public boolean hasTileEntity(BlockState state){return true;}
        @Override public TileEntity createTileEntity(BlockState state,IBlockReader world){return new Stored();}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(TURN);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){
            BlockState base=c.func_195991_k().func_180495_p(c.func_195995_a().func_177977_b());
            if(!(this instanceof Meal)&&(base.func_177230_c() instanceof AirBlock||base.func_177230_c() instanceof PlaceableItemsBlock))return null;
            return func_176223_P().func_206870_a(TURN,turn(c));
        }
        @Override public BlockState func_185499_a(BlockState s,Rotation r){return s.func_206870_a(TURN,r.func_185833_a(s.func_177229_b(TURN),8));}
        @Override public BlockState func_185471_a(BlockState s,Mirror m){return s.func_206870_a(TURN,m.func_185802_a(s.func_177229_b(TURN),8));}
        @Override public void func_180633_a(World w,BlockPos p,BlockState s,LivingEntity who,ItemStack stack){
            TileEntity tile=w.func_175625_s(p);
            if(tile instanceof Stored)((Stored)tile).setItemStack(stack);
        }
        ItemStack stack(TileEntity tile){
            if(tile instanceof Stored){
                ItemStack stored=((Stored)tile).getItemStack();
                if(stored!=null&&stored.func_77973_b()==source&&!stored.func_190926_b())return stored.func_77946_l();
            }
            return new ItemStack(source);
        }
        @Override public ItemStack getPickBlock(BlockState s,RayTraceResult hit,IBlockReader w,BlockPos p,PlayerEntity player){return stack(w.func_175625_s(p));}
        @Override public List<ItemStack> func_220076_a(BlockState s,LootContext.Builder ctx){return Collections.singletonList(stack(ctx.func_216019_b(LootParameters.field_216288_h)));}
    }
    static VoxelShape box(double x,double y,double z,double X,double Y,double Z){return Block.func_208617_a(x,y,z,X,Y,Z);}
    static int turn(BlockItemUseContext c){return OLD_FACING[MathHelper.func_76128_c(c.func_195990_h()/45d+.5)&7];}
    static class Meal extends Display {
        final int amount,edge,height;
        final float saturation;
        Meal(String name,int amount,float saturation,int edge,int height){
            super(name);this.amount=amount;this.saturation=saturation;this.edge=edge;this.height=height;
        }
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(TURN,HANGING,BITES);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){
            boolean above=c.func_196000_l()==Direction.DOWN;
            BlockState base=c.func_195991_k().func_180495_p(c.func_195995_a().func_177977_b());
            if(!above&&(base.func_177230_c() instanceof AirBlock||base.func_177230_c() instanceof PlaceableItemsBlock))return null;
            return super.func_196258_a(c).func_206870_a(HANGING,above).func_206870_a(BITES,0);
        }
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos pos,ISelectionContext context){
            boolean above=s.func_177229_b(HANGING);
            return box(edge,above?16-height:0,edge,16-edge,above?16:height,16-edge);
        }
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            if(!w.field_72995_K){
                int bites=s.func_177229_b(BITES);
                w.func_184133_a(null,pos,SoundEvents.field_187537_bA,SoundCategory.BLOCKS,.5f,.9f+w.field_73012_v.nextFloat()*.1f);
                if(bites<6)w.func_175656_a(pos,s.func_206870_a(BITES,bites+1));
                else if(w.func_217377_a(pos,false)){
                    p.func_71024_bL().func_75122_a(amount,saturation);
                    if(name.endsWith("golden_apple")){
                        p.func_195064_c(new EffectInstance(Effects.field_76428_l,100,1));
                        p.func_195064_c(new EffectInstance(Effects.field_76444_x,2400));
                    }else if(name.equals("pufferfish")){
                        p.func_195064_c(new EffectInstance(Effects.field_76431_k,300,1));
                        p.func_195064_c(new EffectInstance(Effects.field_76436_u,1200,3));
                        p.func_195064_c(new EffectInstance(Effects.field_76438_s,300,2));
                    }
                }
            }
            return ActionResultType.func_233537_a_(w.field_72995_K);
        }
    }
    static final class Tipped extends Display {
        Tipped(){super("tipped_arrow");}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(TURN,KIND);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){
            int kind=13;
            ItemStack stack=c.func_195996_i();
            String potion=stack.func_77942_o()?stack.func_77978_p().func_74779_i("Potion"):"";
            for(int i=1;i<TIPS.length;i++)if(potion.endsWith(TIPS[i])){kind=i;break;}
            BlockState base=super.func_196258_a(c);
            return base==null?null:base.func_206870_a(KIND,kind);
        }
    }
    static class Rod extends Display {
        Rod(String name){super(name);}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(FACE);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){
            Direction d=c.func_196000_l();
            BlockState prev=c.func_195991_k().func_180495_p(c.func_195995_a().func_177972_a(d.func_176734_d()));
            if(prev.func_177230_c()==this&&prev.func_177229_b(FACE)==d)d=d.func_176734_d();
            return func_176223_P().func_206870_a(FACE,d);
        }
        @Override public BlockState func_185499_a(BlockState s,Rotation r){return s.func_206870_a(FACE,r.func_185831_a(s.func_177229_b(FACE)));}
        @Override public BlockState func_185471_a(BlockState s,Mirror m){return s.func_206870_a(FACE,m.func_185803_b(s.func_177229_b(FACE)));}
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos pos,ISelectionContext context){
            switch(s.func_177229_b(FACE).func_176740_k()){
                case X:return box(0,6,6,16,10,10);
                case Z:return box(6,6,0,10,10,16);
                default:return box(6,0,6,10,16,10);
            }
        }
    }
    static final class Blaze extends Rod {
        Blaze(){super("blaze_rod");}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(FACE,LIT);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){return super.func_196258_a(c).func_206870_a(LIT,false);}
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            ItemStack tool=p.func_184586_b(hand);
            if(tool.func_77973_b()!=Items.field_151033_d||s.func_177229_b(LIT))return ActionResultType.PASS;
            if(!w.field_72995_K){
                w.func_175656_a(pos,s.func_206870_a(LIT,true));
                tool.func_222118_a(1,p,a->a.func_213334_d(hand));
            }
            return ActionResultType.func_233537_a_(w.field_72995_K);
        }
        @Override public void func_180655_c(BlockState s,World w,BlockPos pos,Random rand){
            if(!s.func_177229_b(LIT)||rand.nextInt(5)!=0)return;
            Direction d=s.func_177229_b(FACE);double t=(rand.nextDouble()-.5)*.8;
            w.func_195594_a(ParticleTypes.field_197631_x,pos.func_177958_n()+.5+d.func_82601_c()*t,
                pos.func_177956_o()+.55+d.func_96559_d()*t,pos.func_177952_p()+.5+d.func_82599_e()*t,0,.005,0);
        }
    }
    static abstract class Dial extends Display {
        Dial(String name){super(name);}
        abstract BlockState update(BlockState state,ServerWorld w,BlockPos p);
        @Override public void func_180633_a(World w,BlockPos p,BlockState s,LivingEntity who,ItemStack stack){
            super.func_180633_a(w,p,s,who,stack);
            if(w instanceof ServerWorld)func_225534_a_(s,(ServerWorld)w,p,w.field_73012_v);
        }
        @Override public void func_225534_a_(BlockState s,ServerWorld w,BlockPos p,Random random){
            BlockState changed=update(s,w,p);
            if(changed!=s)w.func_175656_a(p,changed);
            w.func_205220_G_().func_205360_a(p,this,20);
        }
    }
    static final class Compass extends Dial {
        Compass(){super("compass");setShape(box(3,0,3,13,4,13));}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(TURN,ANGLE);}
        @Override BlockState update(BlockState s,ServerWorld w,BlockPos p){
            BlockPos spawn=w.func_241135_u_();
            double angle=Math.toDegrees(Math.atan2(spawn.func_177952_p()-p.func_177952_p(),spawn.func_177958_n()-p.func_177958_n()));
            angle=(angle+45*s.func_177229_b(TURN)+360)%360;
            return s.func_206870_a(ANGLE,(int)Math.ceil(31*angle/360));
        }
    }
    static final class Clock extends Dial {
        Clock(){super("clock");}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(POSE,TIME);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){
            int pose;
            switch(c.func_196000_l()){
                case DOWN:return null;
                case EAST:pose=8;break;
                case SOUTH:pose=9;break;
                case WEST:pose=10;break;
                case NORTH:pose=11;break;
                default:pose=turn(c);
            }
            return func_176223_P().func_206870_a(POSE,pose);
        }
        @Override BlockState update(BlockState s,ServerWorld w,BlockPos p){
            return s.func_206870_a(TIME,(int)((w.func_72820_D()%24000)*63/24000+48)%64);
        }
        @Override public BlockState func_185499_a(BlockState s,Rotation r){
            int i=s.func_177229_b(POSE);
            return s.func_206870_a(POSE,i<8?r.func_185833_a(i,8):8+r.func_185833_a(i-8,4));
        }
        @Override public BlockState func_185471_a(BlockState s,Mirror m){
            int i=s.func_177229_b(POSE);
            return s.func_206870_a(POSE,i<8?m.func_185802_a(i,8):8+(m.func_185802_a((i-9)&3,4)+1)%4);
        }
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos pos,ISelectionContext context){
            switch(s.func_177229_b(POSE)){
                case 8:return box(0,0,0,3,16,16);
                case 9:return box(0,0,0,16,16,3);
                case 10:return box(13,0,0,16,16,16);
                case 11:return box(0,0,13,16,16,16);
                default:return box(0,0,0,16,3,16);
            }
        }
    }
}
