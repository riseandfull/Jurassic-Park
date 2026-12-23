package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.ActuallyAdditions;
import de.ellpeck.actuallyadditions.mod.blocks.ActuallyBlocks;
import de.ellpeck.actuallyadditions.mod.items.ActuallyItems;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.*;
import net.minecraft.world.gen.feature.*;
import net.minecraft.world.gen.feature.template.BlockMatchRuleTest;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.*;
import java.util.*;
import java.util.function.Supplier;

/** 原版 r59 的野生植物、黑石英、矿粉、菜刀及食物。 */
public final class Frontier {
    private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(ForgeRegistries.FEATURES,ActuallyAdditions.MODID);
    private static final RegistryObject<Feature<NoFeatureConfig>> ORES=FEATURES.register("black_quartz_deposits",()->new Plants(true));
    private static final RegistryObject<Feature<NoFeatureConfig>> PLANTS=FEATURES.register("wild_plants",()->new Plants(false));
    static final List<Supplier<Block>> WILD=new ArrayList<>();
    public static boolean hasBookEntry(Item item){
        return item!=Items.AIR&&item.getRegistryName()!=null&&ActuallyAdditions.MODID.equals(item.getRegistryName().getNamespace());
    }
    public static void init(IEventBus bus){
        FEATURES.register(bus);
        Equipment.init();
        Workshop.init();
        Gear.init();
        Discovery.init();
        Inputter.init();
        Decoration.init();
        Village.init(bus);
        Progress.init();
        Banners.init();
        MinecraftForge.EVENT_BUS.addListener(Frontier::biome);
        for(String id:new String[]{"wild_canola","wild_coffee","wild_flax","wild_rice","black_lotus"}){
            Supplier<Block> block=ActuallyBlocks.BLOCKS.register(id,()->new Wild(id.equals("wild_rice")));
            WILD.add(block);
            ActuallyItems.ITEMS.register(id,()->new BlockItem(block.get(),ActuallyItems.defaultProps()));
        }
        for(String id:new String[]{"charcoal_block","ender_pearl_block"}){
            Supplier<Block> block=ActuallyBlocks.BLOCKS.register(id,()->new Block(AbstractBlock.Properties.of(Material.STONE).strength(2F,5F)));
            ActuallyItems.ITEMS.register(id,()->new BlockItem(block.get(),ActuallyItems.defaultProps()){
                @Override public int getBurnTime(ItemStack stack,net.minecraft.item.crafting.IRecipeType<?> type){
                    return id.equals("charcoal_block")?16000:-1;
                }
            });
        }
        for(String id:new String[]{"iron","gold","diamond","emerald","lapis","quartz","coal","black_quartz"}){
            ActuallyItems.ITEMS.register("crushed_"+id,()->new Item(ActuallyItems.defaultProps()){
                @Override public int getBurnTime(ItemStack stack,net.minecraft.item.crafting.IRecipeType<?> type){
                    return id.equals("coal")?1200:-1;
                }
            });
        }
        ActuallyItems.ITEMS.register("knife_handle",()->new Item(ActuallyItems.defaultProps()));
        ActuallyItems.ITEMS.register("knife_blade",()->new Item(ActuallyItems.defaultProps()));
        ActuallyItems.ITEMS.register("knife",()->new Item(ActuallyItems.defaultProps().durability(100).rarity(Rarity.EPIC)){
            @Override public boolean hasContainerItem(ItemStack stack){return true;}
            @Override public ItemStack getContainerItem(ItemStack stack){
                ItemStack result=stack.copy();
                result.setCount(1);
                result.setDamageValue(result.getDamageValue()+1);
                return result.getDamageValue()>=result.getMaxDamage()?ItemStack.EMPTY:result;
            }
        });
        food("cheese",1,.05F,3,null);
        food("pumpkin_stew",10,.4F,30,()->Items.BOWL);
        food("carrot_juice",6,.2F,20,()->Items.GLASS_BOTTLE);
        food("fish_n_chips",20,1F,40,ActuallyItems.PAPER_CONE);
        food("french_fries",16,.8F,32,ActuallyItems.PAPER_CONE);
        food("french_fry",3,.025F,3,null);
        food("spaghetti",18,.6F,38,()->Items.BOWL);
        food("noodle",1,.015F,3,null);
        food("chocolate_cake",16,1F,45,null);
        food("chocolate",5,.45F,15,null);
        food("toast",3,.08F,25,null);
        food("submarine_sandwich",10,1F,40,null);
        food("big_cookie",6,.5F,20,null);
        food("hamburger",14,.9F,40,null);
        food("pizza",20,1F,45,null);
        food("baguette",7,.8F,25,null);
        food("rice_bread",8,.8F,25,null);
        food("doughnut",4,.1F,10,null);
        food("chocolate_toast",8,.8F,40,null);
        food("bacon",4,.1F,30,null);
    }

    private static void food(String id,int points,float saturation,int time,Supplier<Item> remainder){
        Rarity rarity;
        switch(id){
            case "doughnut":rarity=Rarity.EPIC;break;
            case "chocolate_toast":rarity=Rarity.RARE;break;
            case "fish_n_chips":case "chocolate_cake":case "submarine_sandwich":
            case "big_cookie":case "pizza":case "rice_bread":rarity=Rarity.UNCOMMON;break;
            default:rarity=Rarity.COMMON;
        }
        ActuallyItems.ITEMS.register(id,()->new Meal(points,saturation,time,id.equals("pumpkin_stew")||id.equals("carrot_juice"),remainder,rarity));
    }
    public static final class Meal extends Item {
        private final int duration;
        private final boolean drink;
        private final Supplier<Item> returned;
        public Meal(int points,float saturation,int time,boolean drink,Supplier<Item> remainder){
            this(points,saturation,time,drink,remainder,Rarity.COMMON);
        }
        public Meal(int points,float saturation,int time,boolean drink,Supplier<Item> remainder,Rarity rarity){
            this(new Food.Builder().nutrition(points).saturationMod(saturation).build(),time,drink,remainder,rarity);
        }
        Meal(Food food,int time,boolean drink,Supplier<Item> remainder,Rarity rarity){
            super(ActuallyItems.defaultProps().rarity(rarity).food(food));
            this.duration=time;
            this.drink=drink;
            this.returned=remainder;
        }
        @Override public UseAction getUseAnimation(ItemStack stack){return drink?UseAction.DRINK:UseAction.EAT;}
        @Override public int getUseDuration(ItemStack stack){return duration;}
        @Override public ItemStack finishUsingItem(ItemStack stack,World world,LivingEntity user){
            ItemStack rest=super.finishUsingItem(stack,world,user);
            if(returned==null || !(user instanceof PlayerEntity) || ((PlayerEntity)user).abilities.instabuild)return rest;
            ItemStack bowl=new ItemStack(returned.get());
            if(rest.isEmpty())return bowl;
            PlayerEntity p=(PlayerEntity)user;
            if(!world.isClientSide&&!p.inventory.add(bowl))p.drop(bowl,false);
            return rest;
        }
    }

    private static final class Wild extends BushBlock {
        private final boolean rice;
        Wild(boolean rice){
            super(AbstractBlock.Properties.of(Material.PLANT).noCollission().instabreak().sound(SoundType.GRASS));
            this.rice=rice;
        }
        @Override protected boolean mayPlaceOn(BlockState state,IBlockReader level,BlockPos pos){
            return super.mayPlaceOn(state,level,pos)||(rice&&state.is(Blocks.WATER));
        }
    }

    private static void biome(BiomeLoadingEvent event){
        Biome.Category category=event.getCategory();
        if(category==Biome.Category.NETHER||category==Biome.Category.THEEND||category==Biome.Category.NONE)return;
        event.getGeneration().addFeature(GenerationStage.Decoration.UNDERGROUND_ORES,ORES.get().configured(NoFeatureConfig.INSTANCE));
        event.getGeneration().addFeature(GenerationStage.Decoration.VEGETAL_DECORATION,PLANTS.get().configured(NoFeatureConfig.INSTANCE));
    }

    private static final class Plants extends Feature<NoFeatureConfig> {
        private final boolean ore;
        Plants(boolean ore){super(NoFeatureConfig.CODEC);this.ore=ore;}
        @Override public boolean place(ISeedReader world,ChunkGenerator generator,Random rand,BlockPos base,NoFeatureConfig unused){
            if(generator instanceof FlatChunkGenerator)return false;
            boolean any=false;
            String dimension=world.getLevel().dimension().location().toString();
            if(ore){
                if(LegacySettings.noOre.get().contains(dimension))return false;
                if(LegacySettings.quartz.get()){
                    OreFeatureConfig config=new OreFeatureConfig(new BlockMatchRuleTest(Blocks.STONE),
                            ActuallyBlocks.BLACK_QUARTZ_ORE.get().defaultBlockState(),5+rand.nextInt(4));
                    for(int i=0;i<10;i++){
                        BlockPos at=new BlockPos(base.getX()+rand.nextInt(16),rand.nextInt(45),base.getZ()+rand.nextInt(16));
                        any|=Feature.ORE.place(world,generator,rand,at,config);
                    }
                }
                if(LegacySettings.groves.get())any|=Discovery.grove(world,generator,rand,base);
            }else{
                if(LegacySettings.treasure.get())any|=Discovery.treasure(world,rand,base);
                if(LegacySettings.noPlants.get().contains(dimension))return any;
                for(int i=0;i<WILD.size();i++)for(int n=0,count=LegacySettings.attempts(i);n<count;n++){
                    if(rand.nextInt(i==3?50:400)!=0)continue;
                    int x=base.getX()+rand.nextInt(16),z=base.getZ()+rand.nextInt(16);
                    int y=world.getHeight(Heightmap.Type.WORLD_SURFACE_WG,x,z);
                    if(y<1||y>254)continue;
                    BlockPos at=new BlockPos(x,y,z);
                    BlockState below=world.getBlockState(at.below());
                    if(i==3){
                        if(!below.is(Blocks.WATER))continue;
                        boolean bank=false;
                        for(Direction d:Direction.Plane.HORIZONTAL){
                            BlockState neighbor=world.getBlockState(at.below().relative(d));
                            if(neighbor.is(Blocks.GRASS_BLOCK)||neighbor.is(Blocks.DIRT)||neighbor.is(Blocks.SAND)||neighbor.is(Blocks.STONE))bank=true;
                        }
                        if(!bank)continue;
                    }else if(!below.is(Blocks.GRASS_BLOCK))continue;
                    BlockState plant=WILD.get(i).get().defaultBlockState();
                    if(world.isEmptyBlock(at)&&plant.canSurvive(world,at))any|=world.setBlock(at,plant,2);
                }
            }
            return any;
        }
    }
}
