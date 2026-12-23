package local.tinker;

import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.state.*;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.world.*;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.*;

/** 晾晒架的加工计时只在服务端运行。陈列架复用相同的挂钩，永不转换物品。 */
public final class LegacyRack extends Block {
    static final IntegerProperty FACE=IntegerProperty.func_177719_a("mount",0,7);
    static final VoxelShape[] BOUNDS={
        func_208617_a(0,12,0,16,16,4),func_208617_a(12,12,0,16,16,16),
        func_208617_a(0,12,12,16,16,16),func_208617_a(0,12,0,4,16,16),
        func_208617_a(0,12,6,16,16,10),func_208617_a(6,12,0,10,16,16),
        func_208617_a(0,0,6,16,4,10),func_208617_a(6,0,0,10,4,16)};
    public final boolean drying;
    LegacyRack(boolean dry){
        super(AbstractBlock.Properties.func_200950_a(Blocks.field_196662_n).func_200948_a(.7f,2).func_226896_b_());
        drying=dry;
    }
    @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(FACE);}
    @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos p,ISelectionContext c){return BOUNDS[s.func_177229_b(FACE)];}
    @Override public BlockState func_196258_a(BlockItemUseContext c){
        Direction anchor=c.func_196000_l().func_176734_d();
        BlockState nearby=c.func_195991_k().func_180495_p(c.func_195995_a().func_177972_a(anchor));
        int mount;
        if(nearby.func_177230_c() instanceof LegacyRack)mount=nearby.func_177229_b(FACE);
        else switch(anchor) {
            case NORTH:mount=0;break;
            case EAST:mount=1;break;
            case SOUTH:mount=2;break;
            case WEST:mount=3;break;
            default:mount=(anchor==Direction.UP?4:6)+(c.func_195992_f().func_176740_k()==Direction.Axis.X?1:0);
        }
        return func_176223_P().func_206870_a(FACE,mount);
    }
    @Override public BlockState func_185499_a(BlockState state,Rotation rotation){
        int mount=state.func_177229_b(FACE);
        if(mount<4)return state.func_206870_a(FACE,(mount+rotation.ordinal())&3);
        return state.func_206870_a(FACE,mount^(rotation.ordinal()&1));
    }
    @Override public BlockState func_185471_a(BlockState state,Mirror mirror){
        int mount=state.func_177229_b(FACE);
        if(mount<4&&((mirror==Mirror.LEFT_RIGHT&&mount%2==0)||(mirror==Mirror.FRONT_BACK&&mount%2==1)))
            return state.func_206870_a(FACE,mount^2);
        return state;
    }
    @Override public boolean hasTileEntity(BlockState s){return true;}
    @Override public TileEntity createTileEntity(BlockState s,IBlockReader w){return new Hook();}
    @Override public boolean func_149740_M(BlockState s){return true;}
    @Override public int func_180641_l(BlockState s,World w,BlockPos p){
        TileEntity te=w.func_175625_s(p);
        return te instanceof Hook&&((Hook)te).ready()?15:0;
    }
    @Override public ActionResultType func_225533_a_(BlockState st,World w,BlockPos pos,PlayerEntity pl,Hand hand,BlockRayTraceResult hit){
        TileEntity te=w.func_175625_s(pos);
        if(!(te instanceof Hook))return ActionResultType.PASS;
        Hook hook=(Hook)te;
        ItemStack held=pl.func_184586_b(hand);
        if(hook.shown.func_190926_b()&&held.func_190926_b())return ActionResultType.PASS;
        if(!w.field_72995_K){
            if(hook.shown.func_190926_b()){
                ItemStack piece=held.func_77946_l();piece.func_190920_e(1);
                if(!pl.field_71075_bZ.field_75098_d)held.func_190918_g(1);
                hook.set(piece);
            } else ItemHandlerHelper.giveItemToPlayer(pl,hook.take());
        }
        return ActionResultType.SUCCESS;
    }
    @Override public void func_196243_a(BlockState st,World w,BlockPos p,BlockState next,boolean moving){
        if(st.func_177230_c()!=next.func_177230_c()&&!w.field_72995_K){
            TileEntity te=w.func_175625_s(p);
            if(te instanceof Hook)Block.func_180635_a(w,p,((Hook)te).take());
        }
        super.func_196243_a(st,w,p,next,moving);
    }
    public static final class Hook extends TileEntity implements ITickableTileEntity,IItemHandler {
        private LazyOptional<IItemHandler> cap=LazyOptional.of(()->this);
        private ItemStack shown=ItemStack.field_190927_a;
        private int elapsed;
        private int duration;
        public Hook(){super(LegacyGadgets.HOOK.get());}
        boolean drying(){Block b=func_195044_w().func_177230_c();return b instanceof LegacyRack&&((LegacyRack)b).drying;}
        public ItemStack stack(){return shown;}
        public int elapsed(){return elapsed;}
        public int duration(){return duration;}
        public boolean ready(){return !shown.func_190926_b()&&duration==0;}
        private void set(ItemStack stack){
            shown=stack;
            elapsed=0;
            LegacyGadgets.Drying recipe=drying()?LegacyGadgets.lookup(stack):null;
            duration=recipe==null?0:recipe.ticks;
            update();
        }
        private ItemStack take(){
            ItemStack held=shown;
            if(!held.func_190926_b())set(ItemStack.field_190927_a);
            return held;
        }
        private void update(){
            func_70296_d();
            if(field_145850_b==null)return;
            BlockState state=func_195044_w();
            field_145850_b.func_184138_a(field_174879_c,state,state,3);
            field_145850_b.func_175666_e(field_174879_c,state.func_177230_c());
        }
        @Override public void func_73660_a(){
            if(duration<=0||field_145850_b==null||field_145850_b.field_72995_K||shown.func_190926_b())return;
            if(++elapsed>=duration){
                LegacyGadgets.Drying recipe=drying()?LegacyGadgets.lookup(shown):null;
                ItemStack out=recipe==null?ItemStack.field_190927_a:recipe.make();
                if(!out.func_190926_b())shown=out;
                duration=elapsed=0;
                update();
            } else if(elapsed%20==0)func_70296_d();
        }
        @Override public CompoundNBT func_189515_b(CompoundNBT n){
            super.func_189515_b(n);
            n.func_218657_a("Item",shown.func_77955_b(new CompoundNBT()));
            n.func_74768_a("Time",elapsed);
            n.func_74768_a("MaxTime",duration);
            return n;
        }
        @Override public void func_230337_a_(BlockState s,CompoundNBT n){
            super.func_230337_a_(s,n);
            shown=ItemStack.func_199557_a(n.func_74775_l("Item"));
            elapsed=n.func_74762_e("Time");
            duration=n.func_74762_e("MaxTime");
        }
        @Override public CompoundNBT func_189517_E_(){return func_189515_b(new CompoundNBT());}
        @Override public SUpdateTileEntityPacket func_189518_D_(){return new SUpdateTileEntityPacket(field_174879_c,0,func_189517_E_());}
        @Override public void onDataPacket(NetworkManager manager,SUpdateTileEntityPacket packet){func_230337_a_(func_195044_w(),packet.func_148857_g());}
        @Override public AxisAlignedBB getRenderBoundingBox(){return new AxisAlignedBB(field_174879_c).func_72314_b(.1,.9,.1);}
        @Override public <T> LazyOptional<T> getCapability(Capability<T> type,Direction side){
            return type==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY?cap.cast():super.getCapability(type,side);
        }
        @Override public void invalidateCaps(){super.invalidateCaps();cap.invalidate();}
        @Override public int getSlots(){return drying()?2:1;}
        @Override public ItemStack getStackInSlot(int slot){return slot==(drying()&&ready()?1:0)?shown:ItemStack.field_190927_a;}
        @Override public int getSlotLimit(int slot){return 1;}
        @Override public boolean isItemValid(int slot,ItemStack stack){return slot==0&&!stack.func_190926_b();}
        @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){
            if(!isItemValid(slot,stack)||!shown.func_190926_b())return stack;
            ItemStack rest=stack.func_77946_l();
            ItemStack piece=rest.func_77979_a(1);
            if(!simulate)set(piece);
            return rest;
        }
        @Override public ItemStack extractItem(int slot,int amount,boolean simulate){
            if(amount<=0||slot!=(drying()?1:0)||!ready())return ItemStack.field_190927_a;
            return simulate?shown.func_77946_l():take();
        }
    }
}
