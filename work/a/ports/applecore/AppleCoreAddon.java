package net.blay09.mods.cookingforblockheads.compat;

import net.blay09.mods.cookingforblockheads.api.CookingForBlockheadsAPI;
import net.blay09.mods.cookingforblockheads.api.FoodStatsProvider;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import squeek.applecore.api.food.FoodValues;

// Cooking for Blockheads 9.3.4 通过这个完整类名加载界面排序适配器。
public final class AppleCoreAddon implements FoodStatsProvider {
    private final FoodStatsProvider fallback;
    public AppleCoreAddon(){
        fallback=CookingForBlockheadsAPI.getFoodStatsProvider();
        CookingForBlockheadsAPI.setFoodStatsProvider(this);
    }
    private FoodValues values(ItemStack stack,PlayerEntity player){
        return player==null ? FoodValues.get(stack) : FoodValues.get(stack,player);
    }
    @Override public int getFoodLevel(ItemStack stack,PlayerEntity player){
        FoodValues v=values(stack,player);
        if(v!=null)return v.hunger;
        return fallback==null?0:fallback.getFoodLevel(stack,player);
    }
    @Override public float getSaturation(ItemStack stack,PlayerEntity player){
        FoodValues v=values(stack,player);
        if(v!=null)return v.saturationModifier;
        return fallback==null?0f:fallback.getSaturation(stack,player);
    }
}
