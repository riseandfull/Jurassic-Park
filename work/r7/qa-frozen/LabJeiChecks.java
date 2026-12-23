package local.test;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.ResourceLocation;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import local.jurassic.LabJei;
import static local.test.Checks.*;

// 实际取出 JEI 索引，逐种检查主原料、耗材和所有产物的查询结果。
final class LabJeiChecks {
    static final String J="jurassicraft:";
    static final String[] IDS={"fossil_grinder","dna_extractor","dna_sequencer","dna_synthesizer","embryonic_machine",
        "embryo_calcification_machine","incubator","dna_combinator_hybridizer","cleaning_station"};
    @SuppressWarnings("unchecked")
    static void index()throws Exception{
        ok(LabJei.runtime!=null,"JEI 未载入");
        IRecipeManager rm=LabJei.runtime.getRecipeManager();
        int count=0,links=0;
        for(int k=0;k<IDS.length;k++){
            ResourceLocation uid=LabJei.panel(k);
            IRecipeCategory<LabJei.Row> page=(IRecipeCategory<LabJei.Row>)rm.getRecipeCategory(uid,true);
            ok(page!=null&&page.getTitle().equals(stack(J+IDS[k]).func_200301_q().getString()),"名称 "+uid);
            ok(rm.getRecipeCatalysts(page).stream().anyMatch(x->x instanceof ItemStack),"设备入口 "+uid);
            List<LabJei.Row> rows=rm.getRecipes(page,null,true);
            ok(rows.size()>=7,"配方丢失 "+uid+" "+rows.size());
            count+=rows.size();
            int pair=0;
            for(LabJei.Row row:rows){
                ok(row.step==k&&!row.inputs.isEmpty()&&!row.outputs.isEmpty(),"设备混入 "+uid);
                ok(rm.createRecipeLayoutDrawable(page,row,rm.createFocus(IFocus.Mode.INPUT,row.inputs.get(0).get(0)))!=null,"JEI 布局 "+uid);
                for(boolean in:new boolean[]{true,false}){
                    for(List<ItemStack> group:in?row.inputs:row.outputs){
                        ok(!group.isEmpty(),"空物品列表 "+uid);
                        for(ItemStack s:group){
                            ok(!s.func_190926_b(),"空物品 "+uid);
                            IFocus<ItemStack> focus=rm.createFocus(in?IFocus.Mode.INPUT:IFocus.Mode.OUTPUT,s);
                            ok(rm.getRecipes(page,focus,true).contains(row),"材料或产物查不到 "+uid+" "+s);
                            links++;
                        }
                    }
                }
                if(k==3)ok(row.outputs.size()==2&&row.outputs.get(1).get(0).func_77973_b()==row.inputs.get(0).get(0).func_77973_b(),"合成返盘");
                if(k==7)ok(row.inputs.size()==2&&row.inputs.get(0).get(0).func_77973_b()==row.inputs.get(1).get(0).func_77973_b(),"同物种配对");
                if(k==8)ok(row.inputs.size()==2&&row.outputs.size()==2&&row.outputs.get(1).get(0).func_77973_b()==item("minecraft:bucket"),"洗石空桶");
                pair+=row.outputs.get(0).size();
            }
            System.out.println("JC_QA LAB_INDEX "+uid+" 配方 "+rows.size()+" 首槽备选 "+pair);
        }
        System.out.println("JC_QA LAB_LOOKUPS 配方 "+count+" 双向关联 "+links);
        ok(count>245&&links>900,"设备查询覆盖 "+count+" "+links);
    }
    static void frame(Minecraft m,int t)throws Exception{
        Screen s=m.field_71462_r;
        if(t==167){
            ok(s!=null&&s.getClass().getName().equals("local.jurassic.LabView"),"缺少实验设备界面");
            int x=(int)read(s,"field_147003_i"),y=(int)read(s,"field_147009_r");
            ok(s.func_231044_a_(x+265,y+176,0),"配方按钮没有响应");
            return;
        }
        if(t==205||t==240){
            int k=t==205?0:8;
            LabJei.runtime.getRecipesGui().showCategories(Collections.singletonList(LabJei.panel(k)));
            return;
        }
        ok(s!=null&&s.getClass().getName().startsWith("mezz.jei."),"未进入设备配方页 "+s);
        m.func_193033_an().func_191788_b();
        ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-lab-jei-"+t+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA LAB_JEI_SHOT "+msg.getString()));
        if(t==263)m.func_147108_a(null);
    }
}
