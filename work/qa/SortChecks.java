package local.test;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.GameType;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import static local.test.Checks.*;
final class SortChecks{
    static Class<?> cls(String suffix)throws Exception{return Class.forName("jurassic.ports.InventoryTweaks"+suffix);}
    static Object fresh(String suffix,Object... args)throws Exception{
        for(java.lang.reflect.Constructor<?> cons:cls(suffix).getDeclaredConstructors())if(cons.getParameterCount()==args.length){
            cons.setAccessible(true);return cons.newInstance(args);
        }throw new AssertionError(suffix);
    }
    static Object rules()throws Exception{return call(cls("Rules"),"load");}
    static String id(String key){return "minecraft:"+key;}
    static ItemStack n(String key,int count){return new ItemStack(item(id(key)),count);}
    static int amount(IInventory box,String key){
        int count=0;for(int i=0;i<box.func_70302_i_();i++){ItemStack s=box.func_70301_a(i);if(s.func_77973_b()==item(id(key)))count+=s.func_190916_E();}return count;
    }
    static void run(ServerWorld w,PlayerEntity p){
        test("SORT_RULES",()->{
            Object cfg=rules();
            int total=(int)read(cfg,"total");System.out.println("JC_QA SORT_TREE "+total);
            ok(total>=764,"分类树完整加载");
            ok((boolean)call(cfg,"matches",n("iron_sword",1),"sword"),"剑分类");
            ok((boolean)call(cfg,"matches",n("red_wool",1),"35-14")&&!(boolean)call(cfg,"matches",n("white_wool",1),"35-14"),"数字元数据编号");
            ok((boolean)call(cfg,"matches",n("iron_pickaxe",1),"257"),"旧镐编号");
            ok((boolean)call(cfg,"matches",n("birch_planks",1),"woodenplankdict"),"原矿物词典");
            ok(Arrays.equals((int[])call(cls("Rules"),"area","A1-B3rv"),new int[]{11,2,10,1,9,0}),"矩形纵向与逆序");
            ok(Arrays.equals((int[])call(cls("Rules"),"area","3"),new int[]{29,20,11,2}),"单列自下而上");
            Object manual=fresh("Rules");call(manual,"parse",Arrays.asList("装备:","D LOCKED","D1 sword","A1 35-14","A2 FROZEN","备用:","D FROZEN","AUTOREFILL nothing"));
            ok(((List<?>)read(manual,"profiles")).size()==2,"两套方案");
            PlayerInventory inv=new PlayerInventory(p);
            inv.func_70299_a(0,n("dirt",3));inv.func_70299_a(1,n("gravel",1));inv.func_70299_a(10,n("kelp",1));
            inv.func_70299_a(12,n("iron_sword",1));inv.func_70299_a(16,n("red_wool",9));
            inv.func_70299_a(22,n("stone",47));inv.func_70299_a(25,n("stone",54));
            Object area=call(cls("Sort"),"player",inv);
            ok((boolean)call(cls("Sort"),"sort",area,0,manual,0),"实际规则排序");
            ok(inv.func_70301_a(0).func_77973_b()==item(id("iron_sword"))&&inv.func_70301_a(1).func_77973_b()==item(id("gravel")),"专用快捷格与锁定");
            ok(inv.func_70301_a(9).func_77973_b()==item(id("red_wool"))&&inv.func_70301_a(10).func_77973_b()==item(id("kelp")),"固定规则和冻结");
            ok(amount(inv,"dirt")==3&&amount(inv,"stone")==101&&amount(inv,"red_wool")==9,"数量守恒");
            Inventory box=new Inventory(5);ItemStack a=n("stone",4),b=n("stone",10);
            a.func_196082_o().func_74778_a("signature","A");b.func_196082_o().func_74778_a("signature","B");
            box.func_70299_a(0,a);box.func_70299_a(2,b);
            ok((boolean)call(cls(""),"sort",box,0,5,0)&&amount(box,"stone")==14&&!box.func_70301_a(1).func_190926_b(),"NBT 不混合");
        });
        test("SORT_MOVE",()->{
            PlayerInventory inv=p.field_71071_by,copy=new PlayerInventory(p);copy.func_70455_b(inv);int slot=inv.field_70461_c;
            try{
                inv.func_174888_l();inv.field_70461_c=0;
                Inventory box=new Inventory(27);
                box.func_70299_a(0,n("sand",25));box.func_70299_a(1,n("sand",63));box.func_70299_a(2,n("dirt",14));
                Container menu=ChestContainer.func_216992_a(33,inv,box);
                ok((boolean)call(cls("Sort"),"move",menu,p,0,1)&&amount(box,"sand")==87&&amount(inv,"sand")==1,"一个");
                ok((boolean)call(cls("Sort"),"move",menu,p,1,2)&&amount(box,"sand")==0&&amount(inv,"sand")==88&&amount(box,"dirt")==14,"同类");
                box.func_70299_a(3,n("flint",9));
                ok((boolean)call(cls("Sort"),"move",menu,p,2,3)&&box.func_191420_l()&&amount(inv,"flint")==9&&amount(inv,"dirt")==14,"全部");
                Object cfg=rules();
                Object q=fresh("$Pending",p,Hand.MAIN_HAND,n("sand",1),false);
                ok((boolean)call(cls(""),"refill",p,q,cfg,false)&&inv.func_70448_g().func_77973_b()==item(id("sand"))&&amount(inv,"sand")==88,"耗尽补充");
                ItemStack damaged=n("iron_pickaxe",1);damaged.func_196085_b(damaged.func_77958_k()-3);
                inv.func_70299_a(0,damaged);inv.func_70299_a(16,n("iron_pickaxe",1));
                q=fresh("$Pending",p,Hand.MAIN_HAND,damaged,false);
                ok((boolean)call(cls(""),"refill",p,q,cfg,true)&&inv.func_70448_g().func_77952_i()==0&&inv.func_70301_a(16)==damaged,"临界耐久替换");
                inv.func_70299_a(17,n("iron_helmet",1));call(cls("Sort"),"equip",p,call(cfg,"profile",0));
                ok(inv.func_70301_a(39).func_77973_b()==item(id("iron_helmet")),"自动换装");
            }finally{inv.func_70455_b(copy);inv.field_70461_c=slot;inv.func_70296_d();}
        });
    }
    static Inventory box;
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        if(time==40){
            ServerPlayerEntity sp=(ServerPlayerEntity)p;sp.func_71033_a(GameType.SURVIVAL);p.field_71075_bZ.field_75102_a=true;
            box=new Inventory(27);
            box.func_70299_a(13,n("sand",51));box.func_70299_a(14,n("sand",13));box.func_70299_a(20,n("diamond",5));
            box.func_70299_a(25,n("oak_log",3));box.func_70299_a(26,n("iron_sword",1));
            sp.func_213829_a(new SimpleNamedContainerProvider((window,inv,user)->ChestContainer.func_216992_a(window,inv,box),new StringTextComponent("整理测试")));
        }
        if(time==106){
            ok(box.func_70301_a(0).func_77973_b()==item(id("iron_sword"))&&!box.func_70301_a(1).func_190926_b()&&box.func_70301_a(2).func_190926_b()&&!box.func_70301_a(9).func_190926_b()&&!box.func_70301_a(18).func_190926_b(),"按列按钮");
            ok(amount(box,"sand")==64&&amount(box,"diamond")==5,"合并正确");
        }
        if(time==155){
            ok(!box.func_70301_a(1).func_190926_b()&&box.func_70301_a(9).func_190926_b(),"中键恢复按行");
            p.func_71053_j();
        }
        if(time==209)p.field_71075_bZ.field_75102_a=false;
    }
    static void inspect(Minecraft mc,int t)throws Exception{
        Screen s=mc.field_71462_r;
        if(t==59){
            int one=(int)call(cls("View"),"flags",rules(),false,(java.util.function.IntPredicate)(k->k==341));
            int all=(int)call(cls("View"),"flags",rules(),false,(java.util.function.IntPredicate)(k->k==345||k==344));
            ok(one==1&&all==2,"组合键左右 Ctrl 与 Shift");
            return;
        }
        if(t==85||t==128){
            ContainerScreen<?> menu=(ContainerScreen<?>)s;int x=(int)call(cls("View"),"left",menu,1),y=menu.getGuiTop()+5;
            GuiScreenEvent.MouseClickedEvent.Pre e=new GuiScreenEvent.MouseClickedEvent.Pre(s,x+2,y,t==85?0:2);
            MinecraftForge.EVENT_BUS.post(e);ok(e.isCanceled(),"客户端整理事件");return;
        }
        if(t==175){mc.func_147108_a((Screen)fresh("View",(Object)null));return;}
        if(t==191)ok(cls("View").isInstance(s),"设置页");
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-sort-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA sort "+msg.getString()));
    }
}

