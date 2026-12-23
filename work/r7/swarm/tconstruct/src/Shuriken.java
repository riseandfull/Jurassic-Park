package local.tinker;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.attributes.Attribute;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.world.World;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/** 四枚刀刃组成的弹匣。旧包弹量约为同材质工具耐久的十分之一，见工具定义。 */
public final class Shuriken extends ModifiableItem {
    Shuriken() {super(LegacyTools.tool(),LegacyTools.definition("shuriken"));}
    @Override public boolean onLeftClickEntity(ItemStack stack,PlayerEntity player,Entity target) {return false;}
    @Override public Multimap<Attribute,AttributeModifier> getAttributeModifiers(EquipmentSlotType slot,ItemStack stack) {
        return ImmutableMultimap.of();
    }
    @Override public ActionResult<ItemStack> func_77659_a(World world,PlayerEntity player,Hand hand) {
        ItemStack stack=player.func_184586_b(hand);
        if(ToolDamageUtil.isBroken(stack)) return ActionResult.func_226251_d_(stack);
        ActionResult<ItemStack> interaction=super.func_77659_a(world,player,hand);
        if(interaction.func_188397_a().func_226246_a_()) return interaction;
        player.func_184811_cZ().func_185145_a(this,4);
        if(!world.field_72995_K) {
            ItemStack copy=stack.func_77946_l();
            int before=ToolDamageUtil.getCurrentDamage(stack);
            if(!player.field_71075_bZ.field_75098_d) ToolDamageUtil.damageAnimated(ToolStack.from(stack),1,player,hand);
            boolean paid=ToolDamageUtil.getCurrentDamage(stack)>before;
            ThrownBlade blade=new ThrownBlade(world,player,copy,paid);
            if(!world.func_217376_c(blade) && paid) ToolDamageUtil.repair(ToolStack.from(stack),1);
        }
        return ActionResult.func_226248_a_(stack);
    }
}
