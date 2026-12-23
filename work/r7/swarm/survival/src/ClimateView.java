package local.survival;

import static local.survival.Survival.*;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.entity.monster.BlazeEntity;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import com.mojang.blaze3d.systems.RenderSystem;

final class ClimateView extends AbstractGui {
    static final ResourceLocation ICONS=new ResourceLocation(ID,"textures/gui/overlay.png");
    static final ResourceLocation SKIN=new ResourceLocation(ID,"textures/entity/freeze.png");
    static void canteenTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent e){
        ItemStack stack=e.getItemStack();
        if(OldDrinks.canteen(stack))e.getToolTip().add(new net.minecraft.util.text.StringTextComponent("剩余可饮用次数 "+Math.max(0,3-stack.func_77952_i())+"/3"));
    }
    static void setup(FMLClientSetupEvent event){
        RenderingRegistry.registerEntityRenderingHandler(Frost.FREEZE.get(),m->new BlazeRenderer(m){
            @Override public ResourceLocation func_110775_a(BlazeEntity b){return SKIN;}
        });
        RenderingRegistry.registerEntityRenderingHandler(Frost.BALL.get(),m->new SpriteRenderer<>(m,Minecraft.func_71410_x().func_175599_af(),.5f,true));
        event.enqueueWork(()->{
            MinecraftForge.EVENT_BUS.addListener(ClimateView::overlay);
            MinecraftForge.EVENT_BUS.addListener(TrailOverlay::before);
            MinecraftForge.EVENT_BUS.addListener(ClimateView::logout);
            MinecraftForge.EVENT_BUS.addListener(ClimateView::canteenTooltip);
            net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(WinterCrops.DEAD.get(),net.minecraft.client.renderer.RenderType.func_228643_e_());
            for(net.minecraftforge.fml.RegistryObject<net.minecraft.block.Block> light:FieldLights.BLOCK_LIST)
                net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(light.get(),net.minecraft.client.renderer.RenderType.func_228643_e_());
            for(net.minecraftforge.fml.RegistryObject<net.minecraft.block.Block> crop:Farmstead.CROPS.values())
                net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(crop.get(),net.minecraft.client.renderer.RenderType.func_228643_e_());
            try{
                Method register=ItemModelsProperties.class.getDeclaredMethod("func_239418_a_",Item.class,ResourceLocation.class,IItemPropertyGetter.class);
                register.setAccessible(true);
                register.invoke(null,TrailItems.CLOCK.get(),new ResourceLocation(ID,"season_time"),new Dial());
                register.invoke(null,TrailItems.TEMP.get(),new ResourceLocation(ID,"temperature"),(IItemPropertyGetter)(s,w,e)->clientTarget/25f);
            }catch(ReflectiveOperationException ex){throw new IllegalStateException("无法注册温度计",ex);}
        });
    }
    // 使用官方日历的同一世界时钟，保留原版指针追赶和离开主世界后的摆动。
    static final class Dial implements IItemPropertyGetter {
        double angle,velocity;long tick=Long.MIN_VALUE;
        net.minecraft.util.RegistryKey<net.minecraft.world.World> dimension;
        @Override public float call(ItemStack stack,net.minecraft.client.world.ClientWorld world,net.minecraft.entity.LivingEntity holder){
            net.minecraft.world.World w=world!=null?world:holder==null?null:holder.field_70170_p;
            if(w==null)return 0;
            if(tick!=w.func_82737_E()||dimension!=w.func_234923_W_()){
                sereneseasons.api.season.ISeasonState calendar=sereneseasons.api.season.SeasonHelper.getSeasonState(w);
                double target=w.func_230315_m_().func_236043_f_()?(double)calendar.getSeasonCycleTicks()/Math.max(1,calendar.getCycleDuration()):Math.random();
                if(dimension!=w.func_234923_W_()){dimension=w.func_234923_W_();angle=target;velocity=0;}
                tick=w.func_82737_E();
                double delta=target-angle;
                delta-=Math.floor(delta+.5);
                velocity=(velocity+delta*.1)*.9;
                angle+=velocity;
                angle-=Math.floor(angle);
            }
            return (float)angle;
        }
    }
    static void logout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggedOutEvent e){
        ClimateTrace.client=null;
        TrailOverlay.reset();
        clientTemperature=clientTarget=12;
    }
    static String signed(int amount){return amount>0?"+"+amount:amount<0?Integer.toString(amount):"·";}
    static void detail(RenderGameOverlayEvent.Post e,Minecraft mc,ClimateTrace trace){
        com.mojang.blaze3d.matrix.MatrixStack m=e.getMatrixStack();
        net.minecraft.client.gui.FontRenderer font=mc.field_71466_p;
        int h=50+11*ClimateTrace.ROWS.length,y=Math.max(2,(e.getWindow().func_198087_p()-h)/2);
        func_238467_a_(m,3,y,146,y+h,0xd7182225);
        func_238467_a_(m,3,y,146,y+15,0xe2324b50);
        font.func_238405_a_(m,"体温 "+trace.body+" → "+trace.target(),8,y+3,0xffedce);
        String elapsed=trace.timer+"/"+trace.interval()+" 刻";
        font.func_238405_a_(m,elapsed,141-font.func_78256_a(elapsed),y+3,0xc5edf9);
        y+=19;
        font.func_238405_a_(m,"影响因素",8,y,0xb7e0e0);
        font.func_238405_a_(m,"目标",70,y,0xb7e0e0);
        font.func_238405_a_(m,"间隔",116,y,0xb7e0e0);
        for(ClimateTrace.Source source:ClimateTrace.ROWS){
            y+=11;
            int i=source.ordinal(),a=trace.targetParts[i],b=trace.intervalParts[i];
            font.func_238405_a_(m,source.label,8,y,a==0&&b==0?0x879497:0xf8f8ee);
            String heat=signed(a),time=signed(b);
            font.func_238405_a_(m,heat,88-font.func_78256_a(heat),y,a>0?0xffbe8c:a<0?0x88dfff:0x879497);
            font.func_238405_a_(m,time,139-font.func_78256_a(time),y,b>0?0xffbe8c:b<0?0x88dfff:0x879497);
        }
        func_238467_a_(m,7,y+11,141,y+12,0xff506469);
        font.func_238405_a_(m,"修正前合计",8,y+15,0xd1e8d1);
        String a=Integer.toString(trace.rawTarget),b=Integer.toString(trace.rawInterval);
        font.func_238405_a_(m,a,88-font.func_78256_a(a),y+15,0xd1e8d1);
        font.func_238405_a_(m,b,139-font.func_78256_a(b),y+15,0xd1e8d1);
    }
    static void overlay(RenderGameOverlayEvent.Post e){
        if(e.getType()!=RenderGameOverlayEvent.ElementType.ALL)return;
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g==null||mc.field_71474_y.field_74319_N)return;
        if(!TrailSettings.TEMPERATURE.get()){TrailOverlay.reset();return;}
        ClimateTrace trace=ClimateTrace.client;
        if(trace!=null)detail(e,mc,trace);
        if(mc.field_71439_g.func_175149_v()||mc.field_71439_g.field_71075_bZ.field_75098_d)return;
        TrailOverlay.temperature(e,mc);
    }
}
