package jurassic.utilities.wheel;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dmillerw.menu.data.click.*;
import dmillerw.menu.data.json.MenuLoader;
import dmillerw.menu.data.menu.MenuItem;
import dmillerw.menu.data.menu.RadialMenu;
import dmillerw.menu.handler.LogHandler;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** MineMenu 1.8.7 重载后没有关闭 FileReader，且写入前会先删原件。保留原序列器和十槽格式。 */
@Mixin(value=MenuLoader.class,remap=false)
abstract class WheelFile {
    @Shadow @Final private static Gson GSON;
    @Unique private static final Set<Path> jurassic$unread=new HashSet<>();

    @Unique private static String jurassic$text(Path path)throws IOException{
        byte[] data=Files.readAllBytes(path);
        try{return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(data)).toString();}
        catch(CharacterCodingException bad){
            // 老版用 Java 的默认字符集写入，中文 Windows 的 Java 8 还可能用 GBK。
            Charset local=Charset.defaultCharset();
            if(local.equals(StandardCharsets.UTF_8))local=Charset.forName("GBK");
            return local.newDecoder().decode(ByteBuffer.wrap(data)).toString();
        }
    }
    @Unique private static boolean jurassic$valid(ClickAction.IClickAction a){
        if(a instanceof ClickActionCommand){
            String text=((ClickActionCommand)a).command;
            return text!=null&&!text.isEmpty();
        }
        if(a instanceof ClickActionKey)return ((ClickActionKey)a).getKeyBinding()!=null;
        if(a instanceof ClickActionUseItem){
            ItemStack stack=((ClickActionUseItem)a).stack;
            return stack!=null&&!stack.func_190926_b();
        }
        return a instanceof ClickActionCategory&&((ClickActionCategory)a).category!=null;
    }
    @Inject(method="load",at=@At("HEAD"),cancellable=true)
    private static void jurassic$load(File src,CallbackInfo ci){
        ci.cancel();
        Path path=src.toPath().toAbsolutePath().normalize();
        try{
            JsonObject root=GSON.fromJson(jurassic$text(path),JsonObject.class);
            if(root==null)throw new IOException("空菜单文件");
            Map<String,MenuItem[]> result=new LinkedHashMap<>();
            boolean partial=false;
            for(Map.Entry<String,JsonElement> page:root.entrySet()){
                if(!page.getValue().isJsonObject()){partial=true;continue;}
                MenuItem[] row=new MenuItem[10];
                for(Map.Entry<String,JsonElement> entry:page.getValue().getAsJsonObject().entrySet()){
                    try{
                        int id=Integer.parseInt(entry.getKey());
                        if(id<0||id>=row.length){partial=true;continue;}
                        MenuItem item=GSON.fromJson(entry.getValue(),MenuItem.class);
                        if(item==null||!jurassic$valid(item.clickAction)){partial=true;continue;}
                        if(item.title==null||item.icon==null||item.icon.func_190926_b()){
                            item=new MenuItem(item.title==null?"":item.title,new ItemStack(Blocks.field_150348_b),item.clickAction);
                            partial=true;
                        }
                        row[id]=item;
                    }catch(RuntimeException invalid){partial=true;}
                }
                result.put(page.getKey(),row);
            }
            if(partial){
                jurassic$unread.add(path);
                LogHandler.warn("轮盘部分条目不可用，下一次写入前将保留原件。");
            }else jurassic$unread.remove(path);
            // 原编辑界面保存着数组引用。用读取结果覆盖同一数组，清掉从磁盘删除的槽。
            for(Map.Entry<String,MenuItem[]> e:result.entrySet())
                System.arraycopy(e.getValue(),0,RadialMenu.getArray(e.getKey()),0,10);
        }catch(IOException|RuntimeException ex){
            jurassic$unread.add(path);
            LogHandler.warn("轮盘文件暂时无法读取，保留内存菜单。"+ex.getClass().getSimpleName());
        }
    }
    @Inject(method="save",at=@At("HEAD"),cancellable=true)
    private static void jurassic$save(File dst,CallbackInfo ci){
        ci.cancel();
        Path path=dst.toPath().toAbsolutePath().normalize(),tmp=null;
        try{
            JsonObject root=new JsonObject();
            for(String tag:RadialMenu.getCategories()){
                MenuItem[] row=RadialMenu.getArray(tag);
                JsonObject page=new JsonObject();
                for(int i=0;i<row.length;i++)if(row[i]!=null)page.add(Integer.toString(i),GSON.toJsonTree(row[i]));
                root.add(tag,page);
            }
            byte[] bytes=GSON.toJson(root).getBytes(StandardCharsets.UTF_8);
            tmp=Files.createTempFile(path.getParent(),".minemenu-",".tmp");
            Files.write(tmp,bytes);
            if(jurassic$unread.contains(path)&&Files.exists(path)){
                Path copy=Files.createTempFile(path.getParent(),path.getFileName().toString()+".",".bak");
                Files.copy(path,copy,StandardCopyOption.REPLACE_EXISTING);
            }
            try{Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException no){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
            tmp=null;
            jurassic$unread.remove(path);
        }catch(IOException|RuntimeException ex){
            LogHandler.error("轮盘文件保存失败，未提前删除原件。"+ex);
        }finally{
            if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(IOException ex){LogHandler.warn("轮盘临时文件待清理。");}
        }
    }
}

