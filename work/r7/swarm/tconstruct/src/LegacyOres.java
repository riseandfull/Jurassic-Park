package local.tinker;

import java.util.Random;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.WorldGenRegistries;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.*;
import net.minecraft.world.gen.feature.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ToolType;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidAttributes;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.mantle.registration.deferred.FluidDeferredRegister;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;

/** 原整合包下界的阿迪特矿，保持原有每区块 16 次尝试、每矿团 3 个的规则。 */
public final class LegacyOres {
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,LegacyTools.ID);
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,LegacyTools.ID);
    static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(ForgeRegistries.FEATURES,LegacyTools.ID);
    static final FluidDeferredRegister FLUIDS=new FluidDeferredRegister(LegacyTools.ID);
    public static final RegistryObject<Block> ORE=BLOCKS.register("ardite_ore",()->new Block(
        AbstractBlock.Properties.func_200945_a(Material.field_151576_e).func_235861_h_().harvestTool(ToolType.PICKAXE).harvestLevel(4).func_200948_a(10,12)));
    static final RegistryObject<Block> STORAGE=BLOCKS.register("ardite_block",()->new Block(AbstractBlock.Properties.func_200950_a(Blocks.field_150339_S)));
    static final RegistryObject<ArditeFeature> VEINS=FEATURES.register("ardite",ArditeFeature::new);
    static ConfiguredFeature<?,?> feature;
    private static Item.Properties props(){return new Item.Properties().func_200916_a(TinkerSmeltery.TAB_SMELTERY);}
    static void init(IEventBus bus){
        for(String color:new String[]{"green","blue","magma"}) {
            String name="slimy_mud_"+color;
            RegistryObject<Block> mud=BLOCKS.register(name,()->color.equals("magma")?new Block(AbstractBlock.Properties.func_200950_a(Blocks.field_150346_d)):new LegacySoil(0));
            ITEMS.register(name,()->new BlockItem(mud.get(),props()));
        }
        for(String name:new String[]{"graveyard_soil","consecrated_soil"}){
            RegistryObject<Block> soil=BLOCKS.register(name,()->new LegacySoil(name.equals("consecrated_soil")?2:1));
            ITEMS.register(name,()->new BlockItem(soil.get(),props()));
        }
        ITEMS.register("magma_slime_crystal",()->new Item(props()));
        ITEMS.register("ardite_ore",()->new BlockItem(ORE.get(),props()));
        ITEMS.register("ardite_block",()->new BlockItem(STORAGE.get(),props()));
        ITEMS.register("ardite_ingot",()->new Item(props()));
        ITEMS.register("ardite_nugget",()->new Item(props()));
        FLUIDS.register("molten_ardite",FluidAttributes.builder(LegacyTools.id("block/molten_ardite"),LegacyTools.id("block/molten_ardite_flow"))
            .color(0xffff851b).density(3000).viscosity(6000).temperature(1325).luminosity(11),Material.field_151587_i,11);
        ITEMS.register("mud_brick",()->new Item(props()));
        ITEMS.register("shard_cast",()->new Item(props()));
        FLUIDS.register("molten_dirt",FluidAttributes.builder(LegacyTools.id("block/molten_dirt"),LegacyTools.id("block/molten_dirt_flow"))
            .color(0xffa68564).density(3000).viscosity(6000).temperature(500).luminosity(5),Material.field_151587_i,5);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        FLUIDS.register(bus);
        FEATURES.register(bus);
        MinecraftForge.EVENT_BUS.addListener(LegacyOres::biome);
        bus.addListener((FMLCommonSetupEvent event)->event.enqueueWork(()->{
            feature=Registry.func_218322_a(WorldGenRegistries.field_243653_e,LegacyTools.id("ardite"),
                VEINS.get().func_225566_b_(NoFeatureConfig.field_236559_b_));
        }));
    }
    private static void biome(BiomeLoadingEvent event){
        if(event.getCategory()==Biome.Category.NETHER)
            event.getGeneration().getFeatures(GenerationStage.Decoration.UNDERGROUND_ORES).add(()->feature);
    }
    static final class ArditeFeature extends Feature<NoFeatureConfig>{
        ArditeFeature(){super(NoFeatureConfig.field_236558_a_);}
        @Override public boolean func_241855_a(ISeedReader world,ChunkGenerator generator,Random random,BlockPos origin,NoFeatureConfig unused){
            OreFeatureConfig deposit=new OreFeatureConfig(OreFeatureConfig.FillerBlockType.field_241883_b,ORE.get().func_176223_P(),3);
            boolean changed=false;
            for(int i=0;i<16;i++){
                int x=origin.func_177958_n()+random.nextInt(16);
                int y=(i&1)==0?32+random.nextInt(64):random.nextInt(128);
                int z=origin.func_177952_p()+random.nextInt(16);
                changed|=Feature.field_202290_aj.func_241855_a(world,generator,random,new BlockPos(x,y,z),deposit);
            }
            return changed;
        }
    }
}
