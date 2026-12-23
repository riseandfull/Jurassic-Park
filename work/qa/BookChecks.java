package local.test;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.server.ServerWorld;
import static local.test.Checks.*;

final class BookChecks{
    static final String BOOK="guidebook:guidebook";
    static Class<?> transfer()throws Exception{return Class.forName("jurassic.ports.GuideBookTransfer");}
    static Class<?> screen()throws Exception{return Class.forName("jurassic.ports.GuideBookView");}
    static BlockPos table;
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        if(time==45){
            ((ServerPlayerEntity)p).func_71033_a(GameType.SURVIVAL);p.field_71075_bZ.field_75102_a=true;
            p.field_71071_by.func_70299_a(22,stack(BOOK));
            table=p.func_233580_cy_().func_177982_a(-2,0,-1);w.func_175656_a(table,Blocks.field_150462_ai.func_176223_P());
            ok(call(transfer(),"nearest",p)!=null,"附近工作台");
            ok(!(boolean)call(transfer(),"apply",p,new ResourceLocation("minecraft:unknown_qa_recipe")),"拒绝伪造配方");
            ok(!(boolean)call(transfer(),"apply",p,new ResourceLocation(BOOK)),"拒绝缺料");
            p.field_71071_by.func_70299_a(30,stack("minecraft:book"));p.field_71071_by.func_70299_a(31,stack("minecraft:crafting_table"));
        }
        if(time==206){
            Container c=p.field_71070_bA;
            ok(c instanceof WorkbenchContainer&&c.func_75139_a(0).func_75211_c().func_77973_b()==item(BOOK),"工作台显示合成结果 "+c);
            ok(c.func_75139_a(1).func_75211_c().func_77973_b()==item("minecraft:book")&&c.func_75139_a(4).func_75211_c().func_77973_b()==item("minecraft:crafting_table"),"工作台准确摆放");
            ok(p.field_71071_by.func_70301_a(30).func_190926_b()&&p.field_71071_by.func_70301_a(31).func_190926_b(),"服务端扣料");
            ok(!(boolean)call(transfer(),"apply",p,new ResourceLocation(BOOK)),"拒绝覆盖现有格");
        }
        if(time==252){p.func_71053_j();p.field_71075_bZ.field_75102_a=false;}
    }
    static void inspect(Minecraft mc,int t)throws Exception{
        if(t==72){
            call(screen(),"open",ItemStack.field_190927_a,false);
            Object index=call(screen(),"data");int[] counts=new int[4];for(Object pg:(List<?>)read(index,"pages"))counts[(int)read(pg,"kind")]++;
            System.out.println("JC_QA BOOK_PAGES "+Arrays.toString(counts));
            ok(counts[0]>100&&counts[1]>40&&counts[2]>10&&counts[3]==18,"配方分类");
            return;
        }
        Screen view=mc.field_71462_r;
        if(t==96){
            ok(screen().isInstance(view),"目录");
            call(view,"turn",1);ok((int)read(read(view,"current"),"page")==1,"翻页");
            ((TextFieldWidget)read(view,"search")).func_146180_a("@gendustry");
            ok(((List<?>)read(view,"results")).size()>20,"模组筛选");
            return;
        }
        if(t==120){
            call(view,"visit",stack("minecraft:iron_ingot"),false);
            Object state=read(view,"current");write(state,"tab",1);return;
        }
        if(t==144){
            call(view,"back");
            ok(((TextFieldWidget)read(view,"search")).func_146179_b().equals("@gendustry"),"筛选历史");
            call(view,"visit",stack("minecraft:nether_wart"),true);Object state=read(view,"current");write(state,"tab",2);
            Object page=((List<?>)((List<?>)read(state,"lists")).get(2)).get(0);
            ok(((ItemStack)call(page,"icon",0,0)).func_77973_b()==item("minecraft:nether_wart")&&((ItemStack)call(page,"icon",1,0)).func_77973_b() instanceof PotionItem,"酿造台配料与药水顺序");return;
        }
        if(t==166){call(view,"visit",stack(BOOK),false);return;}
        if(t==185){
            Object s=read(view,"current");List<?> pages=(List<?>)((List<?>)read(s,"lists")).get(0);
            ok(!pages.isEmpty()&&(boolean)read(view,"table"),"一键摆放入口");
            call(view,"arrange",pages.get(0));return;
        }
        if(t==224)ok(mc.field_71439_g.field_71070_bA instanceof WorkbenchContainer,"工作台同步");
        net.minecraft.util.ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-book-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA book "+msg.getString()));
    }
}

