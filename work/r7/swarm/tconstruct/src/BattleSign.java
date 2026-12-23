package local.tinker;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.UseAction;
import net.minecraft.util.*;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/** 正面投射物在命中前改向。物理伤害保留七成，反弹原值的三成半。 */
@Mod.EventBusSubscriber(modid=LegacyTools.ID)
public final class BattleSign extends ModifiableItem {
    BattleSign() {super(LegacyTools.tool(),LegacyTools.definition("battlesign"));}
    private static final ThreadLocal<ItemStack> RESOLVING=new ThreadLocal<>();
    @Override public int func_77626_a(ItemStack stack) {return 72000;}
    @Override public UseAction func_77661_b(ItemStack stack) {return RESOLVING.get()==stack ? UseAction.NONE : UseAction.BLOCK;}
    @Override public ActionResult<ItemStack> func_77659_a(World world,PlayerEntity player,Hand hand) {
        ItemStack stack=player.func_184586_b(hand);
        if(ToolDamageUtil.isBroken(stack)) return ActionResult.func_226251_d_(stack);
        ActionResult<ItemStack> interaction=super.func_77659_a(world,player,hand);
        if(interaction.func_188397_a().func_226246_a_()) return interaction;
        player.func_184598_c(hand);
        return ActionResult.func_226248_a_(stack);
    }
    private static boolean guarding(LivingEntity player) {
        ItemStack stack=player.func_184607_cu();
        return player instanceof PlayerEntity && player.func_184585_cz() && stack.func_77973_b() instanceof BattleSign
            && !ToolDamageUtil.isBroken(stack);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void attack(LivingAttackEvent event) {
        LivingEntity player=event.getEntityLiving();
        if(player.field_70170_p.field_72995_K || !guarding(player) || RESOLVING.get()!=null) return;
        DamageSource source=event.getSource();
        if(source.func_76363_c() || source.func_76346_g()==null) return;
        // 格挡姿势会触发原版盾牌全免。在此次伤害结算中暂时取消该姿势，让护甲和模组照常计算。
        event.setCanceled(true);
        RESOLVING.set(player.func_184607_cu());
        try {player.func_70097_a(source,event.getAmount());}
        finally {RESOLVING.remove();}
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void hurt(LivingHurtEvent event) {
        LivingEntity player=event.getEntityLiving();
        DamageSource source=event.getSource();
        ItemStack stack=player.func_184607_cu();
        if(stack!=RESOLVING.get() && !guarding(player)) return;
        ToolStack tool=ToolStack.from(stack);
        boolean hot=LegacyTrait.has(tool,"flammable");
        if(hot && source.func_76347_k()) {
            event.setCanceled(true);
            ToolDamageUtil.damageAnimated(tool,3,player,player.func_184600_cs());
            return;
        }
        if(source.func_76363_c() || source.func_82725_o() || source.func_94541_c() || source.func_76352_a()) return;
        int wear=Math.max(1,Math.round(event.getAmount()/2f));
        event.setAmount(event.getAmount()*.7f);
        if((OldMaterialTraits.flags(tool)&OldMaterialTraits.STIFF)!=0&&event.getAmount()>1)
            event.setAmount(Math.max(1,event.getAmount()-1));
        Entity attacker=source.func_76346_g();
        if(attacker!=null && attacker!=player) {
            float returnDamage=event.getAmount()/2f;
            if(LegacyTrait.has(tool,"spiky"))returnDamage+=tool.getStats().getFloat(slimeknights.tconstruct.library.tools.stat.ToolStats.ATTACK_DAMAGE)/3f;
            if(hot)attacker.func_70015_d(3);
            attacker.func_70097_a(DamageSource.func_92087_a(player),returnDamage);
            wear=wear*3/2;
        }
        ToolDamageUtil.damageAnimated(ToolStack.from(stack),wear,player,player.func_184600_cs());
    }
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void reflect(ProjectileImpactEvent event) {
        if(!(event.getRayTraceResult() instanceof EntityRayTraceResult) || !(event.getEntity() instanceof ProjectileEntity)) return;
        Entity target=((EntityRayTraceResult)event.getRayTraceResult()).func_216348_a();
        if(!(target instanceof PlayerEntity) || !guarding((PlayerEntity)target)) return;
        PlayerEntity player=(PlayerEntity)target;
        ProjectileEntity projectile=(ProjectileEntity)event.getEntity();
        Vector3d speed=projectile.func_213322_ci(), look=player.func_70040_Z();
        if(-look.func_72430_b(speed.func_72432_b())<.1) return;
        event.setCanceled(true);
        projectile.func_212361_a(player);
        projectile.func_213317_d(look.func_186678_a(speed.func_72433_c()+.2));
        projectile.field_70133_I=true;
        if(!player.field_70170_p.field_72995_K)
            ToolDamageUtil.damageAnimated(ToolStack.from(player.func_184607_cu()),Math.max(1,(int)Math.ceil(speed.func_72433_c()*2)),player,player.func_184600_cs());
    }
}
