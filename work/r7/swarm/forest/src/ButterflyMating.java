package jurassic.forest;

import forestry.api.lepidopterology.ButterflyManager;
import forestry.api.lepidopterology.genetics.*;
import genetics.api.GeneticHelper;
import genetics.api.organism.IOrganismType;
import genetics.organism.OrganismHandler;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

/** 原 PluginLepidopterology 的成蝶和血清无序配方。输出复制成蝶，保留双方物种和等位基因。 */
final class ButterflyMating extends SpecialRecipe {
    private static RegistryObject<SpecialRecipeSerializer<ButterflyMating>> type;
    static void register(DeferredRegister<IRecipeSerializer<?>> recipes){
        type=recipes.register("butterfly_mating",()->new SpecialRecipeSerializer<>(ButterflyMating::new));
    }
    ButterflyMating(ResourceLocation id){super(id);}
    @Override public IRecipeSerializer<?> func_199559_b(){return type.get();}
    @Override public boolean func_194133_a(int width,int height){return width*height>=2;}
    @Override public boolean func_77569_a(CraftingInventory grid,World world){return !func_77572_b(grid).func_190926_b();}
    @Override public ItemStack func_77572_b(CraftingInventory grid){
        IButterflyRoot root=ButterflyManager.butterflyRootDefinition.maybe().orElse(null);
        ItemStack empty=ItemStack.field_190927_a;
        if(root==null)return empty;
        ItemStack adult=empty,serum=empty;
        for(int i=0;i<grid.func_70302_i_();i++){
            ItemStack s=grid.func_70301_a(i);
            if(s.func_190926_b())continue;
            if(s.func_179543_a(OrganismHandler.INDIVIDUAL_KEY)==null)return empty;
            IOrganismType kind=root.getType(s).orElse(null);
            if(kind==EnumFlutterType.BUTTERFLY&&adult.func_190926_b())adult=s;
            else if(kind==EnumFlutterType.SERUM&&serum.func_190926_b())serum=s;
            else return empty;
        }
        if(adult.func_190926_b()||serum.func_190926_b())return empty;
        // 6.0.14 的 ButterflyRoot.isMated 实际返回没有伴侣，直接读取基因组。
        IButterfly parent=root.create(adult).orElse(null);
        IButterfly donor=root.create(serum).orElse(null);
        if(parent==null||donor==null||parent.getMate().isPresent())return empty;
        IButterfly mated=parent.copy();
        if(!mated.mate(donor.getGenome()))return empty;
        ItemStack out=adult.func_77946_l();
        out.func_190920_e(1);
        return GeneticHelper.setIndividual(out,mated)?out:empty;
    }
}
