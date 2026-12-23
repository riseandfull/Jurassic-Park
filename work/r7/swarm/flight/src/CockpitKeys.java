package jurassic.mfs;

import java.util.Map;
import mcinterface1165.WrapperPlayer;
import minecrafttransportsimulator.entities.instances.PartSeat;
import minecrafttransportsimulator.jsondefs.JSONConfigClient.ConfigKeyboard;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.systems.ConfigSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 载具直接读取 GLFW。仅当正在驾驶且键位确实重叠时，让出地图、界面等快捷键。 */
@Mod.EventBusSubscriber(modid=ClassicFlight.ID,value=Dist.CLIENT)
public final class CockpitKeys {
    @SubscribeEvent public static void login(ClientPlayerNetworkEvent.LoggedInEvent e){
        for(KeyBinding k:Minecraft.func_71410_x().field_71474_y.field_74324_K){
            String name=k.func_151464_g();
            if(k.getKeyConflictContext() instanceof Gate)continue;
            if(name.startsWith("key.journeymap.")||name.startsWith("key.binocular.")
                    ||"keybind.baublesinventory".equals(name)||"key.advancements".equals(name)
                    ||"key.durabilityshow.toggle".equals(name)||"of.key.zoom".equals(name)
                    ||"key.swapOffhand".equals(name)||"key.swapHands".equals(name)||"invtweaks.key.sort".equals(name))
                k.setKeyConflictContext(new Gate(k));
        }
    }
    static String profile(){
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71462_r!=null||mc.field_71439_g==null||mc.field_71439_g.func_184187_bx()==null)return null;
        Object riding=WrapperPlayer.getWrapperFor(mc.field_71439_g).getEntityRiding();
        if(!(riding instanceof PartSeat))return null;
        PartSeat seat=(PartSeat)riding;
        if(seat.vehicleOn==null||!seat.placementDefinition.isController)return null;
        JSONVehicle vehicle=seat.vehicleOn.definition;
        return vehicle.motorized.isBlimp?"airship.":vehicle.motorized.isAircraft?"aircraft.":"car.";
    }
    static boolean assigned(KeyBinding key){
        if(key.getKeyModifier()!=KeyModifier.NONE||key.getKey().func_197938_b()!=InputMappings.Type.KEYSYM)return false;
        int code=key.getKey().func_197937_c();
        if(code<=0)return false;
        String prefix=profile();
        if(prefix==null||ConfigSystem.client==null||ConfigSystem.client.controls==null)return false;
        for(Map.Entry<String,ConfigKeyboard> entry:ConfigSystem.client.controls.keyboard.entrySet()){
            ConfigKeyboard control=entry.getValue();
            if(entry.getKey().startsWith(prefix)&&!control.isMouseButton&&control.keyCode==code)return true;
        }
        return false;
    }
    static final class Gate implements IKeyConflictContext {
        final KeyBinding key;
        final IKeyConflictContext original;
        Gate(KeyBinding key){this.key=key;original=key.getKeyConflictContext();}
        @Override public boolean isActive(){return original.isActive()&&!assigned(key);}
        @Override public boolean conflicts(IKeyConflictContext other){
            return original.conflicts(other instanceof Gate?((Gate)other).original:other);
        }
    }
    // 轮盘也直接读取 GLFW，绕开 Forge 按键上下文。汽车升挡键默认同为 R。
    @SubscribeEvent public static void wheel(GuiOpenEvent event){
        if(event.getGui()==null||!"dmillerw.menu.gui.RadialMenuScreen".equals(event.getGui().getClass().getName()))return;
        for(KeyBinding key:Minecraft.func_71410_x().field_71474_y.field_74324_K){
            if(!"key.open_menu".equals(key.func_151464_g())||!assigned(key))continue;
            try{
                event.getGui().getClass().getMethod("deactivate").invoke(null);
                event.setCanceled(true);
            }catch(ReflectiveOperationException ex){
                org.apache.logging.log4j.LogManager.getLogger(ClassicFlight.ID).warn("无法关闭 MineMenu，保留原轮盘操作",ex);
            }
            return;
        }
    }
}
