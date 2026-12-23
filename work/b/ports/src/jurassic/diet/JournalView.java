package jurassic.diet;

import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;
import squeek.applecore.api.food.FoodValues;
import static jurassic.diet.DietClient.text;

/** 一页五餐。每行使用进食当时的营养记录，悬停物品可查看当前营养。 */
final class JournalView extends Screen {
    static final ResourceLocation BOOK=new ResourceLocation("minecraft","textures/gui/book.png");
    static final ResourceLocation SYMBOLS=new ResourceLocation(Diet.ID,"textures/icons.png");
    int page;
    boolean newest=true;
    JournalView(){super(new TranslationTextComponent("item.jurassic_diet.food_journal"));}
    private int left(){return (field_230708_k_-192)/2;}
    private int top(){return Math.max(0,(field_230709_l_-192)/2);}
    int pages(){return Math.max(1,(MealHistory.rows(Diet.clientHistory).size()+4)/5);}
    void turn(int delta){page=Math.max(0,Math.min(pages()-1,page+delta));}
    void reverse(){newest=!newest;page=0;}
    private void draw(MatrixStack m,String text,int x,int y,int color){field_230712_o_.func_238421_b_(m,text,left()+x,top()+y,color);}
    private void centered(MatrixStack m,String value,int x,int y,int color){draw(m,value,x-field_230712_o_.func_78256_a(value)/2,y,color);}
    private static boolean inside(double x,double y,int left,int top,int width,int height){return x>=left&&x<left+width&&y>=top&&y<top+height;}
    @Override public boolean func_231177_au__(){return false;}
    @Override public boolean func_231043_a_(double x,double y,double d){turn(d>0?-1:1);return true;}
    @Override public boolean func_231046_a_(int key,int scan,int mods){
        if(key==263||key==266){turn(-1);return true;}
        if(key==262||key==267){turn(1);return true;}
        if(key==82){reverse();return true;}
        return super.func_231046_a_(key,scan,mods);
    }
    @Override public boolean func_231044_a_(double mx,double my,int button){
        double x=mx-left(),y=my-top();
        if(button==0){
            if(inside(x,y,34,14,77,14)){reverse();return true;}
            if(inside(x,y,35,151,24,16)){turn(-1);return true;}
            if(inside(x,y,124,151,24,16)){turn(1);return true;}
        }
        return super.func_231044_a_(mx,my,button);
    }
    private void image(MatrixStack m,ResourceLocation atlas,int x,int y,int u,int v,int w,int h){
        RenderSystem.color4f(1,1,1,1);
        field_230706_i_.func_110434_K().func_110577_a(atlas);
        AbstractGui.func_238463_a_(m,left()+x,top()+y,u,v,w,h,256,256);
    }
    private void showMeal(MatrixStack m,ItemStack food,CompoundNBT meal,int y,boolean hovered){
        if(hovered)func_238467_a_(m,left()+34,top()+y-2,left()+149,top()+y+19,0x306e8462);
        field_230706_i_.func_175599_af().func_175042_a(food,left()+36,top()+y+1);
        FoodValues base=FoodValues.get(food);int actual=meal.func_74762_e("Hunger");
        String name=food.func_200301_q().getString();
        if(field_230712_o_.func_78256_a(name)>92)name=field_230712_o_.func_238412_a_(name,82)+"...";
        int original=base==null?actual:base.hunger;
        draw(m,name,55,y,actual<original?0x993f24:0x293426);
        int hearts=Math.max(1,Math.min(10,(Math.max(actual,original)+1)/2));
        for(int i=0;i<hearts;i++){
            int x=55+i*9;
            image(m,AbstractGui.field_230665_h_,x,y+9,16,27,9,9);
            if(actual>2*i)image(m,AbstractGui.field_230665_h_,x,y+9,actual==2*i+1?61:52,27,9,9);
        }
    }
    private List<ITextComponent> detail(CompoundNBT meal,int index,int size){
        DietRules r=Diet.client;
        List<ITextComponent> lines=new ArrayList<>();
        int no=Diet.clientHistory.func_74762_e("total")-index;
        long age=MealHistory.age(meal,Diet.clientHistory,r,field_230706_i_.field_71441_e.func_82737_E());
        lines.add(text("mealNo",Math.max(1,no)));
        lines.add(text("age",String.format(Locale.ROOT,"%.2f",age/24000.0)));
        int h=meal.func_74762_e("Hunger");
        float s=Math.min(20,h*meal.func_74760_g("Saturation")*2);
        lines.add(text("mealValues",h,String.format(Locale.ROOT,"%.1f",s)));
        if(meal.func_74764_b("added"))lines.add(text("actual",meal.func_74762_e("added"),String.format(Locale.ROOT,"%.1f",meal.func_74760_g("satAdded"))));
        if(r.byTime)lines.add(text("expiresTime",String.format(Locale.ROOT,"%.2f",Math.max(0,r.length-age/24000.0))));
        else if(r.byHunger)lines.add(text("expiresUnits",Math.max(1,r.length-MealHistory.hunger(MealHistory.rows(Diet.clientHistory),index))));
        else lines.add(text("expiresMeals",Math.max(1,r.length-index)));
        return lines;
    }
    @Override public void func_230430_a_(MatrixStack m,int mx,int my,float partial){
        func_230446_a_(m);turn(0);
        int x=mx-left(),y=my-top();
        ListNBT rows=MealHistory.rows(Diet.clientHistory);int size=rows.size();
        image(m,BOOK,0,0,0,0,192,192);
        boolean orderHover=inside(x,y,34,14,77,14);
        image(m,SYMBOLS,36,18,(newest?0:22)+(orderHover?11:0),0,11,8);
        draw(m,text(newest?"newest":"oldest").getString(),49,17,orderHover?0xa34525:0x62422c);
        String pages=(page+1)+" / "+pages();draw(m,pages,147-field_230712_o_.func_78256_a(pages),17,0x58473a);
        int hovered=-1;
        for(int i=0;i<5&&page*5+i<size;i++){
            int index=newest?page*5+i:size-1-page*5-i;
            CompoundNBT meal=rows.func_150305_b(index);
            int y0=32+i*23;
            boolean active=inside(x,y,34,y0-2,115,21);
            if(active)hovered=index;
            showMeal(m,ItemStack.func_199557_a(meal),meal,y0,active);
        }
        if(size==0){
            centered(m,text("empty").getString(),91,68,0x67462f);
            centered(m,text("emptyHint").getString(),91,82,0x735e46);
        }
        if(page>0)image(m,BOOK,36,153,inside(x,y,35,151,24,16)?23:0,205,23,13);
        if(page+1<pages())image(m,BOOK,124,153,inside(x,y,124,151,24,16)?23:0,192,23,13);
        String total=text("all",Diet.clientHistory.func_74762_e("total")).getString();
        centered(m,field_230712_o_.func_78256_a(total)>64?""+Diet.clientHistory.func_74762_e("total"):total,91,155,0x59462e);
        if(hovered>=0){
            CompoundNBT n=rows.func_150305_b(hovered);
            if(x<54)func_230457_a_(m,ItemStack.func_199557_a(n),mx,my);
            else func_243308_b(m,detail(n,hovered,size),mx,my);
        }else if(orderHover)func_238652_a_(m,text("flip"),mx,my);
        else if(inside(x,y,59,151,65,15))func_238652_a_(m,text("all",Diet.clientHistory.func_74762_e("total")),mx,my);
    }
}
