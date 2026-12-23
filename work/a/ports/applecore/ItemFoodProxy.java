package squeek.applecore.api.food;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;

/** 为具有动态营养值的旧式食物提供直接进食入口。 */
public class ItemFoodProxy extends Item implements IEdible {
    public IEdible proxyEdible;
    public ItemFoodProxy(IEdible edible){super(new Item.Properties());proxyEdible=edible;}
    public FoodValues getFoodValues(ItemStack stack){return proxyEdible.getFoodValues(stack);}
    public int func_150905_g(ItemStack stack){return getFoodValues(stack).hunger;}
    public float func_150906_h(ItemStack stack){return getFoodValues(stack).saturationModifier;}
    public void onEaten(ItemStack stack,PlayerEntity player){player.func_71024_bL().func_221410_a(this,stack);}
}
