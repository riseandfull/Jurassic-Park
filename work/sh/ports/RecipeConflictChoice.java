package jurassic.ports;
import java.util.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

/** 只保存选择时的输入类型与配方标识。合成格关闭后条目可释放，不保留玩家或世界引用。 */
public final class RecipeConflictChoice{
    static final Map<CraftingInventory,RecipeConflictChoice> choices=Collections.synchronizedMap(new WeakHashMap<>());
    static volatile boolean installed;
    final ItemStack[] ingredients;
    final ResourceLocation key;
    RecipeConflictChoice(CraftingInventory g,ResourceLocation id){
        key=id;ingredients=new ItemStack[g.func_70302_i_()];
        for(int i=0;i<ingredients.length;i++)ingredients[i]=g.func_70301_a(i).func_77946_l();
    }
    boolean same(CraftingInventory g){
        if(g.func_70302_i_()!=ingredients.length)return false;
        for(int i=0;i<ingredients.length;i++){
            ItemStack a=ingredients[i],b=g.func_70301_a(i);
            if(!ItemStack.func_179545_c(a,b)||!ItemStack.func_77970_a(a,b))return false;
        }
        return true;
    }
    static void set(CraftingInventory g,ResourceLocation id){
        if(installed)choices.put(g,new RecipeConflictChoice(g,id));
    }
    public static Optional<ICraftingRecipe> chosen(IRecipeType<?> type,IInventory inventory,World w){
        if(type!=IRecipeType.field_222149_a||!(inventory instanceof CraftingInventory)||w==null)return null;
        if(!installed)installed=true;
        if(w.field_72995_K)return null;
        CraftingInventory g=(CraftingInventory)inventory;
        RecipeConflictChoice choice=choices.get(g);
        if(choice==null)return null;
        if(choice.same(g)){
            IRecipe<?> r=w.func_199532_z().func_215367_a(choice.key).orElse(null);
            if(r instanceof ICraftingRecipe&&((ICraftingRecipe)r).func_77569_a(g,w))return Optional.of((ICraftingRecipe)r);
        }
        choices.remove(g);
        return null;
    }
}
