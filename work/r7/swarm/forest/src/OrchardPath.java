package jurassic.forest;

import forestry.api.core.ForestryAPI;
import forestry.api.farming.*;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

/** 旧果园沿树干寻找树冠，找果实与实际采收是两个步骤。不砍树，也不收走农田。 */
final class OrchardPath implements IFarmable {
    static void register(IEventBus bus){
        bus.addGenericListener(Item.class,EventPriority.LOWEST,OrchardPath::connect);
    }
    private static void connect(RegistryEvent.Register<Item> event){
        IFarmRegistry registry=ForestryAPI.farmRegistry;
        if(registry==null)return;
        for(IFarmable farmable:registry.getFarmables("farmOrchard"))if(farmable instanceof OrchardPath)return;
        registry.registerFarmables("farmOrchard",new OrchardPath());
    }
    @Override public boolean isSaplingAt(World world,BlockPos pos,BlockState state){
        if(state.func_235714_a_(BlockTags.field_200031_h))return true;
        // 旧 FarmableAgingCrop.isSaplingAt 只在成熟之前返回真。保留这四种作物作为搜索路径。
        Block crop=state.func_177230_c();
        if(crop!=Blocks.field_150464_aj&&crop!=Blocks.field_150469_bN&&
           crop!=Blocks.field_150459_bM&&crop!=Blocks.field_185773_cZ)return false;
        return !((CropsBlock)crop).func_185525_y(state);
    }
    // 果园仍只采收正式版认可的成熟 IFruitBearer，普通作物由 CROPS 农场处理。
    @Override public ICrop getCropAt(World world,BlockPos pos,BlockState state){return null;}
    @Override public boolean isGermling(ItemStack stack){return false;}
    @Override public boolean isWindfall(ItemStack stack){return false;}
    @Override public boolean plantSaplingAt(PlayerEntity player,ItemStack seed,World world,BlockPos pos){return false;}
}
