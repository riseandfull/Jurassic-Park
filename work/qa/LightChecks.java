package local.test;

import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.*;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.monster.CreeperEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.util.FakePlayer;
import static local.test.Checks.*;

public class LightChecks {
    static volatile BlockPos origin;
    static final ItemStack[] gear=new ItemStack[EquipmentSlotType.values().length];
    static double x,y,z;
    static boolean hud;
    static ItemEntity loose;
    static Class<?> view()throws Exception{return Class.forName("jurassic.lights.LightView");}
    static Class<?> official()throws Exception{return Class.forName("atomicstryker.dynamiclights.server.DynamicLights");}
    static int level(Object rules,Entity e,PlayerEntity p)throws Exception{return (int)call(rules,"level",e,p);}
    static void run(ServerWorld w,PlayerEntity p){
        if(!net.minecraftforge.fml.ModList.get().isLoaded("jurassiclights")&&!System.getProperty("jurassic.scenario","").contains("lightui"))return;
        test("LIGHT_OFFICIAL",()->{
            Object mod=read(official(),"instance");
            for(String name:new String[]{"overworld","the_nether","the_end"})
                ok((boolean)call(mod,"isBannedDimension",name),"服务端关闭重复光源 "+name);
            for(String name:new String[]{"playerSelfLightSource","droppedItemsLightSource"})
                ok(((List<?>)read(read(read(mod,name),"config"),"itemsList")).isEmpty(),"空物品表 "+name);
        });
        if(System.getProperty("jurassic.scenario","").contains("lightui"))test("LIGHT_LISTENERS",()->listeners(w));
        test("LIGHT_RULES",()->{
            Object rules=read(view(),"rules");
            FakePlayer who=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"QA_Light"));
            who.func_70012_b(p.func_226277_ct_(),245,p.func_226281_cx_(),0,0);
            LivingEntity mob=(LivingEntity)make("minecraft:zombie",w);
            ItemEntity loose=new ItemEntity(w,p.func_226277_ct_(),245,p.func_226281_cx_(),stack("minecraft:torch"));
            int i=0;
            for(String id:new String[]{"torch","glowstone","glowstone_dust","jack_o_lantern","lava_bucket","redstone_torch","redstone","golden_helmet","golden_horse_armor"}){
                int own=new int[]{15,12,10,15,15,10,10,14,15}[i++];
                int other=i==9?0:own;
                ItemStack held=stack("minecraft:"+id);
                who.func_184201_a(EquipmentSlotType.OFFHAND,held);
                mob.func_184201_a(EquipmentSlotType.MAINHAND,held);
                loose.func_92058_a(held);
                ok(level(rules,who,who)==own,"自己副手 "+id);
                ok(level(rules,who,p)==other,"他人副手 "+id);
                ok(level(rules,mob,p)==other,"生物主手 "+id);
                ok(level(rules,loose,p)==other,"掉落 "+id);
            }
            mob.func_184201_a(EquipmentSlotType.HEAD,stack("minecraft:golden_helmet"));
            ok(level(rules,mob,p)==14,"头盔照明");
            mob.func_70015_d(4);
            ok(level(rules,mob,p)==15,"燃烧生物");
            CreeperEntity creeper=(CreeperEntity)make("minecraft:creeper",w);
            ok(level(rules,creeper,p)==0,"安静苦力怕");
            creeper.func_70829_a(1);
            ok(level(rules,creeper,p)==15,"引燃苦力怕");
            Entity arrow=make("minecraft:arrow",w);
            ok(level(rules,arrow,p)==0,"普通箭");
            arrow.func_70015_d(8);
            ok(level(rules,arrow,p)==15,"火矢");
        });
    }
    static void listeners(ServerWorld w)throws Exception{
        Object mod=read(official(),"instance"),player=read(mod,"playerSelfLightSource"),drop=read(mod,"droppedItemsLightSource");
        Class<?> classic=Class.forName("jurassic.lights.ClassicLights");
        Map<?,?> list=(Map<?,?>)read(net.minecraftforge.common.MinecraftForge.EVENT_BUS,"listeners");
        ok(read(classic,"paused")==player&&!list.containsKey(player)&&list.containsKey(drop)&&list.containsKey(mod),"仅暂停官方玩家自动组件");
        try{
            call(classic,"entering","overworld");
            ok(!list.containsKey(player),"已屏蔽的维度继续停用");
            call(classic,"entering","qa_unblocked");
            ok(list.containsKey(player)&&read(classic,"paused")==null,"进入未屏蔽维度时恢复原监听");
            call(classic,"pauseIfDisabled",w.func_73046_m());
            ok(!list.containsKey(player),"检测全部已关闭后再次暂停");
            call(classic,"restore");
            ok(list.containsKey(player)&&list.containsKey(drop),"关服时可复原原作者组件");
        }finally{call(classic,"pauseIfDisabled",w.func_73046_m());}
    }
    static BlockPos at(int dx,int dy,int dz){return origin.func_177982_a(dx,dy,dz);}
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        if(time==45){
            x=p.func_226277_ct_();y=p.func_226278_cu_();z=p.func_226281_cx_();
            origin=new BlockPos(x+19,226,z+16);
            for(int dx=-5;dx<=5;dx++)for(int dz=-3;dz<=7;dz++)for(int dy=0;dy<=5;dy++)
                if(Math.abs(dx)==5||dz==-3||dz==7||dy==0||dy==5)
                    w.func_175656_a(at(dx,dy,dz),block(dy==0?"minecraft:smooth_stone":"minecraft:stone_bricks").func_176223_P());
            p.func_70634_a(origin.func_177958_n()+.5,227,origin.func_177952_p()+.5);
            for(EquipmentSlotType slot:EquipmentSlotType.values()){
                gear[slot.ordinal()]=p.func_184582_a(slot);
                p.func_184201_a(slot,ItemStack.field_190927_a);
            }
            p.func_184201_a(EquipmentSlotType.MAINHAND,stack("minecraft:torch"));
        }
        if(time==90||time==143||time==204||time==254){
            test("LIGHT_SERVER_"+time,()->{
                BlockPos here=at(0,1,0);
                ok(!(boolean)call(official(),"isKnownLitPosition",w,here),"服务端没有动态光源");
                ok(w.func_180495_p(here).func_177230_c()==block(time==254?"minecraft:water":"minecraft:air"),"服务端未替换方块 "+w.func_180495_p(here));
                ok(w.func_226658_a_(LightType.BLOCK,here)==0,"服务端始终无人工照明");
            });
        }
        if(time==90)p.func_184201_a(EquipmentSlotType.MAINHAND,stack("minecraft:ender_eye"));
        if(time==143){
            p.func_184201_a(EquipmentSlotType.MAINHAND,ItemStack.field_190927_a);
            loose=new ItemEntity(w,origin.func_177958_n()+.5,227.3,origin.func_177952_p()+3.5,stack("minecraft:glowstone"));
            loose.func_189654_d(true);loose.func_213293_j(0,0,0);loose.func_174871_r();
            ok(w.func_217376_c(loose),"投放萤石");
        }
        if(time==204){
            if(loose!=null)loose.func_70106_y();
            for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++)for(int dy=1;dy<=2;dy++)
                w.func_175656_a(at(dx,dy,dz),block(dx==0&&dz==0?"minecraft:water":"minecraft:glass").func_176223_P());
            p.func_184201_a(EquipmentSlotType.MAINHAND,stack("minecraft:torch"));
            test("LIGHT_WATER",()->{
                Object rules=read(view(),"rules");
                ok(level(rules,p,p)==0,"水下手持火把应熄灭");
                ItemEntity wet=new ItemEntity(w,p.func_226277_ct_(),227.3,p.func_226281_cx_(),stack("minecraft:torch"));
                ok(level(rules,wet,p)==0,"水下掉落火把应熄灭");
                wet.func_92058_a(stack("minecraft:glowstone"));
                ok(level(rules,wet,p)==12,"水下萤石可用");
            });
        }
        if(time==254){
            p.func_70634_a(x,y,z);
            for(EquipmentSlotType slot:EquipmentSlotType.values())p.func_184201_a(slot,gear[slot.ordinal()]);
            for(int dy=5;dy>=0;dy--)for(int dx=-5;dx<=5;dx++)for(int dz=-3;dz<=7;dz++)
                if(Math.abs(dx)==5||dz==-3||dz==7||dy==0||dy==5||Math.abs(dx)<=1&&Math.abs(dz)<=1&&dy<=2)
                    w.func_217377_a(at(dx,dy,dz),false);
        }
    }
    static int light(Minecraft m,BlockPos at){
        return m.field_71441_e.func_72863_F().func_212863_j_().func_215569_a(LightType.BLOCK).func_215611_b(at);
    }
    static void inspect(Minecraft m,int time)throws Exception{
        if(time==64)hud=m.field_71474_y.field_74319_N;
        m.field_71474_y.field_74319_N=true;
        m.field_71439_g.field_70125_A=time==115||time==133?0:8;m.field_71439_g.field_70177_z=0;
        KeyBinding toggle=(KeyBinding)read(view(),"KEY");
        if(time==64)test("LIGHT_KEYS",()->{
            ok(toggle.getKey().func_197937_c()==76&&toggle.getKeyModifier().name().equals("ALT"),"Alt+L 开关");
            KeyBinding advancements=null;
            for(KeyBinding k:m.field_71474_y.field_74324_K)if("key.advancements".equals(k.func_151464_g()))advancements=k;
            ok(advancements!=null&&advancements.getKey().func_197937_c()==76&&advancements.getKeyModifier().name().equals("NONE"),"保留 L 进度");
            ok(!(boolean)read(view(),"suspended"),"OptiFine 光照关闭");
        });
        if(time==64)test("LIGHT_OPTIFINE",()->{
            Object options=m.field_71474_y;
            int value=(int)read(options,"ofDynamicLights");
            try{
                ok(value==3&&!(boolean)call(view(),"alternate"),"OptiFine 默认关闭动态光照");
                for(int setting:new int[]{1,2}){
                    write(options,"ofDynamicLights",setting);
                    ok((boolean)call(view(),"alternate"),"OptiFine 开启后由其接管光照 "+setting);
                }
            }finally{write(options,"ofDynamicLights",value);}
            ok(!(boolean)call(view(),"alternate"),"原值恢复");
        });
        // 刚传送时区块和手持物分包同步。首帧用于检查按键和设置，第二帧要求装备及方块光照全部到位。
        if(time==64)return;
        boolean off=time==115,beam=time==133,drop=time==170||time==192,wet=time==224||time==243;
        BlockPos source=beam?at(0,2,7):drop?at(0,1,3):at(0,1,0);
        int root=light(m,source),near=light(m,beam?at(0,2,6):source.func_177982_a(1,0,0)),far=light(m,at(0,1,0));
        Map<?,?> sources=(Map<?,?>)read(view(),"current");
        String values="亮度 "+root+"/"+near+"/"+far+" 玩家 "+m.field_71439_g.func_233580_cy_()+" 光源 "+sources;
        System.out.println("JC_QA LIGHT_VIEW_"+time+" "+values);
        test("LIGHT_PROPAGATION_"+time,()->{
            ok((boolean)read(view(),"enabled")!=off,"开关状态应为 "+!off);
            if(time==82)ok(m.field_71439_g.func_184614_ca().func_77973_b()==item("minecraft:torch")&&m.field_71439_g.func_233580_cy_().equals(source),"玩家和火把已到位");
            if(time==192)ok((boolean)read(view(),"suspended")&&sources.isEmpty()&&root==0&&near==0,"让出光源且原块光清零 "+values);
            else if(off||wet)ok(root==0&&near==0&&light(m,at(0,1,3))==0,"熄灯 "+values);
            else if(beam)ok(root==8&&near==7,"末影之眼照亮前方七格墙面 "+values);
            else if(drop)ok(root==12&&near==11&&far==9,"掉落萤石 "+values);
            else ok(root==15&&near==14,"手持火把 "+values);
            if(wet)ok(m.field_71441_e.func_180495_p(at(0,1,0)).func_177230_c()==block("minecraft:water"),"客户端保留水源");
        });
        if(time==115)test("LIGHT_BEAM",()->{
            int active=sources.size();
            ok(active==0,"开关已关闭，单独检查投光");
            try{
                m.field_71439_g.field_70125_A=0;
                call(view(),"beam",m.field_71439_g,15,0f,0f);
                ok(sources.size()==1&&sources.containsValue(8),"照到 7 格墙面 "+sources);
            }finally{sources.clear();}
        });
        net.minecraft.util.ScreenShotHelper.func_148259_a(m.field_71412_D,"QA-light-"+time+".png",m.func_228018_at_().func_198109_k(),m.func_228018_at_().func_198091_l(),m.func_147110_a(),msg->System.out.println("JC_QA LIGHT shot "+msg.getString()));
        if(time==82||time==115)write(toggle,"field_151474_i",1);
        if(time==170)write(m.field_71474_y,"ofDynamicLights",1);
        if(time==192)write(m.field_71474_y,"ofDynamicLights",3);
        if(time==243)m.field_71474_y.field_74319_N=hud;
    }
}
