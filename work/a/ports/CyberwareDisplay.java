package jurassic.local;

import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.AbstractClientPlayerEntity;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.PlayerRenderer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.client.renderer.entity.model.PlayerModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import flaxbeard.cyberware.api.CyberwareAPI;
import static jurassic.local.Cyberware.*;

@Mod.EventBusSubscriber(modid="cyberware",value=Dist.CLIENT)
public final class CyberwareDisplay{
    static final Map<Entity,Integer> visuals=new WeakHashMap<>();
    static final Map<ModelRenderer,Boolean> restore=new IdentityHashMap<>();
    static final ResourceLocation ROBOT_TEXTURE=new ResourceLocation(ID,"textures/entity/player_robot.png");
    static final ResourceLocation STRENGTH=new ResourceLocation(ID,"textures/entity/player_muscles.png");
    static void setup(){
        net.minecraft.client.gui.ScreenManager.func_216911_a(CyberwareClinic.TYPE.get(),CyberwareClinicView::new);
        Minecraft.func_71410_x().func_175598_ae().getSkinMap().forEach((name,renderer)->renderer.func_177094_a(new Limbs(renderer,"slim".equals(name))));
        net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(CHAMBER.get(),RenderType.func_228641_d_());
    }
    static void update(CyberwareLife.Body m){
        Minecraft mc=Minecraft.func_71410_x();if(mc.field_71441_e==null)return;
        Entity e=mc.field_71441_e.func_73045_a(m.id);if(!(e instanceof PlayerEntity))return;
        visuals.put(e,m.appearance);
        if(e==mc.field_71439_g&&m.state!=null&&CyberwareAPI.getCapability(e)!=null)CyberwareAPI.getCapability(e).deserializeNBT(m.state);
    }
    static int flags(Entity p){return visuals.getOrDefault(p,0);}
    static void hide(ModelRenderer part){
        restore.put(part,part.field_78806_j);part.field_78806_j=false;
    }
    @SubscribeEvent public static void before(RenderLivingEvent.Pre<?,?> e){
        if(!(e.getEntity() instanceof PlayerEntity)||!(e.getRenderer().func_217764_d() instanceof PlayerModel))return;
        int mask=flags(e.getEntity());if((mask&3840)==0)return;
        PlayerModel<?> model=(PlayerModel<?>)e.getRenderer().func_217764_d();
        if((mask&256)!=0){hide(model.field_178724_i);hide(model.field_178734_a);}
        if((mask&512)!=0){hide(model.field_178723_h);hide(model.field_178732_b);}
        if((mask&1024)!=0){hide(model.field_178722_k);hide(model.field_178733_c);}
        if((mask&2048)!=0){hide(model.field_178721_j);hide(model.field_178731_d);}
    }
    @SubscribeEvent public static void after(RenderLivingEvent.Post<?,?> e){
        if(!(e.getEntity() instanceof PlayerEntity)||restore.isEmpty())return;
        restore.forEach((part,visible)->part.field_78806_j=visible);restore.clear();
    }
    @SubscribeEvent public static void hand(RenderHandEvent e){
        PlayerEntity p=Minecraft.func_71410_x().field_71439_g;
        if(p!=null&&CyberwareLife.unusable(p,e.getHand()))e.setCanceled(true);
    }
    @SubscribeEvent public static void hud(RenderGameOverlayEvent.Post event){
        if(event.getType()!=RenderGameOverlayEvent.ElementType.ALL)return;
        Minecraft mc=Minecraft.func_71410_x();PlayerEntity p=mc.field_71439_g;
        if(p==null||mc.field_71462_r!=null)return;
        CompoundNBT d=data(p,false);
        MatrixStack m=event.getMatrixStack();int x=6,y=mc.func_228018_at_().func_198087_p()-52;
        int reserve=(Local.players>>>10)-1;
        if(reserve>=0&&has(d,"oxygen")&&!p.func_184812_l_()&&(reserve<900||p.func_70090_H())){
            AbstractGui.func_238467_a_(m,x,y-19,x+95,y-2,0xb5122128);
            AbstractGui.func_238467_a_(m,x+4,y-7,x+91,y-5,0xff425253);
            AbstractGui.func_238467_a_(m,x+4,y-7,x+4+87*reserve/900,y-5,0xff72d9f4);
            mc.field_71466_p.func_238421_b_(m,"储氧 "+reserve+"/900",x+4,y-17,reserve<100?0xff866f:0x9fe5ff);
        }
        if(!has(d,"hud")||!has(d,"cybereyes")||power(d)<=0)return;
        int cap=capacity(d),q=power(d),e=essence(d);
        AbstractGui.func_238467_a_(m,x,y,x+95,y+33,0xb5122128);
        AbstractGui.func_238467_a_(m,x+4,y+15,x+91,y+18,0xff425253);
        AbstractGui.func_238467_a_(m,x+4,y+15,x+4+87*q/Math.max(1,cap),y+18,q<cap/8?0xffff7c5c:0xff69e1c0);
        mc.field_71466_p.func_238421_b_(m,"电量 "+q+"/"+cap,x+4,y+4,0xa4eeee);
        mc.field_71466_p.func_238421_b_(m,"精华 "+e+"  义体 "+d.func_74762_e("count"),x+4,y+21,e<(d.func_74764_b("displayCritical")?d.func_74762_e("displayCritical"):25)?0xff866f:0xe1eeed);
    }
    static final class Limbs extends LayerRenderer<AbstractClientPlayerEntity,PlayerModel<AbstractClientPlayerEntity>>{
        final PlayerModel<AbstractClientPlayerEntity> skin;
        Limbs(PlayerRenderer renderer,boolean slim){super(renderer);skin=new PlayerModel<>(.19f,slim);}
        void part(ModelRenderer where,ModelRenderer model,IVertexBuilder b,MatrixStack m,int light){
            if(!where.field_78806_j)return;
            model.func_217177_a(where);model.field_78806_j=true;model.func_228308_a_(m,b,light,655360);
        }
        @Override public void func_225628_a_(MatrixStack m,IRenderTypeBuffer b,int light,AbstractClientPlayerEntity p,float walk,float amount,float time,float age,float yaw,float pitch){
            int f=flags(p);if(f==0||p.func_82150_aj())return;
            PlayerModel<AbstractClientPlayerEntity> base=func_215332_c();
            if((f&(1<<24))!=0){
                IVertexBuilder muscle=b.getBuffer(RenderType.func_228640_c_(STRENGTH));
                part(base.field_78115_e,skin.field_78115_e,muscle,m,light);
                if((f&(1<<20))==0)part(base.field_178724_i,skin.field_178724_i,muscle,m,light);
                if((f&(1<<21))==0)part(base.field_178723_h,skin.field_178723_h,muscle,m,light);
            }
            IVertexBuilder robot=b.getBuffer(RenderType.func_228640_c_(ROBOT_TEXTURE));
            if((f&(1<<20))!=0)part(base.field_178724_i,skin.field_178724_i,robot,m,light);
            if((f&(1<<21))!=0)part(base.field_178723_h,skin.field_178723_h,robot,m,light);
            if((f&(1<<22))!=0)part(base.field_178722_k,skin.field_178722_k,robot,m,light);
            if((f&(1<<23))!=0)part(base.field_178721_j,skin.field_178721_j,robot,m,light);
        }
    }
}
