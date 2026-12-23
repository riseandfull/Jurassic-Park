package jurassic.ports;
import net.minecraft.world.World;
import net.minecraft.world.Difficulty;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

/** 沿用原包四档难度的生成率。六项装备权重按总和抽取，避免负概率。 */
final class GravesSettings{
    static final ForgeConfigSpec SPEC;
    static final ForgeConfigSpec.BooleanValue ENABLED,ARMOR,BAR,MERGE;
    static final ForgeConfigSpec.DoubleValue HP,RANGE,DAMAGE,SPEED;
    static final Tier[] TIERS=new Tier[4];
    static final class Tier{
        final ForgeConfigSpec.IntValue chance;
        final ForgeConfigSpec.IntValue[] weights=new ForgeConfigSpec.IntValue[6];
        Tier(ForgeConfigSpec.Builder b,String group,boolean hardcore){
            b.push(group);
            chance=b.comment("首次挖掘时生成守墓者的百分比。").defineInRange("spawnChance",hardcore?100:40,0,100);
            String[] names={"noArmor","woodenSword","leather","iron","gold","diamond"};
            int[] defaults=hardcore?new int[]{0,0,0,0,0,100}:new int[]{30,20,20,16,8,6};
            for(int i=0;i<names.length;i++)weights[i]=b.defineInRange(names[i],defaults[i],0,100);
            b.pop();
        }
        int roll(java.util.Random r){
            int total=0;for(ForgeConfigSpec.IntValue v:weights)total+=v.get();
            if(total<=0||!ARMOR.get())return 0;
            int k=r.nextInt(total);
            for(int i=0;i<weights.length;i++)if((k-=weights[i].get())<0)return i;
            return 0;
        }
    }
    static{
        ForgeConfigSpec.Builder b=new ForgeConfigSpec.Builder();
        ENABLED=b.comment("在真正的死亡墓碑前召唤守墓者。").define("zombieEnabled",true);
        ARMOR=b.comment("按难度抽选装备。").define("zombieArmorEnabled",true);
        BAR=b.comment("战斗中显示血条。").define("showBossBar",true);
        MERGE=b.comment("墓主被自己的守墓者击败时，物品并入原墓。").define("mergeGuardDeaths",true);
        HP=b.defineInRange("health",20.0,1.0,1024.0);DAMAGE=b.defineInRange("damage",6.0,0.0,256.0);
        SPEED=b.defineInRange("speed",.5,.01,2.0);RANGE=b.defineInRange("followRange",100.0,3.0,240.0);
        String[] names={"easy","normal","hard","hardcore"};
        for(int i=0;i<4;i++)TIERS[i]=new Tier(b,names[i],i==3);
        SPEC=b.build();
    }
    static Tier tier(World w){return TIERS[w.func_72912_H().func_76093_s()?3:w.func_175659_aa()==Difficulty.HARD?2:w.func_175659_aa()==Difficulty.NORMAL?1:0];}
    static void init(){ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON,SPEC);}
}
