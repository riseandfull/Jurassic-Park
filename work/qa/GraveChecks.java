package local.test;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import static local.test.Checks.*;

final class GraveChecks{
    static Class<?> graves()throws Exception{return Class.forName("jurassic.ports.Graves");}
    static String lib="de.maxhenkel.gravestone.corelib.death.";
    static BlockPos pos;
    static LivingEntity guard;
    static Object chance,old;
    static Object death(PlayerEntity p,int slot,String id,int count)throws Exception{
        Object d=call(Class.forName(lib+"Death"),"fromPlayer",p);
        for(String name:new String[]{"MainInventory","ArmorInventory","OffHandInventory","AdditionalItems"})((List<?>)call(d,"get"+name)).clear();
        ((List<ItemStack>)call(d,"getMainInventory")).set(slot,new ItemStack(item(id),count));
        return d;
    }
    static TileEntity stone(ServerWorld w,PlayerEntity p)throws Exception{
        w.func_175656_a(pos,block("gravestone:gravestone").func_176223_P());
        TileEntity t=w.func_175625_s(pos);
        call(t,"setDeath",death(p,29,"minecraft:prismarine_crystals",7));return t;
    }
    static int amount(PlayerEntity p,String key){
        int n=0;for(int i=0;i<p.field_71071_by.func_70302_i_();i++){
            ItemStack s=p.field_71071_by.func_70301_a(i);if(s.func_77973_b()==item(key))n+=s.func_190916_E();
        }return n;
    }
    static void ui(ServerWorld w,PlayerEntity p,int time)throws Exception{
        ServerPlayerEntity sp=(ServerPlayerEntity)p;
        if(time==42){
            sp.func_71033_a(GameType.SURVIVAL);p.field_71075_bZ.field_75102_a=true;
            pos=p.func_233580_cy_().func_177982_a(0,0,4);w.func_217377_a(pos,false);w.func_217377_a(pos.func_177984_a(),false);
            p.field_71071_by.func_70299_a(29,ItemStack.field_190927_a);
            Object tier=call(Class.forName("jurassic.ports.GravesSettings"),"tier",w);
            chance=read(tier,"chance");old=call(chance,"get");call(chance,"set",100);
            TileEntity t=stone(w,p);
            sp.field_71134_c.func_180237_b(pos);
            ok(w.func_175625_s(pos)==t,"首次锁定");
            guard=(LivingEntity)call(graves(),"active",w,t);
            ok(guard!=null&&call(guard,"owner").equals(p.func_110124_au()),"生成守墓者");
            sp.field_71134_c.func_180237_b(pos);
            ok(w.func_175625_s(pos)==t&&call(graves(),"active",w,t)==guard,"反复开墓不重复生成");
            CompoundNBT save=t.func_189515_b(new CompoundNBT());t.func_230337_a_(w.func_180495_p(pos),save);
            LivingEntity copy=(LivingEntity)make("graves:player_zombie",w);
            copy.func_70020_e(guard.func_189511_e(new CompoundNBT()));
            ok((boolean)call(copy,"matches",t)&&call(guard,"bound")==t,"存档身份对应");
            ok(amount(p,"minecraft:prismarine_crystals")==0,"战斗前物品未发放");
        }
        if(time==91){
            ok(guard!=null&&guard.func_70089_S()&&((MobEntity)guard).func_70638_az()==p,"追击目标");
            Object boss=read(guard,"boss");
            ok(((Collection<?>)call(boss,"func_186757_c")).contains(sp),"血条同步");
            guard.func_70606_j(guard.func_110138_aP()*.5F);
        }
        if(time==143){
            ok(Math.abs((Float)call(read(guard,"boss"),"func_186738_f")-.5f)<.01f,"半血");
            guard.func_70097_a(DamageSource.func_76365_a(p),2000);
            ok(!guard.func_70089_S()&&w.func_175625_s(pos).getTileData().func_74767_n("GravesCleared"),"击败解锁");
            sp.field_71134_c.func_180237_b(pos);
            ok(w.func_175625_s(pos)==null&&amount(p,"minecraft:prismarine_crystals")==7&&p.field_71071_by.func_70301_a(29).func_190916_E()==7,"恢复原槽一次");
        }
        if(time==173){
            p.field_71071_by.func_70299_a(29,ItemStack.field_190927_a);
            TileEntity t=stone(w,p);sp.field_71134_c.func_180237_b(pos);
            LivingEntity z=(LivingEntity)call(graves(),"active",w,t);
            ok(z!=null,"再次唤醒");
            Object next=death(p,28,"minecraft:prismarine_shard",5);
            Event e=(Event)Class.forName(lib+"PlayerDeathEvent").getConstructor(Class.forName(lib+"Death"),ServerPlayerEntity.class,DamageSource.class).newInstance(next,p,DamageSource.func_76358_a(z));
            MinecraftForge.EVENT_BUS.post(e);
            ok((boolean)call(e,"isRemoveDrops")&&(boolean)call(e,"isStoreDeath"),"交由原模组备份并移除掉落");
            ok(!z.func_70089_S()&&t.getTileData().func_74767_n("GravesCleared")&&((List<?>)call(call(t,"getDeath"),"getAllItems")).size()==2,"同一墓碑中并入两堆物品");
            sp.field_71134_c.func_180237_b(pos);
            ok(amount(p,"minecraft:prismarine_shard")==5&&amount(p,"minecraft:prismarine_crystals")==7,"两次物品只返还一次");
        }
        if(time==191){
            try{
                call(chance,"set",0);w.func_217377_a(pos,false);TileEntity t=stone(w,p);
                sp.field_71134_c.func_180237_b(pos);ok(t.getTileData().func_74767_n("GravesCleared")&&call(graves(),"active",w,t)==null,"不生成分支");
                sp.field_71134_c.func_180237_b(pos);ok(w.func_175625_s(pos)==null,"再次挖掘取物");
            }finally{if(old!=null)call(chance,"set",old);p.field_71075_bZ.field_75102_a=false;}
        }
    }
    static void inspect(Minecraft mc,int t)throws Exception{
        mc.field_71439_g.field_70177_z=0;mc.field_71439_g.field_70125_A=12;mc.field_71474_y.field_74319_N=false;
        if(t==59||t==80)return;
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-grave-"+t+".png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA grave "+msg.getString()));
    }
}

