package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.items.Sack;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/** 只转换物品自身已携带的袋子数据。调用者必须位于服务端。 */
public final class SackStorage {
    private SackStorage(){}

    // r59 将四个样品放在实际物品前面。后来的开发版已有独立 Filter，Items 只有 28 格。
    public static void prepare(ItemStack bag,boolean empty){
        CompoundNBT tag=bag.getTag();
        if(tag==null||!tag.contains("Items",9))return;
        ListNBT slots=tag.getList("Items",10);
        if(!empty&&slots.size()==28)return;
        if(slots.size()!=(empty?5:32)||hasSlotNumbers(slots)){
            // 结构无法确认时保留全部原数据，尤其不能让空黑名单的虚空袋误删拾取物。
            tag.putBoolean("AutoInsert",false);
            return;
        }
        CompoundNBT filter=tag.getCompound("Filter");
        ListNBT samples=new ListNBT();
        boolean unresolved=false;
        for(int i=0;i<4;i++){
            CompoundNBT raw=slots.getCompound(i);
            if(!raw.isEmpty()&&ItemStack.of(raw.copy()).isEmpty())unresolved=true;
            samples.add(raw.copy());
        }
        if(!filter.contains("Items")){
            filter.put("Items",samples);
            tag.put("Filter",filter);
            if(unresolved)tag.putBoolean("AutoInsert",false);
        }
        // 不可识别的样品和已经有新过滤设置的旧样品只做备份，不能当作实物取出。
        else if(!tag.contains("LegacyFilterItems"))tag.put("LegacyFilterItems",samples);
        if(unresolved&&!tag.contains("LegacyFilterItems"))tag.put("LegacyFilterItems",samples.copy());
        if(empty){
            // 虚空袋的第五格是销毁槽。异常残留标签不投入任何库存。
            if(!slots.getCompound(4).isEmpty()&&!tag.contains("LegacyVoidSlot"))
                tag.put("LegacyVoidSlot",slots.getCompound(4).copy());
            tag.remove("Items");
        }else{
            ListNBT storage=new ListNBT();
            for(int i=4;i<32;i++)storage.add(slots.getCompound(i).copy());
            tag.put("Items",storage);
        }
    }

    private static boolean hasSlotNumbers(ListNBT slots){
        for(int i=0;i<slots.size();i++)if(slots.getCompound(i).contains("Slot"))return true;
        return false;
    }

    public static void importItems(ItemStack bag,IItemHandler target){
        prepare(bag,false);
        CompoundNBT tag=bag.getTag();
        if(tag==null||!tag.contains("Items",9))return;
        ListNBT slots=tag.getList("Items",10);
        if(slots.size()!=28||hasSlotNumbers(slots))return;
        boolean leftovers=false;
        for(int i=0;i<28;i++){
            CompoundNBT raw=slots.getCompound(i);
            if(raw.isEmpty())continue;
            ItemStack held=ItemStack.of(raw.copy());
            if(held.isEmpty()||held.getItem() instanceof Sack){
                leftovers=true;
                continue;
            }
            ItemStack rest=ItemHandlerHelper.insertItemStacked(target,held.copy(),false);
            if(rest.isEmpty())slots.set(i,new CompoundNBT());
            else{
                // 完全放不下时不改动原标签。部分入袋时只写余量，避免重开袋子又复制一遍。
                if(rest.getCount()<held.getCount())slots.set(i,rest.save(new CompoundNBT()));
                leftovers=true;
            }
        }
        if(!leftovers)tag.remove("Items");
    }
}
