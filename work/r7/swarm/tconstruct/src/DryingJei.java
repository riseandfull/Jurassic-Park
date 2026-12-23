package local.tinker;

import java.util.*;
import java.util.stream.Collectors;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.item.*;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries;
import mezz.jei.api.*;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.gui.drawable.*;
import mezz.jei.api.gui.ingredient.IGuiItemStackGroup;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.IJeiRuntime;

/** 从实际晾晒配方建立双向查询页，使用旧包的 160×60 面板和箭头。 */
@JeiPlugin
public final class DryingJei implements IModPlugin {
    public static final ResourceLocation UID=LegacyTools.id("drying_rack");
    public static volatile IJeiRuntime runtime;
    @Override public ResourceLocation getPluginUid(){return LegacyTools.id("jei");}
    @Override public void registerCategories(IRecipeCategoryRegistration registry){
        registry.addRecipeCategories(new Category(registry.getJeiHelpers().getGuiHelper()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registry){
        registry.addRecipeCatalyst(new ItemStack(OldSmeltery.CONTROL.get()),
            slimeknights.tconstruct.plugin.jei.TConstructRecipeCategoryUid.melting,
            slimeknights.tconstruct.plugin.jei.TConstructRecipeCategoryUid.alloy);
        for(RegistryObject<Block> block:LegacyGadgets.RACKS)if(((LegacyRack)block.get()).drying)
            registry.addRecipeCatalyst(new ItemStack(block.get()),UID);
    }
    @Override public void registerRecipes(IRecipeRegistration registry){
        List<Row> recipes=new ArrayList<>();
        LegacyGadgets.DRYING.forEach((name,recipe)->{
            Item item=ForgeRegistries.ITEMS.getValue(name);
            if(item!=null&&item!=Items.field_190931_a&&!recipe.make().func_190926_b())
                recipes.add(new Row(Collections.singletonList(new ItemStack(item)),recipe));
        });
        List<ItemStack> saplings=ItemTags.field_200037_g.func_230236_b_().stream().map(ItemStack::new).collect(Collectors.toList());
        if(!saplings.isEmpty())recipes.add(new Row(saplings,LegacyGadgets.SAPLING));
        registry.addRecipes(recipes,UID);
    }
    @Override public void onRuntimeAvailable(IJeiRuntime instance){runtime=instance;}
    public static final class Row {
        public final List<ItemStack> inputs;
        public final ItemStack output;
        public final int ticks;
        Row(List<ItemStack> inputs,LegacyGadgets.Drying recipe){
            this.inputs=inputs;this.output=recipe.make();this.ticks=recipe.ticks;
        }
        String duration(){
            int sec=ticks/20;
            return (sec>=60?sec/60+" 分":"")+(sec%60>0?" "+sec%60+" 秒":"");
        }
    }
    static final class Category implements IRecipeCategory<Row> {
        final IDrawable background,icon,arrow;
        Category(IGuiHelper gui){
            ResourceLocation art=LegacyTools.id("textures/gui/jei/dryingrack.png");
            background=gui.createDrawable(art,0,0,160,60);
            arrow=gui.createAnimatedDrawable(gui.createDrawable(art,160,0,24,17),200,IDrawableAnimated.StartDirection.LEFT,false);
            icon=gui.createDrawableIngredient(new ItemStack(ForgeRegistries.BLOCKS.getValue(LegacyTools.id("oak_drying_rack"))));
        }
        @Override public Class<? extends Row> getRecipeClass(){return Row.class;}
        @Override public ResourceLocation getUid(){return UID;}
        @Override public String getTitle(){return getTitleAsTextComponent().getString();}
        @Override public ITextComponent getTitleAsTextComponent(){return new TranslationTextComponent("gui."+LegacyTools.ID+".drying");}
        @Override public IDrawable getBackground(){return background;}
        @Override public IDrawable getIcon(){return icon;}
        @Override public void setIngredients(Row row,IIngredients ingredients){
            ingredients.setInputLists(VanillaTypes.ITEM,Collections.singletonList(row.inputs));
            ingredients.setOutput(VanillaTypes.ITEM,row.output);
        }
        @Override public void setRecipe(IRecipeLayout layout,Row row,IIngredients ingredients){
            IGuiItemStackGroup group=layout.getItemStacks();
            group.init(0,true,43,17);group.init(1,false,97,17);
            group.set(ingredients);
        }
        @Override public void draw(Row row,MatrixStack matrices,double mouseX,double mouseY){
            arrow.draw(matrices,67,18);
            FontRenderer font=Minecraft.func_71410_x().field_71466_p;
            String duration=row.duration();
            font.func_238421_b_(matrices,duration,80-font.func_78256_a(duration)/2,5,0xff66594e);
        }
    }
}
