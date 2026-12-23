package local.tinker;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.helper.ToolAttackUtil;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.nbt.IModifierToolStack;
import slimeknights.tconstruct.tools.item.small.SwordTool;

/** 旧版长剑与刺剑共享剑刃，护手决定右键动作与伤害类型。 */
public final class LegacySword extends SwordTool {
    private final boolean rapier;
    private static final class Piercing extends EntityDamageSource {
        Piercing(LivingEntity user) {
            super(user instanceof PlayerEntity ? "player" : "mob",user);
            func_76348_h();
        }
    }
    LegacySword(boolean rapier) {
        super(LegacyTools.sword(),LegacyTools.definition(rapier ? "rapier" : "longsword"));
        this.rapier=rapier;
    }
    @Override public ActionResult<ItemStack> func_77659_a(World world,PlayerEntity player,Hand hand) {
        ItemStack stack=player.func_184586_b(hand);
        if(ToolDamageUtil.isBroken(stack)) return ActionResult.func_226251_d_(stack);
        ActionResult<ItemStack> interaction=super.func_77659_a(world,player,hand);
        if(interaction.func_188397_a().func_226246_a_()) return interaction;
        if(rapier) {
            if(player.func_233570_aj_()) leap(player,-.5,.32,.1f);
        } else player.func_184598_c(hand);
        return ActionResult.func_226248_a_(stack);
    }
    private static void leap(LivingEntity player,double speed,double height,float cost) {
        if(player instanceof PlayerEntity) ((PlayerEntity)player).func_71020_j(cost);
        Vector3d dir=player.func_70040_Z();
        player.func_213293_j(dir.field_72450_a*speed,player.func_213322_ci().field_72448_b+height,dir.field_72449_c*speed);
        player.field_70133_I=true;
    }
    @Override public int func_77626_a(ItemStack stack) { return rapier ? super.func_77626_a(stack) : 200; }
    @Override public void func_77615_a(ItemStack stack,World world,LivingEntity player,int left) {
        super.func_77615_a(stack,world,player,left);
        int ticks=200-left;
        if(!rapier && ticks>5 && !ToolDamageUtil.isBroken(stack)) {
            player.func_70031_b(true);
            leap(player,Math.min(.925,.05*ticks),Math.min(.56,.02*ticks+.2),.2f);
        }
    }
    @Override public boolean dealDamage(IModifierToolStack stack,ToolAttackContext ctx,float damage) {
        LivingEntity attacker=ctx.getAttacker();
        Entity target=ctx.getTarget();
        if(!rapier || !(target instanceof LivingEntity)) return ToolAttackUtil.dealDefaultDamage(attacker,target,damage);
        // 先让普通段通过护甲和其他模组的伤害事件。完全格挡或取消时不追加第二段。
        Vector3d before=target.func_213322_ci();
        if(!ToolAttackUtil.dealDefaultDamage(attacker,target,damage*.5f)) return false;
        if(target.func_70089_S()) {
            target.field_70172_ad=0;
            target.func_70097_a(new Piercing(attacker),damage*.5f);
        }
        Vector3d after=target.func_213322_ci();
        target.func_213317_d(before.func_178787_e(after.func_178788_d(before).func_186678_a(.6)));
        return true;
    }
}
