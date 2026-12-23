package jurassic.tools;

import com.google.gson.JsonObject;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

/** 根据原整合包 Frankenstein Items 的工具表，用 1.16.5 的物品等级与配方接口重新注册。 */
@Mod(Tools.ID)
public final class Tools {
    static final String ID="jurassic_tools";
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<IRecipeSerializer<?>> READERS=DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,ID);
    static final RegistryObject<ShapedRecipe.Serializer> ORDERED=READERS.register("ordered_pickaxe",Reader::new);
    static final ItemGroup TAB=new ItemGroup(ID){
        @Override public ItemStack func_78016_d(){
            return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(ID,"wid_pickaxe")));
        }
    };
    public Tools(){
        for(Tier t:Materials.ALL){
            if(t.code.length()==2){
                ITEMS.register(t.code+"_sword",()->new SwordItem(t,3,-2.4f,properties()));
            }else{
                ITEMS.register(t.code+"_axe",()->new AxeItem(t,0f,-3f,properties()));
                ITEMS.register(t.code+"_pickaxe",()->new PickaxeItem(t,1,-2.8f,properties()));
            }
        }
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        READERS.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
    private static Item.Properties properties(){return new Item.Properties().func_200916_a(TAB);}
    static final class Tier implements IItemTier{
        final String code;
        final int level,max,enchant;
        final float speed,damage;
        Tier(String code,int level,int max,float speed,float damage,int enchant){
            this.code=code;this.level=level;this.max=max;this.speed=speed;this.damage=damage;this.enchant=enchant;
        }
        public int func_200926_a(){return max;}
        public int func_200925_d(){return level;}
        public int func_200927_e(){return enchant;}
        public float func_200928_b(){return speed;}
        public float func_200929_c(){return damage;}
        public Ingredient func_200924_f(){return Ingredient.field_193370_a;}
    }
    // 原合成表把镐头材料按从左到右编码。原版双向匹配会导致左右颠倒的两把镐只能合成其中一把。
    public static final class OrderedPick extends ShapedRecipe{
        OrderedPick(ShapedRecipe r){
            super(r.func_199560_c(),r.func_193358_e(),r.func_192403_f(),r.func_192404_g(),r.func_192400_c(),r.func_77571_b());
        }
        @Override public IRecipeSerializer<?> func_199559_b(){return ORDERED.get();}
        @Override public boolean func_77569_a(CraftingInventory grid,World w){
            if(!super.func_77569_a(grid,w))return false;
            int width=grid.func_174922_i(),height=grid.func_174923_h();
            for(int y=0;y<=height-3;y++)for(int x=0;x<=width-3;x++){
                boolean valid=true;
                for(int k=0;k<3;k++)if(!func_192400_c().get(k).test(grid.func_70301_a(y*width+x+k))){valid=false;break;}
                if(valid)return true;
            }
            return false;
        }
    }
    public static final class Reader extends ShapedRecipe.Serializer{
        @Override public ShapedRecipe func_199425_a_(ResourceLocation id,JsonObject data){
            return new OrderedPick(super.func_199425_a_(id,data));
        }
        @Override public ShapedRecipe func_199426_a_(ResourceLocation id,PacketBuffer buf){
            return new OrderedPick(super.func_199426_a_(id,buf));
        }
    }
}
