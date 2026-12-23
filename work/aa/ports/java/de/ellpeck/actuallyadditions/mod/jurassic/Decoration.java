package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.blocks.ActuallyBlocks;
import de.ellpeck.actuallyadditions.mod.items.ActuallyItems;
import de.ellpeck.actuallyadditions.mod.network.*;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.state.*;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.world.*;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;
import java.util.function.Supplier;

/** 手册讲台保存放置者指定的公开页面，微笑云保存所有玩家可见的名字。 */
public final class Decoration {
    public static final BooleanProperty FLUFFY=BooleanProperty.create("fluffy");
    public static final Supplier<Block> STAND=ActuallyBlocks.BLOCKS.register("booklet_stand",Stand::new);
    public static final Supplier<Block> CLOUD=ActuallyBlocks.BLOCKS.register("smiley_cloud",Cloud::new);
    private static final Supplier<TileEntityType<?>> TYPE=ActuallyBlocks.TILES.register("decoration",
        ()->TileEntityType.Builder.of(Mark::new,STAND.get(),CLOUD.get()).build(null));
    @SuppressWarnings("unchecked")
    static TileEntityType<Mark> type(){return (TileEntityType<Mark>)TYPE.get();}
    public static void init(){
        ActuallyItems.ITEMS.register("booklet_stand",()->new BlockItem(STAND.get(),ActuallyItems.defaultProps().rarity(Rarity.RARE)));
        ActuallyItems.ITEMS.register("smiley_cloud",()->new BlockItem(CLOUD.get(),ActuallyItems.defaultProps().rarity(Rarity.RARE)));
    }
    public static final IDataHandler OPEN=(tag,ctx)->{
        if(ctx.getDirection()==NetworkDirection.PLAY_TO_CLIENT)DecorationClient.open(tag);
    };
    public static final IDataHandler EDIT=(tag,ctx)->{
        ServerPlayerEntity p=ctx.getSender();
        if(p==null||p.isSpectator()||!tag.contains("Pos",4))return;
        BlockPos pos=BlockPos.of(tag.getLong("Pos"));
        if(p.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>64||!p.level.hasChunkAt(pos)||!p.level.mayInteract(p,pos))return;
        TileEntity tile=p.level.getBlockEntity(pos);
        if(tile instanceof Mark)((Mark)tile).edit(p,tag.getBoolean("Cloud"),tag.getString("Text"),tag.getInt("Recipe"));
    };

    private static class Stand extends HorizontalBlock {
        Stand(){this(AbstractBlock.Properties.of(Material.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion());}
        Stand(AbstractBlock.Properties props){super(props);registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));}
        @Override protected void createBlockStateDefinition(StateContainer.Builder<Block,BlockState> builder){builder.add(FACING);}
        @Override public BlockState getStateForPlacement(BlockItemUseContext c){
            return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
        }
        @Override public VoxelShape getShape(BlockState state,IBlockReader world,BlockPos pos,ISelectionContext ctx){
            switch(state.getValue(FACING)){
                case NORTH:return box(0,3,15,16,14,16);
                case EAST:return box(0,3,0,1,14,16);
                case SOUTH:return box(0,3,0,16,14,1);
                default:return box(15,3,0,16,14,16);
            }
        }
        @Override public boolean hasTileEntity(BlockState state){return true;}
        @Override public TileEntity createTileEntity(BlockState state,IBlockReader world){return new Mark();}
        @Override public void setPlacedBy(World world,BlockPos pos,BlockState state,LivingEntity owner,ItemStack stack){
            super.setPlacedBy(world,pos,state,owner,stack);
            if(!world.isClientSide&&owner instanceof PlayerEntity&&world.getBlockEntity(pos) instanceof Mark){
                Mark mark=(Mark)world.getBlockEntity(pos);
                mark.owner=owner.getUUID();mark.setChanged();
            }
        }
        @Override public ActionResultType use(BlockState state,World level,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            if(p instanceof ServerPlayerEntity&&level.getBlockEntity(pos) instanceof Mark){
                Mark mark=(Mark)level.getBlockEntity(pos);
                CompoundNBT message=new CompoundNBT();
                message.putBoolean("Cloud",this instanceof Cloud);message.putBoolean("Editable",mark.ownedBy(p));
                message.putLong("Pos",pos.asLong());message.putString("Text",mark.text);message.putInt("Recipe",mark.recipe);
                PacketHandler.sendTo(new PacketServerToClient(message,OPEN),(ServerPlayerEntity)p);
            }
            return ActionResultType.sidedSuccess(level.isClientSide);
        }
    }
    static final class Cloud extends Stand {
        Cloud(){super(AbstractBlock.Properties.of(Material.WOOL).strength(.5F,5).sound(SoundType.WOOL).noOcclusion());
            registerDefaultState(defaultBlockState().setValue(FLUFFY,false));
        }
        @Override protected void createBlockStateDefinition(StateContainer.Builder<Block,BlockState> builder){builder.add(FACING,FLUFFY);}
        @Override public VoxelShape getShape(BlockState state,IBlockReader world,BlockPos pos,ISelectionContext ctx){
            return box(1,0,1,15,state.getValue(FLUFFY)?16:12,15);
        }
        @Override public void animateTick(BlockState state,World level,BlockPos pos,Random rng){
            if(rng.nextInt(30)==0)for(int i=0;i<2;i++){
                level.addParticle(ParticleTypes.HEART,pos.getX()+rng.nextDouble(),pos.getY()+.65+rng.nextDouble(),
                    pos.getZ()+rng.nextDouble(),rng.nextGaussian()*.02,rng.nextGaussian()*.02,rng.nextGaussian()*.02);
            }
        }
    }

    public static final class Mark extends TileEntity {
        private UUID owner;
        private String previousOwner="";
        public String text="";
        public int recipe;
        Mark(){super(type());}
        private boolean ownedBy(PlayerEntity player){
            if(owner!=null)return owner.equals(player.getUUID());
            return !previousOwner.isEmpty()&&previousOwner.equalsIgnoreCase(player.getGameProfile().getName());
        }
        public boolean edit(PlayerEntity player,boolean cloud,String value,int page){
            if(level==null||level.isClientSide||isRemoved()||value==null||value.length()>96||cloud!=getBlockState().is(CLOUD.get()))return false;
            if(cloud){
                if(value.length()>32||value.codePoints().anyMatch(c->Character.isISOControl(c)||c==167))return false;
                text=value.trim();
                if(!text.isEmpty())Progress.award(player,"name_smiley_cloud");
                boolean fluffy="Pink Fluffy Unicloud".equals(text);
                if(getBlockState().getValue(FLUFFY)!=fluffy)level.setBlock(worldPosition,getBlockState().setValue(FLUFFY,fluffy),3);
            }else{
                if(!ownedBy(player)||!value.matches("[a-z0-9_./-]+")||page<0||page>4095||
                    page>=Ribbons.CHAPTER&&BookChapters.id((page-Ribbons.CHAPTER)/16).isEmpty()||
                    !ForgeRegistries.ITEMS.containsKey(new ResourceLocation("actuallyadditions",value)))return false;
                owner=player.getUUID();previousOwner="";
                text=value;recipe=page;
            }
            setChanged();
            BlockState state=getBlockState();level.sendBlockUpdated(worldPosition,state,state,3);
            return true;
        }
        @Override public CompoundNBT save(CompoundNBT n){
            super.save(n);
            if(owner!=null)n.putUUID("Owner",owner);
            else if(!previousOwner.isEmpty())n.putString("Player",previousOwner);
            n.putString("Text",text);n.putInt("Recipe",recipe);return n;
        }
        @Override public void load(BlockState state,CompoundNBT n){
            super.load(state,n);owner=LegacyStorage.readId(n,"Owner");
            // 旧版只保存放置者名字。仅在没有新版身份记录时才按旧规则匹配，首次编辑后保存 UUID。
            previousOwner=owner==null&&!n.contains("Owner")&&state.is(STAND.get())?n.getString("Player"):"";
            text=n.getString("Text");recipe=MathHelper.clamp(n.getInt("Recipe"),0,4095);
            if(state.is(CLOUD.get())){
                if(!n.contains("Text",8))text=n.getString("Name");
                if(text.length()>32)text=text.substring(0,32);
            }else{
                if(!n.contains("Text",8)&&n.contains("SavedEntry",10)){
                    int key=Ribbons.oldKey(n.getCompound("SavedEntry"));
                    if(key>=0){recipe=key;text=BookChapters.icon((key-Ribbons.CHAPTER)/16);}
                }
                if(!text.isEmpty()&&(!text.matches("[a-z0-9_./-]{1,96}")||
                    !ForgeRegistries.ITEMS.containsKey(new ResourceLocation("actuallyadditions",text)))){
                    text="";recipe=0;
                }
            }
        }
        @Override public CompoundNBT getUpdateTag(){return save(new CompoundNBT());}
        @Override public SUpdateTileEntityPacket getUpdatePacket(){return new SUpdateTileEntityPacket(worldPosition,1,getUpdateTag());}
        @Override public void onDataPacket(NetworkManager manager,SUpdateTileEntityPacket packet){
            if(packet.getTag()!=null)load(getBlockState(),packet.getTag());
        }
    }
}
