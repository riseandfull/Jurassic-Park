package local.test;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.server.ServerWorld;
import static local.test.Checks.*;

final class ForestryChecks{
    static final String ID="forestry:foresters_manual";
    static void ui(ServerWorld w,PlayerEntity p,int t){
        if(t==45){
            ItemStack book=stack(ID);
            ok(!book.func_190926_b(),"手册物品");
            p.func_184611_a(Hand.MAIN_HAND,book);
            ok(book.func_77957_a(w,p,Hand.MAIN_HAND).func_188397_a()==ActionResultType.SUCCESS,"右键打开");
        }
    }
    static void inspect(Minecraft mc,int t)throws Exception{
        Screen s=mc.field_71462_r;
        ok(s!=null&&s.getClass().getName().startsWith("vazkii.patchouli.client.book.gui.GuiBook"),"打开林务员手册 "+s);
        Object book=read(s,"book"),contents=read(book,"contents");
        Map<?,?> entries=(Map<?,?>)read(contents,"entries");
        if(t==72){
            Object err=call(contents,"getException");ok(err==null,"Patchouli 加载 "+err);
            int cat=((Map<?,?>)read(contents,"categories")).size();
            System.out.println("JC_QA FOREST_BOOK entries="+entries.size()+" categories="+cat);
            ok(entries.size()==74&&cat==11,"手册目录数量");
            for(String[] rec:new String[][]{{ID,"林务员手册"},{"forestry:apiary","蜂箱"},{"forestry:carpenter","木工机"},{"forestry:fabricator","热电子加工台"}})
                ok(stack(rec[0]).func_200301_q().getString().equals(rec[1]),rec[0]+" "+stack(rec[0]).func_200301_q().getString());
            String name=I18n.func_135052_a("for.fence.grammar","栗木");
            ok(name.equals("栗木栅栏"),"林木占位符 "+name);
            List<String> english=new ArrayList<>();
            for(Object e:entries.values()){
                String title=((ITextComponent)call(e,"getName")).getString();
                if(!title.matches(".*[一-鿿].*"))english.add(title);
            }
            ok(english.isEmpty(),"未译标题 "+english);
        }
        if(t==88||t==120||t==152||t==184){
            String path=t==88?"beekeeping/introduction":t==120?"core/engines/biogas_engine":t==152?"farming/farm_configuration":"mail/mailbox";
            Object e=entries.get(new ResourceLocation("forestry",path));
            if(e==null)for(Map.Entry<?,?> x:entries.entrySet())if(x.getKey().toString().endsWith(":"+path))e=x.getValue();
            ok(e!=null,"章节 "+path);
            Object next=Class.forName("vazkii.patchouli.client.book.gui.GuiBookEntry").getConstructor(book.getClass(),e.getClass()).newInstance(book,e);
            call(contents,"openLexiconGui",next,true);
            return;
        }
        if(t>88)ok(s.getClass().getSimpleName().equals("GuiBookEntry"),"章节界面");
        net.minecraft.util.ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-forest-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA FOREST_SHOT "+msg.getString()));
        if(t==207)mc.func_147108_a(null);
    }
}
