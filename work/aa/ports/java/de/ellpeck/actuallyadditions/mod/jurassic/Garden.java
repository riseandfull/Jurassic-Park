package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.blocks.ActuallyBlocks;
import de.ellpeck.actuallyadditions.mod.blocks.base.BlockBase;
import java.util.Random;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.util.Direction;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.IPlantable;

/** 小火把和温室玻璃的形状、照明以及定时生长。 */
public final class Garden {
    public static class SmallTorch extends BlockBase {
        public static final DirectionProperty FACE=DirectionProperty.create("facing",d->d!=Direction.DOWN);
        private static final VoxelShape UP=Block.box(7,0,7,9,5,9), EAST=Block.box(0,4,7,3,9,9), WEST=Block.box(13,4,7,16,9,9),
            NORTH=Block.box(7,4,13,9,9,16), SOUTH=Block.box(7,4,0,9,9,3);
        public SmallTorch(){
            super(Properties.of(Material.DECORATION).noCollission().instabreak().lightLevel(s->10).sound(SoundType.WOOD));
            registerDefaultState(stateDefinition.any().setValue(FACE,Direction.UP));
        }
        @Override protected void createBlockStateDefinition(StateContainer.Builder<Block,BlockState> state){state.add(FACE);}
        @Override public VoxelShape getShape(BlockState state,IBlockReader level,BlockPos pos,ISelectionContext context){
            switch(state.getValue(FACE)){
                case EAST:return EAST;
                case WEST:return WEST;
                case NORTH:return NORTH;
                case SOUTH:return SOUTH;
                default:return UP;
            }
        }
        @Override public BlockState getStateForPlacement(BlockItemUseContext context){
            Direction clicked=context.getClickedFace();
            if(clicked!=Direction.DOWN){
                BlockState s=defaultBlockState().setValue(FACE,clicked);
                if(s.canSurvive(context.getLevel(),context.getClickedPos()))return s;
            }
            for(Direction look:context.getNearestLookingDirections()){
                if(look==Direction.UP)continue;
                BlockState s=defaultBlockState().setValue(FACE,look.getOpposite());
                if(s.canSurvive(context.getLevel(),context.getClickedPos()))return s;
            }
            return null;
        }
        @Override public boolean canSurvive(BlockState state,IWorldReader level,BlockPos pos){
            Direction face=state.getValue(FACE);
            BlockPos support=pos.relative(face.getOpposite());
            return face==Direction.UP?Block.canSupportCenter(level,support,face):level.getBlockState(support).isFaceSturdy(level,support,face);
        }
        @Override public BlockState updateShape(BlockState state,Direction dir,BlockState neighbor,IWorld level,BlockPos pos,BlockPos next){
            if(dir==state.getValue(FACE).getOpposite()&&!canSurvive(state,level,pos))return Blocks.AIR.defaultBlockState();
            return super.updateShape(state,dir,neighbor,level,pos,next);
        }
        @Override public BlockState rotate(BlockState s,Rotation rot){return s.setValue(FACE,rot.rotate(s.getValue(FACE)));}
        @Override public BlockState mirror(BlockState s,Mirror mirror){return s.setValue(FACE,mirror.mirror(s.getValue(FACE)));}
        @Override public void animateTick(BlockState state,World w,BlockPos pos,Random rand){
            Direction face=state.getValue(FACE).getOpposite();
            double x=pos.getX()+.5+.35*face.getStepX(),y=pos.getY()+(face==Direction.DOWN?.40:.62),z=pos.getZ()+.5+.35*face.getStepZ();
            w.addParticle(ParticleTypes.SMOKE,x,y,z,0,0,0);
            w.addParticle(ParticleTypes.FLAME,x,y,z,0,0,0);
        }
    }

    public static class Glass extends BlockBase {
        public Glass(){super(ActuallyBlocks.defaultPickProps(0,.5F,10F).sound(SoundType.GLASS).noOcclusion().randomTicks());}
        @Override public boolean propagatesSkylightDown(BlockState state,IBlockReader level,BlockPos pos){return true;}
        @Override public int getLightBlock(BlockState state,IBlockReader level,BlockPos pos){return 0;}
        @Override public boolean skipRendering(BlockState state,BlockState adjacent,Direction face){return adjacent.getBlock()==this||super.skipRendering(state,adjacent,face);}
        @Override public void onPlace(BlockState state,World level,BlockPos pos,BlockState previous,boolean moving){
            if(!level.isClientSide&&previous.getBlock()!=this)schedule((ServerWorld)level,pos,level.random);
        }
        private void schedule(ServerWorld world,BlockPos pos,Random rand){
            if(!world.getBlockTicks().hasScheduledTick(pos,this))world.getBlockTicks().scheduleTick(pos,this,100+rand.nextInt(100));
        }
        // 早期开发版只有随机刻。旧区块第一次随机刻时补发计划刻，不叠加生长。
        @Override public void randomTick(BlockState state,ServerWorld world,BlockPos pos,Random rand){schedule(world,pos,rand);}
        @Override public void tick(BlockState state,ServerWorld world,BlockPos pos,Random rand){
            schedule(world,pos,rand);
            if(!world.isDay()||!world.canSeeSkyFromBelowWater(pos))return;
            BlockPos below=target(world,pos);
            if(below==null)return;
            BlockState before=world.getBlockState(below);
            before.randomTick(world,below,rand);
            if(world.getBlockState(below)!=before)world.levelEvent(2005,below,0);
        }
        public BlockPos target(World world,BlockPos pos){
            for(int y=pos.getY()-1;y>0;y--){
                BlockPos next=new BlockPos(pos.getX(),y,pos.getZ());
                BlockState state=world.getBlockState(next);
                if(state.isAir(world,next))continue;
                Block plant=state.getBlock();
                return !(plant instanceof GrassBlock)&&(plant instanceof IGrowable||plant instanceof IPlantable)?next:null;
            }
            return null;
        }
    }
}
