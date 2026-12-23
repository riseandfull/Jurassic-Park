package local.test;

import com.google.gson.Gson;
import java.util.*;
import net.minecraft.client.Minecraft;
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
    static void shot(Minecraft m,int time){
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-menu-"+time+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA MENU shot "+msg.getString()));
    }
    static boolean active(Minecraft m)throws Exception{
        return type(WHEEL).isInstance(m.field_71462_r)&&(boolean)read(type(WHEEL),"active");
    }
    static void inspect(Minecraft m,int time)throws Exception{
        m.field_71474_y.field_74319_N=false;
        KeyBinding cargo=find(m,"vc.move6"),wheel=find(m,"key.open_menu");
        if(time==64){
            list(m);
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
            try{
                ok(type("gui.menu.MenuItemScreen").isInstance(m.field_71462_r),"编辑窗保持");
                Object field=read(m.field_71462_r,"textTitle");
                ok("飞艇货舱".equals(call(field,"func_146179_b")),"编辑器读回中文标题");
            }finally{
                call(type("gui.ScreenStack"),"pop");call(type(PAGE),"resetCategory");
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
