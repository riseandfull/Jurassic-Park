package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.network.*;
import de.ellpeck.actuallyadditions.mod.data.PlayerData;
import net.minecraft.entity.player.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.registries.ForgeRegistries;

/** 八个书签与玩家的存档关联，在多人世界只对本人同步。 */
public final class Ribbons {
    public static final String KEY="actuallyadditions:bookmarks";
    public static final String LAST="actuallyadditions:booklet_state";
    private static final String IMPORTED="actuallyadditions:booklet_imported";
    public static final int MAX=8;
    static final int CHAPTER=2048;
    static final int USES=1024;
    public static final IDataHandler OPEN=(tag,context)->{
        if(context.getDirection()==NetworkDirection.PLAY_TO_CLIENT)Handbook.receiveBookmarks(tag);
    };
    public static final IDataHandler EDIT=(tag,context)->{
        ServerPlayerEntity player=context.getSender();
        if(player==null)return;
        if(tag.contains("Save",10)){
            CompoundNBT entry=tag.getCompound("Save");
            remember(player,entry.getString("Item"),entry.getInt("Page"),entry.getString("SearchWord"));
            return;
        }
        if(tag.contains("Request",3)){
            PlayerData.PlayerSave data=PlayerData.getDataFromPlayer(player);
            if(!saved(player).getBoolean(IMPORTED))restore(player,data.oldBooklet());
        }
        if(tag.contains("Slot",3)&&!update(player,tag.getInt("Slot"),tag.getString("Item"),tag.getInt("Page")))return;
        CompoundNBT reply=read(player).copy();
        if(tag.contains("Request",3)){
            reply.putInt("Request",tag.getInt("Request"));
            if(tag.getBoolean("Resume"))reply.put("Resume",resume(player));
        }
        PacketHandler.sendTo(new PacketServerToClient(reply,OPEN),player);
    };
    private static CompoundNBT saved(PlayerEntity player){
        return player.getPersistentData().getCompound(PlayerEntity.PERSISTED_NBT_TAG);
    }
    public static CompoundNBT read(PlayerEntity player){
        return saved(player).getCompound(KEY);
    }
    public static CompoundNBT last(PlayerEntity player){
        return saved(player).getCompound(LAST).copy();
    }
    private static boolean valid(String value,int page){
        return page>=0&&page<4096&&(page<CHAPTER||!BookChapters.id((page-CHAPTER)/16).isEmpty())&&
            !value.isEmpty()&&value.length()<=96&&value.matches("[a-z0-9_./-]+")&&
            ForgeRegistries.ITEMS.containsKey(new ResourceLocation("actuallyadditions",value));
    }
    private static CompoundNBT page(String value,int key){
        CompoundNBT entry=new CompoundNBT();
        entry.putString("Item",value);entry.putInt("Page",key);
        if(key>=CHAPTER)entry.putString("Chapter",BookChapters.id((key-CHAPTER)/16));
        return entry;
    }
    public static boolean remember(PlayerEntity player,String item,int key,String search){
        if(!valid(item,key)||search.length()>36)return false;
        CompoundNBT state=saved(player);
        CompoundNBT entry=page(item,key);
        entry.putString("SearchWord",search);
        state.put(LAST,entry);
        player.getPersistentData().put(PlayerEntity.PERSISTED_NBT_TAG,state);
        return true;
    }
    // r59 的 Page 从 1 开始。正文以 1.16 字体重排，具体页码在渲染时还会按实际页数收敛。
    static int oldKey(CompoundNBT entry){
        int index=BookChapters.index(entry.getString("Chapter"));
        if(index<0)return -1;
        int page=Math.min(16,Math.max(1,entry.getInt("Page")));
        return CHAPTER+16*index+page-1;
    }
    public static void restore(PlayerEntity player,CompoundNBT old){
        if(old.isEmpty()||saved(player).getBoolean(IMPORTED))return;
        ListNBT marks=old.getList("Bookmarks",10);
        for(int i=0;i<Math.min(MAX,marks.size());i++){
            if(read(player).contains(Integer.toString(i)))continue;
            int key=oldKey(marks.getCompound(i));
            if(key>=0)update(player,i,BookChapters.icon((key-CHAPTER)/16),key);
        }
        int key=oldKey(old.getCompound("SavedEntry"));
        if(key>=0&&last(player).isEmpty()){
            String search=old.getString("SearchWord");
            remember(player,BookChapters.icon((key-CHAPTER)/16),key,search.length()<=36?search:"");
        }
        CompoundNBT saved=saved(player);saved.putBoolean(IMPORTED,true);
        player.getPersistentData().put(PlayerEntity.PERSISTED_NBT_TAG,saved);
    }
    private static CompoundNBT resume(PlayerEntity player){
        CompoundNBT current=last(player);
        if(!current.isEmpty())return current;
        PlayerData.PlayerSave data=PlayerData.getDataFromPlayer(player);
        if(data.didBookTutorial)return current;
        data.didBookTutorial=true;
        PlayerData.playerWorld(player).setDirty();
        int intro=BookChapters.index("intro");
        return page(BookChapters.icon(intro),CHAPTER+16*intro);
    }
    public static boolean update(PlayerEntity player,int slot,String value,int page){
        if(slot<0||slot>=MAX||value.length()>96||page<0||page>4095)return false;
        if(!value.isEmpty()&&!valid(value,page))return false;
        CompoundNBT persistent=player.getPersistentData();
        CompoundNBT saved=persistent.getCompound(PlayerEntity.PERSISTED_NBT_TAG);
        CompoundNBT entries=saved.getCompound(KEY);
        String index=Integer.toString(slot);
        if(value.isEmpty())entries.remove(index);
        else entries.put(index,page(value,page));
        if(entries.isEmpty())saved.remove(KEY);else saved.put(KEY,entries);
        persistent.put(PlayerEntity.PERSISTED_NBT_TAG,saved);
        return true;
    }
}
