package jurassic.flight;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid=Flight.ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class Pilot {
    static final ForgeConfigSpec CONFIG;
    static final ForgeConfigSpec.BooleanValue ANIMATION;
    static {
        ForgeConfigSpec.Builder b=new ForgeConfigSpec.Builder();
        ANIMATION=b.comment("显示维斯登堡飞艇的旋转螺旋桨").define("modelAnimation",true);CONFIG=b.build();
    }
    static void activate(){
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT,CONFIG);
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY,()->(mc,p)->new FlightSettings(p));
    }
    static final IKeyConflictContext PILOT=new IKeyConflictContext(){
        public boolean isActive(){
            Minecraft mc=Minecraft.func_71410_x();
            return mc.field_71462_r==null&&mc.field_71439_g!=null&&mc.field_71439_g.func_184187_bx() instanceof Flight.Ship;
        }
        public boolean conflicts(IKeyConflictContext other){return other==this;}
    };
    static KeyBinding[] moves=new KeyBinding[7];
    static boolean inventory,inventoryFromWheel;
    static int last=-1,heartbeat;
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){
        RenderingRegistry.registerEntityRenderingHandler(Flight.TYPE.get(),Renderer::new);
        RenderingRegistry.registerEntityRenderingHandler(Flight.BUNDLE.get(),m->new SpriteRenderer<>(m,Minecraft.func_71410_x().func_175599_af(),.5f,false));
        e.enqueueWork(()->{
            int[] defaults={87,83,65,68,32,88,82};
            for(int i=0;i<moves.length;i++){
                moves[i]=new KeyBinding("vc.move"+i,PILOT,KeyModifier.NONE,InputMappings.Type.KEYSYM,defaults[i],"vc.category");
                ClientRegistry.registerKeyBinding(moves[i]);
            }
            MinecraftForge.EVENT_BUS.addListener(Pilot::tick);
            MinecraftForge.EVENT_BUS.addListener(Pilot::screen);
        });
    }
    // MineMenu 在 START 直接读按键，抢先打开界面会让 END 的驾驶输入失效。
    // 仅当驾驶员的货舱键与轮盘键一致时，接过本次按下。乘客和独立改键均保留轮盘。
    static void screen(net.minecraftforge.client.event.GuiOpenEvent event){
        if(event.getGui()==null||!"dmillerw.menu.gui.RadialMenuScreen".equals(event.getGui().getClass().getName()))return;
        Minecraft mc=Minecraft.func_71410_x();
        if(!PILOT.isActive()||((Flight.Ship)mc.field_71439_g.func_184187_bx()).pilot()!=mc.field_71439_g)return;
        KeyBinding cargo=moves[6];
        if(cargo.getKey().func_197937_c()<0||!cargo.getKeyModifier().isActive(PILOT))return;
        for(KeyBinding key:mc.field_71474_y.field_74324_K){
            if(!"key.open_menu".equals(key.func_151464_g())||!cargo.getKey().equals(key.getKey()))continue;
            try{
                // 清掉轮盘的 active 状态，避免松开时对隐藏的按钮执行操作。
                event.getGui().getClass().getMethod("deactivate").invoke(null);
                event.setCanceled(true);
                inventoryFromWheel=true;
            }catch(ReflectiveOperationException ex){
                org.apache.logging.log4j.LogManager.getLogger("vc").warn("无法关闭 MineMenu，保留原轮盘操作",ex);
            }
            return;
        }
    }
    static boolean down(Minecraft mc,KeyBinding key){
        if(!key.getKeyModifier().isActive(PILOT))return false;
        if(key.getKey().func_197938_b()!=InputMappings.Type.KEYSYM)return key.func_151470_d();
        int k=key.getKey().func_197937_c();
        return k>0&&k<=348&&InputMappings.func_216506_a(mc.func_228018_at_().func_198092_i(),k);
    }
    static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g==null||!(mc.field_71439_g.func_184187_bx() instanceof Flight.Ship)){
            last=-1;heartbeat=0;inventory=inventoryFromWheel=false;return;
        }
        int flags=0;
        if(PILOT.isActive()&&mc.func_195544_aj()){
            for(int i=0;i<6;i++)if(down(mc,moves[i]))flags|=1<<i;
            boolean now=down(mc,moves[6]);
            if(now&&!inventory)flags|=64;
            inventory=now;
        }
        if(inventoryFromWheel){
            if(PILOT.isActive()){flags|=64;inventory=true;}
            inventoryFromWheel=false;
        }
        if(flags!=last||++heartbeat>=5){
            Flight.WIRE.sendToServer(new Flight.Controls(flags));heartbeat=0;last=flags;
        }
    }
    static final class Renderer extends EntityRenderer<Flight.Ship>{
        static final ResourceLocation TEXTURE=new ResourceLocation(Flight.ID,"textures/models/viesdenburg.png");
        final ModelRenderer[] parts=new ModelRenderer[ShipParts.PARTS.length];
        Renderer(EntityRendererManager renderer){
            super(renderer);
            field_76989_e=1;
            for(int i=0;i<parts.length;i++){
                float[] v=ShipParts.PARTS[i];
                ModelRenderer model=parts[i]=new ModelRenderer(256,128,(int)v[0],(int)v[1]);
                model.func_228300_a_(v[2],v[3],v[4],v[5],v[6],v[7]);
                model.func_78793_a(v[8],v[9],v[10]);
                model.field_78795_f=v[11];model.field_78796_g=v[12];model.field_78808_h=v[13];
            }
        }
        @Override public ResourceLocation func_110775_a(Flight.Ship airship){return TEXTURE;}
        @Override public void func_225623_a_(Flight.Ship ship,float yaw,float partial,MatrixStack pose,IRenderTypeBuffer buffer,int light){
            pose.func_227860_a_();
            pose.func_227861_a_(0,.375,0);
            pose.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(180-yaw));
            pose.func_227863_a_(Vector3f.field_229179_b_.func_229187_a_(ship.roll(partial)));
            pose.func_227862_a_(-1,-1,1);
            IVertexBuilder out=buffer.getBuffer(RenderType.func_228640_c_(TEXTURE));
            for(int i=0;i<parts.length;i++){
                if(i>=parts.length-3){
                    if(!ANIMATION.get())break;
                    parts[i].field_78808_h=(ship.field_70173_aa+partial)/3f;
                }
                parts[i].func_228308_a_(pose,out,light,OverlayTexture.field_229196_a_);
            }
            pose.func_227865_b_();
            super.func_225623_a_(ship,yaw,partial,pose,buffer,light);
        }
    }
}
