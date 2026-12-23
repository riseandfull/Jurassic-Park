package local.survival;

import static local.survival.Survival.*;
import static local.survival.TrailGauge.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.gui.ForgeIngameGui;

/** 原版生命和温度叠层。使用玩家刻数驱动动画，避免帧率影响变化速度。 */
final class TrailOverlay extends AbstractGui {
    static final ResourceLocation ICE=new ResourceLocation(ID,"textures/gui/ice_vignette.png");
    static final ResourceLocation FIRE=new ResourceLocation(ID,"textures/gui/fire_vignette.png");
    static final java.util.Random SHAKE=new java.util.Random();
    static final TrailGauge GAUGE=new TrailGauge();
    static void reset(){GAUGE.reset();}
    static void before(RenderGameOverlayEvent.Pre event){
        boolean hp=event.getType()==RenderGameOverlayEvent.ElementType.HEALTH;
        if(!hp&&event.getType()!=RenderGameOverlayEvent.ElementType.ALL)return;
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g==null||mc.field_71474_y.field_74319_N||mc.field_71439_g.func_175149_v()||mc.field_71439_g.field_71075_bZ.field_75098_d)return;
        int width=event.getWindow().func_198107_o(),height=event.getWindow().func_198087_p();
        if(hp){
            if(!TrailSettings.HEALTH.get())return;
            int count=inactive(mc.field_71439_g.func_110138_aP(),mc.field_71439_g.func_110139_bj());
            if(count==0)return;
            mc.func_110434_K().func_110577_a(ClimateView.ICONS);
            RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.color4f(1,1,1,1);
            int y=height-Math.max(39,ForgeIngameGui.left_height);
            for(int i=10-count;i<10;i++)func_238463_a_(event.getMatrixStack(),width/2-91+8*i,y,0,43,9,9,256,256);
            mc.func_110434_K().func_110577_a(field_230665_h_);
            return;
        }
        int level=clientTemperature;
        if(!TrailSettings.TEMPERATURE.get()||icon(level)==1)return;
        mc.func_110434_K().func_110577_a(level<6?ICE:FIRE);
        RenderSystem.disableDepthTest();RenderSystem.depthMask(false);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableAlphaTest();
        try{
            RenderSystem.color4f(1,1,1,strength(level));
            func_238466_a_(event.getMatrixStack(),0,0,width,height,0,0,256,256,256,256);
        }finally{
            RenderSystem.color4f(1,1,1,1);RenderSystem.enableAlphaTest();RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();RenderSystem.disableBlend();
            mc.func_110434_K().func_110577_a(field_230665_h_);
        }
    }
    static void paint(MatrixStack m,int x,int y,int level,boolean flash){
        int which=icon(level),index=which+(flash?3:0);
        func_238463_a_(m,x,y,index*16,0,16,16,256,256);
        func_238463_a_(m,x,y,(index+9)*16,0,16,16,256,256);
        if(which==1&&strength(level)>0){
            int color=(level<11?8:9)+(flash?2:0);
            RenderSystem.color4f(1,1,1,strength(level));
            func_238463_a_(m,x,y,color*16,16,16,16,256,256);
            RenderSystem.color4f(1,1,1,1);
        }
    }
    static void temperature(RenderGameOverlayEvent.Post event,Minecraft mc){
        int level=clientTemperature,tick=mc.field_71439_g.field_70173_aa;
        int x=event.getWindow().func_198107_o()/2-8,y=event.getWindow().func_198087_p()-52;
        if(icon(level)!=1){
            SHAKE.setSeed(tick*312871L);
            y+=(int)((SHAKE.nextInt(3)-1)*Math.min(strength(level)*3,1));
            x+=(int)((SHAKE.nextInt(3)-1)*Math.min(strength(level)*1.5f,1));
        }
        int left=GAUGE.update(level,tick);
        boolean rising=GAUGE.rising;
        MatrixStack m=event.getMatrixStack();
        mc.func_110434_K().func_110577_a(ClimateView.ICONS);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.color4f(1,1,1,1);
        paint(m,x,y,level,false);
        if(left>0){
            if(left>6&&left/3%2==1)paint(m,x,y,level,true);
            m.func_227860_a_();
            m.func_227861_a_(rising?x+16:x,rising?y+16:y,0);
            if(rising)m.func_227863_a_(Vector3f.field_229183_f_.func_229187_a_(180));
            func_238463_a_(m,0,0,(16-left)*16,240,16,16,256,256);
            m.func_227865_b_();
        }
        RenderSystem.disableBlend();
    }
}
