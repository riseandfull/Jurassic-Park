package flaxbeard.cyberware.api;
import net.minecraft.item.ItemStack;
public interface ISpecialBattery{
    int add(ItemStack battery,ItemStack input,int quantity,boolean simulate);
    int extract(ItemStack battery,int quantity,boolean simulate);
    int getStoredEnergy(ItemStack battery);
    int getCapacity(ItemStack battery);
}
