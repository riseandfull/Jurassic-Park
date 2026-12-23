package local.test;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import static local.test.Checks.*;

/** 临时测试配方仅放在隔离测试运行时的内存中，结束后还原。 */
final class ConflictChecks{
    static Class<?> type()throws Exception{return Class.forName("jurassic.ports.RecipeConflict");}
    static String[] out={"minecraft:iron_ingot","minecraft:gold_ingot","minecraft:emerald"};
    static String[] rest={"minecraft:bucket","minecraft:glass_bottle","minecraft:bowl"};
    static String input="minecraft:dragon_egg";
    static ResourceLocation key(int n){return new ResourceLocation("jctest:qa_choice_"+n);}
    static List<IRecipe<?>> add(RecipeManager m){
        List<IRecipe<?>> before=new ArrayList<>(m.func_199510_b()),after=new ArrayList<>(before);
        for(int i=0;i<3;i++){
            final int n=i;
            NonNullList<Ingredient> list=NonNullList.func_191196_a();list.add(Ingredient.func_199804_a(item(input)));
            after.add(new ShapelessRecipe(key(i),"",stack(out[i]),list){
                @Override public NonNullList<ItemStack> func_179532_b(CraftingInventory grid){
                    NonNullList<ItemStack> ret=NonNullList.func_191197_a(grid.func_70302_i_(),ItemStack.field_190927_a);
                    for(int k=0;k<grid.func_70302_i_();k++)if(!grid.func_70301_a(k).func_190926_b())ret.set(k,stack(rest[n]));
                    return ret;
                }
            });
        }
        m.func_223389_a(after);return before;
    }
    static void action(PlayerEntity p,int id,boolean prev)throws Exception{
        java.lang.reflect.Constructor<?> ctor=Class.forName(type().getName()+"$Choose").getDeclaredConstructor(int.class,boolean.class);
        ctor.setAccessible(true);call(ctor.newInstance(id,prev),"apply",p);
    }
    static int number(Container c){
        Item result=c.func_75139_a(0).func_75211_c().func_77973_b();
        for(int i=0;i<out.length;i++)if(result==item(out[i]))return i;
        return -1;
    }
    static void run(ServerWorld w,PlayerEntity p){
        test("CONFLICT_RESULT",()->{
            Container c=p.field_71070_bA;
            ok(c instanceof PlayerContainer,"背包合成 "+c);
            RecipeManager m=w.func_199532_z();
            List<IRecipe<?>> before=add(m);
            CraftingInventory g=(CraftingInventory)c.func_75139_a(1).field_75224_c;
            try{
                g.func_70299_a(0,stack(input));
                int i=number(c);
                ok(i>=0,"三个输出 "+c.func_75139_a(0).func_75211_c());
                ok((boolean)read(Class.forName(type().getName()+"Choice"),"installed"),"合成表选择入口");
                ok(((List<?>)call(type(),"matching",g,w)).size()==3,"不同返还物可选");
                action(p,42,false);ok(number(c)==i,"错误窗口");
                action(p,c.field_75152_c,true);ok(number(c)==(i+2)%3,"逆向选择");
                action(p,c.field_75152_c,false);ok(number(c)==i,"正向选择");
                int target=(i+1)%3;
                ok((boolean)call(type(),"select",p,key(target)),"指定选择");
                c.func_75130_a(g);ok(number(c)==target,"选择保持");
                c.func_184996_a(0,0,ClickType.PICKUP,p);
                ok(p.field_71071_by.func_70445_o().func_77973_b()==item(out[target]),"拿到选择物");
                ok(g.func_70301_a(0).func_77973_b()==item(rest[target]),"返还对应容器 "+g.func_70301_a(0));
                ok(c.func_75139_a(0).func_75211_c().func_190926_b(),"不能重复拿取");
                g.func_70299_a(0,stack(input));ok(number(c)==i,"换料清除选择");
                OffsetGrid other=new OffsetGrid(p);ok(call(type(),"matrix",other)==other.grid,"第三方工作台输出在末格");
                other.ambiguous(p);ok(call(type(),"matrix",other)==null,"拒绝多组合成台");
            }finally{
                p.field_71071_by.func_70437_b(ItemStack.field_190927_a);
                g.func_70299_a(0,ItemStack.field_190927_a);
                // 清理临时配方，避免重进同一场景时原版读取失效的配方标识。
                for(int k=0;k<out.length;k++)m.func_215367_a(key(k)).ifPresent(r->p.func_195069_b(Collections.singletonList(r)));
                m.func_223389_a(before);
            }
        });
    }
    static final class OffsetGrid extends Container{
        CraftingInventory grid=new CraftingInventory(this,2,2);
        OffsetGrid(PlayerEntity p){
            super(null,77);
            func_75146_a(new Slot(p.field_71071_by,8,0,0));
            for(int i=0;i<4;i++)func_75146_a(new Slot(grid,i,20+i*18,0));
            ambiguous(p);
        }
        void ambiguous(PlayerEntity p){func_75146_a(new CraftingResultSlot(p,grid,new CraftResultInventory(),0,20,30));}
        public boolean func_75145_c(PlayerEntity p){return true;}
    }
    static List<IRecipe<?>> serverBefore,clientBefore;
    static void ui(ServerWorld w,PlayerEntity p,int t)throws Exception{
        if(t==40){
            ((ServerPlayerEntity)p).func_71033_a(GameType.SURVIVAL);p.field_71075_bZ.field_75102_a=true;
            serverBefore=add(w.func_199532_z());
            p.field_71071_by.func_70299_a(25,stack(BookChecks.BOOK));p.field_71071_by.func_70299_a(26,stack(input));
            BlockPos table=p.func_233580_cy_().func_177982_a(-2,0,-1);w.func_175656_a(table,Blocks.field_150462_ai.func_176223_P());
            ok((boolean)call(BookChecks.transfer(),"apply",p,key(2))&&number(p.field_71070_bA)==2,"指南书直接选第三份配方");
        }
        if(t==95)ok(number(p.field_71070_bA)==0,"左键正向回绕");
        if(t==131)ok(number(p.field_71070_bA)==2,"右键反向回绕");
        if(t==178){
            p.func_71053_j();p.field_71075_bZ.field_75102_a=false;
            if(serverBefore!=null)w.func_199532_z().func_223389_a(serverBefore);
        }
    }
    static void inspect(Minecraft mc,int t)throws Exception{
        if(t==53){clientBefore=add(mc.field_71441_e.func_199532_z());return;}
        if(t==170){if(clientBefore!=null)mc.field_71441_e.func_199532_z().func_223389_a(clientBefore);return;}
        ContainerScreen<?> view=(ContainerScreen<?>)mc.field_71462_r;
        Container c=mc.field_71439_g.field_71070_bA;
        if(t==84||t==122){
            Slot r=c.func_75139_a(0);
            ok((boolean)call(Class.forName(type().getName()+"$Overlay"),"act",view,(double)(view.getGuiLeft()+r.field_75223_e+2),(double)(view.getGuiTop()+r.field_75221_f-10),null,t==84?0:1),"点按合成选择按钮");
            return;
        }
        ok(number(c)==(t==115?0:2),"结果同步 "+number(c));
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-switch-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA switch "+msg.getString()));
    }
}

