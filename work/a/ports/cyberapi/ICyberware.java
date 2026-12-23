package flaxbeard.cyberware.api;
import java.util.*;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.LivingEntity;

public interface ICyberware{
    EnumSlot getSlot(ItemStack stack);
    default int installedStackSize(ItemStack s){return 1;}
    default ItemStack[][] required(ItemStack s){return new ItemStack[0][];}
    default boolean isIncompatible(ItemStack s,ItemStack other){return false;}
    default boolean isEssential(ItemStack s){return false;}
    default List<String> getInfo(ItemStack s){return Collections.emptyList();}
    default int getCapacity(ItemStack s){return 0;}
    default void onAdded(LivingEntity e,ItemStack s){}
    default void onRemoved(LivingEntity e,ItemStack s){}
    default int getEssenceCost(ItemStack s){return 0;}
    interface ISidedLimb {
        EnumSide getSide(ItemStack stack);
        enum EnumSide{LEFT,RIGHT}
    }
    enum EnumSlot {
        EYES(12,"eyes"),CRANIUM(11,"cranium"),HEART(14,"heart"),LUNGS(15,"lungs"),LOWER_ORGANS(17,"lowerOrgans"),
        SKIN(18,"skin"),MUSCLE(19,"muscle"),BONE(20,"bone"),ARM(21,"arm"),HAND(22,"hand"),LEG(23,"leg"),FOOT(24,"foot");
        final int page;final String key;
        EnumSlot(int n,String id){page=n;key=id;}
        public int getSlotNumber(){return page;}
        public String getName(){return key;}
        public static EnumSlot getSlotByPage(int n){for(EnumSlot s:values())if(s.page==n)return s;return null;}
        public boolean isSided(){return ordinal()>=8;}
        public boolean hasEssential(){return this!=HAND&&this!=FOOT;}
    }
}
