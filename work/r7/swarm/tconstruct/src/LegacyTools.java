package local.tinker;

import net.minecraft.item.Item;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EntityClassification;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.common.ToolType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.tconstruct.library.tools.ToolDefinition;
import slimeknights.tconstruct.library.tools.item.ToolItem;
import slimeknights.tconstruct.library.tools.part.ToolPartItem;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.tools.TinkerToolParts;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.item.broad.BroadAxeTool;
import slimeknights.tconstruct.tools.item.broad.ExcavatorTool;
import slimeknights.tconstruct.tools.item.small.MattockTool;
import slimeknights.tconstruct.tools.item.small.SweepingSwordTool;
import slimeknights.tconstruct.tools.item.small.SwordTool;
import slimeknights.tconstruct.tools.stats.ExtraMaterialStats;
import slimeknights.tconstruct.tools.stats.HeadMaterialStats;

/** 通过官方部件和工具定义接入材料、组装、替换、修理和强化。 */
@Mod(LegacyTools.ID)
public final class LegacyTools {
    public static final String ID = "jurassic_tconstruct";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITIES,ID);
    public static final RegistryObject<EntityType<ThrownBlade>> PROJECTILE = ENTITIES.register("shuriken",()->
        EntityType.Builder.<ThrownBlade>func_220322_a(ThrownBlade::new,EntityClassification.MISC).func_220321_a(.3f,.1f)
            .setTrackingRange(6).setUpdateInterval(2).func_206830_a(id("shuriken").toString()));
    public static final RegistryObject<Shuriken> SHURIKEN = ITEMS.register("shuriken",Shuriken::new);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,ID);
    public static final RegistryObject<SoundEvent> SQUEAK = SOUNDS.register("toy_squeak",()->new SoundEvent(id("toy_squeak")));
    public static final RegistryObject<SoundEvent> PAN_SOUND = SOUNDS.register("frypan_hit",()->new SoundEvent(id("frypan_hit")));
    public static ResourceLocation id(String name) { return new ResourceLocation(ID,name); }
    public static ToolDefinition definition(String name) { return ToolDefinition.builder(id(name)).meleeHarvest().build(); }
    static Item.Properties tool() { return new Item.Properties().func_200916_a(TinkerTools.TAB_TOOLS); }
    static Item.Properties sword() { return tool().addToolType(SwordTool.TOOL_TYPE,0); }
    private static void part(String name, boolean head) {
        ITEMS.register(name,()->new ToolPartItem(new Item.Properties().func_200916_a(TinkerToolParts.TAB_TOOL_PARTS),
            head ? HeadMaterialStats.ID : ExtraMaterialStats.ID));
        for(String ending : new String[]{"_cast","_sand_cast","_red_sand_cast","_clay_cast"})
            ITEMS.register(name+ending,()->new Item(new Item.Properties().func_200916_a(TinkerSmeltery.TAB_SMELTERY)));
    }
    public LegacyTools() {
        for(String name : new String[]{"pan_head","sign_head","shovel_head","excavator_head","knife_blade"}) part(name,true);
        for(String name : new String[]{"wide_guard","hand_guard","cross_guard","tough_binding"}) part(name,false);
        for(String name:"tough_handle small_blade tool_handle repair_kit broad_axe_head small_axe_head tool_binding large_plate hammer_head pickaxe_head broad_blade".split(" "))
            ITEMS.register(name+"_clay_cast",()->new Item(new Item.Properties().func_200916_a(TinkerSmeltery.TAB_SMELTERY)));
        for(String name:new String[]{"expander_w","expander_h","reinforcement"})
            ITEMS.register(name,()->new Item(new Item.Properties().func_200916_a(TinkerToolParts.TAB_TOOL_PARTS)));
        ITEMS.register("broadsword",()->new SweepingSwordTool(sword(),definition("broadsword")));
        ITEMS.register("longsword",()->new LegacySword(false));
        ITEMS.register("rapier",()->new LegacySword(true));
        ITEMS.register("frypan",FryPan::new);
        ITEMS.register("battlesign",BattleSign::new);
        ITEMS.register("shovel",()->new ToolItem(tool().addToolType(ToolType.SHOVEL,0),definition("shovel")));
        ITEMS.register("mattock",()->new MattockTool(tool().addToolType(ToolType.SHOVEL,0),definition("mattock")));
        ITEMS.register("excavator",()->new ExcavatorTool(tool().addToolType(ToolType.SHOVEL,0),definition("excavator")));
        ITEMS.register("lumberaxe",()->new BroadAxeTool(tool().addToolType(ToolType.AXE,0),definition("lumberaxe")));
        IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        SOUNDS.register(bus);
        ENTITIES.register(bus);
        OldConstruction.init();
        LegacyGadgets.init(bus);
        LegacyWorkshop.init(bus);
        OldSmeltery.init(bus);
        LegacyOres.init(bus);
        LegacyTrait.init(bus);
        LegacyUpgrades.init(bus);
    }
}
