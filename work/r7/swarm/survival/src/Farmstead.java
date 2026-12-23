package local.survival;

import static local.survival.Survival.*;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.*;
import net.minecraft.world.gen.feature.*;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.*;

// 作者的四个新组件继续提供共有物品。只注册旧包中缺失的部分。
final class Farmstead {
    static final Map<String,String[]> PRESS=new LinkedHashMap<>();
    static final Map<String,RegistryObject<Block>> CROPS=new LinkedHashMap<>();
    static final RegistryObject<Block> HIVE=BLOCKS.register("beehive",()->new Block(AbstractBlock.Properties.func_200950_a(Blocks.field_226905_ma_).func_200943_b(1)));
    static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(ForgeRegistries.FEATURES,ID);
    static final RegistryObject<Hives> HIVES=FEATURES.register("wild_hives",Hives::new);
    static final RegistryObject<IRecipeSerializer<?>> JELLY=TrailItems.SERIAL.register("royal_jelly",()->new SpecialRecipeSerializer<>(Jelly::new));
    static ConfiguredFeature<?,?> wildHives;
    static Item item(String name){return ForgeRegistries.ITEMS.getValue(new ResourceLocation(name.contains(":")?name:ID+":"+name));}
    static ItemStack stack(String name){return new ItemStack(item(name));}
    static String id(ItemStack s){return s.func_77973_b().getRegistryName().toString();}
    static void press(String ingredient,String... result){PRESS.put(ingredient,result);}
    static void entry(String id,int hunger,float saturation){
        ITEMS.register(id,()->{
            Item.Properties properties=prop();
            if(id.equals("queenbeeitem"))return new Item(properties.func_200918_c(18));
            if(id.equals("mortarandpestleitem"))return new Mortar();
            if(id.equals("oliveoilitem"))return new OliveOil();
            if(hunger>0)properties.func_221540_a(new Food.Builder().func_221456_a(hunger).func_221454_a(saturation).func_221453_d());
            if(id.equals("teaitem")||id.equals("coffeeitem")||id.equals("raspberryicedteaitem")||id.equals("coconutmilkitem"))return new Sip(properties);
            return new Item(properties);
        });
    }
    static void setup(IEventBus bus,IEventBus game){
        FarmCatalog.init();
        for(String name:new String[]{"bambooshoot","curryleaf","seaweed"}){
            RegistryObject<Block> crop=BLOCKS.register(name,()->new FarmCrop(name));
            CROPS.put(name,crop);
            ITEMS.register(name+"seeditem",()->new BlockNamedItem(crop.get(),prop()));
        }
        for(String name:new String[]{"redvelvetcake","cherrycheesecake"}){
            RegistryObject<Block> cake=BLOCKS.register(name,Pastry::new);
            ITEMS.register(name+"item",()->new BlockNamedItem(cake.get(),prop()));
        }
        ITEMS.register("beehive",()->new BlockItem(HIVE.get(),prop()));
        FEATURES.register(bus);
        bus.addListener((FMLCommonSetupEvent e)->e.enqueueWork(()->{
            wildHives=net.minecraft.util.registry.Registry.func_218322_a(net.minecraft.util.registry.WorldGenRegistries.field_243653_e,new ResourceLocation(ID,"wild_hives"),HIVES.get().func_225566_b_(NoFeatureConfig.field_236559_b_));
        }));
        game.addListener(Farmstead::biome);
        game.addListener(Farmstead::squid);
        game.addListener(Farmstead::fish);
        FarmMachines.setup(bus);
    }
    static void biome(BiomeLoadingEvent e){
        if(e.getCategory()!=Biome.Category.NETHER&&e.getCategory()!=Biome.Category.THEEND)
            e.getGeneration().getFeatures(GenerationStage.Decoration.VEGETAL_DECORATION).add(()->wildHives);
    }
    static final String[] ANGLING=("anchovyrawitem bassrawitem carprawitem catfishrawitem charrrawitem eelrawitem greenheartfishitem grouperrawitem herringrawitem "+
        "jellyfishrawitem mudfishrawitem octopusrawitem perchrawitem snapperrawitem tilapiarawitem troutrawitem tunarawitem walleyerawitem").split(" ");
    static final Set<String> JUNK=new HashSet<>(Arrays.asList("bowl fishing_rod leather leather_boots rotten_flesh stick string potion bone ink_sac tripwire_hook lily_pad bamboo".split(" ")));
    static void fish(net.minecraftforge.event.entity.player.ItemFishedEvent e){
        Random random=e.getPlayer().func_70681_au();
        for(int i=0;i<e.getDrops().size();i++){
            Item item=e.getDrops().get(i).func_77973_b();
            if(item==Items.field_196086_aW||item==Items.field_196087_aX||item==Items.field_196088_aY||item==Items.field_196089_aZ){
                // 旧鱼池中十八种鱼各占 25 权重，原版四种鱼合计 100。保留其它模组已有的渔获。
                if(random.nextInt(550)<450)e.getDrops().set(i,stack(ANGLING[random.nextInt(ANGLING.length)]));
            }else if(item.getRegistryName().func_110624_b().equals("minecraft")&&JUNK.contains(item.getRegistryName().func_110623_a())
                &&!e.getDrops().get(i).func_77948_v()&&random.nextInt(110)<10)e.getDrops().set(i,stack("seaweeditem"));
        }
    }
    static void squid(net.minecraftforge.event.entity.living.LivingDropsEvent e){
        net.minecraft.entity.LivingEntity mob=e.getEntityLiving();
        if(!e.isRecentlyHit()||mob.func_200600_R()!=net.minecraft.entity.EntityType.field_200749_ao||mob.field_70170_p.field_72995_K)return;
        e.getDrops().add(new net.minecraft.entity.item.ItemEntity(mob.field_70170_p,mob.func_226277_ct_(),mob.func_226278_cu_(),mob.func_226281_cx_(),
            new ItemStack(item("calamarirawitem"),1+mob.func_70681_au().nextInt(2))));
    }
    static final class OliveOil extends Item {
        OliveOil(){super(prop());}
        // 厨房 1.16 的烤箱实际调用无配方类型的燃料接口。显式指定配方类型的炉子遵从默认规则。
        @Override public int getBurnTime(ItemStack stack,IRecipeType<?> type){return type==null?1600:-1;}
    }
    static final class Mortar extends Item {
        Mortar(){super(prop().func_200917_a(1));}
        @Override public boolean hasContainerItem(ItemStack stack){return true;}
        @Override public ItemStack getContainerItem(ItemStack stack){return new ItemStack(this);}
    }
    static final class Sip extends Item {
        Sip(Item.Properties properties){super(properties);}
        @Override public UseAction func_77661_b(ItemStack stack){return UseAction.DRINK;}
    }
    static final class Pastry extends CakeBlock {
        Pastry(){super(AbstractBlock.Properties.func_200950_a(Blocks.field_150414_aQ));}
    }
    static final class FarmCrop extends CropsBlock {
        final String name;
        FarmCrop(String name){super(AbstractBlock.Properties.func_200950_a(Blocks.field_150464_aj));this.name=name;}
        @Override protected IItemProvider func_199772_f(){return item(name+"seeditem");}
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos pos,PlayerEntity player,Hand hand,BlockRayTraceResult hit){
            if(!func_185525_y(s))return ActionResultType.PASS;
            if(!w.field_72995_K){
                Block.func_180635_a(w,pos,new ItemStack(item(name+"item"),1+w.field_73012_v.nextInt(3)));
                w.func_175656_a(pos,func_185528_e(0));
            }
            return ActionResultType.SUCCESS;
        }
    }
    static final class Jelly extends SpecialRecipe {
        Jelly(ResourceLocation id){super(id);}
        @Override public boolean func_194133_a(int width,int height){return width*height>0;}
        @Override public boolean func_77569_a(CraftingInventory grid,World world){return !func_77572_b(grid).func_190926_b();}
        @Override public ItemStack func_77572_b(CraftingInventory grid){
            boolean found=false;
            for(int i=0;i<grid.func_70302_i_();i++){
                ItemStack input=grid.func_70301_a(i);
                if(input.func_190926_b())continue;
                if(found||input.func_77973_b()!=item("queenbeeitem")||input.func_77952_i()<input.func_77958_k())return ItemStack.field_190927_a;
                found=true;
            }
            return found?stack("royaljellyitem"):ItemStack.field_190927_a;
        }
        @Override public IRecipeSerializer<?> func_199559_b(){return JELLY.get();}
    }
    static final class Hives extends Feature<NoFeatureConfig>{
        Hives(){super(NoFeatureConfig.field_236558_a_);}
        // 按旧实例每个区块抽取十个位置，沿树叶向下查找首个空位。
        @Override public boolean func_241855_a(ISeedReader w,ChunkGenerator gen,Random random,BlockPos origin,NoFeatureConfig cfg){
            boolean changed=false;
            for(int i=0;i<10;i++){
                BlockPos pos=new BlockPos(origin.func_177958_n()+random.nextInt(16),random.nextInt(128)-1,origin.func_177952_p()+random.nextInt(16));
                if(pos.func_177956_o()<w.func_181545_F()||!w.func_180495_p(pos).func_235714_a_(BlockTags.field_206952_E))continue;
                while(pos.func_177956_o()>=w.func_181545_F()&&w.func_180495_p(pos).func_235714_a_(BlockTags.field_206952_E))pos=pos.func_177977_b();
                if(pos.func_177956_o()>=w.func_181545_F()&&w.func_175623_d(pos))
                    changed|=w.func_180501_a(pos,HIVE.get().func_176223_P(),2);
            }
            return changed;
        }
    }
}
