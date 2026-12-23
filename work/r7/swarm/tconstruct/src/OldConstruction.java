package local.tinker;

import net.minecraft.block.*;
import net.minecraft.entity.Entity;
import net.minecraft.item.*;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.RegistryObject;

/** 用户旧包里的石制照明、石梯、木轨与棕石建材。 */
final class OldConstruction {
    static final String[] FINISHES="rough smooth paver brick brick_cracked brick_fancy brick_square brick_triangle creeper brick_small tile road".split(" ");
    static final RegistryObject<Block> TORCH=LegacyOres.BLOCKS.register("stone_torch",()->
        new TorchBlock(AbstractBlock.Properties.func_200950_a(Blocks.field_150478_aa).func_200947_a(SoundType.field_185851_d).func_235838_a_(s->14),ParticleTypes.field_197631_x){});
    static final RegistryObject<Block> WALL=LegacyOres.BLOCKS.register("stone_wall_torch",()->
        new WallTorchBlock(AbstractBlock.Properties.func_200950_a(Blocks.field_196591_bQ).func_200947_a(SoundType.field_185851_d)
            .func_235838_a_(s->14).lootFrom(TORCH),ParticleTypes.field_197631_x){});
    static final RegistryObject<Block> LADDER=LegacyGadgets.block("stone_ladder",()->
        new LadderBlock(AbstractBlock.Properties.func_200950_a(Blocks.field_150468_ap).func_200947_a(SoundType.field_185851_d).func_200943_b(.1f)){});
    static final RegistryObject<Block> RAIL=LegacyGadgets.block("wood_rail",()->
        new RailBlock(AbstractBlock.Properties.func_200950_a(Blocks.field_150448_aq).func_200947_a(SoundType.field_185848_a).func_200943_b(.2f)));

    static AbstractBlock.Properties road(){return AbstractBlock.Properties.func_200950_a(Blocks.field_150347_e).func_200948_a(3,20);}
    static void boost(Entity e){e.func_213317_d(e.func_213322_ci().func_216372_d(1.25,1,1.25));}
    static void init(){
        LegacyOres.ITEMS.register("stone_torch",()->new WallOrFloorItem(TORCH.get(),WALL.get(),new Item.Properties().func_200916_a(ItemGroup.field_78031_c)));
        LegacyOres.ITEMS.register("stone_stick",()->new Item(new Item.Properties().func_200916_a(ItemGroup.field_78031_c)));
        for(String finish:FINISHES){
            String name="brownstone_"+finish;
            RegistryObject<Block> whole=LegacyGadgets.block(name,()->new Block(road()){
                @Override public void func_176199_a(World w,BlockPos pos,Entity e){boost(e);}
            });
            LegacyGadgets.block(name+"_slab",()->new SlabBlock(road()){
                @Override public void func_176199_a(World w,BlockPos pos,Entity e){boost(e);}
            });
            LegacyGadgets.block(name+"_stairs",()->new StairsBlock(()->whole.get().func_176223_P(),road()){
                @Override public void func_176199_a(World w,BlockPos pos,Entity e){boost(e);}
            });
        }
    }
}
