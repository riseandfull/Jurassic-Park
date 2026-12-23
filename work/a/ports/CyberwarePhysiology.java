package jurassic.local;

import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.horse.HorseEntity;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import static jurassic.local.Cyberware.*;
import static jurassic.local.CyberwareAnatomy.*;

/** 原版储氧和发电计数随义体拆装。损伤和供电时刻随身体保存，用世界时间避免重新登录重置。 */
@Mod.EventBusSubscriber(modid="cyberware")
public final class CyberwarePhysiology {
    private CyberwarePhysiology(){}
    static CompoundNBT settings(CompoundNBT d,String key){
        String name="ware_"+key;
        if(!d.func_150297_b(name,10))d.func_218657_a(name,stack(key).func_77955_b(new CompoundNBT()));
        CompoundNBT ware=d.func_74775_l(name);
        if(!ware.func_150297_b("tag",10))ware.func_218657_a("tag",new CompoundNBT());
        return ware.func_74775_l("tag");
    }
    static int air(CompoundNBT d){
        if(!has(d,"oxygen"))return -1;
        CompoundNBT tag=settings(d,"oxygen");
        return tag.func_150297_b("air",99)?Math.max(0,Math.min(900,tag.func_74762_e("air"))):900;
    }
    static void breathe(PlayerEntity p,CompoundNBT d){
        int reserve=air(d);
        if(reserve<0||!present(d,3))return;
        int now=p.func_70086_ai(),full=p.func_205010_bg();
        if(now<full&&reserve>0){
            int n=Math.min(full-now,reserve);p.func_70050_g(now+n);
            settings(d,"oxygen").func_74768_a("air",reserve-n);
        }else if(now==full&&reserve<900)settings(d,"oxygen").func_74768_a("air",reserve+1);
    }
    static int consumption(String key,int n){
        switch(key){
            case "cybereyes":case "contextualizer":return 1;
            case "cyberheart":case "reflexes":return 2;
            case "platelets":case "muscles":return 3;
            case "medkit":return 7;
            case "matrix":return 8;
            case "left_arm":case "right_arm":case "left_leg":case "right_leg":return 10;
            case "hyperoxygenation":return Math.min(3,Math.max(1,n));
            case "adrenaline":return 150;
            case "defibrillator":return 500;
            default:return 0;
        }
    }
    static int production(String key){
        switch(key){case "coupler":return 6;case "solar_skin":return 4;case "metabolic":return 25;default:return 0;}
    }
    static void generate(PlayerEntity p,CompoundNBT d){
        if(has(d,"creative_battery")){change(d,capacity(d));return;}
        if(has(d,"solar_skin")&&p.field_70170_p.func_72935_r()&&p.field_70170_p.func_226660_f_(p.func_233580_cy_().func_177984_a()))
            change(d,production("solar_skin"));
        if(has(d,"coupler"))change(d,production("coupler"));
        int food=p.func_71024_bL().func_75116_a();
        if(has(d,"metabolic")&&(food>0||p.func_184812_l_())&&capacity(d)-power(d)>=production("metabolic")){
            CompoundNBT tag=settings(d,"metabolic");
            int wait=tag.func_150297_b("toRemove",99)?Math.max(0,Math.min(54,tag.func_74762_e("toRemove"))):54;
            if(!p.func_184812_l_()&&wait==0){p.func_71024_bL().func_75114_a(food-1);wait=54;}
            else if(wait>0)wait--;
            tag.func_74768_a("toRemove",wait);
            change(d,production("metabolic"));
        }
    }
    static boolean paid(CompoundNBT d,String key,long now){
        return has(d,key)&&d.func_74763_f("until_"+key)>now;
    }
    static void feed(CompoundNBT d,String key,long now){
        if(!has(d,key))return;
        if(use(d,key,consumption(key,rank(d,key))))d.func_74772_a("until_"+key,now+20);
        else d.func_82580_o("until_"+key);
    }
    static void emergency(PlayerEntity p,CompoundNBT d){
        if(!has(d,"adrenaline"))return;
        CompoundNBT tag=settings(d,"adrenaline");
        boolean low=p.func_110138_aP()>8&&p.func_110143_aJ()<8;
        if(low&&!tag.func_74767_n("wasBelow")&&use(d,"adrenaline",150)){
            boost(p,Effects.field_76424_c,600,0);boost(p,Effects.field_76420_g,600,0);
        }
        if(low!=tag.func_74767_n("wasBelow"))tag.func_74757_a("wasBelow",low);
    }
    static void heal(PlayerEntity p,CompoundNBT d,long now){
        float hp=p.func_110143_aJ(),max=p.func_110138_aP();
        if(paid(d,"platelets",now)&&hp>=max*.8f&&hp<max){
            if(!d.func_74764_b("plateletStart"))d.func_74772_a("plateletStart",now);
            else if(now-d.func_74763_f("plateletStart")>=40){
                p.func_70691_i(1);d.func_74772_a("plateletStart",now);
            }
        }else d.func_82580_o("plateletStart");
        if(paid(d,"medkit",now)&&d.func_74760_g("lastWound")>0&&now>=d.func_74763_f("repairAt")){
            float last=Math.min(max,d.func_74760_g("lastWound"));
            d.func_82580_o("lastWound");d.func_82580_o("repairAt");
            if(p.func_110143_aJ()<max){
                p.func_70691_i(last);
                if(p.field_70170_p instanceof ServerWorld)((ServerWorld)p.field_70170_p).func_195598_a(ParticleTypes.field_197633_z,
                    p.func_226277_ct_(),p.func_226278_cu_()+1,p.func_226281_cx_(),5,.3,.35,.3,.02);
            }
        }
    }
    // 1.16.5 的 LivingDamageEvent 位于护甲、药水与吸收结算后，无需重算护甲或重复损耗耐久。
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void damage(LivingDamageEvent event){
        if(!(event.getEntityLiving() instanceof PlayerEntity)||event.getAmount()<=0)return;
        PlayerEntity p=(PlayerEntity)event.getEntityLiving();
        if(p.field_70170_p.field_72995_K)return;
        CompoundNBT d=data(p,false);
        if(!has(d,"medkit"))return;
        d.func_74776_a("lastWound",event.getAmount());
        d.func_74772_a("repairAt",p.field_70170_p.func_82737_E()+100);
    }
    static boolean revive(PlayerEntity p,CompoundNBT d){
        if(!use(d,"defibrillator",500))return false;
        set(d,"defibrillator",ItemStack.field_190927_a,0);
        change(d,0);d.func_82580_o("cooldown");
        p.func_70606_j(p.func_110138_aP()/3f);sync(p,d);return true;
    }
    static void forget(CompoundNBT d,String key){
        d.func_82580_o("until_"+key);
        if(key.equals("platelets"))d.func_82580_o("plateletStart");
        if(key.equals("medkit")){d.func_82580_o("repairAt");d.func_82580_o("lastWound");}
    }
    static void tick(PlayerEntity p,CompoundNBT d){
        long now=p.field_70170_p.func_82737_E();
        if(has(d,"oxygen"))breathe(p,d);
        if(p.field_70173_aa%20==0){
            feed(d,"platelets",now);feed(d,"medkit",now);
            if(p.func_70051_ag()&&!p.func_70090_H()&&p.func_233570_aj_())feed(d,"hyperoxygenation",now);
        }
        if(has(d,"adrenaline"))emergency(p,d);
        if(has(d,"platelets")||has(d,"medkit"))heal(p,d,now);
        if(has(d,"spurs")&&p.func_184187_bx() instanceof HorseEntity)boost((HorseEntity)p.func_184187_bx(),Effects.field_76424_c,2,5);
    }
    static int signals(PlayerEntity p,CompoundNBT d){
        int reserve=air(d);
        int oxygen=paid(d,"hyperoxygenation",p.field_70170_p.func_82737_E())?rank(d,"hyperoxygenation"):0;
        return ((reserve+1)<<10)|(oxygen<<5);
    }
    static void lift(PlayerEntity p,CompoundNBT d){
        if(!has(d,"jump"))return;
        int n=(has(d,"left_leg")?1:0)+(has(d,"right_leg")?1:0);if(n==0)return;
        if(p.func_225608_bj_()){
            Vector3d v=p.func_70676_i(.5f);
            double y=Math.max(v.field_72448_b,Math.abs(v.field_72450_a+v.field_72449_c));
            p.func_70024_g(n*v.field_72450_a,n*y/3,n*v.field_72449_c);
        }else p.func_70024_g(0,n*.1375,0);
    }
    @SubscribeEvent public static void jump(LivingEvent.LivingJumpEvent event){
        if(event.getEntityLiving() instanceof PlayerEntity){
            PlayerEntity p=(PlayerEntity)event.getEntityLiving();
            if(!p.func_175149_v())lift(p,data(p,false));
        }
    }
    static final Map<PlayerEntity,Map<Effect,EffectInstance>> BEFORE=new WeakHashMap<>();
    static void remember(PlayerEntity p){
        Map<Effect,EffectInstance> before=new HashMap<>();
        for(EffectInstance cur:p.func_70651_bq())if(cur.func_188419_a().func_220303_e()==EffectType.HARMFUL)
            before.put(cur.func_188419_a(),new EffectInstance(cur));
        BEFORE.put(p,before);
    }
    static void filter(PlayerEntity p){
        Map<Effect,EffectInstance> before=BEFORE.remove(p);
        if(before==null||!has(data(p,false),"liver_filter"))return;
        for(EffectInstance cur:new ArrayList<>(p.func_70651_bq())){
            Effect type=cur.func_188419_a();if(type.func_220303_e()!=EffectType.HARMFUL)continue;
            EffectInstance old=before.get(type);
            if(old!=null&&old.func_76458_c()>=cur.func_76458_c()&&old.func_76459_b()>=cur.func_76459_b())continue;
            p.func_195063_d(type);if(old!=null)p.func_195064_c(old);
        }
    }
    @SubscribeEvent public static void eating(LivingEntityUseItemEvent.Tick e){
        if(!(e.getEntityLiving() instanceof PlayerEntity)||e.getEntityLiving().field_70170_p.field_72995_K)return;
        PlayerEntity p=(PlayerEntity)e.getEntityLiving();UseAction action=e.getItem().func_77975_n();
        if((action==UseAction.EAT||action==UseAction.DRINK)&&has(data(p,false),"liver_filter"))remember(p);
        else BEFORE.remove(p);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST) public static void ate(LivingEntityUseItemEvent.Finish e){
        if(!e.getEntityLiving().field_70170_p.field_72995_K&&e.getEntityLiving() instanceof PlayerEntity)filter((PlayerEntity)e.getEntityLiving());
    }
    @SubscribeEvent public static void interrupted(LivingEntityUseItemEvent.Stop e){
        if(!e.getEntityLiving().field_70170_p.field_72995_K)BEFORE.remove(e.getEntityLiving());
    }
}
