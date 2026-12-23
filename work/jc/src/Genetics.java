package local.jurassic;

import net.minecraft.block.Block;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import static local.jurassic.Jurassic.*;

final class Genetics {
    static void init(){
        for(String s:new String[]{"gypsum_powder","dna_base_material"})add(s,()->new Item(props()));
        add("plaster_and_bandage",Wrap::new);
        add("growth_serum",Serum::new);
    }
    static final class Wrap extends Item {
        Wrap(){super(props());}
        @Override public ActionResultType func_195939_a(ItemUseContext c){
            World w=c.func_195991_k();BlockPos p=c.func_195995_a();
            Block b=w.func_180495_p(p).func_177230_c();
            if(!ID.equals(b.getRegistryName().func_110624_b()))return ActionResultType.PASS;
            String n=b.getRegistryName().func_110623_a();
            if(!n.startsWith("fossil_block_")&&!n.startsWith("deposit_")&&!n.startsWith("nest_fossil"))return ActionResultType.PASS;
            if(!w.field_72995_K){
                if(!w.func_175656_a(p,blocks.get(n.startsWith("nest_fossil")?"encased_"+n:n.replace("deposit_","encased_").replace("fossil_block_","encased_fossil_")).get().func_176223_P()))return ActionResultType.FAIL;
                if(c.func_195999_j()==null||!c.func_195999_j().field_71075_bZ.field_75098_d)c.func_195996_i().func_190918_g(1);
            }
            return ActionResultType.SUCCESS;
        }
    }
    static final class Serum extends Item {
        Serum(){super(props());}
        @Override public ActionResultType func_111207_a(ItemStack stack,PlayerEntity p,LivingEntity e,Hand h){
            if(!(e instanceof Dino)||((Dino)e).life.dead()||!e.func_70631_g_())return ActionResultType.PASS;
            if(!e.field_70170_p.field_72995_K){
                Dino d=(Dino)e;d.boost=(int)Math.min(Integer.MAX_VALUE,(long)d.boost+240L);
                if(!p.field_71075_bZ.field_75098_d){stack.func_190918_g(1);give(p,new ItemStack(item("empty_syringe")));}
            }
            return ActionResultType.SUCCESS;
        }
    }
    static int quality(ItemStack s){
        CompoundNBT n=s.func_77978_p();
        return n!=null&&n.func_74764_b("DNAQuality")?Math.min(100,Math.max(0,n.func_74762_e("DNAQuality"))):100;
    }
    static void mark(ItemStack s,int value){
        s.func_190925_c("jurassicraft").func_74768_a("DataVersion",1);
        s.func_77978_p().func_74768_a("DNAQuality",value);
        s.func_200302_a(new StringTextComponent(s.func_77973_b().func_200295_i(s).getString()+" · "+value+"%"));
    }
    static void give(PlayerEntity p,ItemStack s){
        if(!p.field_71071_by.func_70441_a(s))p.func_71019_a(s,false);
    }
    static ItemStack find(PlayerEntity p,Item what){
        for(int i=0;i<p.field_71071_by.func_70302_i_();i++){
            ItemStack s=p.field_71071_by.func_70301_a(i);
            if(!s.func_190926_b()&&s.func_77973_b()==what)return s;
        }
        return ItemStack.field_190927_a;
    }
    static boolean cost(Lab.Device d,PlayerEntity p,int step,ItemStack raw){
        if(p.field_71075_bZ.field_75098_d||step==7)return true;
        Item[] need=Specimens.cost(step,raw.func_77973_b());
        for(Item it:need)if(find(p,it).func_190926_b()){
            tip(p,"背包中缺少 "+new ItemStack(it).func_200301_q().getString());return false;
        }
        for(int i=0;i<need.length;i++)d.costs.set(i,find(p,need[i]).func_77979_a(1));
        return true;
    }
    static void tip(PlayerEntity p,String s){p.func_146105_b(new StringTextComponent(s),true);}
    // 两个同物种光盘的品质相加，最高 100%。第一张盘可随时空手取回。
    static boolean prepare(Lab.Device d,PlayerEntity p,ItemStack input,int step,World w,Hand hand){
        if(step==7&&d.finish==0&&!d.sample.func_190926_b()){
            if(input.func_190926_b()){
                p.func_184611_a(hand,d.sample);d.sample=ItemStack.field_190927_a;d.sync();return true;
            }
            if(input.func_77973_b()!=d.sample.func_77973_b()){tip(p,"请投入同物种的第二张光盘，或空手取回第一张");return true;}
            d.other=input.func_77946_l();d.other.func_190920_e(1);
            if(!p.field_71075_bZ.field_75098_d)input.func_190918_g(1);
            d.finish=w.func_82737_E()+Lab.TICKS[step];d.sync();
        }
        if(!d.sample.func_190926_b())return false;
        if(step==3&&quality(input)<100&&!input.func_190926_b()){tip(p,"DNA 品质未达 100%，请先合并同物种光盘");return true;}
        if(step==8&&input.func_77973_b()==Items.field_151131_as){
            if(d.water>0){tip(p,"清洗站内仍有水");return true;}
            d.water=8;
            if(!p.field_71075_bZ.field_75098_d){input.func_190918_g(1);give(p,new ItemStack(Items.field_151133_ar));}
            d.sync();tip(p,"已注水，可清洗 8 次");return true;
        }
        if(step==8&&d.water<=0){tip(p,"请先用水桶注水");return true;}
        return false;
    }
}

