package local.test;
import java.lang.reflect.*;
import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.*;
import net.minecraft.block.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.registries.ForgeRegistries;

public class Checks {
    static Object read(Object o,String name)throws Exception{
        Class<?> c=o instanceof Class?(Class<?>)o:o.getClass();
        for(;c!=null;c=c.getSuperclass()){
            try{Field f=c.getDeclaredField(name);f.setAccessible(true);return f.get(o instanceof Class?null:o);}catch(NoSuchFieldException ex){}
        }
        throw new NoSuchFieldException(name);
    }
    static void write(Object o,String name,Object value)throws Exception{
        Class<?> c=o.getClass();Field f=c.getDeclaredField(name);f.setAccessible(true);f.set(o,value);
    }
    static Object call(Object o,String name,Object... args)throws Exception{
        Class<?> c=o instanceof Class?(Class<?>)o:o.getClass();
        for(;c!=null;c=c.getSuperclass())for(Method m:c.getDeclaredMethods())if(m.getName().equals(name)&&m.getParameterCount()==args.length){
            try{m.setAccessible(true);return m.invoke(o instanceof Class?null:o,args);}catch(IllegalArgumentException bad){}
        }
        throw new NoSuchMethodException(name);
    }
    static void ok(boolean b,String message){if(!b)throw new AssertionError(message);}
    static Item item(String id){return ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));}
    static ItemStack stack(String id){return new ItemStack(item(id));}
    static Block block(String id){return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));}
    static Entity make(String id,ServerWorld w){return ForgeRegistries.ENTITIES.getValue(new ResourceLocation(id)).func_200721_a(w);}
    interface Case {void check() throws Exception;}
    static void test(String title,Case run){
        try{run.check();System.out.println("JC_QA "+title+" OK");}
        catch(Throwable err){System.out.println("JC_QA "+title+" FAILURE "+err);err.printStackTrace();}
    }
    static void run(ServerWorld w,PlayerEntity p){
        test("DINO_LIFE",()->life(w,p));
        test("DINO_ATTACK",()->attack(w,p));
    }
    static void life(ServerWorld w,PlayerEntity p)throws Exception{
        for(String name:new String[]{"brachiosaurus","dilophosaurus","gallimimus","parasaurolophus","triceratops","tyrannosaurus","velociraptor"}){
            AgeableEntity d=(AgeableEntity)make("jurassicraft:"+name,w);
            Object life=read(d,"life");ItemStack egg=stack("jurassicraft:"+name+"_hatched_egg");
            egg.func_196082_o().func_74757_a("Gender",true);
            call(life,"spawn",egg,p,false);boolean wild=name.equals("brachiosaurus")||name.equals("tyrannosaurus");
            ok((read(life,"owner")==null)==wild&&d.func_70874_b()==-(int)read(life,"full")&&d.func_70631_g_(),"认主及幼龄 "+name);
            if(!wild){call(life,"changeOrder",p,1);ok((int)read(life,"order")==1,"跟随");}
            IInventory bag=(IInventory)read(life,"bag");int last=bag.func_70302_i_()-1;bag.func_70299_a(last,new ItemStack(Items.field_151045_i,3));
            d.func_70873_a(-100);call(life,"grow");
            ok(!d.func_70631_g_()&&(int)call(life,"stage")==3,"成长 "+name);
            CompoundNBT tag=d.func_189511_e(new CompoundNBT());
            AgeableEntity other=(AgeableEntity)make("jurassicraft:"+name,w);
            other.func_70020_e(tag);Object copy=read(other,"life");
            ok(((IInventory)read(copy,"bag")).func_70301_a(last).func_190916_E()==3&&tag.func_74767_n("IsMale")&&Objects.equals(read(copy,"owner"),read(life,"owner")),"背包与性别存读");
        }
        LivingEntity body=(LivingEntity)make("jurassicraft:triceratops",w);
        body.func_70012_b(p.func_226277_ct_()+10,160,p.func_226281_cx_(),0,0);
        body.func_70097_a(DamageSource.field_76377_j,500);
        Object carcass=read(body,"life");int n=(int)read(carcass,"remaining");
        ok(n>=1&&(boolean)call(carcass,"dead"),"遗骸状态");
        LivingEntity eater=(LivingEntity)make("jurassicraft:tyrannosaurus",w);
        call(carcass,"harvest",DamageSource.func_76358_a(eater));ok((int)read(carcass,"remaining")==n-1,"取食遗骸");
        for(int i=0;i<6;i++)call(carcass,"tick",0);
        ok((boolean)call(carcass,"harvest",DamageSource.func_76358_a(eater))&&(int)read(carcass,"remaining")==n-2,"再次取食遗骸");
    }
    static void attack(ServerWorld w,PlayerEntity p)throws Exception{
        LivingEntity target=EntityType.field_200796_j.func_200721_a(w);
        target.func_70012_b(p.func_226277_ct_(),160,p.func_226281_cx_()-6,0,0);
        MobEntity r=(MobEntity)make("jurassicraft:velociraptor",w);
        r.func_70012_b(p.func_226277_ct_(),160,p.func_226281_cx_()-.5,0,0);
        // 重读联测世界后，原实验室可能横在捕猎路径上，单独检查旧点视线再使用上空测试通道。
        if(!r.func_70685_l(target))System.out.println("JC_QA DINO_LANE 旧测试位置视线被挡");
        int y=240;
        target.func_70012_b(p.func_226277_ct_(),y,p.func_226281_cx_()-6,0,0);
        r.func_70012_b(p.func_226277_ct_(),y,p.func_226281_cx_()-.5,0,0);
        ok(r.func_70685_l(target),"捕猎通道视线");
        r.func_230245_c_(true);r.func_70624_b(target);
        Class<?> actions=Class.forName("local.jurassic.Behaviour");
        call(actions,"special",r);
        ok((int)read(read(r,"life"),"attackDelay")==45,"扑击预备");
        write(read(r,"life"),"attackDelay",37);call(actions,"special",r);ok(r.func_213322_ci().field_72448_b>0,"扑击起跳");
        MobEntity spitter=(MobEntity)make("jurassicraft:dilophosaurus",w);
        net.minecraft.entity.projectile.ProjectileEntity venom=(net.minecraft.entity.projectile.ProjectileEntity)make("jurassicraft:venom",w);
        spitter.func_70012_b(p.func_226277_ct_(),y,p.func_226281_cx_()-1,0,0);
        ok(w.func_217376_c(spitter),"喷毒源加入世界");
        venom.func_212361_a(spitter);ok(venom.func_234616_v_()==spitter,"投射物来源");
        call(venom,"func_70227_a",new EntityRayTraceResult(target));spitter.func_70106_y();
        ok(target.func_70644_a(Effects.field_76440_q)&&target.func_70644_a(Effects.field_76431_k)&&target.func_110143_aJ()<target.func_110138_aP(),"喷毒命中 "+target.func_110143_aJ()+" "+target.func_70651_bq());
    }
}
