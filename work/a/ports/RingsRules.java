package jurassic.local;

import com.google.gson.JsonObject;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.conditions.*;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;
import lazy.baubles.api.bauble.*;

/** 配置只控制取得途径，载入已有物品时保留其注册名和储存的经验。 */
final class RingsRules {
    static final ForgeConfigSpec.Builder b=new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.IntValue DUNGEON=b.defineInRange("dungeonSpawnChance",2,0,100),
        BOTTLES=b.defineInRange("bottlesCrafted",2,0,64),
        SMALL=b.defineInRange("lesserRingRadius",2,1,64), MEDIUM=b.defineInRange("genericRingRadius",5,1,64),
        LARGE=b.defineInRange("greaterRingRadius",12,1,64);
    static final ForgeConfigSpec.BooleanValue AVAILABLE=b.define("allowLesserRing",true),
        CRAFT_SMALL=b.define("allowLesserCrafting",false),CRAFT_MEDIUM=b.define("allowGenericCrafting",true),
        CRAFT_LARGE=b.define("allowGreaterCrafting",true),CRAFT_BOTTLES=b.define("allowXPCrafting",true),
        TRANSFER=b.comment("中型或大型空戒指潜行右击其他玩家时，有五分之一概率取走其经验。").define("allowRandomTransfer",true);
    static final ForgeConfigSpec CONFIG=b.build();
    static final DeferredRegister<IRecipeSerializer<?>> RECIPES=DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,"xprings");
    static void register(){
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON,CONFIG);
        RECIPES.register("bottles",BottleSerializer::new);
        RECIPES.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().addListener(RingsRules::setup);
    }
    static void setup(FMLCommonSetupEvent e){e.enqueueWork(()->CraftingHelper.register(new RecipeCondition()));}
    static int radius(int tier){return tier==2?SMALL.get():tier==5?MEDIUM.get():LARGE.get();}
    static final ResourceLocation KEY=new ResourceLocation("xprings","enabled");
    static final class Condition implements ICondition {
        final String key;
        Condition(String key){this.key=key;}
        @Override public ResourceLocation getID(){return KEY;}
        @Override public boolean test(){
            if(!AVAILABLE.get())return false;
            switch(key){
                case "xpr2":return CRAFT_SMALL.get();
                case "xpr5":return CRAFT_MEDIUM.get();
                case "xpr12":return CRAFT_LARGE.get();
                case "bottles":return CRAFT_BOTTLES.get()&&BOTTLES.get()>0;
                default:return false;
            }
        }
    }
    static final class RecipeCondition implements IConditionSerializer<Condition>{
        @Override public ResourceLocation getID(){return KEY;}
        @Override public Condition read(JsonObject json){return new Condition(json.get("recipe").getAsString());}
        @Override public void write(JsonObject json,Condition rule){json.addProperty("recipe",rule.key);}
    }
    static final class BottleSerializer extends ShapelessRecipe.Serializer{
        @Override public ShapelessRecipe func_199425_a_(ResourceLocation id,JsonObject data){
            ShapelessRecipe recipe=super.func_199425_a_(id,data);
            recipe.func_77571_b().func_190920_e(BOTTLES.get());
            return recipe;
        }
    }
    static final class Mining extends Item implements IBauble{
        Mining(){super(new Properties().func_200917_a(1).func_200916_a(ItemGroup.field_78040_i).func_208103_a(Rarity.RARE));}
        @Override public BaubleType getBaubleType(ItemStack s){return BaubleType.RING;}
        @Override public boolean func_77636_d(ItemStack s){return true;}
        @Override public void onEquipped(LivingEntity wearer,ItemStack s){
            if(!wearer.field_70170_p.field_72995_K)wearer.func_184185_a(SoundEvents.field_187716_o,.1f,1.3f);
        }
        @Override public void onWornTick(LivingEntity wearer,ItemStack s){
            if(!wearer.field_70170_p.field_72995_K&&wearer.field_70173_aa%39==0)
                wearer.func_195064_c(new EffectInstance(Effects.field_76422_e,40,0,true,true));
        }
    }
}
