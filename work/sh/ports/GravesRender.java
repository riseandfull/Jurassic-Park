package jurassic.ports;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.play.NetworkPlayerInfo;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.client.renderer.entity.model.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid="graves",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class GravesRender extends BipedRenderer<GravesGuard,PlayerModel<GravesGuard>>{
    final PlayerModel<GravesGuard> wide=field_77045_g,slim=new PlayerModel<>(0,true);
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){
        RenderingRegistry.registerEntityRenderingHandler(Graves.SPIRIT.get(),GravesRender::new);
    }
    GravesRender(EntityRendererManager manager){
        super(manager,new PlayerModel<GravesGuard>(0,false),.48f);
        func_177094_a(new BipedArmorLayer<>(this,new BipedModel<GravesGuard>(.5f),new BipedModel<GravesGuard>(1)));
        func_177094_a(new Cloak(this));
    }
    static NetworkPlayerInfo profile(GravesGuard g){
        Minecraft mc=Minecraft.func_71410_x();
        return g.owner()==null||mc.func_147114_u()==null?null:mc.func_147114_u().func_175102_a(g.owner());
    }
    @Override public ResourceLocation func_110775_a(GravesGuard g){
        NetworkPlayerInfo info=profile(g);
        return info!=null?info.func_178837_g():g.owner()==null?DefaultPlayerSkin.func_177335_a():DefaultPlayerSkin.func_177334_a(g.owner());
    }
    @Override public void func_225623_a_(GravesGuard g,float yaw,float partial,MatrixStack stack,IRenderTypeBuffer buf,int light){
        NetworkPlayerInfo info=profile(g);
        boolean small=info!=null?"slim".equals(info.func_178851_f()):g.owner()!=null&&"slim".equals(DefaultPlayerSkin.func_177332_b(g.owner()));
        field_77045_g=small?slim:wide;
        super.func_225623_a_(g,yaw,partial,stack,buf,light);
    }
    static final class Cloak extends LayerRenderer<GravesGuard,PlayerModel<GravesGuard>>{
        Cloak(GravesRender renderer){super(renderer);}
        @Override public void func_225628_a_(MatrixStack m,IRenderTypeBuffer buf,int light,GravesGuard g,float a,float b,float partial,float time,float yaw,float pitch){
            NetworkPlayerInfo info=profile(g);
            if(info==null||info.func_178861_h()==null||g.func_82150_aj())return;
            m.func_227860_a_();m.func_227861_a_(0,0,.125);
            float tilt=(float)Math.min(55,g.func_213322_ci().func_72433_c()*110);
            m.func_227863_a_(Vector3f.field_229179_b_.func_229187_a_(8+tilt+3*(float)Math.sin(time*.23)));
            m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(180));
            func_215332_c().func_228289_b_(m,buf.getBuffer(RenderType.func_228634_a_(info.func_178861_h())),light,OverlayTexture.field_229196_a_);
            m.func_227865_b_();
        }
    }
}

