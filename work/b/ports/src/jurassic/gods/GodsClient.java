package jurassic.gods;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import java.lang.reflect.Method;

@Mod.EventBusSubscriber(modid=Gods.ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class GodsClient {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event){
        event.enqueueWork(()->{
            try{
                // Forge 的运行期访问转换器开放物品模型属性接口，未转换的编译类路径仍标注为 private。
                Method register=ItemModelsProperties.class.getDeclaredMethod("func_239418_a_",Item.class,ResourceLocation.class,IItemPropertyGetter.class);
                register.setAccessible(true);
                IItemPropertyGetter pulling=(s,w,p)->p!=null&&p.func_184587_cr()&&p.func_184607_cu()==s?1f:0f;
                IItemPropertyGetter pull=(s,w,p)->p!=null&&p.func_184607_cu()==s?(s.func_77988_m()-p.func_184605_cv())/20f:0f;
                register.invoke(null,Gods.BOW.get(),new ResourceLocation("pulling"),pulling);
                register.invoke(null,Gods.BOW.get(),new ResourceLocation("pull"),pull);
            }catch(ReflectiveOperationException ex){
                org.apache.logging.log4j.LogManager.getLogger(Gods.ID).warn("阿波罗弓拉弓模型注册失败，将使用静态弓模型",ex);
            }
        });
    }
    static void open(){Minecraft.func_71410_x().func_147108_a(new Manual());}
    private static final class Manual extends Screen {
        int page=1;
        Button previous,next;
        int x(){return (field_230708_k_-192)/2;}
        int y(){return Math.max(0,(field_230709_l_-192)/2);}
        Manual(){super(new TranslationTextComponent("item.godweapons.recipe_book"));}
        @Override protected void func_231160_c_(){
            previous=func_230480_a_(turn(false));
            next=func_230480_a_(turn(true));
            update();
        }
        Button turn(boolean forward){
            return new Button(x()+(forward?120:38),y()+154,23,13,new TranslationTextComponent(forward?"book.nextPage":"book.previousPage"),b->jump(forward?1:-1)){
                @Override public void func_230431_b_(MatrixStack m,int mx,int my,float partial){
                    Minecraft.func_71410_x().func_110434_K().func_110577_a(new ResourceLocation(Gods.ID,"textures/gui/book/r2.png"));
                    RenderSystem.color4f(1,1,1,1);
                    boolean hover=mx>=field_230690_l_&&mx<field_230690_l_+23&&my>=field_230691_m_&&my<field_230691_m_+13;
                    func_238474_b_(m,field_230690_l_,field_230691_m_,hover?23:0,forward?192:205,23,13);
                }
            };
        }
        void update(){
            previous.field_230694_p_=page>1;next.field_230694_p_=page<19;
        }
        void jump(int by){
            page=Math.max(1,Math.min(19,page+by));update();
        }
        @Override public boolean func_231046_a_(int key,int scan,int mods){
            if(key==263||key==266){jump(-1);return true;}
            if(key==262||key==267){jump(1);return true;}
            return super.func_231046_a_(key,scan,mods);
        }
        @Override public void func_230430_a_(MatrixStack pose,int mx,int my,float partial){
            func_230446_a_(pose);
            RenderSystem.color4f(1f,1f,1f,1f);
            field_230706_i_.func_110434_K().func_110577_a(new ResourceLocation(Gods.ID,"textures/gui/book/r"+page+".png"));
            func_238474_b_(pose,x(),y(),0,0,192,192);
            func_238471_a_(pose,field_230712_o_,page+" / 19",x()+90,y()+156,0x513521);
            super.func_230430_a_(pose,mx,my,partial);
        }
    }
}
