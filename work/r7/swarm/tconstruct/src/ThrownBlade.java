package local.tinker;

import java.util.Objects;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileItemEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.network.datasync.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.NetworkHooks;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

/** 投出时冻结材料与强化，命中后不借用玩家切换到的武器。只有实际扣除的弹量可以在落地后取回。 */
public final class ThrownBlade extends ProjectileItemEntity {
    private static final DataParameter<Boolean> STUCK=EntityDataManager.func_187226_a(ThrownBlade.class,DataSerializers.field_187198_h);
    private boolean paid;
    private int age;
    public ThrownBlade(EntityType<? extends ThrownBlade> type,World world) {super(type,world);}
    ThrownBlade(World world,PlayerEntity player,ItemStack copy,boolean paid) {
        super(LegacyTools.PROJECTILE.get(),player,world);
        func_213884_b(copy);
        this.paid=paid;
        Vector3d dir=player.func_70040_Z();
        func_70186_c(dir.field_72450_a,dir.field_72448_b,dir.field_72449_c,2.1f,0);
    }
    @Override protected Item func_213885_i() {return LegacyTools.SHURIKEN.get();}
    @Override protected float func_70185_h() {return (age/10)*.04f;}
    @Override public IPacket<?> func_213297_N() {return NetworkHooks.getEntitySpawningPacket(this);}
    @Override protected void func_70088_a() {
        super.func_70088_a();
        func_184212_Q().func_187214_a(STUCK,false);
    }
    @Override public void func_70071_h_() {
        if(++age>1200) {func_70106_y();return;}
        if(func_184212_Q().func_187225_a(STUCK)) return;
        super.func_70071_h_();
        if(func_184212_Q().func_187225_a(STUCK)) func_213293_j(0,0,0);
        else func_213317_d(func_213322_ci().func_186678_a(.96));
    }
    @Override protected void func_230299_a_(BlockRayTraceResult hit) {
        super.func_230299_a_(hit);
        func_184212_Q().func_187227_b(STUCK,true);
        Vector3d point=hit.func_216347_e().func_178788_d(func_213322_ci().func_72432_b().func_186678_a(.06));
        func_70107_b(point.field_72450_a,point.field_72448_b,point.field_72449_c);
        func_213293_j(0,0,0);
    }
    @Override protected void func_213868_a(EntityRayTraceResult hit) {
        if(field_70170_p.field_72995_K) return;
        Entity target=hit.func_216348_a(),owner=func_234616_v_();
        if(owner instanceof LivingEntity && target instanceof LivingEntity && target!=owner &&
           (!(owner instanceof PlayerEntity) || !(target instanceof PlayerEntity) || ((PlayerEntity)owner).func_96122_a((PlayerEntity)target))) {
            LivingEntity attacker=(LivingEntity)owner, victim=(LivingEntity)target;
            ToolStack tool=ToolStack.from(func_213882_k());
            ToolAttackContext context=new ToolAttackContext(attacker,attacker instanceof PlayerEntity ? (PlayerEntity)attacker:null,
                Hand.MAIN_HAND,target,victim,false,1,false);
            float base=tool.getStats().getFloat(ToolStats.ATTACK_DAMAGE)+1,damage=base,knockback=0;
            for(ModifierEntry mod:tool.getModifierList())
                damage=mod.getModifier().getEntityDamage(tool,mod.getLevel(),context,base,damage);
            for(ModifierEntry mod:tool.getModifierList())
                knockback=mod.getModifier().beforeEntityHit(tool,mod.getLevel(),context,damage,0,knockback);
            float life=victim.func_110143_aJ();
            if(target.func_70097_a(DamageSource.func_76356_a(this,owner),damage)) {
                if(knockback>0) victim.func_233627_a_(knockback,-func_213322_ci().field_72450_a,-func_213322_ci().field_72449_c);
                for(ModifierEntry mod:tool.getModifierList())
                    mod.getModifier().afterEntityHit(tool,mod.getLevel(),context,life-victim.func_110143_aJ());
            } else for(ModifierEntry mod:tool.getModifierList())
                mod.getModifier().failedEntityHit(tool,mod.getLevel(),context);
        }
        func_70106_y();
    }
    @Override public void func_70100_b_(PlayerEntity player) {
        if(field_70170_p.field_72995_K || !func_184212_Q().func_187225_a(STUCK) || field_70128_L) return;
        if(!paid) {if(player.field_71075_bZ.field_75098_d) func_70106_y();return;}
        ItemStack ref=func_213882_k();
        for(int i=0;i<player.field_71071_by.func_70302_i_();i++) {
            ItemStack stack=player.field_71071_by.func_70301_a(i);
            if(stack.func_77973_b()!=ref.func_77973_b() || ToolDamageUtil.getCurrentDamage(stack)<=0) continue;
            CompoundNBT a=ref.func_196082_o(), b=stack.func_196082_o();
            if(!Objects.equals(a.func_74781_a("tic_materials"),b.func_74781_a("tic_materials")) ||
               !Objects.equals(a.func_74781_a("tic_upgrades"),b.func_74781_a("tic_upgrades"))) continue;
            paid=false;
            ToolDamageUtil.repair(ToolStack.from(stack),1);
            player.func_71001_a(this,1);
            func_70106_y();
            return;
        }
    }
    @Override public void func_213281_b(CompoundNBT tag) {
        super.func_213281_b(tag);
        tag.func_74757_a("Paid",paid);
        tag.func_74757_a("Landed",func_184212_Q().func_187225_a(STUCK));
        tag.func_74768_a("Age",age);
    }
    @Override public void func_70037_a(CompoundNBT tag) {
        super.func_70037_a(tag);
        paid=tag.func_74767_n("Paid");
        func_184212_Q().func_187227_b(STUCK,tag.func_74767_n("Landed"));
        age=tag.func_74762_e("Age");
    }
}
