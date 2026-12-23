package local.jurassic;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.enchantment.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraftforge.common.ToolType;

// 原版 JC 把原矿、石膏包裹后的标本和清洗物分成三个阶段。未包裹的标本不能直接采下。
final class Excavation extends Block {
    final boolean fragile,amber,explosive;
    Excavation(boolean fragile,boolean amber,boolean explosive,int level,float hardness,float resistance){
        super(AbstractBlock.Properties.func_200950_a(Blocks.field_150348_b)
            .func_200948_a(hardness,resistance).harvestTool(ToolType.PICKAXE).harvestLevel(level).func_235861_h_());
        this.fragile=fragile;this.amber=amber;this.explosive=explosive;
    }
    static Excavation amber(){return new Excavation(false,true,false,2,3,5);}
    static Excavation plant(){return new Excavation(false,false,false,0,2,8);}
    static Excavation gypsum(){return new Excavation(false,false,true,0,1.5f,1.5f);}
    static Excavation deposit(boolean wrapped){return new Excavation(!wrapped,false,false,1,2,5);}
    @Override public boolean canHarvestBlock(BlockState s,IBlockReader w,BlockPos pos,PlayerEntity p){
        return !fragile&&super.canHarvestBlock(s,w,pos,p);
    }
    @Override public boolean canDropFromExplosion(BlockState s,IBlockReader w,BlockPos p,Explosion explosion){return explosive;}
    @Override public List<ItemStack> func_220076_a(BlockState s,LootContext.Builder loot){
        if(fragile)return Collections.emptyList();
        if(!amber)return super.func_220076_a(s,loot);
        ItemStack tool=loot.func_216019_b(LootParameters.field_216289_i);
        int fortune=tool==null?0:EnchantmentHelper.func_77506_a(Enchantments.field_185308_t,tool);
        if(fortune<=0||EnchantmentHelper.func_77506_a(Enchantments.field_185306_r,tool)>0)
            return super.func_220076_a(s,loot);
        // 每颗琥珀独立抽取蚜虫或蚊虫，时运不能只增大同一品种的堆叠数。
        int count=Math.max(1,loot.func_216018_a().field_73012_v.nextInt(fortune+2));
        List<ItemStack> drops=new ArrayList<>();
        for(int i=0;i<count;i++)drops.addAll(super.func_220076_a(s,loot));
        return drops;
    }
}
