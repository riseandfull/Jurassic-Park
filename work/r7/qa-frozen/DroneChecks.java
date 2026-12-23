package local.test;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.*;
import net.minecraft.entity.item.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.*;
import net.minecraft.world.server.ServerWorld;
import static local.test.Checks.*;

final class DroneChecks{
    static final String S="drones:";
    static Entity vehicle;static BlockPos table;
    static void run(ServerWorld w,PlayerEntity p){
        test("DRONE_110",()->legacy(w,p));
        test("DRONE_MODULES",()->modules(w,p));
    }
    static void legacy(ServerWorld w,PlayerEntity p)throws Exception{
        Entity e=make(S+"drone",w);CompoundNBT data=new CompoundNBT(),old=new CompoundNBT(),mods=new CompoundNBT(),inv=new CompoundNBT(),disabled=new CompoundNBT();
        old.func_74768_a("Chip",4);old.func_74768_a("Core",2);old.func_74768_a("Casing",3);old.func_74768_a("Engine",1);
        old.func_74778_a("Name","巡护员");old.func_74780_a("EngineLevel",.65);old.func_74780_a("Battery",1085);old.func_74780_a("Damage",37);
        old.func_74768_a("Controller Frequency",411);
        int[] ids={7,10,15,19,20,33,41,45};
        mods.func_74768_a("Count",8);for(int i=0;i<8;i++)mods.func_74768_a(""+i,ids[i]);
        CompoundNBT aux=new CompoundNBT();aux.func_74768_a("Collected XP",143);mods.func_218657_a("MNBT",aux);
        disabled.func_74768_a("Count",1);disabled.func_74768_a("0",15);
        CompoundNBT wool=new CompoundNBT();wool.func_74778_a("id","minecraft:wool");wool.func_74774_a("Count",(byte)7);wool.func_74777_a("Damage",(short)14);
        inv.func_218657_a("IS 26",wool);old.func_218657_a("Inv",inv);
        old.func_218657_a("Modules",mods);old.func_218657_a("Disabled Modules",disabled);
        CompoundNBT a=new CompoundNBT(),palette=new CompoundNBT(),col=new CompoundNBT();a.func_74768_a("Model ID",1);
        col.func_74772_a("Arm",0xff44bbccL);palette.func_218657_a("Palette",col);a.func_218657_a("Palette",palette);old.func_218657_a("Appearance",a);
        data.func_218657_a("Drone Info",old);call(e,"func_70037_a",data);
        Object frame=read(e,"frame");
        ok((int)read(frame,"power")==65&&(int)read(e,"battery")==1085&&(float)read(e,"hp")==37f&&"巡护员".equals(e.func_200201_e().getString()),"混合旧机体");
        ok((boolean)call(e,"has","player")&&(boolean)call(e,"has","path")&&(boolean)call(e,"has","xp")&&!(boolean)call(e,"has","ore")&&(boolean)call(e,"has","mine4"),"旧模块及独立开关 "+read(e,"installed"));
        IInventory bag=(IInventory)read(e,"slots");
        ok(bag.func_70301_a(35).func_77973_b()==item("minecraft:red_wool")&&bag.func_70301_a(35).func_190916_E()==7,"旧元数据物品 "+bag.func_70301_a(35));
        ok((int)read(frame,"storedXp")==143&&(int)read(frame,"frequency")==411&&((int[])read(frame,"colors"))[2]==0x44bbcc,"经验与分区涂装");
        CompoundNBT saved=new CompoundNBT();call(e,"func_213281_b",saved);
        Entity next=make(S+"drone",w);call(next,"func_70037_a",saved);
        ok((int)read(read(next,"frame"),"model")==1&&((int[])read(read(next,"frame"),"colors"))[2]==0x44bbcc&&saved.func_74762_e("xp")==143&&saved.func_74762_e("disabled")==4,"旧机二次存取");
        int count=0;
        for(int ch=1;ch<=4;ch++)for(int co=1;co<=4;co++)for(int ca=1;ca<=4;ca++)for(int en=1;en<=4;en++){
            ItemStack aircraft=(ItemStack)call(frame.getClass(),"make",ch,co,ca,en);
            call(next,"func_70037_a",aircraft.func_77978_p().func_74775_l("machine"));
            Object f=read(next,"frame");
            ok((int)read(next,"level")==ch&&(int)read(f,"engine")==en&&(int)read(f,"casing")==ca&&(int)read(f,"core")==co,"装配属性 "+count);
            count++;
        }
        System.out.println("JC_QA DRONE_MIX OK variants="+count);
    }
    static void modules(ServerWorld w,PlayerEntity p)throws Exception{
        Entity d=make(S+"drone",w);write(d,"owner",p.func_110124_au());
        BlockPos q=p.func_233580_cy_().func_177982_a(-2,27,3);d.func_70107_b(q.func_177958_n()+.5,q.func_177956_o()+1.2,q.func_177952_p()+.5);
        Object f=read(d,"frame"),sys=read(d,"systems");call(f,"parts",4,3,2,1);
        IInventory bag=(IInventory)read(d,"slots");
        String[] names={"transport","both_collect","both_scan","movement","camera","mine4","power","defense"};
        for(int i=0;i<8;i++)bag.func_70299_a(i,stack(S+names[i]));call(d,"modules");
        for(String n:"inventory collect xp ore scan2 control path follow camera solar heat deflame deexplosion deflect player animals".split(" "))ok((boolean)call(d,"has",n),"组合模块 "+n);
        w.func_175656_a(q,Blocks.field_150482_ag.func_176223_P());
        BlockPos locked=q.func_177982_a(1,0,0);w.func_175656_a(locked,Blocks.field_150486_ae.func_176223_P());
        call(sys,"mark",p,q,false);call(sys,"mark",p,locked,true);call(sys,"seek",w,p);
        ok(q.equals(read(d,"target"))&&(int)read(d,"mode")==3,"选择矿区起始格");call(sys,"extract",w,p);
        ok(w.func_175623_d(q)&&w.func_175625_s(locked)!=null,"矿区保护");call(sys,"seek",w,p);
        ok(!(boolean)read(f,"area"),"扫描结束");
        ItemEntity drop=new ItemEntity(w,d.func_226277_ct_(),d.func_226278_cu_(),d.func_226281_cx_(),new ItemStack(Items.field_151042_j,3));
        ExperienceOrbEntity orb=new ExperienceOrbEntity(w,d.func_226277_ct_(),d.func_226278_cu_(),d.func_226281_cx_(),12);
        w.func_217376_c(drop);w.func_217376_c(orb);call(d,"gather",w,p);
        ok((int)read(f,"storedXp")==12&&!drop.func_70089_S()&&!orb.func_70089_S(),"物品与经验收集");
        write(d,"battery",200);bag.func_70299_a(8,stack("minecraft:gold_ingot"));call(sys,"charge",w);
        ok((int)read(d,"battery")>=400&&bag.func_70301_a(8).func_190926_b(),"能源自动补给");
        bag.func_70299_a(7,stack(S+"return"));call(d,"modules");write(d,"base",q.func_177982_a(8,0,0));write(d,"battery",6);call(sys,"charge",w);
        ok((int)read(d,"mode")==4,"低电返航");
        List<BlockPos> path=(List<BlockPos>)read(d,"path");path.add(q);path.add(locked);write(f,"loop",true);write(d,"cursor",1);call(d,"next");
        ok((int)read(d,"cursor")==0&&q.equals(read(d,"target")),"循环航点");
        w.func_217377_a(locked,false);
    }
    // 全部发生在隔离测试世界，爆炸只向 Forge 总线提交 Start 事件，不破坏地形。
    static Entity equipped(ServerWorld w,PlayerEntity p,BlockPos q,String... modules)throws Exception{
        Entity d=make(S+"drone",w);
        write(d,"owner",p.func_110124_au());call(read(d,"frame"),"parts",4,2,2,1);
        write(d,"base",q.func_177982_a(21,0,0));d.func_70107_b(q.func_177958_n()+.5,q.func_177956_o()+1.25,q.func_177952_p()+.5);
        IInventory slots=(IInventory)read(d,"slots");
        for(int i=0;i<modules.length;i++)slots.func_70299_a(i,stack(S+modules[i]));
        call(d,"modules");return d;
    }
    static boolean explosion(ServerWorld w,Entity d,double dx){
        net.minecraft.world.Explosion ex=new net.minecraft.world.Explosion(w,null,d.func_226277_ct_()+dx,d.func_226278_cu_(),d.func_226281_cx_(),3f,false,net.minecraft.world.Explosion.Mode.NONE);
        return net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.world.ExplosionEvent.Start(w,ex));
    }
    static void field(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos q=p.func_233580_cy_().func_177982_a(4,33,1);
        Entity d=equipped(w,p,q,"defense","save2"),other=equipped(w,p,q.func_177982_a(1,0,0),"deexplosion");
        Class<?> tools=Class.forName("jurassic.local.DronesField");
        net.minecraft.entity.projectile.ArrowEntity arrow=new net.minecraft.entity.projectile.ArrowEntity(w,d.func_226277_ct_(),d.func_226278_cu_()+1,d.func_226281_cx_());
        try{
            ok(w.func_217376_c(d),"首机");
            int initial=(int)read(d,"battery");
            ok(!explosion(w,d,11)&&(int)read(d,"battery")==initial,"超范围不拦截");
            write(read(d,"frame"),"off",1);call(d,"modules");ok(!explosion(w,d,0),"停用防护");
            write(read(d,"frame"),"off",0);call(d,"modules");write(d,"battery",15);
            ok(!explosion(w,d,0)&&(int)read(d,"battery")==15,"低电不拦截");
            write(d,"battery",initial);ok(w.func_217376_c(other),"第二机");
            ok(explosion(w,d,0)&&(int)read(d,"battery")==initial-16&&(int)read(other,"battery")==initial,"防爆只能扣最近一架的电");
            for(int i=0;i<9;i++){
                BlockPos at=q.func_177982_a(i%3-1,0,i/3-1);w.func_175656_a(at,Blocks.field_150424_aL.func_176223_P());
                w.func_175656_a(at.func_177984_a(),Blocks.field_150480_ab.func_176223_P());
            }
            call(tools,"protect",d,w,p,true);
            int left=0;
            for(int i=0;i<9;i++)if(w.func_180495_p(q.func_177982_a(i%3-1,1,i/3-1)).func_177230_c()==Blocks.field_150480_ab)left++;
            ok(left==1&&(int)read(d,"battery")==initial-48,"二级核心每秒扑灭八处 "+left+" 电量 "+read(d,"battery"));
            arrow.func_213293_j(0,-.2,0);ok(w.func_217376_c(arrow),"生成来箭");call(tools,"protect",d,w,p,false);
            ok(arrow.func_213322_ci().field_72448_b>0&&(int)read(d,"battery")==initial-52,"偏转来箭");
            arrow.func_212361_a(p);arrow.func_213293_j(0,-.2,0);call(tools,"protect",d,w,p,false);
            ok(arrow.func_213322_ci().field_72448_b<0&&(int)read(d,"battery")==initial-52,"机主自射不偏转");
        }finally{
            arrow.func_70106_y();d.func_70106_y();other.func_70106_y();
            for(int i=0;i<9;i++){
                BlockPos at=q.func_177982_a(i%3-1,0,i/3-1);w.func_217377_a(at.func_177984_a(),false);w.func_217377_a(at,false);
            }
        }
    }
    static void freight(ServerWorld w,PlayerEntity p)throws Exception{
        BlockPos q=p.func_233580_cy_().func_177982_a(-3,31,-4);
        Entity d=equipped(w,p,q,"transport","both_collect","deposit","mine1");
        IInventory bag=(IInventory)read(d,"slots"),ender=p.func_71005_bN();
        ItemStack[] before=new ItemStack[ender.func_70302_i_()];
        for(int i=0;i<before.length;i++)before[i]=ender.func_70301_a(i).func_77946_l();
        double x=d.func_226277_ct_(),y=d.func_226278_cu_(),z=d.func_226281_cx_();
        ItemEntity e=new ItemEntity(w,x+6,y,z,new ItemStack(Items.field_151045_i,3));
        ExperienceOrbEntity orb=new ExperienceOrbEntity(w,x-6,y,z,8);
        try{
            w.func_217377_a(q,false);
            ok(w.func_217376_c(e)&&w.func_217376_c(orb),"吸附对象");
            e.func_213293_j(0,0,0);orb.func_213293_j(0,0,0);call(d,"gather",w,p);
            ok(e.func_70089_S()&&orb.func_70089_S()&&e.func_213322_ci().field_72450_a<-.10&&orb.func_213322_ci().field_72450_a>.10,"四级芯片六格吸附");
            e.func_70107_b(x,y,z);orb.func_70107_b(x,y,z);orb.field_70532_c=3;e.func_174867_a(3);call(d,"gather",w,p);
            ok(e.func_70089_S()&&orb.func_70089_S(),"拾取冷却");
            e.func_174867_a(0);e.func_200217_b(UUID.randomUUID());orb.field_70532_c=0;call(d,"gather",w,p);
            ok(e.func_70089_S()&&!orb.func_70089_S()&&(int)read(read(d,"frame"),"storedXp")==8,"他人物品归属");
            e.func_200217_b(p.func_110124_au());call(d,"gather",w,p);
            ok(!e.func_70089_S()&&bag.func_70301_a(9).func_190916_E()==3,"收回机主物品");
            w.func_175656_a(q,Blocks.field_150486_ae.func_176223_P());IInventory chest=(IInventory)w.func_175625_s(q);
            for(int i=0;i<chest.func_70302_i_();i++)chest.func_70299_a(i,new ItemStack(Items.field_151045_i,i==0?62:64));
            call(d,"gather",w,p);call(d,"gather",w,p);
            ok(chest.func_70301_a(0).func_190916_E()==64&&bag.func_70301_a(9).func_190916_E()==1,"未回基地，悬停只卸两件");
            chest.func_174888_l();w.func_217377_a(q,false);ender.func_174888_l();
            w.func_175656_a(q,Blocks.field_150477_bB.func_176223_P());call(d,"gather",w,p);
            ok(ender.func_70301_a(0).func_77973_b()==Items.field_151045_i&&ender.func_70301_a(0).func_190916_E()==1&&bag.func_70301_a(9).func_190926_b(),"机主末影箱");
            w.func_217377_a(q,false);w.func_175656_a(q,Blocks.field_150482_ag.func_176223_P());
            write(d,"target",q);call(d,"mine",w,p);ok(w.func_180495_p(q).func_177230_c()==Blocks.field_150482_ag,"单格采矿等级限制");
            w.func_175656_a(q,Blocks.field_150424_aL.func_176223_P());
            ok(!(boolean)call(read(d,"systems"),"mineable",w,q),"一级不可采地狱岩");
            bag.func_70299_a(3,stack(S+"mine2"));call(d,"modules");ok((boolean)call(read(d,"systems"),"mineable",w,q),"二级可采地狱岩");
        }finally{
            for(int i=0;i<before.length;i++)ender.func_70299_a(i,before[i]);
            e.func_70106_y();orb.func_70106_y();d.func_70106_y();
            if(w.func_175625_s(q) instanceof IInventory)((IInventory)w.func_175625_s(q)).func_174888_l();
            w.func_217377_a(q,false);
        }
    }
    static final Map<BlockPos,BlockState> surveyBlocks=new LinkedHashMap<>();
    static void survey(ServerWorld w,PlayerEntity p)throws Exception{
        Container c=p.field_71070_bA;
        String[] ores={"coal_ore","iron_ore","gold_ore","diamond_ore","nether_quartz_ore","emerald_ore","lapis_ore","redstone_ore","nether_gold_ore"};
        BlockPos origin=vehicle.func_233580_cy_();
        for(int i=0;i<ores.length;i++){
            BlockPos q=origin.func_177982_a(3+i%3,3+i/3,2);
            surveyBlocks.put(q,w.func_180495_p(q));
            w.func_180501_a(q,block("minecraft:"+ores[i]).func_176223_P(),2);
        }
        ok(!c.func_75140_a(p,106),"跨页不可点统计");
        ok(c.func_75140_a(p,14)&&c.func_75140_a(p,11),"切换飞行");
        int[] view=(int[])read(c,"view");
        ok(view[75]>=9&&view[91]>=2,"九种矿物与分页 "+view[75]+"/"+view[91]);
        ok(c.func_75140_a(p,50)&&view[16]==1&&view[75]<9,"缩小半径立即清理旧值");
        ok(c.func_75140_a(p,49)&&view[16]==12&&view[75]>=9,"恢复最大半径");
        ok(!c.func_75140_a(p,108),"总览不可翻明细页");
    }
    static void ui(ServerWorld w,PlayerEntity p,int tick)throws Exception{
        Class<?> menus=Class.forName("jurassic.local.DronesMenu");
        if(tick==55){
            ((ServerPlayerEntity)p).func_71033_a(net.minecraft.world.GameType.SURVIVAL);
            ok(!p.func_184812_l_(),"生存模式");
            // 保留生存模式的实际材料扣除，防止同场图腾召唤的 Baykok 在界面检查中射杀玩家。
            p.field_71075_bZ.field_75102_a=true;
            test("DRONE_FIELD",()->field(w,p));
            test("DRONE_FREIGHT",()->freight(w,p));
            test("AMBIENCE_DISABLED",()->{
                Entity hostile=make("minecraft:skeleton",w);
                ((net.minecraft.entity.MobEntity)hostile).func_70624_b(p);
                Class<?> handler=Class.forName("vazkii.ambience.Util.Handlers.EventHandlers");call(handler,"playInstant");
                ok(read(Class.forName("vazkii.ambience.Ambience"),"thread")==null,"原包关闭音乐");
            });
            for(int i=0;i<36;i++){
                ItemStack prior=p.field_71071_by.func_70301_a(i);
                if(!prior.func_190926_b()&&prior.func_77973_b().getRegistryName().func_110624_b().equals("drones"))p.field_71071_by.func_70304_b(i);
            }
            table=p.func_233580_cy_().func_177982_a(4,1,-1);w.func_175656_a(table,block(S+"crafter").func_176223_P());
            call(menus,"table",p,table);Container c=p.field_71070_bA;
            ok(((List<?>)read(c,"recipes")).size()>=60,"零件目录");
            int[] parts={4,2,3,1};String[] keys={"chip","core","case","engine"};
            for(int i=0;i<4;i++){c.func_75140_a(p,i*4+parts[i]-1);p.field_71071_by.func_70299_a(21+i,new ItemStack(item(S+keys[i]+parts[i]),new int[]{1,1,3,3}[i]));}
            c.func_75140_a(p,16);ok(p.field_71071_by.func_70301_a(21).func_77973_b()==item(S+"chip4")&&p.field_71071_by.func_70301_a(21).func_190916_E()==1,"缺料不扣");
            p.field_71071_by.func_70301_a(24).func_190917_f(1);c.func_75140_a(p,16);
            ItemStack packed=ItemStack.field_190927_a;
            for(int i=0;i<36;i++)if(p.field_71071_by.func_70301_a(i).func_77973_b()==item(S+"drone4"))packed=p.field_71071_by.func_70304_b(i);
            for(int i=21;i<=24;i++)ok(p.field_71071_by.func_70301_a(i).func_190926_b(),"成功后准确扣料 "+i);
            ok(!packed.func_190926_b()&&packed.func_77978_p().func_74775_l("machine").func_74762_e("casing")==3,"混合装配产物");
            vehicle=make(S+"drone",w);call(vehicle,"func_70037_a",packed.func_77978_p().func_74775_l("machine"));
            write(vehicle,"owner",p.func_110124_au());write(vehicle,"base",table.func_177984_a());
            vehicle.func_70107_b(table.func_177958_n()+.5,table.func_177956_o()+1.2,table.func_177952_p()+.5);w.func_217376_c(vehicle);
        }
        if(tick==127){
            call(menus,"show",p,vehicle,1);Container c=p.field_71070_bA;
            String[] names={"transport","both_collect","mine4","camera","movement","return","both_scan","save4"};
            for(int i=0;i<8;i++){
                p.field_71071_by.func_70299_a(20,stack(S+names[i]));ok(!c.func_82846_b(p,54+11).func_190926_b(),"安装模块 "+i);
            }
            Object f=read(vehicle,"frame");write(f,"storedXp",126);
            c.func_75140_a(p,38);ok((int)read(f,"storedXp")==0&&!c.func_75140_a(p,38),"经验一次性提取");
            p.field_71071_by.func_70299_a(20,stack("minecraft:stone"));c.func_82846_b(p,65);
            c.func_75140_a(p,0);ok(!c.func_75139_a(9).func_75214_a(stack("minecraft:dirt"))&&c.func_75139_a(9).func_75216_d(),"停仓保留货物");
            c.func_75140_a(p,0);c.func_75140_a(p,9);c.func_75140_a(p,31);c.func_75140_a(p,43);c.func_75140_a(p,43);c.func_75140_a(p,41);
            c.func_75140_a(p,89);c.func_75140_a(p,98);ok((int)read(f,"pitch")==50&&(int)read(f,"power")==70,"视角油门");
        }
        if(tick==187){
            call(menus,"show",p,vehicle,2);Container c=p.field_71070_bA;
            c.func_75140_a(p,9);c.func_75140_a(p,13);c.func_75140_a(p,1);c.func_75140_a(p,33);c.func_75140_a(p,19);
            c.func_75140_a(p,10);c.func_75140_a(p,20);int[] colors=(int[])read(read(vehicle,"frame"),"colors");
            ok((colors[1]&0xff0000)==0&&(colors[4]&0xffffff)==(-4963827&0xffffff),"独立喷漆和预设");
            ok(!c.func_75140_a(p,-1)&&!c.func_75140_a(p,126),"非法操作拒绝");
        }
        if(tick==230){
            ItemStack radio=stack(S+"drone_flyer");radio.func_196082_o().func_186854_a("drone",vehicle.func_110124_au());
            p.field_71071_by.func_70299_a(p.field_71071_by.field_70461_c,radio);call(menus,"show",p,vehicle,3);
            Container c=p.field_71070_bA;ok(!c.func_75140_a(p,38)&&!c.func_75140_a(p,100)&&!c.func_75140_a(p,0),"遥控边界");
            test("DRONE_SURVEY",()->survey(w,p));
        }
        if(tick==313){
            for(Map.Entry<BlockPos,BlockState> entry:surveyBlocks.entrySet())w.func_180501_a(entry.getKey(),entry.getValue(),2);
            surveyBlocks.clear();
        }
    }
    static void inspect(Minecraft m,int delay)throws Exception{
        ok(m.field_71462_r!=null&&m.field_71462_r.getClass().getName().endsWith("DronesScreen"),"无人机界面 "+m.field_71462_r);
        Container c=m.field_71439_g.field_71070_bA;int[] a=(int[])read(c,"view");int k=(int)read(c,"kind");
        ok(k==(delay<127?0:delay<187?1:delay<230?2:3)&&a[1]==4&&a[2]==2&&a[3]==3&&a[4]==1,"机体同步 "+k+" "+Arrays.toString(a));
        if(k==0)ok(a[0]==(delay==93?0:1),"配方切换");
        if(k==1)ok(a[8]==70&&a[22]==2&&a[14]==50,"飞行参数同步");
        if(k==2)ok(a[10]==1,"机型同步");
        if(k==3)ok(a[7]==2,"遥控同步");
        if(delay>=280){
            int id=(int)call(c,"number",92);
            String name=(String)call(Class.forName("jurassic.local.DronesSurvey"),"name",id);
            ok(a[89]==1&&a[90]==(delay==280?0:1)&&a[91]>=2&&id<0&&(int)call(c,"number",94)>0&&!name.isEmpty(),"明细页同步 "+delay+" "+Arrays.toString(a));
            System.out.println("JC_QA DRONE_LIST "+delay+" "+(a[90]+1)+"/"+a[91]+" "+name);
        }
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-drones-"+delay+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA drones "+msg.getString()));
        if(delay==93)m.field_71442_b.func_78756_a(c.field_75152_c,19);
        if(delay==150)m.field_71442_b.func_78756_a(c.field_75152_c,10);
        if(delay==258)m.field_71442_b.func_78756_a(c.field_75152_c,106);
        if(delay==280)m.field_71442_b.func_78756_a(c.field_75152_c,108);
    }
}
