package squeek.applecore.api.food;

import net.minecraft.item.ItemStack;

public interface IEdible {
    FoodValues getFoodValues(ItemStack stack);
}
