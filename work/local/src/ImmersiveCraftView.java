package local.heritage;
import static local.heritage.ImmersiveCraft.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.SpriteRenderer;
import net.minecraft.client.renderer.model.*;
import net.minecraft.client.renderer.tileentity.*;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.client.registry.*;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

final class ImmersiveCraftView extends TileEntityRenderer<Surface>{
    static final ResourceLocation CHEST=new ResourceLocation("immcraft:block/chest_lid"),DOOR=new ResourceLocation("immcraft:block/cupboard_lid");
    static final KeyBinding[] KEYS={new KeyBinding("key.immcraft.place",80,"key.categories.immcraft"),new KeyBinding("key.immcraft.next",91,"key.categories.immcraft"),new KeyBinding("key.immcraft.previous",93,"key.categories.immcraft")};
    static void init(net.minecraftforge.eventbus.api.IEventBus bus){
        bus.addListener(ImmersiveCraftView::setup);bus.addListener(ImmersiveCraftView::models);
    }
    static void models(ModelRegistryEvent e){ModelLoader.addSpecialModel(CHEST);ModelLoader.addSpecialModel(DOOR);}
    static void setup(FMLClientSetupEvent e){
        ClientRegistry.bindTileEntityRenderer(TYPE.get(),ImmersiveCraftView::new);
        RenderingRegistry.registerEntityRenderingHandler(PEBBLE.get(),m->new SpriteRenderer<Pebble>(m,Minecraft.func_71410_x().func_175599_af()));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ImmersiveCraftView::keys);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(ImmersiveCraftView::overlay);
        e.enqueueWork(()->{
            for(KeyBinding k:KEYS)ClientRegistry.registerKeyBinding(k);
            for(net.minecraftforge.fml.RegistryObject<Block> b:benches)RenderTypeLookup.setRenderLayer(b.get(),RenderType.func_228643_e_());
        });
    }
    static void keys(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g==null||mc.field_71462_r!=null)return;
        for(int i=0;i<KEYS.length;i++)while(KEYS[i].func_151468_f()){
            if(mc.field_71476_x instanceof BlockRayTraceResult)ImmersiveCraftWorld.WIRE.sendToServer(new ImmersiveCraftWorld.Key(i));
        }
    }
    static void overlay(RenderGameOverlayEvent.Post e){
        if(e.getType()!=RenderGameOverlayEvent.ElementType.ALL)return;
        Minecraft mc=Minecraft.func_71410_x();PlayerEntity p=mc.field_71439_g;
        if(p==null||mc.field_71462_r!=null||mc.field_71474_y.field_74319_N||!(mc.field_71476_x instanceof BlockRayTraceResult))return;
        BlockRayTraceResult hit=(BlockRayTraceResult)mc.field_71476_x;
        Surface te=surface(p.field_70170_p,hit.func_216350_a());if(te==null)return;
        int k=te.kind(),i=te.slot(hit);String title="",hint="";
        if(k==9){
            ImmersiveCraftRecipe r=ImmersiveCraftRecipe.current(te);
            title=r.result.func_151000_E().getString()+" ×"+r.result.func_190916_E()+"   [ / ] 切换配方";
            hint=r.ingredients(te,p,false);
        }else if(k==1){
            title="左上原料 · 右上成品 · 下层燃料";
            hint=te.burn>0?"剩余 "+((te.burn+19)/20)+" 秒   烧炼 "+te.cook+" 刻":"用打火石点燃";
        }else if(k==8)title="木棍 ×"+te.func_195044_w().func_177229_b(Pile.COUNT);
        else if(!te.canOpen())title="右键打开";
        else if(i>=0){
            ItemStack st=te.func_70301_a(i);
            title=st.func_190926_b()?"空格 "+(i+1):st.func_151000_E().getString()+" ×"+st.func_190916_E();
            hint=k==0&&te.paired()?"放入材料后到右台制作":k==0?"潜行空手右键合成":"右键整组存取 · 潜行单件";
        }else if(k==2||k==3)title="右键关闭";
        if(title.isEmpty())return;
        int x=e.getWindow().func_198107_o()/2,y=e.getWindow().func_198087_p()/2+18;
        int width=Math.max(mc.field_71466_p.func_78256_a(title),mc.field_71466_p.func_78256_a(hint))/2+6;
        MatrixStack m=e.getMatrixStack();
        AbstractGui.func_238467_a_(m,x-width,y-3,x+width,y+(hint.isEmpty()?11:23),0xb31c1713);
        mc.field_71466_p.func_238405_a_(m,title,x-mc.field_71466_p.func_78256_a(title)/2,y,0xfff0bc);
        if(!hint.isEmpty())mc.field_71466_p.func_238405_a_(m,hint,x-mc.field_71466_p.func_78256_a(hint)/2,y+12,0xe4e0d8);
    }
    ImmersiveCraftView(TileEntityRendererDispatcher d){super(d);}
    void item(ItemStack s,MatrixStack m,IRenderTypeBuffer buffer,int light,int overlay,double x,double y,double z,float scale,boolean flat){
        if(s.func_190926_b())return;
        m.func_227860_a_();m.func_227861_a_(x,y,z);
        if(flat)m.func_227863_a_(Vector3f.field_229179_b_.func_229187_a_(90));
        m.func_227862_a_(scale,scale,scale);
        Minecraft.func_71410_x().func_175599_af().func_229110_a_(s,ItemCameraTransforms.TransformType.FIXED,light,overlay,m,buffer);
        m.func_227865_b_();
    }
    void lid(Surface s,float delta,MatrixStack m,IRenderTypeBuffer buffer,int light,int overlay){
        Minecraft mc=Minecraft.func_71410_x();boolean chest=s.kind()==2;
        IBakedModel model=mc.func_209506_al().getModel(chest?CHEST:DOOR);
        float f=s.previous+(s.lid-s.previous)*delta;
        m.func_227860_a_();
        if(chest){
            m.func_227861_a_(-.5,.9,-.5);m.func_227863_a_(Vector3f.field_229179_b_.func_229187_a_(-60*f));
        }else{
            m.func_227861_a_(.5,1,0);m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(72*f));
        }
        mc.func_175602_ab().func_175019_b().func_228804_a_(m.func_227866_c_(),buffer.getBuffer(RenderType.func_228643_e_()),s.func_195044_w(),model,1,1,1,light,overlay);
        m.func_227865_b_();
    }
    @Override public void func_225616_a_(Surface s,float delta,MatrixStack m,IRenderTypeBuffer buffer,int light,int overlay){
        int k=s.kind();if(k<0||k==8)return;
        Direction d=s.func_195044_w().func_177229_b(FACE);
        m.func_227860_a_();m.func_227861_a_(.5,0,.5);m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(-d.func_185119_l()));
        if(k==2||k==3)lid(s,delta,m,buffer,light,overlay);
        if(s.canOpen())for(int i=0;i<s.func_70302_i_();i++){
            ItemStack v=s.slots.get(i);if(v.func_190926_b())continue;
            double x=i%2==0?-.23:.23,z=i<2?.23:-.23;
            if(k==0&&s.paired()||k==5)item(v,m,buffer,light,overlay,x,k==0?1.11:.12,z,.38f,true);
            else if(k==0)item(v,m,buffer,light,overlay,(i%3-1)*.32,1.09,(i/3-1)*.32,.25f,true);
            else if(k==1)item(v,m,buffer,light,overlay,i==1?0:i==0?-.2:.2,i==1?.23:.7,.2,.29f,false);
            else if(k==2)item(v,m,buffer,light,overlay,.19*(i%4-1.5),.9,.29*(i/4-1)-.02,.19f,true);
            else if(k==3||k==4)item(v,m,buffer,light,overlay,.19*(i%4-1.5),.2+.2*(i/4),-.07,.18f,false);
            else if(k==6)item(v,m,buffer,light,overlay,x,i<2?.73:.27,-.4,.37f,false);
            else if(k==9)item(v,m,buffer,light,overlay,.23,1.11,-.31,.26f,true);
        }
        if(k==9)item(ImmersiveCraftRecipe.current(s).result,m,buffer,light,overlay,-.23,1.2,0,.4f,false);
        m.func_227865_b_();
    }
}
