package local.heritage;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import static local.heritage.ImmersiveCraft.*;

// 旧工作台右侧的十个轮选配方。先模拟全部扣料，足量才同时提交台面和快捷栏的变动。
final class ImmersiveCraftRecipe {
    final ItemStack result;
    final ItemStack[] input;
    ImmersiveCraftRecipe(ItemStack result,ItemStack... input){this.result=result;this.input=input;}
    static ImmersiveCraftRecipe[][] book;
    static ImmersiveCraftRecipe[] recipes(Surface s){
        if(book==null)book=new ImmersiveCraftRecipe[][]{
            {new ImmersiveCraftRecipe(new ItemStack(SAW.get()),new ItemStack(Items.field_151055_y,3),new ItemStack(rock.get(),2)),
             new ImmersiveCraftRecipe(new ItemStack(CHISEL.get()),new ItemStack(Items.field_151055_y),new ItemStack(rock.get(),2)),
             new ImmersiveCraftRecipe(new ItemStack(Items.field_151033_d),new ItemStack(Items.field_151145_ak),new ItemStack(rock.get())),
             new ImmersiveCraftRecipe(new ItemStack(Items.field_151050_s),new ItemStack(Items.field_151055_y,2),new ItemStack(rock.get(),3)),
             new ImmersiveCraftRecipe(new ItemStack(Items.field_151049_t),new ItemStack(Items.field_151055_y,2),new ItemStack(rock.get(),3))},
            {new ImmersiveCraftRecipe(new ItemStack(Blocks.field_196662_n,4),new ItemStack(Blocks.field_196617_K)),
             new ImmersiveCraftRecipe(new ItemStack(Items.field_151055_y,4),new ItemStack(Blocks.field_196662_n,2))},
            {new ImmersiveCraftRecipe(new ItemStack(benches.get(1).get()),new ItemStack(Blocks.field_150347_e,8)),
             new ImmersiveCraftRecipe(new ItemStack(benches.get(2).get()),new ItemStack(Blocks.field_196662_n,8)),
             new ImmersiveCraftRecipe(new ItemStack(benches.get(3).get()),new ItemStack(Blocks.field_196662_n,8))}
        };
        Item tool=s.slots.get(0).func_77973_b();
        return book[tool==SAW.get()?1:tool==CHISEL.get()?2:0];
    }
    static ImmersiveCraftRecipe current(Surface s){
        ImmersiveCraftRecipe[] r=recipes(s);return r[Math.floorMod(s.schema,r.length)];
    }
    static void change(Surface s,int step){
        s.schema=Math.floorMod(s.schema+step,recipes(s).length);s.sync();
    }
    static Surface left(Surface s){
        BlockState st=s.func_195044_w();Direction facing=st.func_177229_b(FACE);
        BlockPos q=s.func_174877_v().func_177972_a(facing.func_176746_e());
        BlockState other=s.func_145831_w().func_180495_p(q);
        if(other.func_177230_c()!=benches.get(0).get()||!other.func_177229_b(PAIR)||other.func_177229_b(FACE)!=facing)return null;
        return surface(s.func_145831_w(),q);
    }
    static boolean matches(ItemStack cost,ItemStack found){
        if(found.func_190926_b())return false;
        if(cost.func_77973_b()==Blocks.field_196617_K.func_199767_j())return found.func_77973_b().func_206844_a(ItemTags.field_200038_h);
        if(cost.func_77973_b()==Blocks.field_196662_n.func_199767_j())return found.func_77973_b().func_206844_a(ItemTags.field_199905_b);
        return found.func_77969_a(cost);
    }
    String ingredients(Surface s,PlayerEntity player,boolean commit){
        Surface lhs=left(s);
        if(lhs==null)return "左侧工作台缺失";
        ItemStack[] material=new ItemStack[13];
        for(int i=0;i<material.length;i++)material[i]=i<4?lhs.slots.get(i):player.field_71071_by.func_70301_a(i-4);
        int[] used=new int[material.length];boolean enough=true;
        StringBuilder help=new StringBuilder();
        for(ItemStack wanted:input){
            int need=wanted.func_190916_E();
            for(int i=0;i<material.length&&need>0;i++){
                if(!matches(wanted,material[i]))continue;
                int amount=Math.min(need,material[i].func_190916_E()-used[i]);used[i]+=amount;need-=amount;
            }
            if(need>0)enough=false;
            help.append(need>0?"§c":"§a").append(wanted.func_151000_E().getString()).append(" ×").append(wanted.func_190916_E());
            if(need>0)help.append(" 缺").append(need);help.append("  ");
        }
        if(commit&&enough){
            for(int i=0;i<material.length;i++)if(used[i]>0)material[i].func_190918_g(used[i]);
            lhs.sync();give(player,result.func_77946_l());player.field_71070_bA.func_75142_b();
            return "已制作 "+result.func_151000_E().getString()+" ×"+result.func_190916_E();
        }
        return help.toString();
    }
}
