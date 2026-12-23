package local.test;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.item.crafting.ShapedRecipe;
import net.minecraft.util.Hand;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.common.util.FakePlayer;
import com.mojang.authlib.GameProfile;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import static local.test.Checks.*;

final class FlightChecks {
    static final String ID="jurassicmfs", OFF="mtsofficialpack";
    static final String MTS="minecrafttransportsimulator.";
    static final String[] WOODS="oak spruce birch jungle acacia dark_oak".split(" ");
    static final String[] COLORS="white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black".split(" ");
    static final String[] METERS="attitude altimeter heading airspeed turncoord turnslip verticalspeed liftreserve tachometer fuelqty fuelflow".split(" ");
    static final int[] PROPS={1120,1130,1140,1121,1131,1141,9121,1122,1132,1142,9122,9132,9142};
    static Object get(String pack,String key)throws Exception{
        Object item=call(Class.forName(MTS+"packloading.PackParser"),"getItem",pack,key);
        ok(item!=null,"缺少 MTS 登记 "+pack+"."+key);
        ok(!stack("mts:"+pack+"."+key).func_190926_b(),"缺少 Forge 物品 "+pack+"."+key);
        return item;
    }
    static void recipe(ServerWorld w,String name,String id)throws Exception{
        ResourceLocation key=new ResourceLocation(ID,name);
        ShapedRecipe r=(ShapedRecipe)w.func_199532_z().func_215367_a(key).get();
        ok(r.func_77571_b().func_77973_b()==item(id)&&!r.func_77571_b().func_190926_b(),"旧配方产物 "+name+" "+id);
    }
    static Object slot(Object frame,int index)throws Exception{
        return ((List<?>)read(read(frame,"definition"),"parts")).get(index);
    }
    static void fits(Object host,int slot,Object part)throws Exception{
        ok((boolean)call(part,"isPartValidForPackDef",slot(host,slot),read(host,"subDefinition"),true),"无法安装部件 "+call(part,"getRegistrationName")+" 槽 "+slot);
    }
    static void run(ServerWorld w,PlayerEntity p){
        if(!net.minecraftforge.fml.ModList.get().isLoaded(ID)&&!System.getProperty("jurassic.scenario","").contains("mfsui"))return;
        test("MFS_FRAMES",()->{
            for(String wood:WOODS){
                String name="mc172_"+wood.replace("_","");
                get(OFF,name);recipe(w,name,"mts:"+OFF+"."+name);
            }
            get(OFF,"pzlp11_green");recipe(w,"pzlp11","mts:"+OFF+".pzlp11_green");
            for(String tool:new String[]{"flightinstrumentbase","pointershort","pointerlong"})recipe(w,tool,ID+":"+tool);
            Object light=get(OFF,"mc172_oak");
            ok(((List<?>)read(read(light,"definition"),"instruments")).size()==10,"MC-172 两排五列仪表位");
            Object box=get(ID,"plane_chest");
            recipe(w,"plane_chest","mts:"+ID+".plane_chest");fits(light,6,box);
            for(String gauge:METERS){
                get(OFF,"instrument_aircraft_"+gauge);
                recipe(w,gauge,"mts:"+OFF+".instrument_aircraft_"+gauge);
            }
        });
        test("MFS_SEATS",()->{
            Object light=get(OFF,"mc172_oak"),fighter=get(OFF,"pzlp11_green");
            for(String wood:WOODS)for(String color:COLORS){
                String key="seat_"+wood+"_"+color;
                Object seat=get(ID,key);recipe(w,key,"mts:"+ID+"."+key);
                fits(light,4,seat);fits(fighter,0,seat);
            }
        });
        test("MFS_POWER",()->{
            for(int num:new int[]{2805,3007,2907,3210}){
                String key="engine_"+num;Object engine=get(ID,key);
                recipe(w,key,"mts:"+ID+"."+key);
                Object cfg=read(read(engine,"definition"),"engine");
                ok((int)read(cfg,"maxRPM")==num/100*100&&Math.abs((float)read(cfg,"fuelConsumption")-num%100*.1)<.001,"转速与油耗 "+num);
                boolean small=num==2805||num==3007;
                fits(get(OFF,small?"mc172_oak":"pzlp11_green"),small?3:10,engine);
                for(int code:PROPS){
                    Object prop=get(ID,"propeller_"+code);
                    recipe(w,"propeller_"+code,"mts:"+ID+".propeller_"+code);
                    fits(engine,0,prop);
                    Object pc=read(read(prop,"definition"),"propeller");
                    ok((int)read(pc,"diameter")==70+5*(code/1000)&&(int)read(pc,"pitch")==58,"桨距和直径 "+code);
                }
            }
        });
        test("MFS_GEAR",()->{
            Object light=get(OFF,"mc172_oak"),fighter=get(OFF,"pzlp11_green");
            fits(light,0,get(OFF,"wheelsmall"));fits(light,1,get(OFF,"pontoon"));
            fits(fighter,1,get(ID,"skid"));fits(fighter,2,get(OFF,"wheelmedium"));fits(fighter,3,get(ID,"pontoon"));
            recipe(w,"wheelsmall","mts:"+OFF+".wheelsmall");recipe(w,"wheellarge","mts:"+OFF+".wheelmedium");
            recipe(w,"skid","mts:"+ID+".skid");recipe(w,"pontoon","mts:"+OFF+".pontoon");
            recipe(w,"pontoon_pzl","mts:"+ID+".pontoon");recipe(w,"pontoon_small","mts:"+OFF+".pontoon");
        });
    }
    static Object frame, power, rotor;
    static Object seat,pilot;
    static boolean keyScene(){return System.getProperty("jurassic.scenario","").contains("mfsuikey");}
    static final String SERVICE="jurassic.mfs.Service";
    static final String MARK="飞行试验-1234567";
    static boolean serviceScene(){return keyScene()&&!System.getProperty("jurassic.scenario","").endsWith("mfsuikey1");}
    static FakePlayer mechanic(ServerWorld world,boolean creative){
        return new FakePlayer(world,new GameProfile(UUID.randomUUID(),"Mechanic")){
            @Override public boolean func_184812_l_(){return creative;}
        };
    }
    static void label(Object plane,String value)throws Exception{
        int count=0;
        for(Map.Entry<?,?> entry:((Map<?,?>)read(plane,"text")).entrySet()){
            if(!"Callsign".equals(read(entry.getKey(),"fieldName")))continue;
            ok(value.equals(entry.getValue()),"机身两侧文字 "+value+" 实得 "+entry.getValue());
            count++;
        }
        ok(count==2,"两处机身文字 "+count);
    }
    static void service(ServerWorld w,boolean small,boolean creative,Object core)throws Exception{
        Class<?> svc=Class.forName(SERVICE);
        FakePlayer owner=mechanic(w,creative);
        Hand hand=creative?Hand.OFF_HAND:Hand.MAIN_HAND;
        label(frame,small?"MFS":"DietPepsi1997");
        ItemStack tag=stack("minecraft:name_tag").func_200302_a(new StringTextComponent(MARK+"89"));
        owner.func_184611_a(hand,tag);
        ok((boolean)call(svc,"operate",owner,frame,hand),"命名牌改名");
        ok(!tag.func_190926_b(),"旧版命名牌不消耗");
        label(frame,MARK);
        Object saved=call(frame,"save",call(core,"getNewNBTWrapper"));
        ok(MARK.equals(call(saved,"getString","textCallsign")),"呼号写入原机体存档");
        Object tank=read(frame,"fuelTank"),lock=read(frame,"lockedVar");
        owner.func_184611_a(hand,stack("minecraft:lava_bucket"));
        try{
            call(lock,"setTo",1d,false);
            ok(!(boolean)call(svc,"operate",owner,frame,hand),"机锁拒绝");
            ok(owner.func_184586_b(hand).func_77973_b()==item("minecraft:lava_bucket"),"失败不扣桶");
        }finally{call(lock,"setTo",0d,false);}
        double before=(double)call(tank,"getFluidLevel");
        ok((boolean)call(svc,"operate",owner,frame,hand),"支持的发动机加注整桶");
        ok((double)call(tank,"getFluidLevel")==before+1000d,"整桶加注量");
        ok(owner.func_184586_b(hand).func_77973_b()==item(creative?"minecraft:lava_bucket":"minecraft:bucket"),"创造保留或生存返空桶");
        System.out.println("JC_QA MFS_REFUEL "+(small?"MC172":"PZL")+" "+(creative?"创造":"生存")+" "+call(tank,"getFluidLevel"));
    }
    static void ray(ServerWorld w)throws Exception{
        Class<?> svc=Class.forName(SERVICE);
        FakePlayer a=mechanic(w,false),b=mechanic(w,false);
        Object pos=read(frame,"position");
        double x=(double)read(pos,"x"),y=(double)read(pos,"y"),z=(double)read(pos,"z");
        boolean found=false;
        for(double dy:new double[]{0,.25,.5,-.25,-.5,1}){
            a.func_70107_b(x,y+dy-a.func_70047_e(),z-3.25);
            if(call(svc,"target",a)==frame){found=true;break;}
        }
        ok(found,"3.5 格内最近真实机体命中");
        Hand hand=Hand.MAIN_HAND;
        a.func_184611_a(hand,stack("minecraft:lava_bucket"));
        ok(!(boolean)call(svc,"apply",a,UUID.randomUUID(),hand),"拒绝相邻其他机体的 UUID");
        Object pilotA=call(Class.forName("mcinterface1165.WrapperPlayer"),"getWrapperFor",a);
        call(frame,"bindKey",pilotA);
        b.func_184611_a(hand,stack("minecraft:lava_bucket"));
        ok(!(boolean)call(svc,"operate",b,frame,hand),"已绑定的机主以外不能更改");
        ok((boolean)call(svc,"apply",a,read(frame,"uniqueUUID"),hand),"机主瞄准机体成功加注");
        Object tank=read(frame,"fuelTank");
        double max=(int)call(tank,"getMaxLevel");
        call(tank,"fill","lava","minecraft",max-(double)call(tank,"getFluidLevel")-350d,true);
        a.func_184611_a(hand,stack("minecraft:lava_bucket"));
        ok(!(boolean)call(svc,"apply",a,read(frame,"uniqueUUID"),hand),"不足整桶拒绝");
        ok((double)call(tank,"getFluidLevel")==max-350d&&a.func_184614_ca().func_77973_b()==item("minecraft:lava_bucket"),"油量与桶不变");
        a.func_70107_b(x,y,z-20);
        ok(call(svc,"target",a)==null,"超出距离拒绝");
    }
    static BlockPos origin;
    static Object install(Object host,Object pilot,int i,String pack,String part)throws Exception{
        Object stack=call(get(pack,part),"getNewStack",new Object[]{null});
        Object installed=call(host,"addPartFromStack",stack,pilot,i,false,false);
        ok(installed!=null,"实际安装 "+part+" 槽 "+i);
        return installed;
    }
    static void clear()throws Exception{
        power=rotor=null;
        if(seat!=null&&read(seat,"rider")!=null)call(seat,"removeRider");
        seat=pilot=null;
        if(frame!=null){call(frame,"remove");frame=null;}
    }
    static void show(ServerWorld w,PlayerEntity p,boolean small,boolean floatplane)throws Exception{
        clear();
        Object world=call(Class.forName("mcinterface1165.WrapperWorld"),"getWrapperFor",w);
        pilot=call(Class.forName("mcinterface1165.WrapperPlayer"),"getWrapperFor",p);
        Object body=get(OFF,small?"mc172_oak":"pzlp11_green");
        Class<?> type=Class.forName(MTS+"entities.instances.EntityVehicleF_Physics");
        frame=type.getConstructors()[0].newInstance(world,pilot,body,null);
        call(read(frame,"position"),"set",origin.func_177958_n()+.5,207.25,origin.func_177952_p()+11.5);
        call(read(frame,"prevPosition"),"set",read(frame,"position"));
        Object angles=Class.forName(MTS+"baseclasses.Point3D").getConstructor(double.class,double.class,double.class).newInstance(0d,small?135d:215d,0d);
        call(read(frame,"orientation"),"setToAngles",angles);
        call(read(frame,"prevOrientation"),"set",read(frame,"orientation"));
        call(world,"spawnEntity",frame);call(frame,"addPartsPostAddition",pilot,null);
        if(small){
            install(frame,pilot,0,OFF,"wheelsmall");
            for(int i=1;i<=2;i++)install(frame,pilot,i,OFF,floatplane?"pontoon":"wheelsmall");
            seat=install(frame,pilot,4,ID,"seat_oak_red");install(frame,pilot,5,ID,"seat_birch_blue");
            Object box=install(frame,pilot,6,ID,"plane_chest");
            Object inv=read(box,"inventory");ok((int)call(inv,"getSize")==27,"飞行箱容量");
            Object spare=get(ID,"propeller_1120");
            call(inv,"setStack",call(spare,"getNewStack",new Object[]{null}),26);
            ok(call(call(inv,"getStack",26),"getItem")==spare,"第 27 格存入备件");
            for(int i=0;i<10;i++)call(frame,"addInstrument",get(OFF,"instrument_aircraft_"+METERS[i]),i);
            for(Object gauge:(List<?>)read(frame,"instruments"))ok(gauge!=null,"十个仪表全部安装");
        }else{
            ok(((List<?>)read(frame,"partsInSlots")).get(1)!=null,"自动安装尾橇");
            for(int i=2;i<=3;i++)install(frame,pilot,i,floatplane?ID:OFF,floatplane?"pontoon":"wheelmedium");
            seat=install(frame,pilot,0,ID,"seat_dark_oak_white");
        }
        Object engine=install(frame,pilot,small?3:10,ID,"engine_"+(small?(floatplane?2805:3007):floatplane?2907:3210));
        rotor=install(engine,pilot,0,ID,"propeller_"+(small?(floatplane?1121:1130):floatplane?9122:9142));
        ok(((List<?>)read(frame,"allParts")).size()>=(small?7:6),"完整装配");
        Object core=read(Class.forName(MTS+"mcinterface.InterfaceManager"),"coreInterface");
        Object save=call(frame,"save",call(core,"getNewNBTWrapper"));
        Object savedEngine=call(save,"getData",small?"part_3":"part_10");
        ok(savedEngine!=null&&call(savedEngine,"getData","part_0")!=null,"机体、引擎和桨叶嵌套存档");
        if(small){
            ok(call(save,"getString","instrument9_systemName").equals("instrument_aircraft_"+METERS[9]),"末位仪表存档");
            Object cargo=call(call(save,"getData","part_6"),"getData","inventory");
            List<?> stacks=(List<?>)call(cargo,"getStacks",27);
            ok(call(stacks.get(26),"getItem")==get(ID,"propeller_1120"),"飞行箱存档最后一格");
        }
        Object tank=read(frame,"fuelTank");
        if(serviceScene())test("MFS_SERVICE_"+(small?"MC":"PZL")+(floatplane?"_FLOAT":"_LAND"),()->service(w,small,floatplane,core));
        if((double)call(tank,"getFluidLevel")==0)
            ok((double)call(tank,"fill","lava","minecraft",1000d,true)>0,"加注原包熔岩燃料");
        call(read(frame,"parkingBrakeVar"),"setTo",1d,false);
        call(engine,"autoStartEngine");
        power=engine;
    }
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        if(time!=45&&power!=null)test("MFS_RPM_"+time,()->{
            double rpm=(double)read(power,"rpm"),spin=(double)read(rotor,"currentRPM");
            System.out.println("JC_QA MFS_RPM engine="+rpm+" rotor="+spin);
            ok((boolean)read(power,"running")&&rpm>0&&Math.abs(spin)>0,"启动发动机并带动螺旋桨");
        });
        if(serviceScene()&&time==90)test("MFS_TARGET",()->ray(w));
        if(time==45){
            origin=new BlockPos(p.func_226277_ct_(),204,p.func_226281_cx_());
            for(int x=-13;x<=13;x++)for(int z=-2;z<=24;z++)w.func_175656_a(origin.func_177982_a(x,0,z),block("minecraft:smooth_stone").func_176223_P());
            p.func_70634_a(origin.func_177958_n()+.5,205,origin.func_177952_p()+.5);
        }
        if(time==254){
            clear();p.func_70634_a(origin.func_177958_n()+.5,160,origin.func_177952_p()+.5);
            for(int x=-13;x<=13;x++)for(int z=-2;z<=24;z++)w.func_217377_a(origin.func_177982_a(x,0,z),false);
        }else show(w,p,time<140,time==90||time==204);
    }
    static void driving(Minecraft m,boolean driving)throws Exception{
        Object profile=call(Class.forName("jurassic.mfs.CockpitKeys"),"profile");
        ok(driving?"aircraft.".equals(profile):profile==null,"驾驶座上下文 "+profile);
        int tested=0;
        for(KeyBinding key:m.field_71474_y.field_74324_K){
            String name=key.func_151464_g();
            if(!Arrays.asList("key.journeymap.map_toggle_alt","key.journeymap.create_waypoint","key.advancements","key.durabilityshow.toggle").contains(name))continue;
            int code=key.getKey().func_197937_c();
            if(!Arrays.asList(74,66,76,72).contains(code))continue;
            ok(key.getKeyConflictContext().isActive()!=driving,"上下机切换 "+name);
            if(driving){
                KeyBinding.func_197981_a(key.getKey());
                ok(!key.func_151468_f(),"飞行键不能触发 "+name);
                InputMappings.Input prior=key.getKey();
                try{
                    key.func_197979_b(InputMappings.func_197955_a("key.keyboard.f12"));
                    ok(key.getKeyConflictContext().isActive(),"改为不冲突的键后立即恢复 "+name);
                }finally{key.func_197979_b(prior);}
            }
            tested++;
        }
        ok(tested>=3,"至少覆盖三个实际重叠按键 "+tested);
        System.out.println("JC_QA MFS_BINDINGS "+profile+" "+tested);
    }
    static void inspect(Minecraft m,int time)throws Exception{
        m.field_71474_y.field_74319_N=true;
        if(keyScene()&&(time==115||time==170)){
            m.field_71474_y.field_74319_N=false;
            m.func_71401_C().execute(()->test("MFS_SEAT_"+time,()->ok((boolean)call(seat,"setRider",pilot,true),"登上实际驾驶座")));
        }
        if(keyScene()&&(time==82||time==133||time==192||time==243)){
            m.field_71474_y.field_74319_N=false;
            test("MFS_KEYS_"+time,()->driving(m,time==133||time==192));
        }
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-mfs-"+time+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA MFS shot "+msg.getString()));
        if(time==243)m.field_71474_y.field_74319_N=false;
        if(time==82||time==133||time==192||time==243){
            Object world=call(Class.forName("mcinterface1165.WrapperWorld"),"getWrapperFor",m.field_71441_e);
            Collection<?> vehicles=(Collection<?>)call(world,"getEntitiesOfType",Class.forName(MTS+"entities.instances.EntityVehicleF_Physics"));
            String name=time<140?"mc172":"pzlp11";
            for(Object entity:vehicles)if(read(read(entity,"definition"),"systemName").equals(name)){
                ok(((List<?>)read(entity,"allParts")).size()>=(time<140?8:6),"客户端装配同步 "+name);
                if(serviceScene())label(entity,MARK);
                return;
            }
            throw new AssertionError("客户端未接收 "+name);
        }
    }
}
