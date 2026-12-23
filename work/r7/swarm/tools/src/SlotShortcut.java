package jurassic.utilities;

import dev.gegy.whats_that_slot.query.SlotQuery;
import dev.gegy.whats_that_slot.ui.state.*;
import java.lang.reflect.Field;
import mezz.jei.Internal;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.IGuiEventListener;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraft.inventory.container.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.apache.logging.log4j.LogManager;

@Mod.EventBusSubscriber(modid="jurassicutilities",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class SlotShortcut {
    static final IKeyConflictContext SLOT=new IKeyConflictContext(){
        @Override public boolean isActive(){return Minecraft.func_71410_x().field_71462_r instanceof ContainerScreen;}
        @Override public boolean conflicts(IKeyConflictContext other){return this==other;}
    };
    static final KeyBinding KEY=new KeyBinding("key.jurassicutilities.slot",SLOT,KeyModifier.NONE,InputMappings.Type.KEYSYM,80,"key.categories.inventory");
    @SubscribeEvent public static void setup(FMLClientSetupEvent event){
        event.enqueueWork(()->{
            ClientRegistry.registerKeyBinding(KEY);
            MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST,SlotShortcut::press);
        });
    }
    static Field find(Class<?> type,Class<?> value)throws NoSuchFieldException{
        for(Class<?> c=type;c!=null;c=c.getSuperclass())for(Field f:c.getDeclaredFields())if(f.getType()==value){
            f.setAccessible(true);return f;
        }
        throw new NoSuchFieldException(value.getName());
    }
    static boolean editing(ContainerScreen<?> screen){
        if(screen.func_241217_q_() instanceof TextFieldWidget)return true;
        for(IGuiEventListener widget:screen.func_231039_at__())
            if(widget instanceof TextFieldWidget&&((TextFieldWidget)widget).func_230999_j_())return true;
        return Internal.getRuntime()!=null&&Internal.getRuntime().getIngredientListOverlay().hasKeyboardFocus();
    }
    // 使用当前界面里官方模组已挂载的查询器，保留 Alt 长按、滚动、悬停说明及 JEI 联动。
    static boolean open(ContainerScreen<?> screen,Slot slot){
        if(slot==null||editing(screen)||!Minecraft.func_71410_x().field_71439_g.field_71071_by.func_70445_o().func_190926_b())return false;
        try{
            SlotQueryController control=(SlotQueryController)find(screen.getClass(),SlotQueryController.class).get(screen);
            if(control.isActive())return false;
            SlotQuery query=SlotQuery.forSlot(screen,slot).build();
            find(control.getClass(),SlotQueryState.class).set(control,new ActiveQueryState(screen,slot,query));
            return true;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError problem){
            LogManager.getLogger("jurassicutilities").warn("无法快速查询槽位，仍可长按左 Alt",problem);
            return false;
        }
    }
    static void press(GuiScreenEvent.KeyboardKeyPressedEvent.Post event){
        if(!(event.getGui() instanceof ContainerScreen)||!KEY.isActiveAndMatches(InputMappings.func_197954_a(event.getKeyCode(),event.getScanCode())))return;
        ContainerScreen<?> screen=(ContainerScreen<?>)event.getGui();
        if(open(screen,screen.getSlotUnderMouse())&&event.isCancelable())event.setCanceled(true);
    }
}
