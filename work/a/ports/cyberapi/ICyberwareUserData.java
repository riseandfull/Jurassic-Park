package flaxbeard.cyberware.api;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.nbt.CompoundNBT;
import flaxbeard.cyberware.api.ICyberware.EnumSlot;
import flaxbeard.cyberware.api.ICyberware.ISidedLimb.EnumSide;
public interface ICyberwareUserData extends net.minecraftforge.common.util.INBTSerializable<CompoundNBT>{
    ItemStack[] getInstalledCyberware(EnumSlot slot);
    void setInstalledCyberware(LivingEntity e,EnumSlot slot,ItemStack[] contents);
    default void setInstalledCyberware(LivingEntity e,EnumSlot slot,List<ItemStack> items){setInstalledCyberware(e,slot,items.toArray(new ItemStack[0]));}
    boolean isCyberwareInstalled(ItemStack s);
    int getCyberwareRank(ItemStack s);
    ItemStack getCyberware(ItemStack s);
    boolean hasEssential(EnumSlot slot);
    boolean hasEssential(EnumSlot slot,EnumSide side);
    void setHasEssential(EnumSlot slot,boolean left,boolean right);
    void updateCapacity();
    void resetBuffer();
    void addPower(int amount,ItemStack source);
    boolean isAtCapacity(ItemStack s);
    boolean isAtCapacity(ItemStack s,int n);
    float getPercentFull();
    int getCapacity();
    int getStoredPower();
    boolean usePower(ItemStack s,int amount);
    boolean usePower(ItemStack s,int amount,boolean passive);
    List<ItemStack> getPowerOutages();
    List<Integer> getPowerOutageTimes();
    void setImmune();
    int getEssence();
    void setEssence(int value);
    void resetWare();
    int getMaxEssence();
}
