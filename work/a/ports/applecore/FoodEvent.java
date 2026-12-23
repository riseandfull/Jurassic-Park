package squeek.applecore.api.food;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraftforge.eventbus.api.*;

public abstract class FoodEvent extends Event {
    @Cancelable public static final class FoodStatsAddition extends FoodEvent {
        public final PlayerEntity player;
        public final FoodValues foodValuesToBeAdded;
        public FoodStatsAddition(PlayerEntity p,FoodValues values){player=p;foodValuesToBeAdded=values;}
    }
    public static final class GetFoodValues extends FoodEvent {
        public final ItemStack food;
        public final FoodValues unmodifiedFoodValues;
        public FoodValues foodValues;
        public GetFoodValues(ItemStack stack,FoodValues base){food=stack;foodValues=unmodifiedFoodValues=base;}
    }
    public static final class GetPlayerFoodValues extends FoodEvent {
        public final PlayerEntity player;
        public final ItemStack food;
        public final FoodValues unmodifiedFoodValues;
        public FoodValues foodValues;
        public GetPlayerFoodValues(PlayerEntity p,ItemStack stack,FoodValues base){player=p;food=stack;foodValues=unmodifiedFoodValues=base;}
    }
    public static final class FoodEaten extends FoodEvent {
        public final PlayerEntity player;
        public final ItemStack food;
        public final FoodValues foodValues;
        public final int hungerAdded;
        public final float saturationAdded;
        public FoodEaten(PlayerEntity p,ItemStack stack,FoodValues values,int hunger,float sat){
            player=p;food=stack;foodValues=values;hungerAdded=hunger;saturationAdded=sat;
        }
    }
}
