package jurassic.diet;

import java.lang.reflect.Method;
import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScreenManager;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import squeek.applecore.api.food.FoodValues;

@Mod.EventBusSubscriber(modid=Diet.ID,value=Dist.CLIENT)
public final class DietClient {
    @Mod.EventBusSubscriber(modid=Diet.ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Init {
        @SubscribeEvent public static void setup(FMLClientSetupEvent e){
            e.enqueueWork(()->{
                ScreenManager.func_216911_a(Diet.MENU.get(),LunchView::new);
                try{
                    Method register=ItemModelsProperties.class.getDeclaredMethod("func_239418_a_",Item.class,ResourceLocation.class,IItemPropertyGetter.class);
                    register.setAccessible(true);
                    IItemPropertyGetter open=(s,w,p)->model(s);
                    for(Item item:new Item[]{Diet.BAG.get(),Diet.BOX.get()})register.invoke(null,item,new ResourceLocation(Diet.ID,"open"),open);
                }catch(ReflectiveOperationException ex){throw new IllegalStateException("午餐容器开合模型注册失败",ex);}
            });
        }
    }
    static float model(ItemStack s){
        if(!Lunch.isOpen(s)||!(s.func_77973_b() instanceof Lunch))return 0;
        return ((Lunch)s.func_77973_b()).empty(s)?1:2;
    }
    static void open(){
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g!=null&&mc.field_71439_g.func_145782_y()==Diet.clientId)mc.func_147108_a(new JournalView());
    }
    @SubscribeEvent public static void left(PlayerInteractEvent.LeftClickEmpty e){
        if(Diet.leftClick&&e.getPlayer().func_184614_ca().func_77973_b() instanceof Lunch)Diet.WIRE.sendToServer(new Diet.Toggle());
    }
    static ITextComponent text(String key,Object... args){return new TranslationTextComponent("jurassic_diet."+key,args);}
    @SubscribeEvent public static void tooltip(ItemTooltipEvent e){
        PlayerEntity p=e.getPlayer();ItemStack stack=e.getItemStack();
        if(p==null||!p.field_70170_p.field_72995_K||Diet.client==null)return;
        if(stack.func_77973_b() instanceof Lunch){
            if(!Lunch.isOpen(stack))return;
            ItemStack meal=((Lunch)stack.func_77973_b()).best(p,stack);
            if(meal.func_190926_b())return;
            e.getToolTip().add(text("next",meal.func_200301_q()));stack=meal;
        }
        if(!Diet.valid(stack))return;
        DietRules r=Diet.client;CompoundNBT h=Diet.history(p);
        if(!r.enabled)return;
        List<FoodGroup> groups=r.groups(stack.func_77973_b());
        if(r.immune(groups)){e.getToolTip().add(text("exempt"));return;}
        for(FoodGroup g:groups)if(!g.hidden){
            int n=0;
            for(INBT t:MealHistory.rows(h)){
                ItemStack entry=ItemStack.func_199557_a((CompoundNBT)t);
                if(!entry.func_190926_b()&&g.matches(entry.func_77973_b()))n++;
            }
            e.getToolTip().add(text("group",g.display(),n));
        }
        int remain=r.grace-h.func_74762_e("total");
        if(remain>0){e.getToolTip().add(text("grace",remain));return;}
        int count=Diet.count(p,stack);
        double f=Diet.factor(p,stack);
        String color=f>=.99?"§a":f>=.5?"§e":f>.15?"§6":"§c";
        e.getToolTip().add(text("value",color+Math.round(100*f)+"%§r",Diet.value(p,stack)));
        if(Screen.func_231173_s_()){
            e.getToolTip().add(text(r.byTime?"time":r.byHunger?"units":"meals",r.length,count));
            if(stack.func_77988_m()>0){
                int ticks=r.duration(stack.func_77988_m(),f);
                e.getToolTip().add(text("duration",String.format(Locale.ROOT,"%.2f",ticks/20.0)));
            }
        }else e.getToolTip().add(text(count==0?"newfood":"details"));
    }
    static final class LunchView extends ContainerScreen<LunchMenu> {
        static final ResourceLocation TEXTURE=new ResourceLocation(Diet.ID,"textures/gui/foodcontainer.png");
        private final String title;
        LunchView(LunchMenu menu,PlayerInventory inventory,ITextComponent name){
            super(menu,inventory,name);field_146999_f=176;field_147000_g=133;title=name.getString();
        }
        @Override protected void func_230450_a_(MatrixStack m,float t,int mouseX,int mouseY){
            RenderSystem.color4f(1,1,1,1);
            field_230706_i_.func_110434_K().func_110577_a(TEXTURE);
            func_238474_b_(m,field_147003_i,field_147009_r,0,0,176,133);
            for(int i=0;i<field_147002_h.capacity;i++)func_238474_b_(m,field_147003_i+87-field_147002_h.capacity*9+i*18,field_147009_r+18,176,0,18,18);
        }
        @Override protected void func_230451_b_(MatrixStack m,int mx,int my){
            String label=text("limit",field_147002_h.limit).getString();
            int right=168-field_230712_o_.func_78256_a(label);
            field_230712_o_.func_238421_b_(m,field_230712_o_.func_238412_a_(title,Math.max(20,right-13)),8,6,0x404040);
            field_230712_o_.func_238421_b_(m,label,right,6,0x46533a);
            field_230712_o_.func_243248_b(m,new TranslationTextComponent("container.inventory"),8,40,0x404040);
        }
        @Override public void func_230430_a_(MatrixStack m,int x,int y,float partial){
            func_230446_a_(m);super.func_230430_a_(m,x,y,partial);func_230459_a_(m,x,y);
        }
    }
}
