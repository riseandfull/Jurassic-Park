package local.tinker;

import java.util.function.BiConsumer;
import net.minecraft.block.Blocks;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.*;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.fml.RegistryObject;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.recipe.tinkerstation.*;
import slimeknights.tconstruct.library.tools.context.*;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.tools.nbt.*;
import slimeknights.tconstruct.tools.TinkerModifiers;

/** 旧版青金石时运。每件工具只占一次升级槽，累积到 60、180、360 点依次生效。 */
public final class LegacyLuck extends Modifier {
    private static final ResourceLocation PROGRESS=LegacyTools.id("lapis");
    public static final RegistryObject<LegacyLuck> LUCK=LegacyUpgrades.MODS.register("luck",LegacyLuck::new);
    static final RegistryObject<SpecialRecipeSerializer<Recipe>> RECIPE=LegacyUpgrades.RECIPES.register("lapis",
        ()->new SpecialRecipeSerializer<>(Recipe::new));
    static void init(){}
    LegacyLuck(){super(0x4264c2);}
    private static int points(IModifierToolStack tool){return tool.getPersistentData().getInt(PROGRESS);}
    private static int rank(IModifierToolStack tool) {
        int points=points(tool);
        return points>=360?3:points>=180?2:points>=60?1:0;
    }
    private static void reward(IModifierToolStack tool,LivingEntity actor) {
        if(!actor.field_70170_p.field_72995_K && points(tool)<360 && actor.func_70681_au().nextFloat()<.02f)
            tool.getPersistentData().putInt(PROGRESS,points(tool)+1);
    }
    @Override public void addVolatileData(ToolRebuildContext context,int level,ModDataNBT data){data.addUpgrades(-1);}
    @Override public ValidatedResult validate(IModifierToolStack tool,int level) {
        if(tool.getModifierLevel(TinkerModifiers.silky.get())>0 || tool.getModifierLevel(TinkerModifiers.luck.get())>0)
            return ValidatedResult.failure("recipe.jurassic_tconstruct.luck.conflict");
        return ValidatedResult.PASS;
    }
    @Override public ITextComponent getDisplayName(IModifierToolStack tool,int level){
        int n=rank(tool);
        return new TranslationTextComponent("modifier.jurassic_tconstruct.luck.progress",n,points(tool),n==0?60:n==1?180:360);
    }
    @Override public void applyHarvestEnchantments(IModifierToolStack tool,int level,ToolHarvestContext context,BiConsumer<Enchantment,Integer> out){
        int n=rank(tool);if(n>0)out.accept(Enchantments.field_185308_t,n);
    }
    @Override public int getLootingValue(IModifierToolStack tool,int level,LivingEntity actor,Entity target,DamageSource damage,int original){
        return original+rank(tool);
    }
    @Override public int afterEntityHit(IModifierToolStack tool,int level,ToolAttackContext context,float dealt) {
        if(dealt>0)reward(tool,context.getAttacker());
        return 0;
    }
    @Override public void afterBlockBreak(IModifierToolStack tool,int level,ToolHarvestContext context){reward(tool,context.getLiving());}
    @Override public void onRemoved(IModifierToolStack tool){tool.getPersistentData().putInt(PROGRESS,0);}
    public static final class Recipe implements ITinkerStationRecipe {
        private final ResourceLocation id;
        Recipe(ResourceLocation id){this.id=id;}
        static int amount(ItemStack item) {
            return item.func_77973_b()==Items.field_196128_bn?1:item.func_77973_b()==Blocks.field_150368_y.func_199767_j()?9:0;
        }
        static int total(ITinkerStationInventory inv) {
            int n=0;
            for(int i=0;i<inv.getInputCount();i++) {
                ItemStack stack=inv.getInput(i);
                if(stack.func_190926_b())continue;
                int points=amount(stack);
                if(points==0)return 0;
                n+=points*stack.func_190916_E();
            }
            return n;
        }
        @Override public boolean func_77569_a(ITinkerStationInventory inv,World world){return matches(inv,world);}
        @Override public ItemStack func_77572_b(ITinkerStationInventory inv){return getCraftingResult(inv);}
        @Override public boolean matches(ITinkerStationInventory inv,World world) {
            ItemStack stack=inv.getTinkerableStack();
            Item item=stack.func_77973_b();
            if(!TinkerTags.Items.MELEE_OR_HARVEST.func_230235_a_(item) || total(inv)<=0)return false;
            ToolStack tool=ToolStack.from(stack);
            return points(tool)<360 && tool.getModifierLevel(TinkerModifiers.silky.get())==0
                && tool.getModifierLevel(TinkerModifiers.luck.get())==0
                && (tool.getModifierLevel(LUCK.get())>0 || tool.getFreeUpgrades()>0);
        }
        @Override public ItemStack getCraftingResult(ITinkerStationInventory inv) {
            ToolStack tool=ToolStack.copyFrom(inv.getTinkerableStack());
            tool.getPersistentData().putInt(PROGRESS,Math.min(360,points(tool)+total(inv)));
            if(tool.getModifierLevel(LUCK.get())==0)tool.addModifier(LUCK.get(),1);
            return tool.createStack();
        }
        @Override public void updateInputs(ItemStack result,IMutableTinkerStationInventory inv) {
            int need=points(ToolStack.from(result))-points(ToolStack.from(inv.getTinkerableStack()));
            for(int i=0;i<inv.getInputCount() && need>0;i++){
                ItemStack stack=inv.getInput(i);
                int units=amount(stack);
                if(units<=0)continue;
                int used=Math.min(stack.func_190916_E(),(need+units-1)/units);
                inv.shrinkInput(i,used);
                need-=units*used;
            }
            if(need<0)inv.giveItem(new ItemStack(Items.field_196128_bn,-need));
        }
        @Override public ResourceLocation func_199560_c(){return id;}
        @Override public IRecipeSerializer<?> func_199559_b(){return RECIPE.get();}
        @Override public ItemStack func_77571_b(){return ItemStack.field_190927_a;}
    }
}
