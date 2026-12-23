package jurassic.forest;

import java.util.List;
import java.util.Random;
import forestry.apiculture.features.ApicultureItems;
import forestry.apiculture.genetics.BeeDefinition;
import forestry.apiculture.villagers.RegisterVillager;
import forestry.core.registration.VillagerTrade;
import genetics.api.GeneticHelper;
import genetics.organism.OrganismHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.merchant.villager.VillagerTrades;
import net.minecraft.item.*;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** 6.0.14 的两项四级交易在构建报价时只传入 Item，导致物种标签丢失。 */
@Mod.EventBusSubscriber(modid=Forest.ID,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class ApiaryTrade implements VillagerTrades.ITrade {
    private final VillagerTrades.ITrade original;
    private final BeeDefinition species;
    private ApiaryTrade(VillagerTrades.ITrade original,BeeDefinition species){
        this.original=original;
        this.species=species;
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void preserveGenes(VillagerTradesEvent event){
        if(!RegisterVillager.BEEKEEPER.equals(event.getType().getRegistryName()))return;
        List<VillagerTrades.ITrade> level=event.getTrades().get(4);
        if(level==null)return;
        // 只处理正式工厂，避免重复注册、扩充池子或覆盖其他模组自定义交易。
        for(int n=0;n<level.size();n++){
            VillagerTrades.ITrade entry=level.get(n);
            if(entry.getClass()==VillagerTrade.GiveItemForItemAndEmerald.class){
                level.set(n,new ApiaryTrade(entry,BeeDefinition.MONASTIC));
            }else if(entry.getClass()==VillagerTrade.GiveItemForTwoItems.class){
                level.set(n,new ApiaryTrade(entry,BeeDefinition.ENDED));
            }
        }
    }
    @Override public MerchantOffer func_221182_a(Entity merchant,Random rng){
        MerchantOffer offer=original.func_221182_a(merchant,rng);
        if(offer==null)return null;
        ItemStack out=offer.func_222200_d();
        if(out.func_77973_b()!=ApicultureItems.BEE_DRONE.getItem()||out.func_179543_a(OrganismHandler.INDIVIDUAL_KEY)!=null)
            return offer;
        Item first=offer.func_222218_a().func_77973_b(),second=offer.func_222202_c().func_77973_b();
        if(species==BeeDefinition.MONASTIC){
            if(first!=ApicultureItems.BEE_PRINCESS.getItem()||second!=Items.field_151166_bC)return offer;
        }else if(first!=ApicultureItems.BEE_DRONE.getItem()||second!=Items.field_151061_bv)return offer;
        // 仅补新生成的成品。价格、次数、经验、折扣、投入和既有村民报价全部沿用正式版。
        GeneticHelper.setIndividual(out,species.createIndividual());
        return offer;
    }
}

