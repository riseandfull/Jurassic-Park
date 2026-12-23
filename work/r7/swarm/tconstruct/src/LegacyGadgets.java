package local.tinker;

import java.util.*;
import java.util.function.Supplier;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.tags.ItemTags;
import net.minecraft.tileentity.TileEntityType;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.*;

import static local.tinker.LegacyOres.BLOCKS;
import static local.tinker.LegacyOres.ITEMS;

/** 旧包 TinkerGadgets 中的陈列、晾晒及干黏土。 */
public final class LegacyGadgets {
    static final List<RegistryObject<Block>> RACKS=new ArrayList<>();
    private static final DeferredRegister<TileEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,LegacyTools.ID);
    public static final RegistryObject<TileEntityType<LegacyRack.Hook>> HOOK=TILES.register("rack",()->
        TileEntityType.Builder.<LegacyRack.Hook>func_223042_a(LegacyRack.Hook::new,RACKS.stream().map(RegistryObject::get).toArray(Block[]::new)).func_206865_a(null));
    static final Map<ResourceLocation,Drying> DRYING=new LinkedHashMap<>();
    static final Drying SAPLING=new Drying("minecraft:dead_bush",7200);
    public static final class Drying {
        final ResourceLocation result;
        public final int ticks;
        Drying(String name,int time){result=new ResourceLocation(name);ticks=time;}
        public ItemStack make(){
            Item item=ForgeRegistries.ITEMS.getValue(result);
            return item==null?ItemStack.field_190927_a:new ItemStack(item);
        }
    }
    public static Drying lookup(ItemStack held){
        if(held.func_190926_b())return null;
        Drying recipe=DRYING.get(held.func_77973_b().getRegistryName());
        if(recipe==null&&ItemTags.field_200037_g.func_230235_a_(held.func_77973_b()))recipe=SAPLING;
        return recipe;
    }
    private static Item.Properties group(){return new Item.Properties().func_200916_a(ItemGroup.field_78031_c);}
    static RegistryObject<Block> block(String id,Supplier<Block> factory) {
        RegistryObject<Block> def=BLOCKS.register(id,factory);
        ITEMS.register(id,()->new BlockItem(def.get(),group()));
        return def;
    }
    private static void food(String from,String name,int nutrition,float saturation,Supplier<Effect> effect,int level){
        ITEMS.register(name,()->{
            Food.Builder b=new Food.Builder().func_221456_a(nutrition).func_221454_a(saturation);
            if(effect!=null)b.func_221455_b().effect(()->new EffectInstance(effect.get(),1800,level),1);
            return new Item(new Item.Properties().func_200916_a(ItemGroup.field_78039_h).func_221540_a(b.func_221453_d()));
        });
        DRYING.put(new ResourceLocation(from),new Drying(LegacyTools.ID+":"+name,6000));
    }
    static void init(IEventBus bus) {
        for(String wood:new String[]{"oak","spruce","birch","jungle","acacia","dark_oak","crimson","warped","lavawood","greenheart","skyroot","bloodshroom"})
            for(boolean dry:new boolean[]{false,true})RACKS.add(block(wood+(dry?"_drying_rack":"_item_rack"),()->new LegacyRack(dry)));
        for(String clay:new String[]{"dried_clay","dried_clay_bricks"}) {
            Supplier<AbstractBlock.Properties> properties=()->AbstractBlock.Properties.func_200950_a(Blocks.field_196584_bK).func_200948_a(1.5f,6);
            RegistryObject<Block> whole=block(clay,()->new Block(properties.get()));
            block(clay+"_slab",()->new SlabBlock(properties.get()));
            block(clay+"_stairs",()->new StairsBlock(()->whole.get().func_176223_P(),properties.get()));
        }
        ITEMS.register("dried_brick",()->new Item(group()));
        ITEMS.register("slime_boots",OldSlimeBoots::new);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(OldSlimeBoots::onFall);
        food("rotten_flesh","jerky_monster",4,.4f,null,0);
        food("beef","jerky_beef",8,1,null,0);
        food("chicken","jerky_chicken",6,.8f,null,0);
        food("porkchop","jerky_pork",8,1,null,0);
        food("mutton","jerky_mutton",6,1,null,0);
        food("rabbit","jerky_rabbit",5,.8f,null,0);
        food("cod","jerky_fish",5,.8f,null,0);
        food("salmon","jerky_salmon",6,1,null,0);
        food("tropical_fish","jerky_clownfish",3,.8f,null,0);
        food("pufferfish","jerky_pufferfish",3,.8f,null,0);
        food("slime_ball","slimedrop_green",1,1,()->Effects.field_76424_c,2);
        food("tconstruct:sky_slime_ball","slimedrop_blue",3,1,()->Effects.field_76430_j,2);
        food("tconstruct:ender_slime_ball","slimedrop_purple",3,2,()->Effects.field_188425_z,0);
        food("tconstruct:blood_slime_ball","slimedrop_blood",3,1.5f,()->Effects.field_180152_w,0);
        food("tconstruct:ichor_slime_ball","slimedrop_magma",6,1,()->Effects.field_76426_n,0);
        // 旧版的熟鱼有两种元数据，升级后拆成鳕鱼和鲑鱼。
        for(String cooked:new String[]{"beef","chicken","cod","salmon","mutton","porkchop","rabbit"})
            DRYING.put(new ResourceLocation("cooked_"+cooked),new Drying("leather",10200));
        DRYING.put(new ResourceLocation("clay_ball"),new Drying(LegacyTools.ID+":dried_brick",2400));
        DRYING.put(new ResourceLocation("clay"),new Drying(LegacyTools.ID+":dried_clay",7200));
        DRYING.put(new ResourceLocation("wet_sponge"),new Drying("sponge",2400));
        TILES.register(bus);
    }
}
