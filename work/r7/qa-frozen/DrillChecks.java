package local.test;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.*;
import net.minecraft.world.server.ServerWorld;
import static local.test.Checks.*;

final class DrillChecks {
    static final String S="simplycaterpillar:";
    static BlockState part(String name){return block(S+name).func_176223_P();}
    static void run(ServerWorld w,PlayerEntity p){
        test("DRILL_MOVE",()->move(w,p));
    }
    static void move(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos at=p.func_233580_cy_().func_177982_a(6,22,4),dst=at.func_177982_a(0,0,-1);
        for(int x=-2;x<=2;x++)for(int y=-2;y<=2;y++)for(int z=-3;z<=6;z++)w.func_217377_a(at.func_177982_a(x,y,z),false);
        // 拆除前一轮设备会掉出旧库存，先清点并移走测试区域内的旧掉落。
        int stale=0;
        for(net.minecraft.entity.item.ItemEntity e:w.func_217357_a(net.minecraft.entity.item.ItemEntity.class,new AxisAlignedBB(dst).func_186662_g(4))){
            if(e.func_70089_S()&&e.func_200215_l()==null){stale+=e.func_92059_d().func_190916_E();e.func_70106_y();}
        }
        System.out.println("JC_QA DRILL_EXISTING 旧场地散落物品 "+stale);
        String[] train={"drillheads","collector","storage","reinforcements","decoration","incinerator","drillbase"};
        for(int i=0;i<train.length;i++)w.func_175656_a(at.func_177982_a(0,0,i),part(train[i]));
        TileEntity head=w.func_175625_s(at);Object plan=read(head,"plan");
        write(head,"operator",p.func_110124_au());write(head,"active",true);call(head,"scan");
        ok((int)read(head,"pages")==2&&(int)read(head,"cost")==300&&(int)read(head,"types")==15,"扫描组件及消耗");
        IInventory box=(IInventory)read(head,"box");
        box.func_70299_a(0,new ItemStack(item("minecraft:coal"),2));box.func_70299_a(25,new ItemStack(item("minecraft:cobblestone"),32));
        box.func_70299_a(26,new ItemStack(item("minecraft:bricks"),12));
        box.func_70299_a(47,stack("minecraft:sand"));box.func_70299_a(48,stack("minecraft:diamond"));
        Arrays.fill((int[])read(plan,"mask"),1);
        Item[] ghost=(Item[])read(plan,"ghost");Arrays.fill(ghost,16,96,null);
        for(int i=0;i<10;i++)ghost[16+8*i]=item("minecraft:bricks");
        w.func_175656_a(dst,Blocks.field_150346_d.func_176223_P());
        w.func_175656_a(dst.func_177984_a(),Blocks.field_150484_ah.func_176223_P());
        w.func_175656_a(dst.func_177977_b(),Blocks.field_150486_ae.func_176223_P());
        call(head,"advance",w,w.func_180495_p(at));
        ok(!(boolean)read(head,"active")&&w.func_175625_s(dst.func_177977_b())!=null&&w.func_180495_p(dst).func_177230_c()==Blocks.field_150346_d,"有箱子整面不动");
        w.func_217377_a(dst.func_177977_b(),false);write(head,"active",true);call(head,"advance",w,w.func_180495_p(at));
        TileEntity now=w.func_175625_s(dst);ok(now!=null,"机头前进");write(now,"active",false);
        ok((int)read(now,"steps")==1&&(int)read(now,"fuel")==1300,"步数与燃料");
        for(int i=0;i<train.length;i++)ok(w.func_180495_p(dst.func_177982_a(0,0,i)).func_177230_c()==block(S+train[i]),"组件前移 "+i);
        IInventory moved=(IInventory)read(now,"box");
        ok(moved.func_70301_a(0).func_190916_E()==1&&moved.func_70301_a(25).func_190916_E()==16&&moved.func_70301_a(26).func_190916_E()==11,"按图扣料 "+moved.func_70301_a(25)+" "+moved.func_70301_a(26));
        ok(moved.func_70301_a(47).func_190926_b()&&moved.func_70301_a(48).func_77973_b()==item("minecraft:diamond"),"焚烧仅匹配物品");
        ok(moved.func_70301_a(13).func_77973_b()==item("minecraft:diamond_block")&&moved.func_70301_a(14).func_190926_b(),"自动收集 "+moved.func_70301_a(13));
        ok(w.func_180495_p(dst.func_177982_a(-1,1,4)).func_177230_c()==block("minecraft:bricks"),"装饰位置");
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)ok(w.func_180495_p(dst.func_177982_a(x,y,-1)).func_177230_c()==block(S+"drillblades"),"钻片占位");
        CompoundNBT data=now.func_189515_b(new CompoundNBT());
        TileEntity copy=now.getClass().asSubclass(TileEntity.class).newInstance();copy.func_230337_a_(w.func_180495_p(dst),data);
        ok(((IInventory)read(copy,"box")).func_70301_a(48).func_77973_b()==item("minecraft:diamond")&&((Item[])read(read(copy,"plan"),"ghost"))[16]==item("minecraft:bricks"),"存档跨页物品和图案");
        CompoundNBT old=new CompoundNBT();
        for(int i=0;i<54;i++)old.func_218657_a("s"+i,new ItemStack(item("minecraft:redstone"),1+i).func_77955_b(new CompoundNBT()));
        copy.func_230337_a_(w.func_180495_p(dst),old);
        IInventory prev=(IInventory)read(copy,"box");
        ok((int)call(copy,"visible")==4&&prev.func_70301_a(8).func_190916_E()==9&&prev.func_70301_a(93).func_190916_E()==54&&(boolean)read(read(copy,"plan"),"legacy"),"旧库存及溢出");
        int total=0;for(int i=0;i<prev.func_70302_i_();i++)total+=prev.func_70301_a(i).func_190916_E();
        ok(total==1485,"迁移物品守恒 "+total);
        java.io.File fixture=new java.io.File("QA-DrillHeads.dat");
        if(fixture.isFile()){
            CompoundNBT catalog=net.minecraft.nbt.CompressedStreamTools.func_244263_a(fixture).func_74775_l("simplycaterpillar");
            int machines=0,loads=0;
            for(String k:catalog.func_150296_c())if(k.matches("caterpillar[0-9]+")){
                CompoundNBT data110=new CompoundNBT();data110.func_218657_a("Drill110",catalog.func_74775_l(k));
                copy.func_230337_a_(w.func_180495_p(dst),data110);machines++;
                for(int i=0;i<prev.func_70302_i_();i++)loads+=prev.func_70301_a(i).func_190916_E();
                ok(!(boolean)read(copy,"active")&&!(boolean)read(read(copy,"plan"),"legacy"),"旧机读入不自动启动");
            }
            ok(machines==11&&loads==3,"1.10.2 机头原始数据 "+machines+" / "+loads);
            System.out.println("JC_QA DRILL_110 OK heads="+machines+" items="+loads);
        }
        moved.func_174888_l();w.func_217377_a(dst,false);
        for(int x=-1;x<=1;x++)for(int y=-1;y<=1;y++)ok(w.func_175623_d(dst.func_177982_a(x,y,-1)),"拆机清空钻片");
    }
    static void open(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos at=p.func_233580_cy_().func_177982_a(5,1,-2);
        String[] train={"drillheads","storage","reinforcements","decoration"};
        for(int i=0;i<train.length;i++){BlockPos q=at.func_177982_a(0,0,i);w.func_217377_a(q,false);w.func_175656_a(q,part(train[i]));}
        TileEntity head=w.func_175625_s(at);IInventory box=(IInventory)read(head,"box");
        call(head,"interact",p);Container c=p.field_71070_bA;
        ok(c.getClass().getName().equals("jurassic.local.DrillMenu"),"打开面板");
        ok(!c.func_75140_a(p,79)&&!c.func_75140_a(p,-1)&&c.func_75140_a(p,78),"翻页边界");
        p.field_71071_by.func_70299_a(18,new ItemStack(item("minecraft:stone"),12));c.func_82846_b(p,34);
        ok(box.func_70301_a(25).func_190916_E()==12&&box.func_70301_a(1).func_190926_b(),"翻页 Shift 供料");
        ok(c.func_75140_a(p,73)&&c.func_75140_a(p,16),"加固模式");
        p.field_71071_by.func_70437_b(stack("minecraft:stone"));c.func_75140_a(p,3);
        ok(p.field_71071_by.func_70445_o().func_190916_E()==1,"不消耗样品");p.field_71071_by.func_70437_b(ItemStack.field_190927_a);
        c.func_75140_a(p,108);c.func_75140_a(p,59);c.func_75140_a(p,109);
        ok(((Item[])read(read(head,"plan"),"ghost"))[3]==item("minecraft:stone"),"预设存取");
        w.func_217377_a(at.func_177982_a(0,0,1),false);c.func_75142_b();
        ok(!c.func_75139_a(1).func_75214_a(stack("minecraft:iron_ingot"))&&c.func_75139_a(1).func_75211_c().func_190916_E()==12,"卸下仓后只读取回");
        w.func_175656_a(at.func_177982_a(0,0,1),part("storage"));c.func_75142_b();
    }
    static void inspect(Minecraft m,int delay)throws Exception{
        ok(m.field_71462_r!=null&&m.field_71462_r.getClass().getName().endsWith("DrillView"),"钻机界面 "+m.field_71462_r);
        Container c=m.field_71439_g.field_71070_bA;int[] a=(int[])read(c,"view");
        ok(a[0]==(delay==110?1:delay==130?2:4)&&a[1]==1&&a[2]==2&&c.func_75139_a(1).func_75211_c().func_190916_E()==12,"客户端页同步 "+Arrays.toString(a));
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-drill-"+delay+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA drill "+msg.getString()));
        m.field_71442_b.func_78756_a(c.field_75152_c,delay==110?74:delay==130?76:72);
    }
}
