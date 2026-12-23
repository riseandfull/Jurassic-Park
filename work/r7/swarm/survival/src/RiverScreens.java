package local.survival;

import static local.survival.Survival.*;
import mods.waterstrainer.item.ItemStrainer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.*;

/** 旧密网和宽网直接接入官方的基座、耐久、容器和掉落算法。 */
final class RiverScreens extends ItemStrainer {
    static void setup(){
        for(int i=0;i<3;i++){
            final int tier=i;
            String suffix=new String[]{"","_solid","_reinforced"}[i];
            ITEMS.register("strainer_survivalist_tight"+suffix,()->new RiverScreens(tier,true));
            ITEMS.register("strainer_survivalist_wide"+suffix,()->new RiverScreens(tier,false));
        }
    }
    RiverScreens(int tier,boolean tight){
        super(tier==0?EnumSubtype.STRAINER_SURVIVALIST:tier==1?EnumSubtype.STRAINER_SURVIVALIST_SOLID:EnumSubtype.STRAINER_SURVIVALIST_REINFORCED);
        try{
            // 官方构造器把默认网名写到新对象。只清除这个尚未注册的新对象的临时名，让 DeferredRegister 指定实际的旧网名。
            java.lang.reflect.Field field=ForgeRegistryEntry.class.getDeclaredField("registryName");
            field.setAccessible(true);field.set(this,null);
        }catch(ReflectiveOperationException e){throw new IllegalStateException("无法初始化旧版滤网",e);}
        if(tight){
            entry("sand",7);entry("dirt",6);entry("gravel",5);entry("gold_nugget",2);
        }else{
            entry("stick",6);entry("clay_ball",5);entry("stone",4);entry("oak_planks",3);
            for(String fish:new String[]{"cod","salmon","tropical_fish","pufferfish"})
                LOOT_TABLE.addLootToTable("fish",new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft",fish))),2,1);
        }
    }
    void entry(String id,int weight){
        LOOT_TABLE.addLootToTable(null,new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft",id))),weight,1);
    }
}
