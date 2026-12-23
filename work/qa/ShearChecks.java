package local.test;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.ai.goal.EatGrassGoal;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.entity.living.LivingEvent;
import static local.test.Checks.*;

final class ShearChecks{
    static final String[] species={"chicken","cow","pig","zombified_piglin","rabbit","polar_bear"};
    static final MobEntity[] animals=new MobEntity[6];
    static final UUID[] ids=new UUID[6];static double pigBase;
    static final String root="jurassic.local.Shaver";
    static Class<?> state()throws Exception{return Class.forName(root+"State");}
    static boolean active(LivingEntity e)throws Exception{return (boolean)call(state(),"active",e);}
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        if(time==42){
            ServerPlayerEntity sp=(ServerPlayerEntity)p;sp.func_71033_a(GameType.SURVIVAL);p.field_71075_bZ.field_75102_a=true;
            BlockPos base=p.func_233580_cy_();
            for(int x=-7;x<=7;x++)for(int z=-2;z<11;z++)w.func_175656_a(new BlockPos(base.func_177958_n()+x,218,base.func_177952_p()+z),Blocks.field_196658_i.func_176223_P());
            p.func_70634_a(base.func_177958_n()+.5,219,base.func_177952_p()+.5);
            ItemStack tool=stack("shear:clipper");p.field_71071_by.func_70299_a(p.field_71071_by.field_70461_c,tool);
            for(int i=0;i<6;i++){
                MobEntity mob=animals[i]=(MobEntity)make("minecraft:"+species[i],w);
                mob.func_70012_b(p.func_226277_ct_()-4.25+1.7*i,219,p.func_226281_cx_()+6,180,0);
                mob.func_94061_f(true);mob.func_184224_h(true);
                mob.func_200203_b(new StringTextComponent("动物 "+i));mob.func_110163_bv();
                if(i==3){mob.func_184201_a(EquipmentSlotType.MAINHAND,stack("minecraft:golden_sword"));pigBase=mob.func_110148_a(Attributes.field_233823_f_).func_111125_b();}
                ids[i]=mob.func_110124_au();ok(w.func_217376_c(mob),"生成动物");
            }
        }
        if(time==92){
            ItemStack tool=p.func_184614_ca();
            for(int i=0;i<6;i++){
                MobEntity mob=animals[i];float hp=mob.func_110143_aJ();
                tool.func_77973_b().func_111207_a(tool,p,mob,Hand.MAIN_HAND);
                ok(active(mob)&&ids[i].equals(mob.func_110124_au())&&mob.func_110143_aJ()==hp,"剪取保留身份 "+species[i]);
                tool.func_77973_b().func_111207_a(tool,p,mob,Hand.MAIN_HAND);
                ok(tool.func_77952_i()==i+1,"不重复扣耐久 "+i);
                MobEntity clone=(MobEntity)make("minecraft:"+species[i],w);clone.func_70020_e(mob.func_189511_e(new CompoundNBT()));
                ok(active(clone)&&clone.func_200200_C_().getString().equals("动物 "+i),"存读取回状态与名字");
            }
            MobEntity pig=animals[3];
            ok(pig.func_70638_az()==p&&pig.func_184614_ca().func_77973_b()==item("minecraft:golden_sword")&&pig.func_233637_b_(Attributes.field_233823_f_)>=20,"猪灵原武器和攻击");
            AgeableEntity baby=(AgeableEntity)make("minecraft:cow",w);baby.func_70873_a(-2000);
            tool.func_77973_b().func_111207_a(tool,p,baby,Hand.MAIN_HAND);ok(!active(baby),"不剪幼崽");
        }
        if(time==145){
            for(int i:new int[]{0,1,2,4}){
                MobEntity m=animals[i];java.lang.reflect.Constructor<?> con=Class.forName(root+"State$Graze").getDeclaredConstructor(MobEntity.class);con.setAccessible(true);
                EatGrassGoal goal=(EatGrassGoal)con.newInstance(m);goal.func_75249_e();
                for(int j=0;j<35;j++)goal.func_75246_d();
                ok(active(m),"吃草时机");goal.func_75246_d();
                ok(!active(m)&&w.func_180495_p(m.func_233580_cy_().func_177977_b()).func_203425_a(Blocks.field_150346_d),"吃草长回 "+species[i]);
            }
            animals[3].getPersistentData().func_74768_a("jurassicShearTicks",2399);
            w.func_175656_a(animals[5].func_233580_cy_(),Blocks.field_150355_j.func_176223_P());
        }
        if(time==205){
            try{
                MobEntity pig=animals[3],bear=animals[5];
                ok(!active(pig)&&pig.func_110148_a(Attributes.field_233823_f_).func_111127_a((UUID)read(state(),"RAGE"))==null,"2400刻猪灵恢复");
                for(int i=0;i<20&&active(bear);i++){
                    bear.getPersistentData().func_74768_a("jurassicShearTicks",199);
                    net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new LivingEvent.LivingUpdateEvent(bear));
                }
                ok(!active(bear),"北极熊入水长回");
            }finally{
                for(MobEntity m:animals)if(m!=null)m.func_70106_y();
                p.field_71075_bZ.field_75102_a=false;
            }
        }
    }
    static void inspect(Minecraft mc,int t)throws Exception{
        mc.field_71439_g.field_70177_z=0;mc.field_71439_g.field_70125_A=9;mc.field_71474_y.field_74319_N=false;
        Set<?> cut=(Set<?>)read(Class.forName(root+"View"),"active");
        if(t==68)return;
        if(t==118){
            for(int i=0;i<6;i++)ok(cut.contains(ids[i]),"客户端同步 "+i);
            ok(read(Class.forName(root+"View"),"variants")!=null,"专用绘制");
        }
        if(t==177)for(int i=0;i<5;i++)ok(!cut.contains(ids[i]),"客户端恢复 "+i);
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-shear-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA shear "+msg.getString()));
    }
}

