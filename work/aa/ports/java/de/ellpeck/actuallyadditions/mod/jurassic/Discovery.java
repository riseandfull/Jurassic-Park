package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.blocks.ActuallyBlocks;
import de.ellpeck.actuallyadditions.mod.config.CommonConfig;
import de.ellpeck.actuallyadditions.mod.items.ActuallyItems;
import de.ellpeck.actuallyadditions.mod.items.ItemResonantRice;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.loot.*;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.potion.*;
import net.minecraft.state.StateContainer;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.ChunkGenerator;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.gen.feature.Features;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.ToolType;
import net.minecraftforge.event.entity.living.LivingEvent;

/** r59 的果酱、驯猫毛球、海底宝箱和带植被的石洞。 */
public final class Discovery {
    static final Supplier<Block> CHEST=ActuallyBlocks.BLOCKS.register("treasure_chest",Treasure::new);
    static final Supplier<Item> FUR=ActuallyItems.ITEMS.register("hairy_ball",Fur::new);
    static final List<Supplier<Item>> JAMS=new ArrayList<>();

    static void init(){
        ActuallyItems.ITEMS.register("treasure_chest",()->new BlockItem(CHEST.get(),ActuallyItems.defaultProps().rarity(Rarity.EPIC)));
        ActuallyItems.ITEMS.register("resonant_rice",()->new ItemResonantRice(){
            @Override public Rarity getRarity(ItemStack stack){return Rarity.EPIC;}
        });
        jam("cu_ba_ra",Effects.DAMAGE_BOOST,Effects.FIRE_RESISTANCE);
        jam("gra_ki_ba",Effects.NIGHT_VISION,Effects.WATER_BREATHING);
        jam("pl_ap_le",Effects.BLINDNESS,Effects.DIG_SPEED);
        jam("ch_ap_ci",Effects.REGENERATION,Effects.MOVEMENT_SPEED);
        jam("ho_me_ki",Effects.REGENERATION,Effects.INVISIBILITY);
        jam("pi_co",Effects.CONFUSION,Effects.MOVEMENT_SPEED);
        jam("ho_me_co",Effects.REGENERATION,Effects.WATER_BREATHING);
        MinecraftForge.EVENT_BUS.addListener(Discovery::cats);
    }

    static void jam(String id,Effect first,Effect second){
        JAMS.add(ActuallyItems.ITEMS.register("jam_"+id,()->new Frontier.Meal(
            new Food.Builder().nutrition(6).saturationMod(.1F).alwaysEat()
                .effect(()->new EffectInstance(first,200),1F).effect(()->new EffectInstance(second,600),1F).build(),
            32,false,()->Items.GLASS_BOTTLE,Rarity.RARE)));
    }
    static void cats(LivingEvent.LivingUpdateEvent event){
        if(!(event.getEntityLiving() instanceof CatEntity))return;
        CatEntity cat=(CatEntity)event.getEntityLiving();
        if(!cat.level.isClientSide&&cat.isTame()&&CommonConfig.Other.DO_CAT_DROPS.get()
            &&cat.getRandom().nextInt(CommonConfig.Other.FUR_CHANCE.get())==0)cat.spawnAtLocation(FUR.get());
    }

    public static List<ItemStack> loot(ServerWorld world,BlockPos pos,boolean chest){
        ResourceLocation key=new ResourceLocation("actuallyadditions",chest?"chests/ocean_treasure":"gameplay/hairy_ball");
        LootContext ctx=new LootContext.Builder(world).withRandom(world.random)
            .withParameter(LootParameters.ORIGIN,Vector3d.atCenterOf(pos)).create(LootParameterSets.CHEST);
        return world.getServer().getLootTables().get(key).getRandomItems(ctx);
    }
    static final class Fur extends Item{
        Fur(){super(ActuallyItems.defaultProps().rarity(Rarity.EPIC));}
        @Override public ActionResult<ItemStack> use(World level,PlayerEntity player,Hand hand){
            ItemStack stack=player.getItemInHand(hand);
            if(level instanceof ServerWorld){
                for(ItemStack result:loot((ServerWorld)level,player.blockPosition(),false)){
                    if(!player.inventory.add(result))player.drop(result,false);
                }
                if(!player.abilities.instabuild)stack.shrink(1);
                level.playSound(null,player.blockPosition(),SoundEvents.ITEM_PICKUP,SoundCategory.PLAYERS,.2F,.9F+level.random.nextFloat()*.1F);
            }
            return ActionResult.sidedSuccess(stack,level.isClientSide);
        }
    }

    static final class Treasure extends HorizontalBlock{
        Treasure(){
            super(AbstractBlock.Properties.of(Material.WOOD).strength(300,50).sound(SoundType.WOOD).harvestTool(ToolType.AXE).noDrops());
            registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateContainer.Builder<Block,BlockState> builder){builder.add(FACING);}
        @Override public BlockState getStateForPlacement(BlockItemUseContext c){
            return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
        }
        @Override public ActionResultType use(BlockState state,World world,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            if(world instanceof ServerWorld&&world.getBlockState(pos).is(this)&&!p.isSpectator()&&world.removeBlock(pos,false)){
                Progress.award(p,"open_treasure_chest");
                world.playSound(null,pos,SoundEvents.CHEST_OPEN,SoundCategory.BLOCKS,.2F,.9F+world.random.nextFloat()*.1F);
                for(ItemStack item:loot((ServerWorld)world,pos,true))Block.popResource(world,pos,item);
            }
            return ActionResultType.sidedSuccess(world.isClientSide);
        }
        @Override public void animateTick(BlockState state,World world,BlockPos pos,Random rng){
            if(!world.getBlockState(pos.above()).is(Blocks.WATER))return;
            for(int i=0;i<14;i++)world.addParticle(ParticleTypes.BUBBLE,
                pos.getX()+rng.nextDouble(),pos.getY()+1+(i%7)*.5,pos.getZ()+rng.nextDouble(),0,.2,0);
        }
    }

    static boolean treasure(ISeedReader world,Random rng,BlockPos base){
        if(rng.nextInt(300)!=0)return false;
        int x=base.getX()+rng.nextInt(16),z=base.getZ()+rng.nextInt(16);
        int y=world.getHeight(Heightmap.Type.OCEAN_FLOOR_WG,x,z);
        BlockPos pos=new BlockPos(x,y,z);
        if(y<25||y>45||world.getBiome(pos).getBiomeCategory()!=Biome.Category.OCEAN
            ||!world.getBlockState(pos).is(Blocks.WATER)||!world.getBlockState(pos.below()).getMaterial().isSolid())return false;
        return world.setBlock(pos,CHEST.get().defaultBlockState().setValue(HorizontalBlock.FACING,Direction.from2DDataValue(rng.nextInt(4))),2);
    }

    // 仅雕刻自然岩土，避开基岩、矿物、液体、其他结构和方块实体。
    static boolean terrain(BlockState state){
        return state.is(Blocks.STONE)||state.is(Blocks.ANDESITE)||state.is(Blocks.GRANITE)
            ||state.is(Blocks.DIORITE)||state.is(Blocks.GRAVEL)||state.is(Blocks.DIRT);
    }
    static boolean grove(ISeedReader world,ChunkGenerator generator,Random rng,BlockPos base){
        if(rng.nextInt(LegacySettings.caveChance.get())!=0)return false;
        int x=base.getX()+5+rng.nextInt(6),z=base.getZ()+5+rng.nextInt(6);
        int top=world.getHeight(Heightmap.Type.OCEAN_FLOOR_WG,x,z);
        if(top<21)return false;
        BlockPos center=new BlockPos(x,10+rng.nextInt(top-19),z);
        if(!terrain(world.getBlockState(center)))return false;
        List<BlockPos> grass=new ArrayList<>();
        int spheres=3+rng.nextInt(5);
        for(int s=0;s<=spheres;s++){
            BlockPos c=center.offset(rng.nextInt(11)-5,rng.nextInt(7)-3,rng.nextInt(11)-5);
            int radius=5+rng.nextInt(3);
            for(int dx=-radius+1;dx<radius;dx++)for(int dz=-radius+1;dz<radius;dz++){
                int rem=radius*radius-dx*dx-dz*dz;
                if(rem<1)continue;
                int half=(int)Math.sqrt(rem-1);
                for(int dy=-half;dy<=half;dy++){
                    BlockPos p=c.offset(dx,dy,dz);
                    if(terrain(world.getBlockState(p)))world.setBlock(p,Blocks.CAVE_AIR.defaultBlockState(),2);
                }
                if(half<2)continue;
                BlockPos floor=c.offset(dx,-half-1,dz);
                if(terrain(world.getBlockState(floor))&&world.isEmptyBlock(floor.above())){
                    world.setBlock(floor,Blocks.GRASS_BLOCK.defaultBlockState(),2);
                    grass.add(floor);
                }
            }
        }
        Collections.shuffle(grass,rng);
        for(int i=0;i<=spheres*3&&i<grass.size();i++){
            BlockPos pos=grass.get(i).above();
            if(!world.isEmptyBlock(pos)||!world.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK))continue;
            if(rng.nextBoolean()){
                (rng.nextBoolean()?Features.OAK:rng.nextBoolean()?Features.FANCY_OAK:Features.JUNGLE_BUSH).place(world,generator,rng,pos);
            }else world.setBlock(pos,Blocks.GRASS.defaultBlockState(),2);
        }
        return !grass.isEmpty();
    }
}
