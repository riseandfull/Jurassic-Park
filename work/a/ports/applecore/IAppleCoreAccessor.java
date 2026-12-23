package squeek.applecore.api;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import squeek.applecore.api.food.FoodValues;

public interface IAppleCoreAccessor {
    boolean isFood(ItemStack food);
    FoodValues getFoodValues(ItemStack food);
    FoodValues getFoodValuesForPlayer(ItemStack food,PlayerEntity player);
    FoodValues getUnmodifiedFoodValues(ItemStack food);
    float getExhaustion(PlayerEntity player);
    float getMaxExhaustion(PlayerEntity player);
    int getHealthRegenTickPeriod(PlayerEntity player);
    int getStarveDamageTickPeriod(PlayerEntity player);
    int getSaturatedHealthRegenTickPeriod(PlayerEntity player);
}
