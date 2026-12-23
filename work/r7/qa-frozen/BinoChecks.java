package local.test;
import java.util.*;
import java.lang.reflect.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.util.FakePlayer;
import static local.test.Checks.*;

final class BinoChecks {
    static final String KEY="jurassic.local.Binoculars";
    static final String ID="binocular:binocular";
    static Class<?> type(String suffix)throws Exception{return Class.forName(KEY+suffix);}
    static void flag(String name,Object value)throws Exception{
        Field f=type("$Control").getDeclaredField(name);f.setAccessible(true);f.set(null,value);
    }
    static ListNBT entries(PlayerEntity player)throws Exception{return ((CompoundNBT)call(type("Data"),"data",player)).func_150295_c("Points",10);}
    static void run(ServerWorld w,PlayerEntity host){
        test("BINO_DATA",()->{
            FakePlayer player=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"QA-Point"));
            ItemStack tool=stack(ID);player.func_184611_a(Hand.MAIN_HAND,tool);
            tool.func_190925_c("Markers").func_202168_c((String)call(type(""),"dimension",player),Arrays.asList(new BlockPos(10,99,7).func_218275_a(),new BlockPos(7,44,29).func_218275_a()));
            ok(entries(player).size()==2,"旧镜身坐标");
            player.func_184611_a(Hand.MAIN_HAND,stack(ID));
            ok(entries(player).size()==2&&entries(player).func_150305_b(0).func_74769_h("Y")==100,"新望远镜读取原书签");
            for(String bad:new String[]{"NaN 0 2","3 300 4","1 1 Infinity","0 3","30000001 1 1"})ok(call(type("Data$Way"),"parse","x",bad)==null,"拒绝错误位置 "+bad);
            ok(call(type("Data$Way"),"parse","x","8.2, 77, -9.75")!=null,"浮点坐标");
            ok(call(type("Sight"),"time",0L).equals("06:00 AM")&&call(type("Sight"),"time",18000L).equals("12:00 AM"),"昼夜时钟");
            ok(call(type("Sight"),"compass",-180f).toString().startsWith("北"),"方向");
        });
    }
    static MobEntity specimen;
    static int x,z;
    static String location;
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        if(time==47){
            x=p.func_233580_cy_().func_177958_n();z=p.func_233580_cy_().func_177952_p();
            // 独立试验带与高处的滤水器和捕捞网错开，重载旧场地时也避开积水。
            x+=28;
            for(int i=-7;i<8;i++)for(int j=-4;j<18;j++){
                BlockPos floor=new BlockPos(x+i,218,z+j);
                w.func_175656_a(floor,Blocks.field_196658_i.func_176223_P());
                for(int h=1;h<=3;h++)if(!w.func_175623_d(floor.func_177981_b(h)))
                    w.func_175656_a(floor.func_177981_b(h),Blocks.field_150350_a.func_176223_P());
            }
            p.func_70634_a(x+.5,219,z+.5);p.func_184611_a(Hand.MAIN_HAND,stack(ID));p.func_184611_a(Hand.OFF_HAND,ItemStack.field_190927_a);
            specimen=(MobEntity)make("minecraft:cow",w);specimen.func_70012_b(x+.5,219,z+11.5,180,0);
            specimen.func_94061_f(true);specimen.func_184224_h(true);
            ok(w.func_217376_c(specimen),"目标牛");
            ListNBT data=entries(p);
            if(p.getPersistentData().func_74775_l(PlayerEntity.PERSISTED_NBT_TAG).func_74767_n("BinoChecked")){
                ok(data.size()==8&&data.func_150305_b(7).func_74779_i("Name").equals("观察站 8"),"真实世界读档标记");
                System.out.println("JC_QA BINO_RELOAD OK");
            }
            p.getPersistentData().func_74775_l(PlayerEntity.PERSISTED_NBT_TAG).func_74757_a("BinoChecked",true);
            data.clear();
            for(int i=0;i<8;i++){
                CompoundNBT t=new CompoundNBT();t.func_74778_a("Name","观察站 "+(i+1));t.func_74780_a("X",x-4.5+i);
                t.func_74780_a("Y",219);t.func_74780_a("Z",z+1.5);data.add(t);
            }
            // 重载测试世界时，先记录并清空落点两格内的遗留方块。
            BlockPos landing=new BlockPos(x+4,219,z+5);
            System.out.println("JC_QA BINO_FLOOR "+landing+" "+w.func_180495_p(landing)+" "+w.func_180495_p(landing.func_177984_a()));
            ok(w.func_175623_d(landing)&&w.func_175623_d(landing.func_177984_a()),"测试目的地应当干燥");
            location=(x+4.5)+" 219 "+(z+5.5);
        }else if(time==149){
            ok(entries(p).size()==8,"原书签完好");
        }else if(time==250){
            ok(entries(p).size()==8,"新增与删除");
            ok(Math.abs(p.func_226277_ct_()-(x+4.5))<.02&&Math.abs(p.func_226281_cx_()-(z+5.5))<.02,"前往已验证的位置 "+p.func_233580_cy_()+" 目标 "+location+" 现状 "+w.func_180495_p(new BlockPos(x+4,219,z+5)));
            Object unsafe=call(type("Data$Way"),"parse","不安全",x+" 242 "+z);
            ok(!(boolean)call(type("Data"),"teleport",p,unsafe),"拒绝悬空落点");
            BlockPos wet=new BlockPos(x+3,219,z-2);
            try{
                w.func_175656_a(wet,Blocks.field_150355_j.func_176223_P());
                Object flooded=call(type("Data$Way"),"parse","积水",(x+3.5)+" 219 "+(z-1.5));
                ok(!(boolean)call(type("Data"),"teleport",p,flooded),"拒绝积水的落点");
            }finally{w.func_175656_a(wet,Blocks.field_150350_a.func_176223_P());}
        }else if(time==294){
            if(specimen!=null)specimen.func_70106_y();
            p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);
        }
    }
    static void inspect(Minecraft mc,int t)throws Exception{
        mc.field_71474_y.field_74319_N=false;
        mc.field_71439_g.field_70177_z=0;mc.field_71439_g.field_70125_A=3;
        Object screen=mc.field_71462_r;
        if(t==73||t==81){flag("lock",true);flag("night",true);flag("zoom",.4);return;}
        if(t==96){
            RayTraceResult target=(RayTraceResult)call(type("Sight"),"hit",mc.field_71439_g);
            ok(target instanceof EntityRayTraceResult,"镜中识别生物 "+target);
        }else if(t==110){call(type("Book"),"send",6,-1,"","");return;}
        else if(t==135){
            ok(type("Book").isInstance(screen),"列表打开");
            ok(((List)read(type("Book"),"points")).size()==8,"显示八个标记");
            call(screen,"select",6);
        }else if(t==165){
            ((TextFieldWidget)read(screen,"name")).func_146180_a("北侧观测台");
            ((TextFieldWidget)read(screen,"coords")).func_146180_a(location);
            call(screen,"submit",2);return;
        }else if(t==190){
            ok(((List)read(type("Book"),"points")).size()==9&&((int)read(screen,"selected"))==8,"远程新增");
            ((TextFieldWidget)read(screen,"name")).func_146180_a("北侧展馆");
            call(screen,"submit",3);
        }else if(t==212){
            List<?> marks=(List)read(type("Book"),"points");
            ok(read(marks.get(8),"name").equals("北侧展馆"),"远程改名");
            call(screen,"submit",4);return;
        }else if(t==235){
            ok(((List)read(type("Book"),"points")).size()==8,"远程删除");
            ((TextFieldWidget)read(screen,"coords")).func_146180_a(location);
            call(screen,"submit",5);return;
        }else if(t==274){
            ok(screen==null&&!(boolean)read(type("$Control"),"lock"),"前往后退出");
            flag("info",true);
        }
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-bino-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA bino "+msg.getString()));
    }
}
