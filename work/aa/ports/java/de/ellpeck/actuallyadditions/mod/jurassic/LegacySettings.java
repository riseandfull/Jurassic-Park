package de.ellpeck.actuallyadditions.mod.jurassic;

import java.util.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.*;

/** 来自玩家旧包 actuallyadditions.cfg 的有效设置。维度与方块列表统一使用注册名。 */
public final class LegacySettings {
    private LegacySettings(){}
    public static BooleanValue quartz,groves,treasure,jamHouse,farm,batWing,spiderWeb,solidXP;
    public static IntValue caveChance,updateInterval;
    public static ConfigValue<List<? extends String>> noOre,noPlants,diggerExtra,diggerBlocked,toolExtra,mashExcluded;
    private static final String[] plants={"canola","coffee","flax","rice","blackLotus"};
    private static final String[] names={"油菜","咖啡","亚麻","水稻","黑莲花"};
    private static final int[] amounts={10,6,8,15,14};
    private static final BooleanValue[] enabled=new BooleanValue[plants.length];
    private static final IntValue[] tries=new IntValue[plants.length];

    public static void build(ForgeConfigSpec.Builder builder){
        builder.comment("只影响新生成的地形。列表中的维度填写注册名。").push("worldGen");
        quartz=builder.comment("生成焦黑石英矿。").define("blackQuartz",true);
        groves=builder.comment("生成繁茂洞穴。").define("lushCaves",true);
        caveChance=builder.comment("每区块尝试生成繁茂洞穴的概率为该值的倒数。").defineInRange("lushCaveChance",20,1,100);
        noOre=builder.comment("不生成焦黑石英矿和繁茂洞穴的维度。").defineListAllowEmpty(
            Collections.singletonList("oreDimensionBlacklist"),Collections::<String>emptyList,LegacySettings::id);
        noPlants=builder.comment("不生成野生作物和黑莲花的维度。").defineListAllowEmpty(
            Collections.singletonList("plantDimensionBlacklist"),Collections::<String>emptyList,LegacySettings::id);
        treasure=builder.comment("在符合条件的海床生成宝箱。").define("treasureChest",true);
        jamHouse=builder.comment("向村庄建筑池加入果酱屋。").define("jamHouse",true);
        farm=builder.comment("向村庄建筑池加入混合农田。").define("cropField",true);
        for(int i=0;i<plants.length;i++){
            enabled[i]=builder.comment("生成野生"+names[i]+"。").define(plants[i],true);
            tries[i]=builder.comment(names[i]+"每区块的尝试次数。").defineInRange(plants[i]+"Amount",amounts[i],1,i==3?100:50);
        }
        builder.pop().comment("仅在玩家击败对应生物时生效。").push("mobDrops");
        batWing=builder.comment("蝙蝠有概率掉落蝙蝠翼。").define("batWing",true);
        spiderWeb=builder.comment("蜘蛛有概率掉落蜘蛛网。").define("spiderCobweb",true);
        solidXP=builder.comment("生物有概率掉落固态经验。").define("solidifiedXP",true);
        builder.pop().comment("设备同步与工具采掘。方块列表填写注册名。").push("legacyMachines");
        updateInterval=builder.comment("按间隔同步的机器两次发送数据之间的游戏刻数。").defineInRange("updateInterval",5,1,100);
        diggerExtra=builder.comment("垂直采矿机仅采矿石模式下额外开采的方块。").defineListAllowEmpty(
            Collections.singletonList("verticalDiggerExtraWhitelist"),Collections::<String>emptyList,LegacySettings::id);
        diggerBlocked=builder.comment("垂直采矿机在两种模式下均不得开采的方块。").defineListAllowEmpty(
            Collections.singletonList("verticalDiggerBlacklist"),Collections::<String>emptyList,LegacySettings::id);
        toolExtra=builder.comment("多功能工具可以额外采集的方块。").defineListAllowEmpty(
            Collections.singletonList("aiotExtraWhitelist"),()->Collections.singletonList("tconstruct:gravel_ore"),LegacySettings::id);
        mashExcluded=builder.comment("食物泥合成不接受的物品。调整后重新进入世界以更新配方查询。").defineListAllowEmpty(
            Collections.singletonList("mashedFoodExceptions"),()->Collections.singletonList("actuallyadditions:coffee_cup"),LegacySettings::id);
        builder.pop();
    }
    private static boolean id(Object name){
        return name instanceof String&&((String)name).contains(":")&&ResourceLocation.tryParse((String)name)!=null;
    }
    public static int attempts(int i){return enabled[i].get()?tries[i].get():0;}
}
