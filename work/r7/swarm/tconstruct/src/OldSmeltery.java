package local.tinker;

import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.*;
import net.minecraft.tileentity.*;
import net.minecraft.world.IBlockReader;
import net.minecraftforge.common.ToolType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.*;
import slimeknights.tconstruct.shared.TinkerCommons;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.tconstruct.smeltery.block.controller.SmelteryControllerBlock;
import slimeknights.tconstruct.smeltery.block.component.SearedDrainBlock;
import slimeknights.tconstruct.smeltery.tileentity.controller.SmelteryTileEntity;
import slimeknights.tconstruct.smeltery.tileentity.component.DrainTileEntity;

/** 原包只用焦黑砖做控制器、排液口。分开注册才能在拆卸、重载之后仍按实际用料回炉。 */
public final class OldSmeltery {
    static final RegistryObject<Block> CONTROL=LegacyOres.BLOCKS.register("smeltery_controller",Controller::new);
    static final RegistryObject<Block> DRAIN=LegacyOres.BLOCKS.register("seared_drain",Drain::new);
    private static final DeferredRegister<TileEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,LegacyTools.ID);
    static final RegistryObject<TileEntityType<Core>> CORE=TILES.register("smeltery",()->
        TileEntityType.Builder.<Core>func_223042_a(Core::new,CONTROL.get()).func_206865_a(null));
    static final RegistryObject<TileEntityType<Outlet>> OUTLET=TILES.register("drain",()->
        TileEntityType.Builder.<Outlet>func_223042_a(Outlet::new,DRAIN.get()).func_206865_a(null));

    static void init(IEventBus bus){
        TILES.register(bus);
        for(RegistryObject<Block> block:java.util.Arrays.asList(CONTROL,DRAIN))
            LegacyOres.ITEMS.register(block.getId().func_110623_a(),()->
                new BlockItem(block.get(),new Item.Properties().func_200916_a(TinkerSmeltery.TAB_SMELTERY)));
    }
    private static AbstractBlock.Properties stone(float hardness,float resistance){
        return AbstractBlock.Properties.func_200945_a(Material.field_151576_e).func_235861_h_()
            .harvestTool(ToolType.PICKAXE).func_200948_a(hardness,resistance);
    }
    private static final class Controller extends SmelteryControllerBlock {
        Controller(){super(stone(3,20).func_235838_a_(state->state.func_177229_b(ACTIVE)?13:0));}
        @Override public TileEntity createTileEntity(BlockState state,IBlockReader level){return new Core();}
    }
    private static final class Drain extends SearedDrainBlock {
        Drain(){super(stone(6,18));}
        @Override public TileEntity createTileEntity(BlockState state,IBlockReader level){return new Outlet();}
    }
    public static final class Core extends SmelteryTileEntity {
        // 安装版只开放无参构造。序列化、网络与渲染均从 getType 取本方块的独立注册。
        @Override public TileEntityType<?> func_200662_C(){return CORE.get();}
        @Override public Container createMenu(int id,PlayerInventory inv,PlayerEntity player){
            Container menu=super.createMenu(id,inv,player);
            // 官方打开进度按方块实体类型精确匹配。只在玩家实际打开已成形的炉子时同时发布对应类型。
            if(menu!=null && getStructure()!=null && player instanceof ServerPlayerEntity)
                TinkerCommons.CONTAINER_OPENED_TRIGGER.trigger(TinkerSmeltery.smeltery.get().func_200968_a(),inv);
            return menu;
        }
    }
    public static final class Outlet extends DrainTileEntity {
        public Outlet(){super(OUTLET.get());}
    }
}
