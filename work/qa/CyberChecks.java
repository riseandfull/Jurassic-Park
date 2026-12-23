package local.test;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.GameType;
import net.minecraft.world.server.ServerWorld;
import static local.test.Checks.*;

final class CyberChecks{
    static final String M="cyberware:";
    static Class<?> cls(String name)throws Exception{return Class.forName("jurassic.local.Cyberware"+name);}
    static Object api(PlayerEntity p)throws Exception{return call(Class.forName("flaxbeard.cyberware.api.CyberwareAPI"),"getCapability",p);}
    static CompoundNBT state(PlayerEntity p)throws Exception{return (CompoundNBT)call(cls(""),"data",p,true);}
    static void run(ServerWorld w,PlayerEntity p){
        test("CYBER_POWER",()->{
            Object cap=api(p);CompoundNBT saved=(CompoundNBT)call(cap,"serializeNBT");
            BlockPos prev=p.func_233580_cy_().func_177977_b();
            Map<Object,CompoundNBT> neighbors=new IdentityHashMap<>();
            for(LivingEntity e:w.func_217357_a(LivingEntity.class,new AxisAlignedBB(prev).func_72321_a(0,1.5,0))) {
                Object other=call(Class.forName("flaxbeard.cyberware.api.CyberwareAPI"),"getCapability",e);
                if(other!=null&&e!=p){neighbors.put(other,(CompoundNBT)call(other,"serializeNBT"));call(other,"resetWare");}
                if(other!=null)System.out.println("JC_QA CYBER_BEFORE "+e.getClass().getSimpleName()+" "+call(other,"getStoredPower")+"/"+call(other,"getCapacity")+" pos="+prev);
            }
            BlockPos feet=prev;BlockState old=w.func_180495_p(feet);
            ItemStack held=p.func_184614_ca();
            try{
                call(cap,"resetWare");CompoundNBT d=state(p);
                w.func_175656_a(feet,block(M+"charger").func_176223_P());Object charge=w.func_175625_s(feet);
                net.minecraftforge.energy.IEnergyStorage fe=(net.minecraftforge.energy.IEnergyStorage)read(charge,"power");ok(fe.receiveEnergy(4,false)==4&&fe.getEnergyStored()==4,"空台充入 4 FE");
                call(cap,"usePower",stack(M+"hud"),33);call(charge,"func_73660_a");
                ok(fe.getEnergyStored()==3&&(int)call(cap,"getStoredPower")==187,"充电台自动补电 fe="+fe.getEnergyStored()+" p="+call(cap,"getStoredPower")+" entities="+w.func_217357_a(PlayerEntity.class,new AxisAlignedBB(feet).func_72321_a(0,1.5,0)).size());
                call(charge,"func_73660_a");call(charge,"func_73660_a");
                ok(fe.getEnergyStored()==2&&(int)call(cap,"getStoredPower")==200,"充满停止");
                // 同台放入第二名用电者，检查一次分别扣一单位，满电后不再扣能。
                Entity partner=make(M+"cyberzombie",w);
                partner.func_70107_b(p.func_226277_ct_(),p.func_226278_cu_(),p.func_226281_cx_());
                ok(w.func_217376_c(partner),"义体同台用户");
                try{
                    Object second=call(Class.forName("flaxbeard.cyberware.api.CyberwareAPI"),"getCapability",partner);
                    call(second,"resetWare");call(second,"usePower",stack(M+"hud"),14);
                    call(cap,"usePower",stack(M+"hud"),19);
                    call(charge,"func_73660_a");
                    ok(fe.getEnergyStored()==0&&(int)call(cap,"getStoredPower")==200&&(int)call(second,"getStoredPower")==200,"多人充电耗能和电量");
                    System.out.println("JC_QA CYBER_DUAL OK");
                }finally{partner.func_70106_y();}
                float base=p.func_110138_aP();
                for(int level:new int[]{1,5,5,2,0}){
                    call(cls("Anatomy"),"set",d,"bone_lacing",stack(M+"bone_lacing"),level);
                    call(cls("Life"),"attributes",p,d);
                    ok(p.func_110138_aP()==base+level*4,"强化等级 "+level+" 实测 "+p.func_110138_aP());
                }
                p.func_184611_a(Hand.MAIN_HAND,ItemStack.field_190927_a);
                String arm=p.func_184591_cq()==HandSide.RIGHT?"right_arm":"left_arm";
                call(cls("Anatomy"),"set",d,"mining",stack(M+"mining"),1);
                ok(!(boolean)call(cls(""),"miningHand",p,d),"无机械臂不能采矿");
                call(cls("Anatomy"),"set",d,arm,stack(M+arm),1);
                for(String name:new String[]{"iron_ore","diamond_ore","obsidian"}){
                    BlockState target=block("minecraft:"+name).func_176223_P();
                    net.minecraftforge.event.entity.player.PlayerEvent.HarvestCheck check=new net.minecraftforge.event.entity.player.PlayerEvent.HarvestCheck(p,target,false);
                    net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(check);ok(check.canHarvest()==name.equals("iron_ore"),"采收等级 "+name+" "+check.canHarvest());
                }
                call(cls("Anatomy"),"set",d,"bone_flex",stack(M+"bone_flex"),1);
                net.minecraftforge.event.entity.living.LivingHurtEvent fall=new net.minecraftforge.event.entity.living.LivingHurtEvent(p,DamageSource.field_76379_h,12F);
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(fall);ok(Math.abs(fall.getAmount()-4F)<.01,"跌伤 "+fall.getAmount());
            }finally{
                for(Map.Entry<Object,CompoundNBT> a:neighbors.entrySet())call(a.getKey(),"deserializeNBT",a.getValue());
                w.func_175656_a(feet,old);p.func_184611_a(Hand.MAIN_HAND,held);call(cap,"deserializeNBT",saved);call(cls(""),"sync",p,state(p));
            }
        });
        test("CYBER_API",()->{
            Object bridge=api(p);ok(bridge!=null,"能力挂接");
            CompoundNBT save=(CompoundNBT)call(bridge,"serializeNBT");
            try{
                java.io.File fixture=new java.io.File("QA-Cyber110.dat");
                if(fixture.isFile()){
                    CompoundNBT tag=net.minecraft.nbt.CompressedStreamTools.func_244263_a(fixture);
                    call(bridge,"deserializeNBT",tag);
                    ok(state(p).func_74767_n("from110")&&(int)call(cls("Anatomy"),"lost",state(p))==0&&(int)call(bridge,"getEssence")==100,"原生部位旧数据");
                    CompoundNBT device=new CompoundNBT();device.func_74778_a("id","cyberware:lowerOrgansUpgrades");device.func_74777_a("Damage",(short)2);device.func_74774_a("Count",(byte)3);
                    tag.func_150295_c("cyberware",9).func_202169_e(4).set(1,device);
                    call(bridge,"deserializeNBT",tag);ok((int)call(bridge,"getCyberwareRank",stack(M+"battery"))==3,"旧元数据电池");
                    System.out.println("JC_QA CYBER_110 OK");
                }
                call(bridge,"resetWare");CompoundNBT d=state(p);
                int count=0;
                for(Object slot:Class.forName("flaxbeard.cyberware.api.ICyberware$EnumSlot").getEnumConstants()){
                    ok((boolean)call(bridge,"hasEssential",slot),"原生部位 "+slot);
                    for(ItemStack s:(ItemStack[])call(bridge,"getInstalledCyberware",slot))if(!s.func_190926_b())count++;
                }
                ok(count==12,"原生部位数 "+count);
                for(String k:new String[]{"cybereyes","hud","targeting","left_arm","claws","left_leg","jump","bone_lacing","battery","hyperoxygenation","reflexes"}){
                    ItemStack part=stack(M+k);
                    int n=(int)call(cls("Anatomy"),"maximum",k);
                    call(cls("Anatomy"),"set",d,k,part,n);
                    ok((int)call(bridge,"getCyberwareRank",part)==n,"等级 "+k);
                }
                ok((int)call(bridge,"getCapacity")==12200,"四块电池");
                ok(!(boolean)call(cls("Anatomy"),"canRemove",d,"hud")&&!(boolean)call(cls("Anatomy"),"canRemove",d,"left_leg")&&!(boolean)call(cls("Anatomy"),"canRemove",d,"left_arm"),"级联依赖");
                ok(!(call(cls("Anatomy"),"reason",d,stack(M+"mining"))).equals("")&&!call(cls("Anatomy"),"reason",d,stack(M+"bone_flex")).equals(""),"互斥");
                call(bridge,"addPower",900,stack(M+"battery"));int before=(int)call(bridge,"getStoredPower");
                ok((boolean)call(bridge,"usePower",stack(M+"hud"),100)&&(int)call(bridge,"getStoredPower")==before-100,"耗电");
                ok(!(boolean)call(bridge,"usePower",stack(M+"hud"),55555)&&((List<?>)call(bridge,"getPowerOutages")).size()==1,"停电记录");
                CompoundNBT copy=(CompoundNBT)call(bridge,"serializeNBT");call(bridge,"resetWare");call(bridge,"deserializeNBT",copy);
                ok((int)call(bridge,"getCyberwareRank",stack(M+"bone_lacing"))==5&&(int)call(bridge,"getStoredPower")==before-100,"能力存读");
                ItemStack cell=stack(M+"dense_battery");Item battery=cell.func_77973_b();
                ok((int)call(battery,"add",cell,ItemStack.field_190927_a,62222,true)==60000&&!cell.func_77942_o(),"电容模拟");
                call(battery,"add",cell,ItemStack.field_190927_a,42000,false);
                ok((int)call(battery,"extract",cell,5000,false)==5000&&(int)call(battery,"getStoredEnergy",cell)==37000,"电容读写");
                Entity z=make(M+"cyberzombie",w);call(cls("Life"),"equip",z);
                ItemStack prize=(ItemStack)call(cls("Life"),"loot",z);Object zcap=call(Class.forName("flaxbeard.cyberware.api.CyberwareAPI"),"getCapability",z);
                ok((boolean)call(zcap,"isCyberwareInstalled",prize),"掉落来自实际装备");
            }finally{call(bridge,"deserializeNBT",save);call(cls(""),"sync",p,state(p));}
        });
    }
    static BlockPos core,chamber;
    static void stage(Container c,PlayerEntity p,int code){
        ok(c.func_75140_a(p,code),"操作 "+code);
    }
    static void organ(CompoundNBT d,String key)throws Exception{
        call(cls("Anatomy"),"set",d,key,stack(M+key),1);
    }
    static void physiology(ServerWorld w,PlayerEntity p)throws Exception{
        Object cap=api(p);Class<?> body=cls("Physiology");
        CompoundNBT saved=(CompoundNBT)call(cap,"serializeNBT");
        int air=p.func_70086_ai(),food=p.func_71024_bL().func_75116_a();
        float health=p.func_110143_aJ();
        net.minecraft.util.math.vector.Vector3d motion=p.func_213322_ci();
        try{
            call(cap,"resetWare");CompoundNBT d=state(p);
            organ(d,"oxygen");p.func_70050_g(123);call(body,"breathe",p,d);
            ok(p.func_70086_ai()==300&&(int)call(body,"air",d)==723,"储氧补气");
            call(body,"breathe",p,d);
            ItemStack can=(ItemStack)call(cls("Anatomy"),"installed",d,"oxygen");
            ok(can.func_77978_p().func_74762_e("air")==724,"回充和氧罐拆装标签");
            ((CompoundNBT)call(body,"settings",d,"oxygen")).func_74768_a("air",2);
            p.func_70050_g(13);call(body,"breathe",p,d);call(body,"breathe",p,d);
            ok(p.func_70086_ai()==15&&(int)call(body,"air",d)==0,"耗尽后不再补气");
            organ(d,"metabolic");organ(d,"coupler");organ(d,"battery");d.func_74768_a("power",0);
            p.func_71024_bL().func_75114_a(17);
            for(int i=0;i<54;i++)call(body,"generate",p,d);
            ok(p.func_71024_bL().func_75116_a()==17&&(int)call(cap,"getStoredPower")==54*31,"发电满54秒");
            call(body,"generate",p,d);
            ok(p.func_71024_bL().func_75116_a()==16&&(int)call(cap,"getStoredPower")==55*31,"发电饱食周期");
            call(cap,"resetWare");d=state(p);organ(d,"defibrillator");
            d.func_74768_a("power",499);
            ok(!(boolean)call(body,"revive",p,d)&&d.func_74767_n("part_defibrillator"),"电量不足保留除颤器");
            d.func_74768_a("power",510);
            ok((boolean)call(body,"revive",p,d)&&!d.func_74767_n("part_defibrillator")&&(int)call(cap,"getStoredPower")==10&&Math.abs(p.func_110143_aJ()-p.func_110138_aP()/3)<.01&&!(boolean)call(body,"revive",p,d),"消耗500电和除颤器，仅触发一次");
            organ(d,"medkit");d.func_74768_a("power",100);
            float max=p.func_110138_aP();p.func_70606_j(max*.4F);
            float before=p.func_110143_aJ();long now=w.func_82737_E();
            call(body,"damage",new net.minecraftforge.event.entity.living.LivingDamageEvent(p,DamageSource.field_76379_h,2.5f));
            call(body,"feed",d,"medkit",now+95);call(body,"heal",p,d,now+99);
            ok(p.func_110143_aJ()==before,"受伤后第99刻未回血");
            call(body,"heal",p,d,now+100);call(body,"heal",p,d,now+101);
            ok(Math.abs(p.func_110143_aJ()-before-2.5)<.01&&!d.func_74764_b("lastWound"),"受伤五秒后恰好修复上次实际损伤 "+p.func_110143_aJ()+" / "+before);
            organ(d,"platelets");p.func_70606_j(max*.5F);call(body,"feed",d,"platelets",now);
            call(body,"heal",p,d,now);ok(!d.func_74764_b("plateletStart"),"低于八成生命不启用血小板");
            p.func_70606_j(max*.85f);before=p.func_110143_aJ();
            for(int i=0;i<=40;i++){if(i%20==0)call(body,"feed",d,"platelets",now+i);call(body,"heal",p,d,now+i);}
            ok(Math.abs(p.func_110143_aJ()-Math.min(max,before+1))<.01,"血小板40刻一次");
            organ(d,"left_leg");organ(d,"jump");p.func_213293_j(0,0,0);call(body,"lift",p,d);
            ok(Math.abs(p.func_213322_ci().field_72448_b-.1375)<1e-5,"单腿跳跃");
            organ(d,"right_leg");p.func_213293_j(0,0,0);call(body,"lift",p,d);
            ok(Math.abs(p.func_213322_ci().field_72448_b-.275)<1e-5,"双腿跳跃");
        }finally{
            call(cap,"deserializeNBT",saved);p.func_70050_g(air);p.func_71024_bL().func_75114_a(food);p.func_70606_j(health);p.func_213317_d(motion);call(cls(""),"sync",p,state(p));
        }
    }
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        Container c=p.field_71070_bA;
        if(time==55){
            ((ServerPlayerEntity)p).func_71033_a(GameType.SURVIVAL);p.field_71075_bZ.field_75102_a=true;
            test("CYBER_PHYSIOLOGY",()->physiology(w,p));
            call(api(p),"resetWare");core=p.func_233580_cy_().func_177982_a(3,0,-2);chamber=core.func_177982_a(1,0,0);
            w.func_175656_a(core,block(M+"surgery").func_176223_P());
            Block room=block(M+"surgery_chamber");w.func_217377_a(chamber,false);w.func_217377_a(chamber.func_177984_a(),false);
            w.func_175656_a(chamber,room.func_176223_P());room.func_180633_a(w,chamber,room.func_176223_P(),p,stack(M+"surgery_chamber"));
            ok(w.func_180495_p(chamber.func_177984_a()).func_177230_c()==room&&chamber.equals(call(cls("Chamber"),"pair",w,core)),"手术舱上下半部");
            String[] items={"cybereyes","hud","targeting","left_arm","craft_hands","battery","hyperoxygenation","mining"};
            for(int i=0;i<items.length;i++)p.field_71071_by.func_70299_a(9+i,stack(M+items[i]));
            p.field_71071_by.func_70301_a(14).func_190920_e(4);
            call(cls("Clinic"),"open",p,core);c=p.field_71070_bA;ok(c.getClass().getName().endsWith("CyberwareClinic"),"手术面板");
            ok(!c.func_75140_a(p,2)&&!c.func_75140_a(p,4),"拒绝缺前置");
            stage(c,p,0);stage(c,p,1);stage(c,p,2);stage(c,p,101);stage(c,p,100);
            ok((int)call(api(p),"getCyberwareRank",stack(M+"cybereyes"))==0&&p.field_71071_by.func_70301_a(9).func_190916_E()==1,"中止不扣物");
            stage(c,p,0);stage(c,p,101);w.func_217377_a(core,false);ok(!(boolean)call(c,"commit"),"设备已拆阻止执行");
            w.func_175656_a(core,block(M+"surgery").func_176223_P());
            for(int i=0;i<6;i++)stage(c,p,i);
            ok(!c.func_75140_a(p,7),"同类手部互斥");
            stage(c,p,5);stage(c,p,5);stage(c,p,5);ok(!c.func_75140_a(p,5),"不能透支材料");
            stage(c,p,102);stage(c,p,5);stage(c,p,88);
            ok(((int[])read(c,"view"))[1]==9&&p.field_71071_by.func_70301_a(14).func_190916_E()==4,"预览九项");
        }
        if(time==110)stage(c,p,101);
        if(time==209){
            ok((int)call(api(p),"getCyberwareRank",stack(M+"battery"))==4&&p.field_71071_by.func_70301_a(14).func_190926_b(),"第六十刻更换");
            ok((int)call(api(p),"getCyberwareRank",stack(M+"left_arm"))==1&&p.field_71071_by.func_70301_a(12).func_190926_b(),"机械臂装入");
            int nativeCount=0;
            for(int i=0;i<36;i++){
                Item it=p.field_71071_by.func_70301_a(i).func_77973_b();
                if(it==item(M+"body_eyes")||it==item(M+"body_left_arm"))nativeCount++;
            }
            ok(nativeCount==2,"原生部件返还 "+nativeCount);
            ok(!c.func_75140_a(p,36),"机械眼附属保护");
            stage(c,p,96);
        }
        if(time==260){
            p.func_71053_j();
            w.func_217377_a(chamber.func_177984_a(),false);
            ok(w.func_175623_d(chamber),"拆上半部清理下半部");
            call(api(p),"resetWare");p.field_71075_bZ.field_75102_a=false;
        }
    }
    static void inspect(Minecraft mc,int t)throws Exception{
        ok(mc.field_71462_r!=null&&mc.field_71462_r.getClass().getName().endsWith("CyberwareClinicView"),"客户端界面 "+mc.field_71462_r);
        int[] a=(int[])read(mc.field_71439_g.field_71070_bA,"view");
        if(t==90)ok(((int)call(mc.field_71462_r,"previewMask")&(1<<20))!=0&&((int)call(cls("Display"),"flags",mc.field_71439_g)&(1<<20))==0,"预览不污染真实身体");
        if(t==90)ok(a[1]==9&&a[0]==0&&a[56]==1,"预览同步 "+Arrays.toString(a));
        if(t==145)ok(a[2]>0&&a[2]<60&&a[16]==0,"执行前同步 "+a[2]);
        if(t==235)ok(a[0]==8&&a[16]==1&&a[2]==0&&(int)call(api(mc.field_71439_g),"getCyberwareRank",stack(M+"left_arm"))==1,"术后同步");
        net.minecraft.util.ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-clinic-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA clinic "+msg.getString()));
    }
}
