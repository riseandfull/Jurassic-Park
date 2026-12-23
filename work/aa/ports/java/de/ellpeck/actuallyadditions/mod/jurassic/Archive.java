package de.ellpeck.actuallyadditions.mod.jurassic;

import com.google.gson.Gson;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.*;
import net.minecraftforge.registries.ForgeRegistries;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** 1.10.2 原包章节单独成页，避免混用旧版参数和当前世界的实际配方。 */
@OnlyIn(Dist.CLIENT)
final class Archive {
    static final class Entry {
        String id,item,title,text,image;
        String[] related=new String[0];
        Item icon(){return ForgeRegistries.ITEMS.getValue(new ResourceLocation("actuallyadditions",item));}
        boolean contains(Item target){
            if(target==null||target.getRegistryName()==null||!"actuallyadditions".equals(target.getRegistryName().getNamespace()))return false;
            return icon()==target||Arrays.asList(related).contains(target.getRegistryName().getPath());
        }
        boolean match(String q){
            if(title.toLowerCase(Locale.ROOT).contains(q)||item.contains(q)||id.toLowerCase(Locale.ROOT).contains(q)||text.toLowerCase(Locale.ROOT).contains(q))return true;
            for(String path:related){
                if(path.contains(q))return true;
                Item i=ForgeRegistries.ITEMS.getValue(new ResourceLocation("actuallyadditions",path));
                if(i!=null&&i.getDescription().getString().toLowerCase(Locale.ROOT).contains(q))return true;
            }
            return false;
        }
    }
    static final List<Entry> ENTRIES=read();
    // 同一物品会列在多章中。快捷跳转优先定位该物品自己的使用说明。
    static int chapter(Item item){
        if(item==null||item.getRegistryName()==null)return -1;
        String path=item.getRegistryName().getPath(),preferred=null;
        if(path.startsWith("drill_"))preferred="drill";
        else if(path.endsWith("_battery"))preferred="batteries";
        else if(path.equals("phantom_connector"))preferred="phantomfaces";
        else if(path.equals("ring"))preferred="potionRings";
        else if(path.equals("wild_coffee"))preferred="coffeeMachine";
        else if(path.equals("wild_canola")||path.equals("empowered_canola_seed")||path.equals("empowered_oil_bucket"))preferred="canola";
        else if(path.startsWith("empowered_"))preferred="empowerer";
        else if(path.equals("rice_dough")||path.equals("dough")||path.equals("rice_seeds"))preferred="foods";
        else if(path.startsWith("crushed_"))preferred="crusher";
        if(preferred!=null){
            int index=BookChapters.index(preferred);
            if(index>=0&&ENTRIES.get(index).contains(item))return index;
        }
        for(int i=0;i<ENTRIES.size();i++)if(ENTRIES.get(i).icon()==item)return i;
        for(int i=0;i<ENTRIES.size();i++)if(ENTRIES.get(i).contains(item))return i;
        return -1;
    }
    private static List<Entry> read(){
        InputStream input=Archive.class.getResourceAsStream("/assets/actuallyadditions/guide/r59.json");
        if(input==null)return Collections.emptyList();
        try(Reader reader=new InputStreamReader(input,StandardCharsets.UTF_8)){
            return Arrays.asList(new Gson().fromJson(reader,Entry[].class));
        }catch(IOException e){return Collections.emptyList();}
    }
}
