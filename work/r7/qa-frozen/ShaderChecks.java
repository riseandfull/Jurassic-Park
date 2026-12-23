package local.test;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;

import static local.test.Checks.*;

// 客户端已画出上一个场景并保存截图后，服务端才切维度，避免在着色器重新编译时掠过相机位置。
final class ShaderChecks {
    static volatile int requested=1,built;
    static int seen,frames,age;
    static volatile int ready;
    static final String[] dimensions={"","overworld","overworld","overworld","the_nether","the_end","overworld"};
    static final String[] labels={"","day","sunset","rain","nether","end","return"};
    static int x,z;
    // 例如 shaderui-s01-15。按 Java String 的自然顺序遍历，不受系统语言环境和目录返回顺序影响。
    static final String scene=System.getProperty("jurassic.scenario","");
    static final boolean sweep=scene.startsWith("shaderui-s");
    static String[] packs;
    static int first,last,index,settled,waited;
    static long lastFrame,started;
    static boolean pending;
    static int activeStage,probeAt;
    static void setup(Minecraft mc){
        String[] s=scene.substring("shaderui-s".length()).split("-");
        first=Integer.parseInt(s[0]);last=Integer.parseInt(s[1]);
        packs=new java.io.File(mc.field_71412_D,"shaderpacks").list((dir,name)->name.toLowerCase(Locale.ROOT).endsWith(".zip"));
        ok(packs!=null&&packs.length==75&&first>=1&&first<=last&&last<=packs.length,"光影列表");
        Arrays.sort(packs);
    }
    static boolean sweepStep(Minecraft mc,int stage){
        if(packs==null){
            test("SWEEP_LIST",()->setup(mc));
            if(packs==null||packs.length!=75||first<1||first>last||last>packs.length)return true;
        }
        if(activeStage!=stage){
            activeStage=stage;
            index=first;pending=false;settled=0;waited=0;
        }
        String desired=packs[index-1],code=String.format(Locale.ROOT,"%02d",index);
        String id=code+"_"+labels[stage].toUpperCase(Locale.ROOT);
        if(!pending){
            System.out.println("JC_QA SWEEP_BEGIN "+id+" "+desired);
            test("SWEEP_SET_"+id,()->{
                Class<?> sh=Class.forName("net.optifine.shaders.Shaders");
                // 这两步与 G8 的 GuiSlotShaders.selectItem 选择光影时执行的操作一致。
                call(sh,"setShaderPack",desired);call(sh,"uninit");
            });
            pending=true;settled=0;waited=0;probeAt=0;started=lastFrame=System.nanoTime();age=0;
            return false;
        }
        // 一次渲染掉帧可能带来多次连续逻辑刻。至少等到真实渲染和重载都结束。
        try{
            Class<?> sh=Class.forName("net.optifine.shaders.Shaders");
            if((boolean)read(sh,"isShaderPackInitialized")&&mc.func_213250_au()==null){
                long now=System.nanoTime();
                if(now-lastFrame>12000000L){settled++;lastFrame=now;}
            }else settled=0;
        }catch(Exception err){throw new RuntimeException(err);}
        // 切换旧照明和法线纹理标志会引起游戏重读全部 74 个模组的资源。按实际经过时间等待。
        int limit=30;
        if(desired.startsWith("Continuum-")&&stage==1){
            // 等自动曝光、历史抗锯齿和分块上传都充分稳定，在不同帧留下诊断。
            limit=260;
            if((settled==30||settled==110||settled==260)&&settled!=probeAt){
                probeAt=settled;
                test("SWEEP_EXPOSURE_"+id+"_"+settled,()->ShaderProbe.sample(index,probeAt,mc));
            }
        }
        final int required=limit;
        if(settled<required&&System.nanoTime()-started<240000000000L){age=0;return false;}
        test("SWEEP_PROGRAMS_"+id,()->{
            Class<?> sh=Class.forName("net.optifine.shaders.Shaders");
            String pack=String.valueOf(call(sh,"getShaderPackName"));
            ok(pack.equals(desired),"实际光影 "+pack);
            ok((boolean)read(sh,"shaderPackLoaded")&&(boolean)read(sh,"isShaderPackInitialized"),"光影未加载 "+pack);
            ok(settled>=required,"重载超时 "+pack);
            Set<Integer> expected=new TreeSet<>();
            try(java.util.zip.ZipFile zip=new java.util.zip.ZipFile(new java.io.File(new java.io.File(mc.field_71412_D,"shaderpacks"),desired))){
                zip.stream().forEach(e->{
                    java.util.regex.Matcher m=java.util.regex.Pattern.compile("^shaders/world(-?\\d+)/.+").matcher(e.getName());
                    if(m.matches())expected.add(Integer.parseInt(m.group(1)));
                });
            }
            Set<?> actual=new TreeSet<>((List<Integer>)read(sh,"shaderPackDimensions"));
            ok(actual.equals(expected),"光影维度不匹配 "+actual+" / "+expected);
            System.out.println("JC_QA SWEEP_DIMS "+id+" "+actual+" 等待毫秒 "+(System.nanoTime()-started)/1000000L);
            Object[] programs=(Object[])call(read(sh,"programs"),"getPrograms");
            Set<Integer> unique=new TreeSet<>();
            for(Object p:programs){int gl=(int)call(p,"getId");if(gl>0)unique.add(gl);}
            StringBuilder info=new StringBuilder();
            for(String pass:new String[]{"Terrain","Water","Entities","Hand","Shadow","Final"}){
                info.append(" ").append(pass).append("=").append(call(read(sh,"Program"+pass),"getId"));
            }
            System.out.println("JC_QA SWEEP_VIEW "+id+" programs="+unique.size()+info);
            String name="QA-sweep-"+id+".png";
            ScreenShotHelper.func_148259_a(mc.field_71412_D,name,mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA SWEEP_SHOT "+id+" "+msg.getString()));
            // 只校验真实存在的程序。少数效果包有意仅实现后处理或部分几何着色器。
            ok(!unique.isEmpty(),"无有效渲染程序 "+pack);
        });
        pending=false;age=0;
        if(++index<=last)return false;
        System.out.println("JC_QA SWEEP_END "+labels[stage]);
        if(stage==1){requested=4;return false;}
        if(stage==4){requested=5;return false;}
        if(stage==5){
            test("SWEEP_RESET",()->{
                Class<?> sh=Class.forName("net.optifine.shaders.Shaders");
                call(sh,"setShaderPack","Chocapic13_V9_Ultra.zip");call(sh,"uninit");
            });
            started=lastFrame=System.nanoTime();settled=0;
            requested=6;return false;
        }
        return true;
    }
    static final int Y=169;
    static void server(ServerPlayerEntity p){
        int stage=requested;
        if(stage==built||stage>=labels.length)return;
        test("SHADER_STAGE_"+stage,()->{
            ServerWorld w=p.func_71121_q().func_73046_m().func_71218_a(stage==4?World.field_234919_h_:stage==5?World.field_234920_i_:World.field_234918_g_);
            if(stage==1){
                x=p.func_233580_cy_().func_177958_n();z=p.func_233580_cy_().func_177952_p();
                park(w);
            }else if(stage==4||stage==5)other(w,stage);
            if(stage==1||stage==6||stage==2||stage==3){
                boolean rain=stage==3;
                w.func_241114_a_(stage==1?2400L:stage==2?11900L:stage==3?13800L:5700L);
                w.func_241113_a_(rain?0:6000,rain?6000:0,rain,false);
                // 由服务端逐刻推进雨量，直接写最终强度会跳过发给客户端的天气变化包。
            }
            // 起点朝南，水池在右，作物、玻璃、机器和恐龙分布在不同纵深。
            p.func_200619_a(w,x+.5,Y+1.05,z+.5,stage==2?22:0,stage==6?7:11);
            p.field_70143_R=0;
            p.func_184611_a(Hand.MAIN_HAND,stack(stage==1?"jurassicraft:field_guide":stage==2?"minecraft:diamond_sword":"minecraft:torch"));
            p.func_184611_a(Hand.OFF_HAND,stage==6?stack("minecraft:shield"):ItemStack.field_190927_a);
            ready=stage;
        });
        built=stage;
    }
    static void put(ServerWorld w,int dx,int dy,int dz,String id){
        Block b=block(id.contains(":")?id:"minecraft:"+id);
        ok(b!=null&&b!=Blocks.field_150350_a,"方块 "+id);
        w.func_180501_a(new BlockPos(x+dx,Y+dy,z+dz),b.func_176223_P(),2);
    }
    static void park(ServerWorld w){
        for(int i=-18;i<=18;i++)for(int j=-3;j<=25;j++){
            boolean pond=i>=-8&&i<=-1&&j>=3&&j<=10;
            boolean farm=i>=2&&i<=7&&j>=3&&j<=6;
            if(pond)put(w,i,-1,j,"sand");
            put(w,i,0,j,pond?"water":farm?"farmland":i==0?"oak_planks":"grass_block");
        }
        for(int i=2;i<=7;i++)for(int j=3;j<=6;j++){
            Block b=block(i%2==0?"pamhc2crops:pamtomatocrop":"minecraft:wheat");
            BlockState state=b instanceof CropsBlock?((CropsBlock)b).func_185528_e(((CropsBlock)b).func_185526_g()):b.func_176223_P();
            w.func_180501_a(new BlockPos(x+i,Y+1,z+j),state,2);
        }
        for(int i=-10;i<=10;i++){
            put(w,i,1,16,"oak_fence");
            if(i%5==0)put(w,i,2,16,"torch");
        }
        for(int dx:new int[]{-8,8,-11,11}){
            int j=Math.abs(dx)==8?9:15;
            for(int h=1;h<=5;h++)put(w,dx,h,j,"jungle_log");
            for(int h=4;h<=7;h++)for(int a=-2;a<=2;a++)for(int b=-2;b<=2;b++)
                if(a*a+b*b<= (h==7?2:6) && (a!=0||b!=0||h>5))put(w,dx+a,h,j+b,"jungle_leaves");
        }
        for(int i=0;i<3;i++){
            put(w,3+i,1,9,"jurassicraft:"+new String[]{"dna_extractor","dna_sequencer","dna_synthesizer"}[i]);
            put(w,3+i,2,9,"glass");
            put(w,3+i,3,9,"glass");
        }
        put(w,1,1,5,"jurassicraft:small_cycad");
        put(w,-1,1,2,"lantern");
        MobEntity d=(MobEntity)make("jurassicraft:triceratops",w);
        d.func_70012_b(x+.5,Y+1.03,z+11.5,118,0);d.func_94061_f(true);
        d.func_181013_g(118);d.func_70034_d(118);
        ok(w.func_217376_c(d),"三角龙");
        // 普通僵尸可能被 Cyberware 在入场时替换，装备光照使用不会变化的盔甲架。
        net.minecraft.entity.item.ArmorStandEntity arm=(net.minecraft.entity.item.ArmorStandEntity)make("minecraft:armor_stand",w);
        arm.func_70012_b(x-4.3,Y+1.03,z+11.6,192,0);
        arm.func_184201_a(EquipmentSlotType.HEAD,stack("minecraft:diamond_helmet"));
        arm.func_184201_a(EquipmentSlotType.CHEST,stack("minecraft:diamond_chestplate"));
        arm.func_184201_a(EquipmentSlotType.MAINHAND,stack("minecraft:iron_sword"));
        ok(w.func_217376_c(arm),"装备");
    }
    static void other(ServerWorld w,int n){
        boolean nether=n==4;
        for(int i=-11;i<=11;i++)for(int j=-2;j<=16;j++){
            boolean lava=nether&&j>4&&j<11&&i<0&&i>=-7;
            if(lava)put(w,i,-1,j,"basalt");
            put(w,i,0,j,lava?"lava":nether?"netherrack":"end_stone");
        }
        for(int i:new int[]{-6,-3,0,3,6}){
            for(int h=1;h<=Math.abs(i)+2;h++)put(w,i,h,12,nether?"polished_basalt":"obsidian");
            put(w,i,Math.abs(i)+3,12,nether?"glowstone":"end_rod");
            put(w,i,1,4,nether?"fire":"purpur_block");
            if(!nether)put(w,i,2,4,"end_rod");
        }
        if(nether)put(w,2,1,6,"soul_campfire");
    }
    static boolean client(Minecraft mc){
        int stage=built;
        if(stage>0&&ready!=stage)return true;
        if(++age==400||age==1100||age==2100)System.out.println("JC_QA SHADER_WAIT stage="+stage+" requested="+requested+" index="+index+" age="+age+
            " screen="+(mc.field_71462_r==null?"none":mc.field_71462_r.getClass().getName())+" overlay="+(mc.func_213250_au()==null?"none":mc.func_213250_au().getClass().getName())+
            " pos="+mc.field_71439_g.func_226278_cu_()+" world="+(mc.field_71441_e==null?"none":mc.field_71441_e.func_234923_W_()));
        if(age>2200){
            test("SHADER_TIMEOUT",()->{throw new AssertionError("渲染超时 "+stage);});
            return true;
        }
        if(stage==0||stage!=requested||mc.field_71462_r!=null||mc.field_71441_e==null||mc.field_71439_g==null)return false;
        if(stage!=seen){seen=stage;frames=0;}
        String dim=mc.field_71441_e.func_234923_W_().func_240901_a_().func_110623_a();
        if(!dimensions[stage].equals(dim)||Math.abs(mc.field_71439_g.func_226278_cu_()-Y-1)>.7)return false;
        // 同一维度切包时锁定测试视角，避免重载时窗口焦点变化使相机转向。
        if(sweep){
            mc.field_71439_g.field_70177_z=mc.field_71439_g.field_70126_B=0;
            mc.field_71439_g.field_70125_A=mc.field_71439_g.field_70127_C=stage==6?7:11;
        }
        mc.func_193033_an().func_191788_b();
        mc.field_71474_y.field_82881_y=false;mc.field_71474_y.field_74319_N=stage!=6;
        if(sweep&&stage!=6){
            mc.func_193033_an().func_191788_b();mc.field_71474_y.field_74319_N=true;
            if(++frames<85)return false;
            return sweepStep(mc,stage);
        }
        if(sweep&&stage==6){
            // 恢复 Ultra 时也可能触发一次完整的材质重载。单纯等 115 个逻辑刻会误拍加载界面。
            try{
                Class<?> sh=Class.forName("net.optifine.shaders.Shaders");
                if((boolean)read(sh,"isShaderPackInitialized")&&mc.func_213250_au()==null){
                    long now=System.nanoTime();
                    if(now-lastFrame>12000000L){settled++;lastFrame=now;}
                }else{settled=0;frames=0;}
            }catch(Exception err){throw new RuntimeException(err);}
            if(settled<30&&System.nanoTime()-started<240000000000L){age=0;return false;}
            if(frames==0)System.out.println("JC_QA SWEEP_RESTORED 等待毫秒 "+(System.nanoTime()-started)/1000000L);
        }
        frames++;
        if(stage==5&&(frames==75||frames==155)){
            if(frames==75)mc.field_71474_y.field_74319_N=false;
            ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-end-"+frames+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA SHADER_SHOT "+msg.getString()));
        }
        if(frames<(stage==3?175:stage==5?210:115))return false;
        if(stage==3&&!mc.field_71441_e.func_72896_J()&&frames<310)return false;
        test("SHADER_"+labels[stage].toUpperCase(Locale.ROOT),()->{
            Class<?> shaders=Class.forName("net.optifine.shaders.Shaders");
            String pack=String.valueOf(call(shaders,"getShaderPackName"));
            String name="QA-shader-"+labels[stage]+".png";
            ScreenShotHelper.func_148259_a(mc.field_71412_D,name,mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA SHADER_SHOT "+msg.getString()));
            ok((boolean)read(shaders,"shaderPackLoaded")&&(boolean)read(shaders,"isShaderPackInitialized"),"光影未加载 "+pack+" "+dim);
            if(sweep&&stage==6)ok(settled>=30&&mc.func_213250_au()==null,"恢复默认光影超时");
            ok(pack.equals(System.getProperty("jurassic.shader","Chocapic13_V9_Ultra.zip")),"实际光影 "+pack);
            String view="";
            for(String pass:new String[]{"Terrain","Water","Entities","Hand","Shadow","Final"}){
                Object program=read(shaders,"Program"+pass);
                int id=(int)call(program,"getId");
                view+=" "+pass+"="+id;
            }
            System.out.println("JC_QA SHADER_VIEW "+pack+" "+dim+" "+view+" rain="+mc.field_71441_e.func_72896_J());
            ok(!view.contains("Terrain=0 ")&&!view.contains("Entities=0 "),"渲染程序 "+view);
            if(stage==3)ok(mc.field_71441_e.func_72896_J(),"雨天未同步");
        });
        requested++;
        return requested==labels.length;
    }
}

