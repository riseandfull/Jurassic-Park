package local.test;

import com.google.gson.Gson;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.button.Button;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.DispenserContainer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.server.ServerWorld;
import static local.test.Checks.*;

/** 仅在 menuui 专场操作临时菜单和测试艇，测试结束恢复内存键位，不写用户配置。 */
final class MenuChecks {
    static final String BASE="dmillerw.menu.", PAGE="data.menu.RadialMenu", WHEEL="gui.RadialMenuScreen", ACTION="data.click.ClickAction";
    static Entity ship;
    static Class<?> type(String name)throws Exception{return Class.forName(BASE+name);}
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        if(time==45||time==204){
            ship=make("vc:viesdenburg",w);
            ship.func_70012_b(p.func_226277_ct_(),160.3,p.func_226281_cx_(),0,0);
            ((IInventory)read(ship,"hold")).func_70299_a(7,new ItemStack(item("vc:airship_engine"),13));
            ok(w.func_217376_c(ship)&&p.func_184220_m(ship),"驾驶员上艇");
        }
        if(time==90||time==254){
            p.func_71053_j();p.func_184210_p();ship.func_70106_y();ship=null;
        }
        if(time==143)ok(p.func_184187_bx()==null,"下艇后正常操作");
    }
    static KeyBinding find(Minecraft m,String key){
        for(KeyBinding k:m.field_71474_y.field_74324_K)if(key.equals(k.func_151464_g()))return k;
        throw new AssertionError("未注册按键 "+key);
    }
    static void list(Minecraft m){
        Map<Integer,List<String>> keys=new TreeMap<>();
        for(KeyBinding k:m.field_71474_y.field_74324_K){
            if(k.getKey().func_197938_b()!=InputMappings.Type.KEYSYM)continue;
            int code=k.getKey().func_197937_c();
            if(code>0)keys.computeIfAbsent(code,n->new ArrayList<>()).add(k.func_151464_g()+"/"+k.getKeyModifier());
        }
        for(Map.Entry<Integer,List<String>> e:keys.entrySet())
            System.out.println("JC_QA MENU_KEYS "+e.getKey()+" "+e.getValue());
    }
    static void binding(Minecraft m,String name,int code,String modifier){
        KeyBinding key=find(m,name);
        ok(key.getKey().func_197937_c()==code&&key.getKeyModifier().name().equals(modifier),
            "按键映射 "+name+" 实际 "+key.getKey()+"/"+key.getKeyModifier()+"，预期 "+code+"/"+modifier);
    }
    static void bindings(Minecraft m){
        binding(m,"key.open_menu",82,"NONE");binding(m,"vc.move6",82,"NONE");
        binding(m,"key.jei.showRecipe",59,"NONE");binding(m,"key.jei.showUses",85,"NONE");
        binding(m,"keybind.baublesinventory",66,"ALT");
        binding(m,"Build Current Structure",86,"ALT");binding(m,"Force Play",79,"ALT");
        binding(m,"key.immcraft.place",80,"NONE");
        binding(m,"key.immcraft.next",91,"NONE");binding(m,"key.immcraft.previous",93,"NONE");
        binding(m,"key.socialInteractions",80,"CONTROL");binding(m,"Options.Reload",80,"ALT");
        binding(m,"Open configuration screen",77,"NONE");
        binding(m,"key.binocular.mark",80,"SHIFT");binding(m,"key.binocular.info",73,"ALT");
        binding(m,"key.journeymap.minimap_type",93,"CONTROL");
        binding(m,"key.journeymap.map_toggle_alt",74,"NONE");
        binding(m,"key.journeymap.create_waypoint",66,"NONE");
        binding(m,"key.placeableitems.place_item",340,"NONE");
    }
    static Object option(Object owner,String key)throws Exception{return call(read(owner,key),"get");}
    static void maps()throws Exception{
        Object jm=call(Class.forName("journeymap.client.JourneymapClient"),"getInstance");
        Object core=call(jm,"getCoreProperties"),main=call(jm,"getMiniMapProperties1"),second=call(jm,"getMiniMapProperties2");
        Object wp=call(jm,"getWaypointProperties");
        ok("Victorian".equals(option(core,"themeName")),"地图主题 "+option(core,"themeName"));
        ok("PlayerHeading".equals(((Enum<?>)option(main,"orientation")).name()),"主地图跟随玩家朝向");
        ok("North".equals(((Enum<?>)option(second,"orientation")).name()),"备用地图固定北向");
        ok("Circle".equals(((Enum<?>)option(main,"shape")).name()),"圆形主图");
        ok("Rectangle_Horizontal".equals(((Enum<?>)option(second,"shape")).name()),"矩形备用地图");
        ok(Boolean.FALSE.equals(option(wp,"beaconEnabled")),"原版关闭航点光束");
        for(Object map:new Object[]{main,second,call(jm,"getFullMapProperties")})
            ok(((Number)option(map,"fontScale")).doubleValue()==2,"地图文字缩放 2");
    }
    static void shot(Minecraft m,int time){
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-menu-"+time+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA MENU shot "+msg.getString()));
    }
    static boolean active(Minecraft m)throws Exception{
        return type(WHEEL).isInstance(m.field_71462_r)&&(boolean)read(type(WHEEL),"active");
    }
    static Button button(Object screen,String name)throws Exception{return (Button)read(screen,name);}
    static void press(Object screen,String name)throws Exception{button(screen,name).func_230930_b_();}
    static void label(Object screen,String name,String caption)throws Exception{
        String text=button(screen,name).func_230458_i_().getString();
        ok(caption.equals(text),"轮盘标签 "+name+" "+text+" / "+caption);
    }
    static Object open(Minecraft m,Object action)throws Exception{
        Object entry=type("data.menu.MenuItem").getConstructors()[0].newInstance("飞艇货舱",stack("vc:airship_engine"),action);
        ((Object[])call(type(PAGE),"getActiveArray"))[0]=entry;
        Object editor=type("gui.menu.MenuItemScreen").getConstructors()[0].newInstance(0,entry);
        call(type("gui.ScreenStack"),"push",editor);
        ok(m.field_71462_r==editor,"进入轮盘编辑器");
        return editor;
    }
    static void actions(Minecraft m,KeyBinding cargo)throws Exception{
        Object action=m.field_71462_r;
        ok(type("gui.menu.ClickActionScreen").isInstance(action),"打开按键编辑");
        label(action,"keybindToggleButton","按一次");
        press(action,"keybindToggleButton");label(action,"keybindToggleButton","切换开关");
        press(action,"keybindButton");
        ok(type("gui.menu.PickKeyScreen").isInstance(m.field_71462_r),"按键选择");
        call(type("gui.ScreenStack"),"pop");
        label(action,"keybindToggleButton","切换开关");
        press(action,"buttonConfirm");
        Object saved=read(type("data.session.EditSessionData"),"clickAction");
        ok(saved!=null&&call(saved,"getKeyBinding")==cargo&&(boolean)read(saved,"toggle"),"保留绑定，修改触发方式");
        press(m.field_71462_r,"buttonCancel");
        ok(m.field_71462_r==null,"取消编辑返回游戏");
        Object editor=open(m,type(ACTION+"UseItem").getConstructors()[0].newInstance(stack("vc:airship_engine")));
        label(editor,"buttonClickAction","使用物品");
        press(editor,"buttonClickAction");press(m.field_71462_r,"selectItemButton");
        ok(type("gui.menu.PickItemScreen").isInstance(m.field_71462_r),"物品选择");
        call(type("gui.ScreenStack"),"pop");press(m.field_71462_r,"buttonConfirm");
        saved=read(type("data.session.EditSessionData"),"clickAction");
        ok(saved!=null&&((ItemStack)read(saved,"stack")).func_77973_b()==item("vc:airship_engine"),"保留原物品");
        press(editor,"buttonCancel");
        editor=open(m,type(ACTION+"Category").getConstructor(String.class).newInstance("Delete"));
        label(editor,"buttonClickAction","分类");
        press(editor,"buttonClickAction");press(m.field_71462_r,"buttonConfirm");
        saved=read(type("data.session.EditSessionData"),"clickAction");
        ok("Delete".equals(read(saved,"category")),"与按钮同名的玩家分类不翻译");
        press(editor,"buttonPickIcon");
        ok(type("gui.menu.PickIconScreen").isInstance(m.field_71462_r),"图标选择");
        call(type("gui.ScreenStack"),"pop");press(editor,"buttonCancel");
        // 只调整测试菜单对象的保存路径，测试过程中不执行命令、不读写剪贴板。
        java.lang.reflect.Field file=type("MineMenu").getField("menuFile");
        Object original=file.get(null);
        Path tmp=Files.createTempFile(m.field_71412_D.toPath(),"menu-qa-",".json");
        try{
            file.set(null,tmp.toFile());
            Object[] slots=(Object[])call(type(PAGE),"getActiveArray");
            for(boolean clip:new boolean[]{true,false}){
                editor=open(m,type(ACTION+"Command").getConstructor(String.class,boolean.class).newInstance("Command @p",clip));
                label(editor,"buttonClickAction","命令");
                press(editor,"buttonClickAction");
                label(m.field_71462_r,"commandClipboardButton",clip?"复制到剪贴板":"发送");
                press(m.field_71462_r,"buttonConfirm");
                saved=read(type("data.session.EditSessionData"),"clickAction");
                ok("Command @p".equals(read(saved,"command"))&&(boolean)read(saved,"clipboard")==clip,"命令与复制选项保留");
                press(editor,"buttonConfirm");
                ok(m.field_71462_r==null&&Files.size(tmp)>0,"编辑器实际保存");
                editor=type("gui.menu.MenuItemScreen").getConstructors()[0].newInstance(0,slots[0]);
                call(type("gui.ScreenStack"),"push",editor);
                call(read(editor,"textTitle"),"func_146180_a","新标题");
                press(editor,"buttonConfirm");
                slots[0]=null;
                call(type("data.json.MenuLoader"),"load",tmp.toFile());
                ok(slots[0]!=null&&"新标题".equals(read(slots[0],"title")),"只修改标题后读盘");
                saved=read(slots[0],"clickAction");
                ok("Command @p".equals(read(saved,"command"))&&(boolean)read(saved,"clipboard")==clip,"改名未反转复制选项");
            }
            Class<?> loader=type("data.json.MenuLoader");
            String text=new String(Files.readAllBytes(tmp),"UTF-8");
            ok(text.contains("新标题"),"新菜单明确为 UTF-8");
            Files.write(tmp,text.getBytes("GBK"));
            slots[0]=null;
            call(loader,"load",tmp.toFile());
            ok(slots[0]!=null&&"新标题".equals(read(slots[0],"title")),"读旧中文 Windows 编码");
            Object prior=slots[0];
            byte[] broken="{\"main\":".getBytes("UTF-8");
            Files.write(tmp,broken);
            call(loader,"load",tmp.toFile());
            ok(slots[0]==prior,"文件损坏未清空当前菜单");
            call(loader,"save",tmp.toFile());
            int backups=0;
            try(java.nio.file.DirectoryStream<Path> matches=Files.newDirectoryStream(tmp.getParent(),tmp.getFileName().toString()+".*.bak")){
                for(Path path:matches){
                    ok(Arrays.equals(broken,Files.readAllBytes(path)),"坏文件原件保留");
                    backups++;
                    Files.delete(path);
                }
            }
            ok(backups==1,"有且仅有一份损坏前的菜单原件");
            for(int i=0;i<12;i++)call(loader,"load",tmp.toFile());
            editor=type("gui.menu.MenuItemScreen").getConstructors()[0].newInstance(0,slots[0]);
            call(type("gui.ScreenStack"),"push",editor);
            press(editor,"buttonDelete");
            ok(slots[0]==null&&m.field_71462_r==null,"删除条目退出编辑器");
            slots[0]=prior;
            call(loader,"load",tmp.toFile());
            ok(slots[0]==null,"菜单读取磁盘上已删除的槽位");
        }finally{
            file.set(null,original);
            if(tmp.startsWith(m.field_71412_D.toPath())&&tmp.getFileName().toString().startsWith("menu-qa-"))Files.deleteIfExists(tmp);
        }
        ok(((List<?>)read(type("gui.ScreenStack"),"GUI_LIST")).isEmpty(),"完成、取消和删除后清空编辑窗口记录");
        System.out.println("JC_QA MENU_EDITOR 4 类动作、3 个选择窗、命令复制两种取值读盘，改名、GBK、坏文件备份、连续重读与删除通过");
    }
    static void inspect(Minecraft m,int time)throws Exception{
        m.func_193033_an().func_191788_b();
        m.field_71474_y.field_74319_N=false;
        KeyBinding cargo=find(m,"vc.move6"),wheel=find(m,"key.open_menu");
        if(time==64){
            list(m);
            if(!System.getProperty("jurassic.scenario","").equals("menuui1")){
                test("MENU_BINDINGS",()->bindings(m));test("MENU_MAPS",MenuChecks::maps);
            }
            ok(m.field_71439_g.func_184187_bx()!=null&&m.field_71462_r==null,"客户端已同步驾驶状态");
            ok(cargo.getKey().equals(wheel.getKey())&&wheel.getKey().func_197937_c()==82,"默认共享 R");
            call(type(WHEEL),"activate");
            ok(m.field_71462_r==null&&!(boolean)read(type(WHEEL),"active"),"驾驶时释放轮盘状态");
        }
        if(time==82){
            shot(m,time);
            Container c=m.field_71439_g.field_71070_bA;
            ok(c instanceof DispenserContainer&&c.field_75151_b.size()==45&&c.func_75139_a(7).func_75211_c().func_190916_E()==13,"轮盘输入转到艇上 3×3 货舱 "+c);
        }
        if(time==115){
            ok(m.field_71439_g.func_184187_bx()==null&&m.field_71462_r==null,"下艇后界面已关闭");
            Object config=read(type("handler.ConfigHandler"),"GENERAL");
            for(String key:new String[]{"rightClickToEdit","toggle","releaseToSelect"})ok(Boolean.FALSE.equals(call(read(config,key),"get")),"用户设置 "+key);
            ok("minecraft:stone".equals(call(read(config,"menuButtonIcon"),"get")),"原石头按钮");
            call(type(PAGE),"resetCategory");call(type(PAGE),"resetTimer");call(type(WHEEL),"activate");
            ok(active(m)&&((Object[])call(type(PAGE),"getActiveArray")).length==10,"普通轮盘十个位置");
        }
        if(time==133){
            shot(m,time);ok(active(m),"普通轮盘可保持");
            Object branch=type(ACTION+"Category").getConstructor(String.class).newInstance("jurassic_qa");
            call(branch,"onClicked");
            ok("jurassic_qa".equals(read(type(PAGE),"currentCategory")),"嵌套分类可进入");
            Object[] slots=(Object[])call(type(PAGE),"getActiveArray");
            Object action=type(ACTION+"Key").getConstructor(String.class,boolean.class).newInstance("vc.move6",false);
            Object entry=type("data.menu.MenuItem").getConstructors()[0].newInstance("飞艇货舱",stack("vc:airship_engine"),action);
            Gson gson=(Gson)read(type("data.json.MenuLoader"),"GSON");
            slots[0]=gson.fromJson(gson.toJson(entry),entry.getClass());
            ok("飞艇货舱".equals(read(slots[0],"title"))&&((ItemStack)read(slots[0],"icon")).func_77973_b()==item("vc:airship_engine"),"自定义图标和标题读写");
            ok(call(read(slots[0],"clickAction"),"getKeyBinding")==cargo,"按键动作反序列化");
        }
        if(time==170){
            shot(m,time);ok(active(m),"分类轮盘显示");
            Object entry=((Object[])call(type(PAGE),"getActiveArray"))[0];
            call(type(WHEEL),"deactivate");
            Object editor=type("gui.menu.MenuItemScreen").getConstructors()[0].newInstance(0,entry);
            call(type("gui.ScreenStack"),"push",editor);
            ok(m.field_71462_r==editor,"项目编辑界面");
        }
        if(time==192){
            shot(m,time);
            ok(type("gui.menu.MenuItemScreen").isInstance(m.field_71462_r),"编辑窗保持");
            Object field=read(m.field_71462_r,"textTitle");
            ok("飞艇货舱".equals(call(field,"func_146179_b")),"编辑器读回中文标题");
            label(m.field_71462_r,"buttonDelete","删除");
            label(m.field_71462_r,"buttonClickAction","按键");
            press(m.field_71462_r,"buttonClickAction");
        }
        if(time==202){
            shot(m,time);
            try{
                actions(m,cargo);
            }finally{
                List<?> screens=(List<?>)read(type("gui.ScreenStack"),"GUI_LIST");
                while(!screens.isEmpty())call(type("gui.ScreenStack"),"pop");
                call(type(PAGE),"resetCategory");
                ((Set<?>)call(type(PAGE),"getCategories")).remove("jurassic_qa");
            }
        }
        if(time==224){
            ok(m.field_71439_g.func_184187_bx()!=null&&m.field_71462_r==null,"已再次上艇");
            InputMappings.Input saved=cargo.getKey();
            try{
                cargo.func_197979_b(find(m,"key.forward").getKey());
                call(type(WHEEL),"activate");
                ok(active(m),"货舱改键后轮盘不受影响");
            }finally{cargo.func_197979_b(saved);}
        }
        if(time==243){
            shot(m,time);
            try{ok(active(m)&&wheel.getKey().equals(cargo.getKey()),"驾驶轮盘保持且货舱键已还原");}
            finally{call(type(WHEEL),"deactivate");}
        }
    }
}
