package jurassic.forest;

import com.google.gson.JsonObject;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.crafting.*;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

/** 保留旧无序配方，但把所有 2×2 原木摆法留给正式版与原版。 */
final class KilnRecipe extends ShapelessRecipe {
    private static RegistryObject<Serializer> type;
    static void register(DeferredRegister<IRecipeSerializer<?>> recipes){
        type=recipes.register("pile",Serializer::new);
    }
    KilnRecipe(ShapelessRecipe raw){
        super(raw.func_199560_c(),raw.func_193358_e(),raw.func_77571_b(),raw.func_192400_c());
    }
    @Override public boolean func_194133_a(int width,int height){
        return width*height>=4&&(width>2||height>2);
    }
    @Override public boolean func_77569_a(CraftingInventory grid,World w){
        if(!func_194133_a(grid.func_174922_i(),grid.func_174923_h())||!super.func_77569_a(grid,w))return false;
        int wdt=grid.func_174922_i(),left=wdt,right=-1,top=grid.func_174923_h(),bottom=-1;
        for(int i=0;i<grid.func_70302_i_();i++){
            if(grid.func_70301_a(i).func_190926_b())continue;
            int x=i%wdt,y=i/wdt;
            left=Math.min(left,x);right=Math.max(right,x);
            top=Math.min(top,y);bottom=Math.max(bottom,y);
        }
        return right-left>1||bottom-top>1;
    }
    @Override public IRecipeSerializer<?> func_199559_b(){return type.get();}
    static final class Serializer extends ShapelessRecipe.Serializer {
        @Override public ShapelessRecipe func_199425_a_(ResourceLocation id,JsonObject data){
            return new KilnRecipe(super.func_199425_a_(id,data));
        }
        @Override public ShapelessRecipe func_199426_a_(ResourceLocation id,PacketBuffer data){
            return new KilnRecipe(super.func_199426_a_(id,data));
        }
    }
}

