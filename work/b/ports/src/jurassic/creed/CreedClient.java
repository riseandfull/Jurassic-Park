package jurassic.creed;

import java.lang.reflect.Method;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.util.math.vector.Vector3f;
import com.mojang.blaze3d.matrix.MatrixStack;

@Mod.EventBusSubscriber(modid=Creed.ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class CreedClient {
    @SubscribeEvent public static void setup(FMLClientSetupEvent action){
        for(CreedShot.Kind k:CreedShot.Kind.values())
            RenderingRegistry.registerEntityRenderingHandler(k.type.get(),m->new ShotRenderer(m,k.texture));
        RenderingRegistry.registerEntityRenderingHandler(CreedShot.BOMB.get(),m->new SpriteRenderer<>(m,Minecraft.func_71410_x().func_175599_af()));
        action.enqueueWork(()->{
            try{
                Method register=ItemModelsProperties.class.getDeclaredMethod("func_239418_a_",Item.class,ResourceLocation.class,IItemPropertyGetter.class);
                register.setAccessible(true);
                IItemPropertyGetter pulling=(s,w,p)->p!=null&&p.func_184587_cr()&&p.func_184607_cu()==s?1f:0f;
                IItemPropertyGetter pull=(s,w,p)->p!=null&&p.func_184607_cu()==s?(s.func_77988_m()-p.func_184605_cv())/20f:0f;
                register.invoke(null,Creed.item("crossbow"),new ResourceLocation("pulling"),pulling);
                register.invoke(null,Creed.item("crossbow"),new ResourceLocation("pull"),pull);
            }catch(ReflectiveOperationException ex){
                org.apache.logging.log4j.LogManager.getLogger(Creed.ID).warn("弩的拉弦模型未注册，将使用静态弩模型",ex);
            }
        });
    }
    static final class ShotRenderer extends ArrowRenderer<CreedShot>{
        final ResourceLocation texture;
        ShotRenderer(EntityRendererManager m,String key){
            super(m);texture=new ResourceLocation(Creed.ID,"textures/entity/model"+key+".png");
        }
        @Override public ResourceLocation func_110775_a(CreedShot shot){return texture;}
        @Override public void func_225623_a_(CreedShot shot,float yaw,float partial,MatrixStack pose,IRenderTypeBuffer buffer,int light){
            pose.func_227860_a_();
            // 斧刃绕飞行方向的横轴滚转，按实体时间计算，避免帧率改变速度。
            if(shot.spinning()){
                float heading=shot.field_70126_B+(shot.field_70177_z-shot.field_70126_B)*partial-90;
                pose.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(heading));
                pose.func_227863_a_(Vector3f.field_229183_f_.func_229187_a_(20-(shot.field_70173_aa+partial)*18));
                pose.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(-heading));
            }
            super.func_225623_a_(shot,yaw,partial,pose,buffer,light);
            pose.func_227865_b_();
        }
    }
}
