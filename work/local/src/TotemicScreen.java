package local.heritage;
import static local.heritage.Totemic.*;
import static local.heritage.TotemicMusic.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.model.ModelRenderer;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.tileentity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.*;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

final class TotemicScreen extends TotemicBook {
    static void open(){Minecraft.func_71410_x().func_147108_a(new TotemicScreen());}
    static final ResourceLocation HUD=new ResourceLocation("totemic:textures/gui/ceremony_hud.png");
    static void setup(FMLClientSetupEvent e){
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(TYPE.get(),Wind::new);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(TotemicScreen::overlay);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(TotemicScreen::scroll);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(TotemicScreen::zoom);
        e.enqueueWork(()->{
            RenderTypeLookup.setRenderLayer(TotemicWood.LEAVES.get(),RenderType.func_228641_d_());
            RenderTypeLookup.setRenderLayer(TotemicWood.SAPLING.get(),RenderType.func_228643_e_());
            RenderTypeLookup.setRenderLayer(TotemicWood.TORCH.get(),RenderType.func_228643_e_());
            RenderTypeLookup.setRenderLayer(TIPI.get(),RenderType.func_228643_e_());
            for(int i=0;i<10;i++)RenderTypeLookup.setRenderLayer(pieces.get(i).get(),RenderType.func_228643_e_());
        });
    }
    static void scroll(InputEvent.MouseScrollEvent e){
        Minecraft mc=Minecraft.func_71410_x();PlayerEntity p=mc.field_71439_g;
        if(p==null||mc.field_71462_r!=null||!p.func_225608_bj_()||!(p.func_184614_ca().func_77973_b() instanceof Knife))return;
        e.setCanceled(true);WIRE.sendToServer(new Turn(e.getScrollDelta()>0));
    }
    static void zoom(FOVUpdateEvent e){
        PlayerEntity p=e.getEntity();
        if(p.func_184607_cu().func_77973_b()!=BOW.get())return;
        float f=Math.min(1,p.func_184612_cw()/20f);e.setNewfov(e.getFov()*(1-.15f*f*f));
    }
    // 保留 32×32 原纹理和十个模型部件。钩和底座固定，各管绕自己的系绳摆动。
    static final class Wind extends TileEntityRenderer<TotemicMusic>{
        static final ResourceLocation SKIN=new ResourceLocation("totemic:textures/block/wind_chime.png");
        final ModelRenderer base=part(-3.5f,10,-3.5f,0,0,0,7,1,7,0);
        final ModelRenderer hook=part(-.5f,8,-.5f,0,0,0,1,2,1,0);
        final ModelRenderer[] strings=new ModelRenderer[4],tubes=new ModelRenderer[4];
        static ModelRenderer part(float px,float py,float pz,float x,float y,float z,int a,int b,int c,int v){
            ModelRenderer model=new ModelRenderer(32,32,0,v);
            model.func_228301_a_(x,y,z,a,b,c,0);
            model.field_78800_c=px;model.field_78797_d=py;model.field_78798_e=pz;
            return model;
        }
        Wind(TileEntityRendererDispatcher d){
            super(d);
            int[] length={8,5,7,11};float[] x={0,-2.5f,0,2.5f},z={-2.5f,0,2.5f,0};
            for(int i=0;i<4;i++){
                strings[i]=part(x[i],11,z[i],-.5f,0,-.5f,1,2,1,0);
                tubes[i]=part(x[i],11,z[i],-1,2,-1,2,length[i],2,8);
            }
        }
        void pose(int remaining,int cooldown,float delta,long pos){
            // 长管摆速较慢，临近停止时收幅。位置只影响相位，不消耗世界随机序列。
            boolean wind=remaining>0;
            double t=(wind?240-remaining:21-cooldown)+delta;
            float strength=wind?(float)(Math.min(1,(remaining-delta)/18.0)*.049):
                cooldown>0?(float)(Math.max(0,cooldown-delta)/21.0*.074):0;
            for(int i=0;i<4;i++){
                double a=(.33+i*.015-(i==3?.105:0))*t+(pos&31)*.31+i*1.72;
                strings[i].field_78795_f=tubes[i].field_78795_f=(float)Math.sin(a)*strength;
                strings[i].field_78808_h=tubes[i].field_78808_h=(float)Math.cos(a*.83)*strength*.8f;
            }
        }
        @Override public void func_225616_a_(TotemicMusic te,float part,MatrixStack m,IRenderTypeBuffer buffer,int light,int overlay){
            if(te.func_195044_w().func_177230_c()!=pieces.get(9).get())return;
            pose(te.ringing,te.cooldown,part,te.func_174877_v().hashCode());
            IVertexBuilder vertices=buffer.getBuffer(RenderType.func_228644_e_(SKIN));
            m.func_227860_a_();
            m.func_227861_a_(.5,1.5,.5);
            m.func_227863_a_(Vector3f.field_229183_f_.func_229187_a_(180));
            base.func_228309_a_(m,vertices,light,overlay,1,1,1,1);
            hook.func_228309_a_(m,vertices,light,overlay,1,1,1,1);
            for(int i=0;i<4;i++){
                strings[i].func_228309_a_(m,vertices,light,overlay,1,1,1,1);
                tubes[i].func_228309_a_(m,vertices,light,overlay,1,1,1,1);
            }
            m.func_227865_b_();
        }
    }
    // 看仪式时沿用旧八格范围。演奏选基座仍按五格内最近者，闲置基座不会抢占进度条。
    static TotemicMusic visible(PlayerEntity player){
        TotemicMusic result=null;double best=64;
        for(net.minecraft.tileentity.TileEntity entity:player.field_70170_p.field_147482_g){
            if(!(entity instanceof TotemicMusic)||entity.func_145837_r()||((TotemicMusic)entity).stage<2)continue;
            BlockPos p=entity.func_174877_v();
            double d=player.func_70092_e(p.func_177958_n()+.5,p.func_177956_o()+.5,p.func_177952_p()+.5);
            if(d<=best){best=d;result=(TotemicMusic)entity;}
        }
        return result;
    }
    // 避免 HUD 缓存持有已退出的客户端世界。
    static java.lang.ref.WeakReference<TotemicMusic> last=new java.lang.ref.WeakReference<>(null);
    static long check;
    static void overlay(RenderGameOverlayEvent.Post e){
        if(e.getType()!=RenderGameOverlayEvent.ElementType.ALL)return;
        Minecraft mc=Minecraft.func_71410_x();PlayerEntity p=mc.field_71439_g;
        if(p==null||mc.field_71462_r!=null||mc.field_71474_y.field_74319_N)return;
        long now=p.field_70170_p.func_82737_E();
        TotemicMusic t=last.get();
        if(now>=check||check-now>10||t!=null&&(t.func_145831_w()!=p.field_70170_p||t.func_145837_r()||t.stage<2)){
            check=now+10;t=visible(p);last=new java.lang.ref.WeakReference<>(t);
        }
        if(t==null)return;
        int x=TotemicSettings.coordinate(e.getWindow().func_198107_o(),117,TotemicSettings.X.get());
        int y=TotemicSettings.coordinate(e.getWindow().func_198087_p(),30,TotemicSettings.Y.get());
        int limit=t.stage==2?t.maxTime():CODE[t.rite]==10?900:80;
        String title=RITES[t.rite]+"  "+(t.stage==2?t.sum()+"/"+NEED[t.rite]:"生效中");
        bar(e.getMatrixStack(),x,y,Math.min(104,t.sum()*104/NEED[t.rite]),Math.min(104,t.elapsed*104/limit),title);
    }
    static void bar(MatrixStack m,int x,int y,int amount,int time,String title){
        Minecraft mc=Minecraft.func_71410_x();
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.color4f(1,1,1,1);
        mc.func_110434_K().func_110577_a(HUD);
        func_238463_a_(m,x,y,0,0,117,30,128,64);
        func_238463_a_(m,x+1,y+10,16,48,8,8,128,64);
        func_238466_a_(m,x+1,y+20,9,9,0,48,16,16,128,64);
        func_238463_a_(m,x+11,y+11,0,32,amount,7,128,64);
        func_238463_a_(m,x+11,y+21,0,32,time,7,128,64);
        mc.field_71466_p.func_238405_a_(m,title,x+(117-mc.field_71466_p.func_78256_a(title))/2,y+1,0xfff2c9);
    }
}
