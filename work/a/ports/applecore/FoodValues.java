package squeek.applecore.api.food;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import squeek.applecore.api.AppleCoreAPI;

public class FoodValues {
    public final int hunger;
    public final float saturationModifier;
    public FoodValues(int value,float modifier){hunger=value;saturationModifier=modifier;}
    public FoodValues(FoodValues source){this(source.hunger,source.saturationModifier);}
    public float getSaturationIncrement(){return Math.min(20f,2*hunger*saturationModifier);}
    public static FoodValues getUnmodified(ItemStack stack){return AppleCoreAPI.accessor.getUnmodifiedFoodValues(stack);}
    public static FoodValues get(ItemStack stack){return AppleCoreAPI.accessor.getFoodValues(stack);}
    public static FoodValues get(ItemStack stack,PlayerEntity player){return AppleCoreAPI.accessor.getFoodValuesForPlayer(stack,player);}
    @Override public int hashCode(){return 31*hunger+Float.floatToIntBits(saturationModifier);}
    @Override public boolean equals(Object other){
        if(!(other instanceof FoodValues))return false;
        FoodValues o=(FoodValues)other;
        return hunger==o.hunger && Float.compare(saturationModifier,o.saturationModifier)==0;
    }
}
