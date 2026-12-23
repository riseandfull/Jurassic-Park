package jurassic.forest;

import com.google.common.collect.ImmutableSet;
import forestry.apiculture.villagers.RegisterVillager;
import forestry.core.config.Config;
import forestry.core.registration.RegisterVillagerPointOfInterest;
import forestry.core.registration.RegisterVillagerProfession;
import net.minecraft.block.Block;
import net.minecraft.entity.merchant.villager.VillagerProfession;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraft.village.PointOfInterestType;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

/** 接回两个林业模块已创建的职业注册器，保留正式版交易事件、村民服装与村庄建筑。 */
final class ForestJobs {
    static void register(IEventBus bus){
        // 方块已登记，工作点和职业还未登记。使用林业自身的注册器保持原职业名与材质。
        bus.addGenericListener(Block.class,EventPriority.LOWEST,ForestJobs::connect);
    }

    private static void connect(RegistryEvent.Register<Block> event){
        if(!Config.enableVillagers)return;
        attach(event,RegisterVillager.BEEKEEPER,"bee_house",SoundEvents.field_219698_mF,
            RegisterVillager.Registers.POINTS_OF_INTEREST,RegisterVillager.Registers.PROFESSIONS);
        attach(event,forestry.arboriculture.villagers.RegisterVillager.ARBORIST,"escritoire",SoundEvents.field_219700_mH,
            forestry.arboriculture.villagers.RegisterVillager.Registers.POINTS_OF_INTEREST,
            forestry.arboriculture.villagers.RegisterVillager.Registers.PROFESSIONS);
    }

    private static void attach(RegistryEvent.Register<Block> event,ResourceLocation id,String siteId,SoundEvent sound,
            DeferredRegister<PointOfInterestType> sites,DeferredRegister<VillagerProfession> jobs){
        ResourceLocation target=new ResourceLocation("forestry",siteId);
        if(!event.getRegistry().containsKey(target)||
            sites.getEntries().stream().anyMatch(ref->id.equals(ref.getId()))||
            jobs.getEntries().stream().anyMatch(ref->id.equals(ref.getId())))return;
        Block block=event.getRegistry().getValue(target);
        // Forge 的工作点注册回调会同时登记每种方块状态，手动再次写入将导致冲突。
        PointOfInterestType site=new PointOfInterestType(id.toString(),
            ImmutableSet.copyOf(RegisterVillagerPointOfInterest.assembleStates(block)),1,1);
        sites.register(id.func_110623_a(),()->site);
        jobs.register(id.func_110623_a(),()->RegisterVillagerProfession.create(id,site,sound));
    }
}
