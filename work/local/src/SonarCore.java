package local.heritage;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.item.*;
import net.minecraft.state.BooleanProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import sonar.core.api.blocks.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.*;
import java.util.function.Supplier;

@Mod("sonarcore")
public class SonarCore {
    static final DeferredRegister<Item> I=DeferredRegister.create(ForgeRegistries.ITEMS,"sonarcore");
    static final DeferredRegister<Block> B=DeferredRegister.create(ForgeRegistries.BLOCKS,"sonarcore");
    static RegistryObject<Block> block(String id,Supplier<Block> factory){
        RegistryObject<Block> b=B.register(id,factory);
        I.register(id,()->new BlockItem(b.get(),new Item.Properties().func_200916_a(ItemGroup.field_78030_b)));return b;
    }
    static AbstractBlock.Properties stone(boolean dirt){
        return AbstractBlock.Properties.func_200945_a(dirt?Material.field_151578_c:Material.field_151576_e).func_200948_a(dirt?1f:2f,dirt?4f:10f);
    }
    public SonarCore(){
        for(String suffix:new String[]{"stone","stone_brick","dirt","dirt_brick"}){
            String n="reinforced_"+suffix;
            boolean dirt=suffix.startsWith("dirt");
            RegistryObject<Block> obj=block(n,()->new Block(stone(dirt)));
            block(n+"_stairs",()->new StairsBlock(()->obj.get().func_176223_P(),stone(dirt)));
            block(n+"_fence",()->new FenceBlock(stone(dirt)));
            block(n+"_gate",()->new FenceGateBlock(stone(dirt)));
        }
        int start=100;
        for(String style:new String[]{"","rimmed_","black_rimmed_"}){
            int offset=0;
            for(String color:"normal black blue brown cyan green lightblue lightgrey lime magenta orange pink plain purple red yellow".split(" ")){
                int connection=start+offset++;
                block("stable_stone_"+style+color,()->new Connected(stone(false),connection));
            }
            start+=100;
        }
        block("stable_glass",()->new Glass(1));
        block("clear_stable_glass",()->new Glass(2));
        net.minecraftforge.eventbus.api.IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        I.register(bus);B.register(bus);
        if(FMLEnvironment.dist==Dist.CLIENT)bus.addListener(Client::setup);
    }
    public static class Connected extends Block implements IConnectedBlock,IStableBlock {
        static final BooleanProperty[] SIDE=new BooleanProperty[Direction.values().length];
        static {for(Direction d:Direction.values())SIDE[d.ordinal()]=BooleanProperty.func_177716_a(d.func_176742_j());}
        final int target;
        Connected(Properties props,int target){
            super(props);this.target=target;
            BlockState state=field_176227_L.func_177621_b();
            for(BooleanProperty side:SIDE)state=state.func_206870_a(side,false);
            func_180632_j(state);
        }
        @Override public int[] getConnections(){return new int[]{target};}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(SIDE);}
        boolean joins(BlockState adjacent){
            Block block=adjacent.func_177230_c();
            if(block instanceof Connected)return ((Connected)block).target==target;
            if(block instanceof IConnectedBlock)for(int id:((IConnectedBlock)block).getConnections())if(id==target)return true;
            return false;
        }
        BlockState neighbors(IBlockReader world,BlockPos pos){
            BlockState state=func_176223_P();
            for(Direction d:Direction.values())
                if(joins(world.func_180495_p(pos.func_177972_a(d))))state=state.func_206870_a(SIDE[d.ordinal()],true);
            return state;
        }
        @Override public BlockState func_196258_a(BlockItemUseContext ctx){return neighbors(ctx.func_195991_k(),ctx.func_195995_a());}
        @Override public void func_220082_b(BlockState state,World w,BlockPos p,BlockState old,boolean moving){
            // 指令或结构可能直接放入默认状态，此时需要补算当前格的连接。
            if(old.func_177230_c()!=this){
                BlockState updated=neighbors(w,p);
                if(state!=updated)w.func_180501_a(p,updated,2);
            }
        }
        @Override public BlockState func_196271_a(BlockState state,Direction side,BlockState adjacent,IWorld w,BlockPos p,BlockPos q){
            return state.func_206870_a(SIDE[side.ordinal()],joins(adjacent));
        }
        @Override public BlockState func_185499_a(BlockState state,Rotation rotation){
            BlockState result=state;
            for(Direction d:Direction.values())
                result=result.func_206870_a(SIDE[rotation.func_185831_a(d).ordinal()],state.func_177229_b(SIDE[d.ordinal()]));
            return result;
        }
        @Override public BlockState func_185471_a(BlockState state,Mirror mirror){
            BlockState result=state;
            for(Direction d:Direction.values())
                result=result.func_206870_a(SIDE[mirror.func_185803_b(d).ordinal()],state.func_177229_b(SIDE[d.ordinal()]));
            return result;
        }
    }
    public static final class Glass extends Connected implements IStableGlass {
        Glass(int target){super(Properties.func_200945_a(Material.field_151592_s).func_226896_b_().func_200948_a(.6f,3f)
            .func_200947_a(SoundType.field_185853_f).func_235838_a_(s->9),target);}
        @Override public boolean func_200122_a(BlockState state,BlockState next,Direction side){
            return joins(next)||super.func_200122_a(state,next,side);
        }
        @Override public float func_220080_a(BlockState state,IBlockReader w,BlockPos pos){return 1;}
        @Override public boolean func_200123_i(BlockState state,IBlockReader w,BlockPos pos){return true;}
    }
    static class Client {
        static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e){
            e.enqueueWork(()->{
                for(RegistryObject<Block> b:B.getEntries())if(b.get() instanceof Glass)
                    net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(b.get(),net.minecraft.client.renderer.RenderType.func_228645_f_());
            });
        }
    }
}
