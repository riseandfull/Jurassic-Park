package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.api.ActuallyAdditionsAPI;
import de.ellpeck.actuallyadditions.api.recipe.CoffeeIngredient;
import de.ellpeck.actuallyadditions.mod.items.ActuallyItems;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.potion.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.*;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.List;

/** 手册中的咖啡。r59 的损耗值为 0 到 3，第四次饮用后返回原空杯。 */
public final class CoffeeCup extends Item {
    public CoffeeCup(){
        super(ActuallyItems.defaultProps().food(new Food.Builder().nutrition(8).saturationMod(5F).alwaysEat().build()).stacksTo(1).rarity(Rarity.RARE));
    }
    private static void modifier(Item item,Effect effect,int seconds,int maxLevel){
        ActuallyAdditionsAPI.addCoffeeMachineIngredient(new CoffeeIngredient(Ingredient.of(item),maxLevel,new EffectInstance(effect,seconds,0)));
    }
    public static void init(){
        modifier(Items.SUGAR,Effects.MOVEMENT_SPEED,30,4);
        modifier(Items.MAGMA_CREAM,Effects.FIRE_RESISTANCE,20,2);
        modifier(Items.PUFFERFISH,Effects.WATER_BREATHING,10,2);
        modifier(Items.GOLDEN_CARROT,Effects.NIGHT_VISION,30,2);
        modifier(Items.GHAST_TEAR,Effects.REGENERATION,5,3);
        modifier(Items.BLAZE_POWDER,Effects.DAMAGE_BOOST,15,4);
        modifier(Items.FERMENTED_SPIDER_EYE,Effects.INVISIBILITY,25,2);
        ActuallyAdditionsAPI.addCoffeeMachineIngredient(new Milk(Items.MILK_BUCKET));
        for(String mod:new String[]{"pamhc2foodextended","pamhc2foodcore","harvestcraft"}){
            Item soy=ForgeRegistries.ITEMS.getValue(new ResourceLocation(mod,"soymilkitem"));
            if(soy!=null&&soy!=Items.AIR)ActuallyAdditionsAPI.addCoffeeMachineIngredient(new Milk(soy));
        }
    }
    private static class Milk extends CoffeeIngredient {
        Milk(Item item){super(Ingredient.of(item),0);}
        @Override public boolean effect(ItemStack cup){
            EffectInstance[] prior=ActuallyAdditionsAPI.methodHandler.getEffectsFromStack(cup);
            if(prior==null)return true;
            for(int i=1;i<=prior.length;i++)cup.getOrCreateTag().remove(String.valueOf(i));
            cup.getOrCreateTag().remove("Counter");
            for(EffectInstance e:prior)if(e.getAmplifier()>0){
                ActuallyAdditionsAPI.methodHandler.addEffectToStack(cup,new EffectInstance(e.getEffect(),e.getDuration()+120,e.getAmplifier()-1));
            }
            return true;
        }
        @Override public String getExtraText(){return "效果等级降低一级，时间延长 120 秒。";}
    }
    private static int sips(ItemStack cup){return cup.hasTag()?Math.max(0,Math.min(3,cup.getTag().getInt("Sips"))):0;}
    @Override public UseAction getUseAnimation(ItemStack stack){return UseAction.DRINK;}
    @Override public ItemStack finishUsingItem(ItemStack stack,World world,LivingEntity user){
        ItemStack next=stack.copy();
        super.finishUsingItem(stack,world,user);
        if(!world.isClientSide){
            EffectInstance[] effects=ActuallyAdditionsAPI.methodHandler.getEffectsFromStack(next);
            if(effects!=null)for(EffectInstance e:effects){
                user.addEffect(new EffectInstance(e.getEffect(),Math.max(1,e.getDuration())*20,e.getAmplifier()));
            }
        }
        if(user instanceof PlayerEntity&&((PlayerEntity)user).abilities.instabuild)return next;
        int count=sips(next)+1;
        if(count>=4)return new ItemStack(ActuallyItems.EMPTY_CUP.get());
        next.getOrCreateTag().putInt("Sips",count);
        return next;
    }
    @OnlyIn(Dist.CLIENT)
    @Override public void appendHoverText(ItemStack stack,World world,List<ITextComponent> tip,ITooltipFlag flag){
        tip.add(new StringTextComponent("剩余 "+(4-sips(stack))+" 口").withStyle(TextFormatting.GOLD));
        if(!stack.hasTag() || ActuallyAdditionsAPI.methodHandler==null)return;
        EffectInstance[] effects=ActuallyAdditionsAPI.methodHandler.getEffectsFromStack(stack);
        if(effects!=null)for(EffectInstance e:effects)tip.add(new StringTextComponent(e.getEffect().getDisplayName().getString()+" "+(e.getAmplifier()+1)+" 级 · "+e.getDuration()+" 秒").withStyle(TextFormatting.AQUA));
    }
}
