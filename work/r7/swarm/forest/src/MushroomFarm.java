package jurassic.forest;

import forestry.api.core.ForestryAPI;
import forestry.api.farming.*;
import forestry.farming.logic.crops.CropDestroy;
import forestry.farming.logic.farmables.FarmableVanillaMushroom;
import java.util.Random;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.state.*;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import static jurassic.forest.Forest.*;
import static jurassic.forest.Greenhouse.BLOCKS;

/** 恢复旧版农场专用蘑菇苗。野生小蘑菇仍按原版扩散。 */
final class MushroomFarm {
    static final RegistryObject<Seedling> BROWN=BLOCKS.register("farm_brown_mushroom",()->new Seedling(Blocks.field_150338_P));
    static final RegistryObject<Seedling> RED=BLOCKS.register("farm_red_mushroom",()->new Seedling(Blocks.field_150337_Q));
    static void register(IEventBus bus){
        // 原 PluginFarming.getHiddenItems 隐藏农用苗。种苗入口仍是原版蘑菇。
        ITEMS.register("farm_brown_mushroom",()->new BlockItem(BROWN.get(),new Item.Properties()));
        ITEMS.register("farm_red_mushroom",()->new BlockItem(RED.get(),new Item.Properties()));
        // 正式版在公共设置时将农作物清单复制到农场属性，须在此之前登记。
        bus.addGenericListener(Item.class,EventPriority.LOWEST,MushroomFarm::connect);
    }
    private static void connect(RegistryEvent.Register<Item> event){
        IFarmRegistry farm=ForestryAPI.farmRegistry;
        if(farm==null)return;
        attach(farm,BROWN.get(),Blocks.field_150420_aW);
        attach(farm,RED.get(),Blocks.field_150419_aX);
    }
    private static void attach(IFarmRegistry farm,Seedling seed,Block cap){
        ItemStack item=new ItemStack(seed.mushroom);
        for(IFarmable other:farm.getFarmables("farmShroom"))if(other.isGermling(item))return;
        farm.registerFarmables("farmShroom",new Mushroom(item,seed.func_176223_P(),cap));
    }

    static final class Seedling extends MushroomBlock {
        static final BooleanProperty MATURE=BooleanProperty.func_177716_a("mature");
        final Block mushroom;
        Seedling(Block mushroom){
            super(AbstractBlock.Properties.func_200950_a(mushroom).func_200944_c());
            this.mushroom=mushroom;
            func_180632_j(func_176223_P().func_206870_a(MATURE,false));
        }
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(MATURE);}
        @Override public ItemStack getPickBlock(BlockState s,RayTraceResult hit,IBlockReader world,BlockPos pos,PlayerEntity player){
            return new ItemStack(mushroom);
        }
        @Override public void func_225542_b_(BlockState s,ServerWorld world,BlockPos pos,Random random){
            if(random.nextInt(2)!=0||!world.isAreaLoaded(pos,4))return;
            if(!s.func_177229_b(MATURE)){
                world.func_180501_a(pos,s.func_206870_a(MATURE,true),2);
            }else if(world.func_201696_r(pos.func_177984_a())<=7){
                func_226940_a_(world,pos,s,random);
            }
        }
        @Override public boolean func_180670_a(World world,Random random,BlockPos pos,BlockState s){
            return random.nextFloat()<0.45;
        }
        @Override public boolean func_226940_a_(ServerWorld world,BlockPos pos,BlockState s,Random random){
            // 原版按方块实例选红、棕巨蘑。空间不足时放回未成熟的农用苗。
            return world.isAreaLoaded(pos,4)&&((MushroomBlock)mushroom).func_226940_a_(world,pos,s.func_206870_a(MATURE,false),random);
        }
    }

    /** 菇盖的零产出不能当成空气物品送入农场。旧版菇柄与菇盖共用掉落。 */
    static final class Harvest extends CropDestroy {
        final Block cap;
        Harvest(World world,BlockState state,BlockPos pos,Block cap){
            super(world,state,pos.func_185334_h(),null);
            this.cap=cap;
        }
        @Override protected boolean isCrop(World world,BlockPos pos){
            // 逐块采收时相邻表面会变化，只核对原作物类型。
            return world.func_180495_p(pos).func_177230_c()==blockState.func_177230_c();
        }
        @Override protected NonNullList<ItemStack> harvestBlock(World world,BlockPos pos){
            NonNullList<ItemStack> result=NonNullList.func_191196_a();
            for(ItemStack item:super.harvestBlock(world,pos))if(!item.func_190926_b())result.add(item);
            // 1.16.5 的独立菇柄默认没有普通掉落。保留资料包给菇柄提供的非空产物。
            if(blockState.func_177230_c()==Blocks.field_196706_do&&result.isEmpty()&&world.func_175623_d(pos)){
                for(ItemStack item:Block.func_220070_a(cap.func_176223_P(),(ServerWorld)world,pos,null)){
                    if(!item.func_190926_b())result.add(item);
                }
            }
            return result;
        }
    }

    static final class Mushroom extends FarmableVanillaMushroom {
        private final Block cap;
        Mushroom(ItemStack item,BlockState seed,Block cap){super(item,seed,cap);this.cap=cap;}
        @Override public void addInformation(IFarmableInfo info){
            super.addInformation(info);
            info.addSeedlings(germling);
        }
        @Override public ICrop getCropAt(World world,BlockPos pos,BlockState state){
            if(state.func_177230_c()==cap)return new Harvest(world,state,pos,cap);
            if(state.func_177230_c()!=Blocks.field_196706_do)return null;
            // 旧版菇柄和同色菇盖共用方块编号。新版两色菇柄相同，仅认上方有匹配菇盖的植株。
            BlockPos top=pos;
            for(int n=0;n<16;n++){
                top=top.func_177984_a();
                if(!world.func_175667_e(top))break;
                Block b=world.func_180495_p(top).func_177230_c();
                if(b==cap)return new Harvest(world,state,pos,cap);
                if(b!=Blocks.field_196706_do)break;
            }
            return null;
        }
    }
}
