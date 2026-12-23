package jurassic.ports;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

final class BullseyeSettings{
    static final ForgeConfigSpec SPEC;
    static final ForgeConfigSpec.BooleanValue BOMB,FIRE,LIGHTNING;
    static{
        ForgeConfigSpec.Builder b=new ForgeConfigSpec.Builder();
        b.push("arrows");
        BOMB=b.comment("爆炸箭破坏方块").define("bombsDestroyBlocks",true);
        FIRE=b.comment("火焰箭点燃方块").define("fireBurnsBlocks",true);
        LIGHTNING=b.comment("闪电箭引燃方块，关闭后仍能击中生物。").define("lightningBurnsBlocks",true);
        b.pop();SPEC=b.build();
    }
    static void init(){ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON,SPEC);}
}
