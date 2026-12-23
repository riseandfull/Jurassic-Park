package flaxbeard.cyberware.api;
import net.minecraft.item.ItemStack;
public interface ICyberwareTabItem{
    EnumCategory getCategory(ItemStack s);
    enum EnumCategory{BLOCKS,BODYPARTS,EYES,CRANIUM,HEART,LUNGS,LOWER_ORGANS,SKIN,MUSCLE,BONE,ARM,HAND,LEG,FOOT}
}
