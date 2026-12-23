package local.jurassic;

import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.state.StateContainer;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.*;
import net.minecraft.world.IBlockReader;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import static local.jurassic.Jurassic.*;

final class Decor {
    static final String[] SITES="aquarium aquarium_coral aviary aviary_plants gallimimus_valley gallimimus_valley_plants gentle_giants gentle_giants_plants raptor_paddock raptor_paddock_plants".split(" ");
    static final String[] PENS="brachiosaurus dilophosaurus gallimimus parasaurolophus triceratops tyrannosaurus velociraptor".split(" ");
    static void init(IEventBus bus){
        for(String tree:new String[]{"ginkgo","calamites"}){
            block(tree+"_stairs",()->new StairsBlock(()->blocks.get(tree+"_planks").get().func_176223_P(),AbstractBlock.Properties.func_200950_a(Blocks.field_196662_n)));
            block(tree+"_slab",()->new SlabBlock(AbstractBlock.Properties.func_200950_a(Blocks.field_196662_n)));
        }
        for(String k:new String[]{"cycad","cycadeoidea","leaves","other","fern"})
            block("paleo_bale_"+k,()->new RotatedPillarBlock(AbstractBlock.Properties.func_200950_a(Blocks.field_150407_cf)));
        block("peat_moss",()->new Block(AbstractBlock.Properties.func_200950_a(Blocks.field_150346_d)));
        block("gracilaria_seaweed",Botany.Alga::new);
        Botany.plant("liriodendrites");
        for(String id:SITES)block("attraction_sign_"+id,()->new Board(true));
        for(String id:PENS)block("paddock_sign_"+id,()->new Board(false));
        if(FMLEnvironment.dist==Dist.CLIENT)bus.addListener(View::setup);
    }
    // 旧挂画实体转换为可水平旋转的薄板，保留正反两面和透明部分。
    static class Board extends HorizontalBlock {
        final boolean wide;
        Board(boolean wide){super(AbstractBlock.Properties.func_200950_a(Blocks.field_196662_n).func_226896_b_());this.wide=wide;}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(field_185512_D);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){return func_176223_P().func_206870_a(field_185512_D,c.func_195992_f().func_176734_d());}
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos p,ISelectionContext c){
            int low=wide?3:0;
            return s.func_177229_b(field_185512_D).func_176740_k()==Direction.Axis.X?Block.func_208617_a(7,low,0,9,16-low,16):Block.func_208617_a(0,low,7,16,16-low,9);
        }
    }
    static final class View {
        static void setup(FMLClientSetupEvent e){e.enqueueWork(()->{
            for(String id:blocks.keySet())if(id.contains("_sign_")||id.equals("liriodendrites")||id.equals("gracilaria_seaweed"))
                net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(blocks.get(id).get(),net.minecraft.client.renderer.RenderType.func_228643_e_());
        });}
    }
}

