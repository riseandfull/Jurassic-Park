package jurassic.local;

import java.util.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.event.entity.player.PlayerDestroyItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.registries.*;

final class ShieldsRules {
    static final String ID="apple_shields";
    static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,ID);
    static final RegistryObject<SoundEvent> CRUNCH=sound("apple_crunch"), SPLAT=sound("apple_splat");
    static RegistryObject<SoundEvent> sound(String key){return SOUNDS.register(key,()->new SoundEvent(new ResourceLocation(ID,key)));}
    static final ForgeConfigSpec.Builder b=new ForgeConfigSpec.Builder();
    static ForgeConfigSpec.IntValue number(String key,int value,int min,int max){return b.defineInRange(key,value,min,max);}
    static final ForgeConfigSpec.IntValue[] DURABILITY={
        number("redDurability",336,1,1000000),number("goldDurability",504,1,1000000),
        number("enchantedDurability",672,1,1000000),number("whiteDurability",504,1,1000000),
        number("capacity",10000,1,1000000000)
    };
    static final ForgeConfigSpec.IntValue GOLD_TIME=number("goldSeconds",8,1,86400), GOLD=number("goldHeal",1,0,1000000),
        MAGIC_TIME=number("enchantedSeconds",4,1,86400), MAGIC=number("enchantedHeal",1,0,1000000), COST=number("energyPerDamage",20,1,1000000);
    static final ForgeConfigSpec.BooleanValue BREAK=b.comment("启用旧版格挡耗尽电量时碎裂的规则。关闭时保留空盾以便重新充电。").define("breakOnEmpty",true);
    static final ForgeConfigSpec SPEC=b.build();
    static final Map<Entity,Integer> broken=new WeakHashMap<>();
    static void register(){
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON,SPEC);
        MinecraftForge.EVENT_BUS.register(ShieldsRules.class);
    }
    @SubscribeEvent public static void sound(PlaySoundAtEntityEvent e){
        Entity p=e.getEntity();
        if(!(p instanceof PlayerEntity))return;
        if(e.getSound()==SoundEvents.field_187767_eL && ((PlayerEntity)p).func_184607_cu().func_77973_b() instanceof Shields.AppleShield)e.setSound(CRUNCH.get());
        if(e.getSound()==SoundEvents.field_187769_eM){
            Integer tick;
            synchronized(broken){tick=broken.remove(p);}
            if(tick!=null&&tick.intValue()==p.field_70173_aa)e.setSound(SPLAT.get());
        }
    }
    static void remember(Entity p){synchronized(broken){broken.put(p,p.field_70173_aa);}}
    @SubscribeEvent public static void destroyed(PlayerDestroyItemEvent e){
        if(e.getOriginal().func_77973_b() instanceof Shields.AppleShield){
            Entity p=e.getEntity();
            synchronized(broken){broken.put(p,p.field_70173_aa);}
        }
    }
    @SubscribeEvent public static void repair(AnvilUpdateEvent e){
        ItemStack left=e.getLeft(),right=e.getRight();
        if(!(left.func_77973_b() instanceof Shields.AppleShield)||right.func_190926_b())return;
        Shields.AppleShield shield=(Shields.AppleShield)left.func_77973_b();
        if(!shield.func_82789_a(left,right))return;
        ItemStack out=left.func_77946_l();
        int part=Math.max(1,shield.limit()/3);
        if(shield instanceof Shields.EnergyShield){
            int old=Shields.power(left);
            if(old>=shield.limit()){e.setCanceled(true);return;}
            Shields.charge(out,old+part);
        }else{
            if(!left.func_77951_h()){e.setCanceled(true);return;}
            out.func_196085_b(Math.max(0,left.func_77952_i()-part));
        }
        String name=e.getName();
        if(name!=null&&!name.trim().isEmpty()&&!name.equals(left.func_200301_q().getString()))out.func_200302_a(new StringTextComponent(name));
        e.setMaterialCost(1);
        e.setCost(3);
        e.setOutput(out);
    }
}
