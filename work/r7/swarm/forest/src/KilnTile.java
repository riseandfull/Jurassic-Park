package jurassic.forest;

import java.util.Arrays;
import net.minecraft.block.BlockState;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** 只在低角存档。装填或木种等级改变时重置，不能沿用前一窑的进度。 */
final class KilnTile extends TileEntity implements ITickableTileEntity {
    int elapsed,total;
    private byte[] layout=new byte[0];
    private boolean verified;
    KilnTile(){super(Kiln.TILE.get());}
    void start(KilnGrid.Layout grid){
        elapsed=0;total=grid.duration;layout=grid.codes.clone();verified=true;func_70296_d();
    }
    boolean matches(KilnGrid.Layout grid){
        return total==grid.duration&&total>0&&Arrays.equals(layout,grid.codes)&&func_174877_v().equals(grid.anchor);
    }
    @Override public void func_73660_a(){
        World w=func_145831_w();
        BlockPos p=func_174877_v();
        if(w==null||w.field_72995_K||func_145837_r()||!w.func_175667_e(p))return;
        if(layout.length>=3){
            int x=layout[0],z=layout[2];
            // 整个边界跨越至多四个区块。相邻区块不在时保持当前进度且不强行装载。
            if(!w.func_175667_e(p.func_177982_a(-1,0,-1))||!w.func_175667_e(p.func_177982_a(-1,0,z))||
               !w.func_175667_e(p.func_177982_a(x,0,-1))||!w.func_175667_e(p.func_177982_a(x,0,z))){
                verified=false;return;
            }
        }
        if(!verified||elapsed%100==0||elapsed+1>=total){
            KilnGrid.Layout grid=new KilnGrid.Layout(w,p);
            if(grid.paused){verified=false;return;}
            if(grid.error!=null||!matches(grid)){grid.shape(w,false);return;}
            verified=true;
            if(elapsed+1>=total){grid.finish(w);return;}
        }
        elapsed++;
        if(elapsed%20==0)func_70296_d();
    }
    @Override public CompoundNBT func_189515_b(CompoundNBT tag){
        super.func_189515_b(tag);
        tag.func_74768_a("BurnTime",elapsed);
        tag.func_74768_a("WoodBurnTime",total);
        tag.func_74773_a("KilnLayout",layout.clone());
        return tag;
    }
    @Override public void func_230337_a_(BlockState state,CompoundNBT tag){
        super.func_230337_a_(state,tag);
        total=Math.min(24000,Math.max(0,tag.func_74762_e("WoodBurnTime")));
        elapsed=Math.min(total,Math.max(0,tag.func_74762_e("BurnTime")));
        byte[] saved=tag.func_74770_j("KilnLayout");
        layout=saved.length<=489?saved.clone():new byte[0];verified=false;
    }
}

