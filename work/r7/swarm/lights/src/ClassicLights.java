package jurassic.lights;

import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RegistryKey;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;
import net.minecraftforge.fml.event.server.FMLServerStoppedEvent;
import net.minecraftforge.fml.network.FMLNetworkConstants;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.logging.log4j.LogManager;

/** 与原作者的服务端组件共存，客户端负责原版动态光照。 */
@Mod(ClassicLights.ID)
public final class ClassicLights {
    static final String ID="jurassiclights";
    static Object paused,official;
    public ClassicLights(){
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.DISPLAYTEST,
            ()->Pair.of(()->FMLNetworkConstants.IGNORESERVERONLY,(remote,isServer)->true));
        MinecraftForge.EVENT_BUS.register(this);
    }
    private static Object field(Object owner,String name)throws ReflectiveOperationException{
        Field f=(owner instanceof Class?(Class<?>)owner:owner.getClass()).getDeclaredField(name);
        f.setAccessible(true);
        return f.get(owner instanceof Class?null:owner);
    }
    private static boolean banned(Object owner,String path)throws ReflectiveOperationException{
        return (boolean)owner.getClass().getMethod("isBannedDimension",String.class).invoke(owner,path);
    }
    private static boolean empty(Object module)throws ReflectiveOperationException{
        Object config=field(module,"config");
        return config!=null&&((List<?>)config.getClass().getMethod("getItemsList").invoke(config)).isEmpty();
    }
    // 1.16.5.1 的玩家着火分支绕过物品表，会在全部禁用时每刻尝试向被屏蔽的维度加灯。
    // 仅在配置明确关闭全部自动光源时暂停这一个监听器。动态维度和下次开服都能重新启用它。
    static void pauseIfDisabled(MinecraftServer server){
        if(paused!=null||server.func_240770_D_().isEmpty())return;
        try{
            Object mod=field(Class.forName("atomicstryker.dynamiclights.server.DynamicLights"),"instance");
            Object player=field(mod,"playerSelfLightSource");
            if(!empty(player)||!empty(field(mod,"droppedItemsLightSource")))return;
            for(RegistryKey<World> key:server.func_240770_D_())
                if(!banned(mod,key.func_240901_a_().func_110623_a()))return;
            MinecraftForge.EVENT_BUS.unregister(player);
            paused=player;official=mod;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError failure){
            LogManager.getLogger(ID).warn("无法确认动态光源的服务端配置，保留原作者的监听器",failure);
        }
    }
    static void restore(){
        if(paused==null)return;
        MinecraftForge.EVENT_BUS.register(paused);
        paused=null;official=null;
    }
    static void entering(String path){
        if(paused==null)return;
        try{if(banned(official,path))return;}
        catch(ReflectiveOperationException|RuntimeException ignored){}
        restore();
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void start(FMLServerStartedEvent event){pauseIfDisabled(event.getServer());}
    @SubscribeEvent public void load(WorldEvent.Load event){
        if(event.getWorld() instanceof ServerWorld)
            entering(((ServerWorld)event.getWorld()).func_234923_W_().func_240901_a_().func_110623_a());
    }
    @SubscribeEvent public void stop(FMLServerStoppedEvent event){restore();}
}
