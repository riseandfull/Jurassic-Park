package local.survival;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.*;
import sereneseasons.api.season.*;
import sereneseasons.config.SeasonsConfig;

/** 旧 StopSpawnHandler 只影响冬季自然生成。其他模组的剧情、孵化、放生以及玩家繁殖不参与判定。 */
final class WinterAnimals {
    // 区块可能异步生成，季节只从主线程读入，卸载时释放世界引用。
    static final Set<ServerWorld> ACTIVE=ConcurrentHashMap.newKeySet();
    static void setup(IEventBus game){
        game.addListener(WinterAnimals::refresh);
        game.addListener(WinterAnimals::unload);
        game.addListener(EventPriority.LOW,WinterAnimals::check);
    }
    static void refresh(TickEvent.WorldTickEvent e){
        if(e.phase!=TickEvent.Phase.START||!(e.world instanceof ServerWorld))return;
        ServerWorld w=(ServerWorld)e.world;
        if(w.func_234923_W_()==World.field_234918_g_&&SeasonsConfig.isDimensionWhitelisted(w.func_234923_W_())&&SeasonHelper.getSeasonState(w).getSeason()==Season.WINTER)ACTIVE.add(w);
        else ACTIVE.remove(w);
    }
    static void unload(WorldEvent.Unload e){
        if(e.getWorld() instanceof ServerWorld)ACTIVE.remove((ServerWorld)e.getWorld());
    }
    static boolean affects(Entity entity,SpawnReason reason,boolean winter){
        if(!winter||(reason!=SpawnReason.NATURAL&&reason!=SpawnReason.CHUNK_GENERATION)||!(entity instanceof AnimalEntity))return false;
        ResourceLocation id=entity.func_200600_R().getRegistryName();
        return id!=null&&"minecraft".equals(id.func_110624_b());
    }
    static void check(LivingSpawnEvent.CheckSpawn e){
        if(e.getResult()!=Event.Result.DEFAULT||!(e.getWorld() instanceof IServerWorld)||e.getSpawner()!=null)return;
        ServerWorld w=((IServerWorld)e.getWorld()).func_201672_e();
        if(affects(e.getEntity(),e.getSpawnReason(),ACTIVE.contains(w)))e.setResult(Event.Result.DENY);
    }
}
