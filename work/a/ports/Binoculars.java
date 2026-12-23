package jurassic.local;

import java.util.*;
import net.minecraftforge.fml.network.*;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;
import com.mojang.blaze3d.systems.RenderSystem;

@Mod("binocular")
public final class Binoculars {
    static final net.minecraftforge.fml.network.simple.SimpleChannel WIRE=NetworkRegistry.newSimpleChannel(new ResourceLocation("binocular","book"),()->"2","2"::equals,"2"::equals);
    static ItemStack lens(PlayerEntity p){
        return p.func_184614_ca().func_77973_b() instanceof Lens?p.func_184614_ca():p.func_184592_cb();
    }
    static String dimension(PlayerEntity p){return p.field_70170_p.func_234923_W_().func_240901_a_().toString();}
    public Binoculars(){
        BinocularsData.register();
        DeferredRegister<Item> items=DeferredRegister.create(ForgeRegistries.ITEMS,"binocular");
        items.register("binocular",Lens::new);
        items.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
    static final class Lens extends Item {
        Lens(){super(new Properties().func_200917_a(1).func_200916_a(ItemGroup.field_78040_i));}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand hand) {
            p.func_184598_c(hand);
            return new ActionResult<>(ActionResultType.CONSUME,p.func_184586_b(hand));
        }
        @Override public int func_77626_a(ItemStack stack){return 72000;}
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> text,ITooltipFlag f){
            text.add(new TranslationTextComponent("binocular.hint"));
        }
    }
    @Mod.EventBusSubscriber(modid="binocular",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent public static void setup(FMLClientSetupEvent event){
            event.enqueueWork(()->{for(KeyBinding k:Control.keys)ClientRegistry.registerKeyBinding(k);});
        }
    }
    @Mod.EventBusSubscriber(modid="binocular",value=Dist.CLIENT)
    public static final class Control {
        static final ResourceLocation MASK=new ResourceLocation("binocular","textures/gui/overlay.png");
        static final KeyBinding[] keys={key("in",334),key("out",333),key("reset",320),key("lock",75),key("night",78),key("info",73),key("mark",80),key("book",79)};
        static KeyBinding key(String action,int code){return new KeyBinding("key.binocular."+action,code,"key.categories.binocular");}
        static boolean lock,info,night;
        static double zoom=.25,oldGamma=-1;
        static World world;
        static boolean requested;
        static boolean using(PlayerEntity p){
            return p!=null&&p.func_184587_cr()&&p.func_184607_cu().func_77973_b() instanceof Lens;
        }
        static boolean carrying(PlayerEntity p){
            if(p==null)return false;
            for(int slot=0;slot<p.field_71071_by.func_70302_i_();slot++)
                if(p.field_71071_by.func_70301_a(slot).func_77973_b() instanceof Lens)return true;
            return false;
        }
        static boolean active(PlayerEntity p){return using(p)||lock&&carrying(p);}
        static void zoom(double change){zoom=Math.min(1.5,Math.max(.015,zoom+change));}
        @SubscribeEvent public static void wheel(InputEvent.MouseScrollEvent event){
            Minecraft mc=Minecraft.func_71410_x();
            if(mc.field_71462_r==null&&active(mc.field_71439_g)){
                zoom(-event.getScrollDelta()*.01);event.setCanceled(true);
            }
        }
        @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
            if(event.phase!=TickEvent.Phase.END)return;
            Minecraft mc=Minecraft.func_71410_x();
            PlayerEntity p=mc.field_71439_g;
            if(world!=(p==null?null:p.field_70170_p)){
                world=p==null?null:p.field_70170_p;lock=night=info=requested=false;
                BinocularsBook.clear();BinocularsSight.previous=null;BinocularsSight.cached=null;
            }
            boolean held=p!=null&&lens(p).func_77973_b() instanceof Lens;
            if(held&&!requested){requested=true;BinocularsBook.send(BinocularsData.READ,-1,"","");}
            if(!held)requested=false;
            if(!held&&!carrying(p)){lock=false;info=false;}
            boolean active=active(p);
            if(!active)night=false;
            if(active&&mc.field_71462_r==null){
                if(keys[0].func_151470_d())zoom(-.01);
                if(keys[1].func_151470_d())zoom(.01);
            }
            for(int i=0;i<keys.length;i++)while(keys[i].func_151468_f()){
                if(mc.field_71462_r!=null||p==null)continue;
                if(i==5&&carrying(p)){info=!info;continue;}
                if(i==3&&(held||lock)){lock=!lock;continue;}
                if(held&&(i==7||i==6&&lock)){BinocularsBook.send(BinocularsData.OPEN,-1,"","");continue;}
                if(!active)continue;
                if(i==2)zoom=.25;
                if(i==4)night=!night;
                if(i==6&&held)BinocularsBook.send(BinocularsData.MARK,-1,"","");
            }
        }
        @SubscribeEvent public static void fov(EntityViewRenderEvent.FOVModifier event) {
            if(active(Minecraft.func_71410_x().field_71439_g))event.setFOV(event.getFOV()*zoom);
        }
        // 夜视限制在当前绘制帧内，不向玩家注入药水效果。
        @SubscribeEvent public static void brighten(TickEvent.RenderTickEvent e){
            Minecraft mc=Minecraft.func_71410_x();
            if(oldGamma>=0){mc.field_71474_y.field_74333_Y=oldGamma;oldGamma=-1;}
            if(e.phase==TickEvent.Phase.START && mc.field_71462_r==null && night && active(mc.field_71439_g)){
                oldGamma=mc.field_71474_y.field_74333_Y;mc.field_71474_y.field_74333_Y=8.0;
            }
        }
        static String position(BlockPos pos){
            return pos.func_177958_n()+" / "+pos.func_177956_o()+" / "+pos.func_177952_p();
        }
        @SubscribeEvent public static void hide(RenderGameOverlayEvent.Pre e){
            PlayerEntity p=Minecraft.func_71410_x().field_71439_g;
            if(!active(p)||!e.isCancelable())return;
            switch(e.getType()){
                case ARMOR:case EXPERIENCE:case FOOD:case HEALTH:case HEALTHMOUNT:case AIR:case HOTBAR:case CROSSHAIRS:e.setCanceled(true);break;
                default:break;
            }
        }
        @SubscribeEvent public static void hand(RenderHandEvent e){if(active(Minecraft.func_71410_x().field_71439_g))e.setCanceled(true);}
        @SubscribeEvent public static void render(RenderGameOverlayEvent.Post e){
            if(e.getType()!=RenderGameOverlayEvent.ElementType.ALL)return;
            Minecraft mc=Minecraft.func_71410_x();PlayerEntity p=mc.field_71439_g;
            if(p==null||mc.field_71462_r!=null||mc.field_71474_y.field_74319_N)return;
            boolean focused=active(p);
            if(focused||info&&carrying(p))BinocularsSight.draw(e,p,focused);
        }
    }
}

