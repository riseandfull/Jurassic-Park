package local.test;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.player.*;
import net.minecraft.entity.projectile.AbstractArrowEntity;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import static local.test.Checks.*;

final class ArrowChecks{
    static AbstractArrowEntity arrow(ServerWorld w,PlayerEntity p,String name){
        ItemStack it=stack("bullseye:"+name);
        return ((ArrowItem)it.func_77973_b()).func_200887_a(w,it,p);
    }
    static void strike(ServerWorld w,PlayerEntity p,String name,BlockPos b)throws Exception{
        AbstractArrowEntity a=arrow(w,p,name);
        Vector3d at=Vector3d.func_237489_a_(b);
        a.func_70107_b(at.field_72450_a,at.field_72448_b+1,at.field_72449_c);
        a.func_213293_j(0,-1,0);
        call(a,"func_230299_a_",new BlockRayTraceResult(at,Direction.UP,b,false));
    }
    static void run(ServerWorld w,PlayerEntity p){
        test("ARROW_TYPES",()->{
            List<?> all=(List<?>)read(Class.forName("jurassic.ports.Bullseye"),"ALL");
            ok(all.size()==24,"24种箭");
            for(Object k:all){
                String name=(String)read(k,"name");AbstractArrowEntity a=arrow(w,p,name);
                ok(((ItemStack)call(a,"func_184550_j")).func_77973_b()==item("bullseye:"+name),"回收 "+name);
                ok(w.func_199532_z().func_215367_a(new ResourceLocation("bullseye",name)).isPresent(),"配方 "+name);
            }
        });
        test("ARROW_ARMOUR",()->{
            SheepEntity animal=(SheepEntity)make("minecraft:sheep",w);
            ItemStack helm=stack("minecraft:leather_helmet"),boots=stack("minecraft:iron_boots");
            animal.func_184201_a(EquipmentSlotType.HEAD,helm);animal.func_184201_a(EquipmentSlotType.FEET,boots);
            animal.func_70107_b(4,194,12);animal.func_70015_d(20);
            AbstractArrowEntity a=arrow(w,p,"dye_arrow_cyan");
            a.func_213293_j(.4,0,0);call(a,"func_213868_a",new EntityRayTraceResult(animal));
            IDyeableArmorItem leather=(IDyeableArmorItem)helm.func_77973_b();
            ok(animal.func_175509_cj()==DyeColor.CYAN&&leather.func_200883_f_(helm)&&leather.func_200886_f(helm)==DyeColor.CYAN.func_196055_e().field_76291_p,"绵羊与盔甲染色");
            ok(!boots.func_196082_o().func_74764_b("display"),"普通铁靴无变化");
            AbstractArrowEntity clear=arrow(w,p,"extinguishing_arrow");
            clear.func_213293_j(.7,0,0);call(clear,"func_213868_a",new EntityRayTraceResult(animal));
            ok(!leather.func_200883_f_(helm)&&!animal.func_70027_ad(),"灭火和洗去染料");
        });
        test("ARROW_BLOCKS",()->{
            BlockPos pos=new BlockPos(5,194,12),up=pos.func_177984_a();
            w.func_175656_a(pos,block("minecraft:glass").func_176223_P());
            for(DyeColor dye:DyeColor.values()){
                String color=dye.func_176610_l();
                strike(w,p,"dye_arrow_"+color,pos);
                ok(w.func_180495_p(pos).func_203425_a(block("minecraft:"+color+"_stained_glass")),"玻璃染色 "+color);
            }
            strike(w,p,"extinguishing_arrow",pos);ok(w.func_180495_p(pos).func_203425_a(block("minecraft:glass")),"玻璃褪色");
            w.func_175656_a(pos,Blocks.field_150348_b.func_176223_P());w.func_175656_a(up,Blocks.field_150478_aa.func_176223_P());
            ok(w.func_180495_p(up).func_203425_a(Blocks.field_150478_aa),"火把放置");
            strike(w,p,"extinguishing_arrow",pos);ok(w.func_175623_d(up),"打落火把");
            Object cfg=read(Class.forName("jurassic.ports.BullseyeSettings"),"FIRE");
            Object before=call(cfg,"get");
            try{
                call(cfg,"set",false);strike(w,p,"fire_arrow",pos);ok(w.func_175623_d(up),"禁用点火");
                call(cfg,"set",true);strike(w,p,"fire_arrow",pos);ok(w.func_180495_p(up).func_203425_a(Blocks.field_150480_ab),"允许点火");
            }finally{call(cfg,"set",before);}
            w.func_217377_a(up,false);strike(w,p,"ice_arrow",pos);ok(w.func_180495_p(up).func_203425_a(Blocks.field_150433_aE),"积雪");
            strike(w,p,"fire_arrow",up);ok(w.func_175623_d(up),"融雪");
            Vector3d from=new Vector3d(3.5,194.5,12.5),to=new Vector3d(7.5,194.5,12.5);
            w.func_175656_a(pos,Blocks.field_150355_j.func_176223_P());
            ok((boolean)call(arrow(w,p,"ice_arrow"),"liquid",from,to)&&w.func_180495_p(pos).func_203425_a(Blocks.field_185778_de),"跨格源水凝霜");
            strike(w,p,"fire_arrow",pos);ok(w.func_180495_p(pos).func_203425_a(Blocks.field_150355_j),"霜冰还原水");
            w.func_175656_a(pos,Blocks.field_150432_aD.func_176223_P());
            strike(w,p,"ice_arrow",pos);ok(w.func_180495_p(pos).func_203425_a(Blocks.field_150403_cj),"冰转浮冰");
            strike(w,p,"fire_arrow",pos);ok(w.func_180495_p(pos).func_203425_a(Blocks.field_150432_aD),"浮冰转冰");
            w.func_175656_a(pos,Blocks.field_150353_l.func_176223_P());
            ok((boolean)call(arrow(w,p,"extinguishing_arrow"),"liquid",from,to)&&w.func_180495_p(pos).func_203425_a(Blocks.field_150343_Z),"跨格熔岩变黑曜石");
            w.func_217377_a(pos,false);w.func_217377_a(up,false);
        });
    }
    static void gui(Minecraft mc,int t)throws Exception{
        if(t==256){
            java.lang.reflect.Constructor<?> con=Class.forName("jurassic.ports.BullseyeClient").getDeclaredConstructor(Screen.class);
            con.setAccessible(true);mc.func_147108_a((Screen)con.newInstance((Object)null));return;
        }
        if(t==271){mc.func_147108_a(null);return;}
        ok(mc.field_71462_r!=null&&mc.field_71462_r.getClass().getSimpleName().equals("BullseyeClient"),"配置界面");
        ScreenShotHelper.func_148259_a(mc.field_71412_D,"QA-arrows.png",mc.func_228018_at_().func_198109_k(),mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA arrow "+msg.getString()));
    }
}

