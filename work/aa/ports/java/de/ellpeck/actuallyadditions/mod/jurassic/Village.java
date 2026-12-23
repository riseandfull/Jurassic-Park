package de.ellpeck.actuallyadditions.mod.jurassic;

import com.google.common.collect.ImmutableSet;
import com.mojang.datafixers.util.Pair;
import de.ellpeck.actuallyadditions.mod.ActuallyAdditions;
import java.lang.reflect.Field;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.merchant.villager.*;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvents;
import net.minecraft.util.registry.Registry;
import net.minecraft.village.PointOfInterestType;
import net.minecraft.world.gen.feature.jigsaw.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.event.server.FMLServerAboutToStartEvent;
import net.minecraftforge.registries.*;

/** 将 r59 的果酱交易、农田和果酱屋接入 1.16 村庄系统。 */
public final class Village {
    private static final String MOD="actuallyadditions";
    private static final DeferredRegister<PointOfInterestType> POINTS=DeferredRegister.create(ForgeRegistries.POI_TYPES,MOD);
    private static final DeferredRegister<VillagerProfession> JOBS=DeferredRegister.create(ForgeRegistries.PROFESSIONS,MOD);
    public static final RegistryObject<PointOfInterestType> COUNTER=POINTS.register("jam_counter",
        ()->new PointOfInterestType(MOD+":jam_counter",ImmutableSet.copyOf(Decoration.STAND.get().getStateDefinition().getPossibleStates()),1,1));
    public static final RegistryObject<VillagerProfession> VENDOR=JOBS.register("jam_vendor",
        ()->new VillagerProfession(MOD+":jam_vendor",COUNTER.get(),ImmutableSet.of(),ImmutableSet.of(),SoundEvents.VILLAGER_WORK_FARMER));
    private static final String[] REGIONS={"plains","desert","savanna","taiga","snowy"};
    static void init(IEventBus bus){
        POINTS.register(bus);JOBS.register(bus);
        MinecraftForge.EVENT_BUS.addListener(Village::trades);
        MinecraftForge.EVENT_BUS.addListener(Village::houses);
    }

    private static ItemStack cost(int kind,Random rng){
        switch(kind){
            case 0:return new ItemStack(Items.GOLD_INGOT,5+rng.nextInt(3));
            case 1:return new ItemStack(Items.WHEAT,15+rng.nextInt(11));
            case 2:return new ItemStack(Items.REDSTONE,25+rng.nextInt(16));
            case 3:return new ItemStack(Items.BUCKET,5+rng.nextInt(5));
            case 4:return new ItemStack(Items.GLASS_BOTTLE,12+rng.nextInt(6));
            case 5:return PotionUtils.setPotion(new ItemStack(Items.POTION),Potions.WATER);
            case 6:return new ItemStack(Items.IRON_INGOT,10+rng.nextInt(6));
            case 7:return new ItemStack(Items.DIAMOND,1+rng.nextInt(2));
            default:return new ItemStack(Items.GLOWSTONE_DUST,12+rng.nextInt(11));
        }
    }
    private static void trades(VillagerTradesEvent event){
        if(event.getType()!=VENDOR.get())return;
        // 保留九种需求与七类果酱的组合，拆入村民的五个交易等级。
        int[] levels={3,1,3,2,1,2,4,5,4};
        for(int k=0;k<levels.length;k++)for(int j=0;j<Discovery.JAMS.size();j++){
            int kind=k,index=j,level=levels[k];
            event.getTrades().get(level).add((merchant,rng)->{
                ItemStack first=cost(kind,rng),second=ItemStack.EMPTY;
                if(rng.nextInt(3)==0){
                    int other=rng.nextInt(9);if(other!=kind)second=cost(other,rng);
                }
                ItemStack jam=new ItemStack(Discovery.JAMS.get(index).get(),1+rng.nextInt(3));
                return new MerchantOffer(first,second,jam,12,5*level,.05F);
            });
        }
    }

    private static void houses(FMLServerAboutToStartEvent event){
        MinecraftServer server=event.getServer();
        for(String region:REGIONS){
            JigsawPattern pool=pool(server,region);
            if(pool==null)continue;
            try{
                if(LegacySettings.jamHouse.get())append(pool,"village/jam_house",5);
                if(LegacySettings.farm.get())append(pool,"village/mixed_farm",5);
            }catch(ReflectiveOperationException|RuntimeException ex){
                ActuallyAdditions.LOGGER.warn("未能将果酱屋和特色农田加入村庄 {}",region,ex);
            }
        }
    }
    public static JigsawPattern pool(MinecraftServer server,String region){
        return server.registryAccess().registryOrThrow(Registry.TEMPLATE_POOL_REGISTRY)
            .get(new ResourceLocation("minecraft","village/"+region+"/houses"));
    }
    // 1.16 没有给村庄方块池添加条目的公共方法，保留其他模组的条目与原权重。
    @SuppressWarnings("unchecked")
    private static void append(JigsawPattern pool,String path,int weight) throws ReflectiveOperationException{
        Field actual=ObfuscationReflectionHelper.findField(JigsawPattern.class,"field_214953_e");
        Field encoded=ObfuscationReflectionHelper.findField(JigsawPattern.class,"field_214952_d");
        Field size=ObfuscationReflectionHelper.findField(JigsawPattern.class,"field_214956_h");
        List<JigsawPiece> pieces=(List<JigsawPiece>)actual.get(pool);
        String id=MOD+":"+path;
        for(JigsawPiece piece:pieces)if(piece.toString().contains(id))return;
        JigsawPiece added=JigsawPiece.single(id).apply(JigsawPattern.PlacementBehaviour.RIGID);
        List<Pair<JigsawPiece,Integer>> raw=new ArrayList<>((List<Pair<JigsawPiece,Integer>>)encoded.get(pool));
        raw.add(Pair.of(added,weight));
        List<JigsawPiece> live=new ArrayList<>(pieces);
        for(int i=0;i<weight;i++)live.add(added);
        encoded.set(pool,raw);actual.set(pool,live);size.setInt(pool,Integer.MIN_VALUE);
    }
}
