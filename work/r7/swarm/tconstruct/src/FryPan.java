package local.tinker;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.UseAction;
import net.minecraft.util.*;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.helper.ToolAttackUtil;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.item.IModifiableWeapon;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;
import slimeknights.tconstruct.library.tools.nbt.IModifierToolStack;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/** 旧版平底锅是击退武器。满蓄力时只在结算伤害的瞬间点火，供掉落系统判定熟肉。 */
public final class FryPan extends ModifiableItem {
    FryPan() { super(LegacyTools.tool(),LegacyTools.definition("frypan")); }
    @Override public int func_77626_a(ItemStack stack) {return 100;}
    @Override public UseAction func_77661_b(ItemStack stack) {return UseAction.BOW;}
    @Override public ActionResult<ItemStack> func_77659_a(World world,PlayerEntity player,Hand hand) {
        ItemStack stack=player.func_184586_b(hand);
        if(ToolDamageUtil.isBroken(stack)) return ActionResult.func_226251_d_(stack);
        ActionResult<ItemStack> interaction=super.func_77659_a(world,player,hand);
        if(interaction.func_188397_a().func_226246_a_()) return interaction;
        player.func_184598_c(hand);
        return ActionResult.func_226248_a_(stack);
    }
    private static void sound(LivingEntity player,float pitch) {
        player.field_70170_p.func_184133_a(null,player.func_233580_cy_(),LegacyTools.PAN_SOUND.get(),SoundCategory.PLAYERS,1.5f,pitch);
    }
    @Override public boolean dealDamage(IModifierToolStack stack,ToolAttackContext ctx,float damage) {
        if(!ToolAttackUtil.dealDefaultDamage(ctx.getAttacker(),ctx.getTarget(),damage)) return false;
        sound(ctx.getAttacker(),1f);
        return true;
    }
    @Override public void func_77615_a(ItemStack stack,World world,LivingEntity user,int left) {
        super.func_77615_a(stack,world,user,left);
        if(world.field_72995_K || ToolDamageUtil.isBroken(stack)) return;
        final float progress=Math.min(1f,Math.max(0f,(100-left)/30f));
        final Vector3d dir=user.func_70040_Z(), start=user.func_174824_e(1);
        // 截断在首个方块上，避免隔墙命中。只允许命中可攻击的实体。
        Vector3d end=user.func_213324_a(3.2,1,false).func_216347_e();
        EntityRayTraceResult hit=ProjectileHelper.func_221273_a(user,start,end,
            user.func_174813_aQ().func_216361_a(end.func_178788_d(start)).func_186662_g(1),
            e->e.func_70089_S()&&!e.func_175149_v()&&e.func_70067_L(),start.func_72436_e(end));
        if(hit==null) return;
        final Entity target=hit.func_216348_a();
        if(target instanceof PlayerEntity && user instanceof PlayerEntity && !((PlayerEntity)user).func_96122_a((PlayerEntity)target)) return;
        // 仅为本次攻击提供蓄力值，不修改公共武器属性或主手装备。
        ToolAttackUtil.attackEntity(new IModifiableWeapon() {
            @Override public boolean dealDamage(IModifierToolStack tool,ToolAttackContext ctx,float damage) {
                boolean cook=progress>=1 && !target.func_70027_ad();
                if(cook) target.func_70015_d(1);
                try {
                    if(!ToolAttackUtil.dealDefaultDamage(user,target,damage+progress*5)) return false;
                } finally {
                    if(cook) target.func_70066_B();
                }
                double strength=.1+2.5*progress*progress;
                target.func_70024_g(dir.field_72450_a*strength,dir.field_72448_b*strength/3+.1+.4*progress,dir.field_72449_c*strength);
                target.field_70133_I=true;
                sound(user,.7f);
                return true;
            }
        },ToolStack.from(stack),user,user.func_184600_cs(),target,ToolAttackUtil.NO_COOLDOWN,false);
    }
}
