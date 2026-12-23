package local.tinker;

import net.minecraft.entity.*;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.*;
import slimeknights.tconstruct.library.tools.helper.ToolAttackUtil;

/** 复刻旧 TinkerPotion 的隐藏效果。状态随实体存档，离开世界不保留实体引用。 */
final class OldMaterialEffects extends Effect {
    static final class Source extends DamageSource {
        Source(String id){super(id);}
        DamageSource pierce(){return func_76348_h();}
    }
    private static final DeferredRegister<Effect> EFFECTS=DeferredRegister.create(ForgeRegistries.POTIONS,LegacyTools.ID);
    static final RegistryObject<Effect> MAGNET=EFFECTS.register("iron_magnet",()->new OldMaterialEffects(EffectType.BENEFICIAL,0xb1b1b1));
    static final RegistryObject<Effect> BONE=EFFECTS.register("bone_splinter",()->new OldMaterialEffects(EffectType.HARMFUL,0xf1f1dc));
    static final RegistryObject<Effect> MOMENTUM=EFFECTS.register("cobalt_momentum",()->new OldMaterialEffects(EffectType.BENEFICIAL,0x3989dc));
    static final RegistryObject<Effect> BLEED=EFFECTS.register("steel_bleeding",()->new OldMaterialEffects(EffectType.HARMFUL,0xb41a14));
    OldMaterialEffects(EffectType type,int rgb){super(type,rgb);}
    static void init(IEventBus bus){EFFECTS.register(bus);}
    @Override public boolean shouldRender(EffectInstance instance){return false;}
    @Override public boolean shouldRenderHUD(EffectInstance instance){return false;}
    @Override public boolean shouldRenderInvText(EffectInstance instance){return false;}
    static int level(LivingEntity entity,RegistryObject<Effect> type,int empty){
        EffectInstance instance=entity.func_70660_b(type.get());
        return instance==null?empty:instance.func_76458_c();
    }
    static void apply(LivingEntity entity,RegistryObject<Effect> type,int ticks,int level){
        if(!entity.field_70170_p.field_72995_K&&entity.func_70089_S())
            entity.func_195064_c(new EffectInstance(type.get(),ticks,level,false,false,false));
    }
    @Override public boolean func_76397_a(int ticks,int amplifier){
        return ticks>0&&((this==MAGNET.get()&&ticks%2==0)||(this==BLEED.get()&&ticks%15==0));
    }
    @Override public void func_76394_a(LivingEntity entity,int level){
        if(entity.field_70170_p.field_72995_K)return;
        if(this==MAGNET.get()){
            double r=1.8+.3*level;
            Vector3d target=entity.func_213303_ch();
            AxisAlignedBB area=new AxisAlignedBB(target,target).func_186662_g(r);
            int pulled=0;
            for(ItemEntity item:entity.field_70170_p.func_175647_a(ItemEntity.class,area,Entity::func_70089_S)){
                if(item.func_92059_d().func_190926_b())continue;
                Vector3d force=target.func_178788_d(item.func_213303_ch()).func_72432_b().func_186678_a(.07);
                item.func_70024_g(force.field_72450_a,force.field_72448_b,force.field_72449_c);
                if(++pulled>=201)break;
            }
        }else if(this==BLEED.get()){
            LivingEntity last=entity.func_110144_aD();
            DamageSource source=last==null?new Source("tconstruct.bleed"):new EntityDamageSource("tconstruct.bleed",last);
            int delay=entity.field_70172_ad;
            try{ToolAttackUtil.attackEntitySecondary(source,(level+1)/3f,entity,entity,true);}
            finally{entity.field_70172_ad=delay;}
            if(entity.field_70170_p instanceof net.minecraft.world.server.ServerWorld)
                ((net.minecraft.world.server.ServerWorld)entity.field_70170_p).func_195598_a(net.minecraft.particles.ParticleTypes.field_197615_h,
                    entity.func_226277_ct_(),entity.func_226283_e_(.5),entity.func_226281_cx_(),1,.1,.1,.1,.2);
        }
    }
}
