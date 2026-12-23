package jurassic.local;

import java.util.*;
import com.google.gson.JsonObject;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.*;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import static jurassic.local.Cyberware.*;
import static jurassic.local.CyberwareAnatomy.*;

/** 旧包 cyberware.cfg 的业务开关及 12 个初始部位。已存在的身体不因启动或换维度被覆盖。 */
final class CyberwareRules {
    private CyberwareRules(){}
    static final ForgeConfigSpec.Builder b=new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.BooleanValue DISABLE=b.comment("禁止将普通僵尸替换为机械僵尸。").define("disableCyberzombies",false);
    static final ForgeConfigSpec.DoubleValue SPAWN=b.comment("机械僵尸替换概率，百分数。").defineInRange("cyberzombiePercent",15d,0d,100d);
    static final ForgeConfigSpec.DoubleValue DROP=b.comment("机械僵尸掉落义体概率，百分数。").defineInRange("dropPercent",50d,0d,100d);
    static final ForgeConfigSpec.BooleanValue RECIPE=b.comment("启用原版手术台配方。默认关闭，可从下界要塞寻找。修改后重启或重载数据包。").define("craftRobosurgeon",false);
    static final ForgeConfigSpec.IntValue FE=b.comment("每次为角色补充至多20点义体电量所需的FE，0表示不消耗。").defineInRange("fePerUnit",1,0,Integer.MAX_VALUE);
    static final ForgeConfigSpec.IntValue MAX=b.comment("初始精华上限。").defineInRange("maximumEssence",100,1,1000000);
    static final ForgeConfigSpec.IntValue LOW=b.comment("精华低于此值时产生排异。").defineInRange("criticalEssence",25,0,1000000);
    static final String[] KEYS_OLD={"eyes","cranium","heart","lungs","lowerOrgans","skin","muscle","bone","arm","hand","leg","foot"};
    static final List<ForgeConfigSpec.ConfigValue<List<? extends String>>> START=new ArrayList<>();
    static final ForgeConfigSpec CONFIG;
    static {
        b.comment("每项写作 物品注册名 数量 旧子类型，例如 cyberware:bodyPart 1 0 或 cyberware:cybereyes 1 0。仅用于新角色和重置。",
          "同一部位最多10项，错误的物品或互斥组合会忽略，未指定替代件的原生部位保留。").push("defaults");
        for(int i=0;i<12;i++){
            final int slot=i;
            START.add(b.<String>defineListAllowEmpty(Collections.singletonList(KEYS_OLD[i]),()->defaults(slot),x->x instanceof String&&((String)x).length()<=180));
        }
        b.pop();CONFIG=b.build();
    }
    static List<String> defaults(int slot){
        List<String> values=new ArrayList<>();
        for(int i=0;i<12;i++)if(group(i)==slot)values.add("cyberware:bodyPart 1 "+i);
        return values;
    }
    static void register(){
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON,CONFIG);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(CyberwareRules::setup);
    }
    static void setup(FMLCommonSetupEvent e){e.enqueueWork(()->CraftingHelper.register(new RecipeCondition()));}
    static final ResourceLocation KEY=new ResourceLocation("cyberware","robosurgeon");
    static final class Enabled implements ICondition{
        public ResourceLocation getID(){return KEY;}
        public boolean test(){return RECIPE.get();}
    }
    static final class RecipeCondition implements IConditionSerializer<Enabled>{
        public ResourceLocation getID(){return KEY;}
        public Enabled read(JsonObject json){return new Enabled();}
        public void write(JsonObject json,Enabled rule){}
    }
    static boolean roll(double percent,float sample){return sample<percent*.01;}
    static int blocks(int stored,int unit,int need){
        if(need<=0||unit<0||stored<0)return 0;
        int requested=(int)((need+19L)/20);
        return unit==0?requested:Math.min(requested,stored/unit);
    }
    static int recharge(Cyberware.Charger source,int need){
        int unit=FE.get(),n=blocks(source.power.getEnergyStored(),unit,need);
        if(n<=0)return 0;
        if(unit>0&&source.power.extractEnergy(unit*n,false)!=unit*n)return 0;
        return (int)Math.min(need,n*20L);
    }
    static boolean augment(CompoundNBT d,int where,String entry){
        String[] a=entry.trim().split("\\s+");
        if(a.length<1||a.length>3)return false;
        String id=a[0].toLowerCase(Locale.ROOT);
        if(!id.startsWith("cyberware:"))return false;
        int n,k;
        try{n=a.length>=2?Integer.parseInt(a[1]):1;k=a.length==3?Integer.parseInt(a[2]):0;}
        catch(NumberFormatException bad){return false;}
        if(n<1||k<0)return false;
        if(id.equals("cyberware:bodypart"))return k<12&&group(k)==where;
        String[] types=CyberwareLegacy.OLD.get(id);
        String key=types==null?(k==0?id.substring(10):""):k<types.length?types[k]:"";
        if(!PARTS.containsKey(key)||section(key)!=where||n>maximum(key)||has(d,key))return false;
        ItemStack piece=stack(key);
        if(!reason(d,piece).isEmpty())return false;
        int natural=index(key);
        if(natural>=0)nativeAt(d,natural,false);
        set(d,key,piece,n);return true;
    }
    static CompoundNBT initial(){
        CompoundNBT d=new CompoundNBT();d.func_74768_a("power",200);
        for(int i=0;i<START.size();i++){
            int count=0;
            for(String spec:START.get(i).get()){
                if(++count>10)break;
                augment(d,i,spec);
            }
        }
        return d;
    }
}
