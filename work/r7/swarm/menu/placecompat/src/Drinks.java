package jurassic.display;

import java.util.List;
import me.ferdz.placeableitems.block.PlaceableItemsBlock;
import me.ferdz.placeableitems.block.component.IBlockComponent;
import me.ferdz.placeableitems.block.component.impl.*;
import me.ferdz.placeableitems.tileentity.StackHolderTileEntity;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import static jurassic.display.Servings.placed;

/** 原药水和奶桶均饮用七次才生效。保留新版药水的物品数据与染色、桶的方向和正倒摆法。 */
final class Drinks {
    static final String SIPS="JurassicDisplaySips";
    static void setup(){
        for(String id:new String[]{"water_bucket","lava_bucket","milk_bucket","potion"}){
            PlaceableItemsBlock block=placed(id);
            if(block==null)continue;
            List<IBlockComponent> parts=block.getComponents();
            for(int n=0;n<parts.size();n++){
                IBlockComponent part=parts.get(n);
                if(part instanceof FilledBucketBlockComponent)parts.set(n,new Bucket(id.equals("milk_bucket")));
                else if(part instanceof PotionBlockComponent)parts.set(n,new Bottle());
            }
        }
    }
    static boolean sip(World w,BlockPos pos,TileEntity tile){
        int count=tile.getTileData().func_74762_e(SIPS);
        count=(Math.max(0,Math.min(count,6))+1)%7;
        tile.getTileData().func_74768_a(SIPS,count);
        tile.func_70296_d();
        w.func_184133_a(null,pos,SoundEvents.field_187664_bz,SoundCategory.BLOCKS,.5f,.9f+w.field_73012_v.nextFloat()*.1f);
        return count==0;
    }
    static final class Bottle extends PotionBlockComponent {
        @Override public boolean use(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand h,BlockRayTraceResult hit){
            if(w.field_72995_K||p.func_175149_v()||!w.func_175660_a(p,pos))return true;
            TileEntity tile=w.func_175625_s(pos);
            if(!(tile instanceof StackHolderTileEntity))return false;
            ItemStack dose=((StackHolderTileEntity)tile).getItemStack().func_77946_l();
            if(dose.func_77973_b()!=Items.field_151068_bn||!sip(w,pos,tile))return true;
            BlockState empty=placed("glass_bottle").func_176223_P()
                .func_206870_a(PlaceableItemsBlock.ROTATION,s.func_177229_b(PlaceableItemsBlock.ROTATION));
            dose.func_190920_e(1);
            if(w.func_175656_a(pos,empty))dose.func_77950_b(w,p);
            return true;
        }
    }
    static final class Bucket extends FilledBucketBlockComponent {
        final boolean milk;
        Bucket(boolean milk){this.milk=milk;}
        @Override public Class<? extends TileEntity> getTileEntityClass(BlockState s){return milk?Servings.Progress.class:null;}
        @Override public TileEntity createTileEntity(BlockState s,IBlockReader world){return milk?new Servings.Progress():null;}
        @Override public boolean use(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand h,BlockRayTraceResult hit)throws NotImplementedException{
            ItemStack inHand=p.func_184586_b(h);
            boolean collect=inHand.func_77973_b()==Items.field_151133_ar;
            if(!milk&&!collect)throw new NotImplementedException();
            if(w.field_72995_K||p.func_175149_v()||!w.func_175660_a(p,pos))return true;
            if(!collect){
                TileEntity tile=w.func_175625_s(pos);
                if(tile==null){
                    tile=new Servings.Progress();
                    w.func_175690_a(pos,tile);
                }
                if(!(tile instanceof Servings.Progress)||!sip(w,pos,tile))return true;
            }
            BlockState empty=placed("bucket").func_176223_P()
                .func_206870_a(BiPositionBlockComponent.UP,s.func_177229_b(BiPositionBlockComponent.UP))
                .func_206870_a(PlaceableItemsBlock.ROTATION,s.func_177229_b(PlaceableItemsBlock.ROTATION));
            if(!w.func_175656_a(pos,empty))return false;
            if(!collect)new ItemStack(Items.field_151117_aB).func_77950_b(w,p);
            else if(!p.func_184812_l_()){
                ItemStack filled=new ItemStack(s.func_177230_c().func_199767_j());
                inHand.func_190918_g(1);
                if(inHand.func_190926_b())p.func_184611_a(h,filled);
                else if(!p.field_71071_by.func_70441_a(filled))p.func_71019_a(filled,false);
            }
            return true;
        }
    }
}
