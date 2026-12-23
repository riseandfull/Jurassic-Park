package jurassic.forest;

import java.util.*;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.*;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.*;
import net.minecraftforge.items.*;
import static jurassic.forest.Greenhouse.*;

/** 跨墙端口仅能在组装的温室内生效。自动化管道即使持有旧引用也必须逐次验证相邻设备。 */
final class GreenLink implements IEnergyStorage,IFluidHandler,IItemHandler {
    private final GreenTile port;
    private final Direction facing;
    private final Map<Capability<?>,LazyOptional<?>> views=new IdentityHashMap<>();
    private boolean looking;
    GreenLink(GreenTile part,Direction face){port=part;facing=face;}
    void invalidate(){
        for(LazyOptional<?> view:views.values())view.invalidate();
        views.clear();
    }
    <T> LazyOptional<T> view(Capability<T> cap){
        if(get(cap)==null)return LazyOptional.empty();
        return views.computeIfAbsent(cap,k->LazyOptional.of(()->this)).cast();
    }
    private <T> T get(Capability<T> cap){
        World w=port.func_145831_w();
        BlockPos pos=port.func_174877_v();
        if(looking||w==null||w.field_72995_K||port.func_145837_r()||tile(w,pos)!=port)return null;
        Kind type=port.kind();
        GreenNetwork.Room r=GreenNetwork.room(w,pos);
        if(r==null||r.access!=0||type==null||!type.relay()||r.through(pos,type)!=facing)return null;
        BlockPos other=pos.func_177972_a(facing);
        TileEntity neighbor=w.func_175667_e(other)?w.func_175625_s(other):null;
        if(neighbor==null||neighbor instanceof GreenTile||neighbor.func_145837_r())return null;
        looking=true;
        try{
            T value=neighbor.getCapability(cap,facing.func_176734_d()).orElse(null);
            return value instanceof GreenLink?null:value;
        }finally{looking=false;}
    }
    private IItemHandler items(){return get(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY);}
    private IEnergyStorage power(){return get(CapabilityEnergy.ENERGY);}
    private IFluidHandler tank(){return get(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY);}
    private boolean slot(IItemHandler h,int i){return h!=null&&i>=0&&i<h.getSlots();}
    private boolean fluid(IFluidHandler h,int i){return h!=null&&i>=0&&i<h.getTanks();}
    @Override public int getSlots(){IItemHandler h=items();return h==null?0:h.getSlots();}
    @Override public ItemStack getStackInSlot(int i){IItemHandler h=items();return slot(h,i)?h.getStackInSlot(i):ItemStack.field_190927_a;}
    @Override public int getSlotLimit(int i){IItemHandler h=items();return slot(h,i)?h.getSlotLimit(i):0;}
    @Override public boolean isItemValid(int i,ItemStack s){IItemHandler h=items();return slot(h,i)&&h.isItemValid(i,s);}
    @Override public ItemStack insertItem(int i,ItemStack s,boolean test){IItemHandler h=items();return slot(h,i)?h.insertItem(i,s,test):s;}
    @Override public ItemStack extractItem(int i,int n,boolean test){IItemHandler h=items();return n>0&&slot(h,i)?h.extractItem(i,n,test):ItemStack.field_190927_a;}
    @Override public int getTanks(){IFluidHandler h=tank();return h==null?0:h.getTanks();}
    @Override public int getTankCapacity(int i){IFluidHandler h=tank();return fluid(h,i)?h.getTankCapacity(i):0;}
    @Override public FluidStack getFluidInTank(int i){IFluidHandler h=tank();return fluid(h,i)?h.getFluidInTank(i):FluidStack.EMPTY;}
    @Override public boolean isFluidValid(int i,FluidStack s){IFluidHandler h=tank();return fluid(h,i)&&h.isFluidValid(i,s);}
    @Override public int fill(FluidStack s,FluidAction a){IFluidHandler h=tank();return h==null?0:h.fill(s,a);}
    @Override public FluidStack drain(FluidStack s,FluidAction a){IFluidHandler h=tank();return h==null?FluidStack.EMPTY:h.drain(s,a);}
    @Override public FluidStack drain(int n,FluidAction a){IFluidHandler h=tank();return h==null||n<=0?FluidStack.EMPTY:h.drain(n,a);}
    @Override public int getMaxEnergyStored(){IEnergyStorage h=power();return h==null?0:h.getMaxEnergyStored();}
    @Override public int getEnergyStored(){IEnergyStorage h=power();return h==null?0:h.getEnergyStored();}
    @Override public boolean canReceive(){IEnergyStorage h=power();return h!=null&&h.canReceive();}
    @Override public boolean canExtract(){IEnergyStorage h=power();return h!=null&&h.canExtract();}
    @Override public int receiveEnergy(int n,boolean test){IEnergyStorage h=power();return h==null||n<=0?0:h.receiveEnergy(n,test);}
    @Override public int extractEnergy(int n,boolean test){IEnergyStorage h=power();return h==null||n<=0?0:h.extractEnergy(n,test);}
}
