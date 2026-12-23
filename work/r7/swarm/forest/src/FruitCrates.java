package jurassic.forest;

import forestry.core.features.CoreItems;
import forestry.core.items.ItemFruit.EnumFruit;
import forestry.storage.items.ItemCrated;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraftforge.fml.RegistryObject;

/** 旧版果品七种及单独按泥土元数据 2 注册的灰化土，开箱和本地化沿用正式版。 */
final class FruitCrates {
    static final Map<String, RegistryObject<ItemCrated>> CRATES=new LinkedHashMap<>();
    static void register(){
        for(EnumFruit fruit:new EnumFruit[]{EnumFruit.CHERRY,EnumFruit.WALNUT,EnumFruit.CHESTNUT,
                EnumFruit.LEMON,EnumFruit.PLUM,EnumFruit.PAPAYA,EnumFruit.DATES}){
            add("fruit_"+fruit.name().toLowerCase(Locale.ROOT),()->CoreItems.FRUITS.stack(fruit));
        }
        add("podzol",()->new ItemStack(Items.field_221584_l));
    }
    private static void add(String name,Supplier<ItemStack> content){
        String id="crated_"+name;
        CRATES.put(id,Forest.ITEMS.register(id,()->new ItemCrated(content.get())));
    }
}

