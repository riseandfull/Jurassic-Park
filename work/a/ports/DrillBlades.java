package jurassic.local;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.state.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.entity.player.PlayerEntity;
import java.util.Random;
import static jurassic.local.Drill.*;

final class DrillBlades extends Block{
    DrillBlades(){super(AbstractBlock.Properties.func_200945_a(Material.field_151573_f).func_200943_b(.1f).func_222380_e().func_226896_b_());}
    @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(FACING);}
    @Override public BlockRenderType func_149645_b(BlockState s){return BlockRenderType.INVISIBLE;}
    static void move(World w,BlockPos center,Direction face,boolean clear,PlayerEntity owner){
        Direction side=face.func_176746_e();
        BlockPos middle=center.func_177972_a(face);
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++){
            BlockPos at=middle.func_177967_a(side,x).func_177981_b(y);
            if(!w.func_175667_e(at)||!w.func_175723_af().func_177746_a(at))continue;
            BlockState state=w.func_180495_p(at);
            if(clear){
                if(state.func_177230_c()==BLADE.get()&&state.func_177229_b(FACING)==face)w.func_217377_a(at,false);
            }else if(owner!=null&&state.isAir(w,at)&&w.func_175660_a(owner,at)){
                BlockState blade=BLADE.get().func_176223_P().func_206870_a(FACING,face);
                net.minecraftforge.common.util.BlockSnapshot snap=net.minecraftforge.common.util.BlockSnapshot.create(w.func_234923_W_(),w,at);
                if(w.func_180501_a(at,blade,2)){
                    if(net.minecraftforge.event.ForgeEventFactory.onBlockPlace(owner,snap,face))snap.restore(true,false);
                    else w.func_205220_G_().func_205360_a(at,BLADE.get(),60);
                }
            }
        }
    }
    @Override public void func_225534_a_(BlockState s,ServerWorld w,BlockPos at,Random r){
        Direction f=s.func_177229_b(FACING);
        BlockPos base=at.func_177967_a(f,-1);
        if(!w.isAreaLoaded(base,1)){w.func_205220_G_().func_205360_a(at,this,100);return;}
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++){
            BlockState here=w.func_180495_p(base.func_177967_a(f.func_176746_e(),x).func_177981_b(y));
            if(here.func_177230_c()==HEAD_BLOCK.get()&&here.func_177229_b(FACING)==f){w.func_205220_G_().func_205360_a(at,this,100);return;}
        }
        w.func_217377_a(at,false);
    }
}

