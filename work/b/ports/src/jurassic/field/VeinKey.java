package jurassic.field;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid=FieldTools.ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class VeinKey {
    private static KeyBinding key;
    private static boolean last;
    private static int heartbeat;
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){
        RenderingRegistry.registerEntityRenderingHandler(FieldTools.TYPE.get(),m->new ArrowRenderer<FieldTools.Flare>(m){
            final ResourceLocation texture=new ResourceLocation(FieldTools.ID,"textures/entity/projectiles/torch_arrow.png");
            @Override public ResourceLocation func_110775_a(FieldTools.Flare arrow){return texture;}
        });
        e.enqueueWork(()->{
            key=new KeyBinding("key.jurassic_field.vein",96,"key.categories.gameplay");
            ClientRegistry.registerKeyBinding(key);
            MinecraftForge.EVENT_BUS.addListener(VeinKey::tick);
        });
    }
    static boolean down(Minecraft mc){
        if(!key.getKeyModifier().isActive(key.getKeyConflictContext()))return false;
        if(key.getKey().func_197938_b()!=InputMappings.Type.KEYSYM)return key.func_151470_d();
        int k=key.getKey().func_197937_c();
        return k>0&&k<=348&&InputMappings.func_216506_a(mc.func_228018_at_().func_198092_i(),k);
    }
    static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        Minecraft minecraft=Minecraft.func_71410_x();
        if(minecraft.field_71439_g==null){ last=false; heartbeat=0;return; }
        boolean now=minecraft.field_71462_r==null&&minecraft.func_195544_aj()&&down(minecraft);
        if(now&&!last&&net.minecraft.client.gui.screen.Screen.func_231172_r_()){minecraft.func_147108_a(new VeinScreen(null));now=false;}
        if(now!=last || (now && ++heartbeat>=20)){
            Veins.WIRE.sendToServer(new Veins.Press(now));
            last=now;heartbeat=0;
        }
    }
}
