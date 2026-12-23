package jurassic.forest;

import com.google.gson.JsonObject;
import forestry.core.config.Config;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.*;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/** 木工机邮票沿用 Forestry 的启用开关与收藏票面额列表。 */
final class StampRule implements ICondition {
    static final ResourceLocation KEY=new ResourceLocation(Forest.ID,"stamp");
    final String value;
    StampRule(String value){this.value=value;}
    @Override public ResourceLocation getID(){return KEY;}
    @Override public boolean test(){return Config.craftingStampsEnabled&&!Config.collectorStamps.contains(value);}
    static void setup(FMLCommonSetupEvent e){
        e.enqueueWork(()->CraftingHelper.register(new IConditionSerializer<StampRule>(){
            @Override public ResourceLocation getID(){return KEY;}
            @Override public StampRule read(JsonObject o){return new StampRule(o.get("value").getAsString());}
            @Override public void write(JsonObject o,StampRule rule){o.addProperty("value",rule.value);}
        }));
    }
}
