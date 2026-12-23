package local.tinker;

import net.minecraft.entity.LivingEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.*;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import slimeknights.tconstruct.gadgets.TinkerGadgets;
import slimeknights.tconstruct.library.utils.SlimeBounceHandler;

/** 老配方的零护甲轻靴。保留新版官方可强化史莱姆靴和浇铸途径。 */
final class OldSlimeBoots extends ArmorItem {
    enum Slime implements IArmorMaterial {
        GREEN;
        @Override public int func_200896_a(EquipmentSlotType slot){return 0;}
        @Override public int func_200902_b(EquipmentSlotType slot){return 0;}
        @Override public int func_200900_a(){return 0;}
        @Override public SoundEvent func_200899_b(){return SoundEvents.field_187719_p;}
        @Override public Ingredient func_200898_c(){return Ingredient.field_193370_a;}
        @Override public String func_200897_d(){return LegacyTools.ID+":slime";}
        @Override public float func_200901_e(){return 0;}
        @Override public float func_230304_f_(){return 0;}
    }
    OldSlimeBoots(){super(Slime.GREEN,EquipmentSlotType.FEET,new Item.Properties().func_200916_a(TinkerGadgets.TAB_GADGETS));}
    static void onFall(LivingFallEvent e){
        LivingEntity actor=e.getEntityLiving();
        if(actor==null||!(actor.func_184582_a(EquipmentSlotType.FEET).func_77973_b() instanceof OldSlimeBoots))return;
        if(actor.func_225608_bj_()){
            e.setDamageMultiplier(.1f);
            return;
        }
        if(e.getDistance()<=2)return;
        Vector3d v=actor.func_213322_ci();
        // 服务端玩家偶尔先清掉了竖向速度，按落距和当前重力还原落地速度。
        double speed=-v.field_72448_b;
        if(speed<=.01)speed=Math.sqrt(Math.max(0,2*actor.func_233637_b_((net.minecraft.entity.ai.attributes.Attribute)ForgeMod.ENTITY_GRAVITY.get())*e.getDistance()));
        double bounce=speed*.9;
        actor.func_213293_j(v.field_72450_a/.95,bounce,v.field_72449_c/.95);
        actor.field_70160_al=true;
        actor.field_70133_I=true;
        actor.func_230245_c_(false);
        actor.field_70143_R=0;
        e.setDamageMultiplier(0);
        e.setDistance(0);
        if(!actor.field_70170_p.field_72995_K)e.setCanceled(true);
        SlimeBounceHandler.addBounceHandler(actor,bounce);
        actor.func_184185_a(SoundEvents.field_187886_fs,1,1);
    }
}
