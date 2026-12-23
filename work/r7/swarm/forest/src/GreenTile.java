package jurassic.forest;

import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.*;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.*;
import net.minecraftforge.items.*;
import static jurassic.forest.Greenhouse.*;

/** 只有同一座已组装温室的端口能访问其共享存储。管道保存旧引用时也逐次验证。 */
public class GreenTile extends TileEntity {
    static final int MAX_WATER=10000,MAX_ENERGY=100000;
    int water,energy,work;
    java.util.UUID builder;
    int access;
    float temperature,humidity;
    String plain="",glass="",skin="",visible="";
    private ItemStackHandler inventory;
    private LazyOptional<IEnergyStorage> power;
    private LazyOptional<IFluidHandler> fluids;
    private LazyOptional<IItemHandler> drops;
    private GreenLink[] links;
    GreenTile(){this(TILE.get());}
    private GreenTile(net.minecraft.tileentity.TileEntityType<?> type){super(type);}
    static final class Sprinkler extends GreenTile {
        Sprinkler(){super(SPRAY.get());}
    }
    Kind kind(){return Greenhouse.kind(func_195044_w().func_177230_c());}
    @Override public void onLoad(){super.onLoad();GreenNetwork.add(func_145831_w(),func_174877_v(),kind());}
    @Override public void onChunkUnloaded(){GreenNetwork.remove(func_145831_w(),func_174877_v());super.onChunkUnloaded();}
    @Override public void func_145843_s(){GreenNetwork.remove(func_145831_w(),func_174877_v());super.func_145843_s();}
    void breakPart(){
        World w=func_145831_w();
        if(inventory!=null)for(int i=0;i<inventory.getSlots();i++){
            ItemStack stack=inventory.getStackInSlot(i);
            if(!stack.func_190926_b()){
                net.minecraft.inventory.InventoryHelper.func_180173_a(w,func_174877_v().func_177958_n()+.5,
                    func_174877_v().func_177956_o()+.5,func_174877_v().func_177952_p()+.5,stack);
                inventory.setStackInSlot(i,ItemStack.field_190927_a);
            }
        }
        GreenNetwork.remove(w,func_174877_v());
    }
    private GreenTile central(){return central(false);}
    private GreenTile central(boolean manual){
        World w=func_145831_w();
        if(func_145837_r()||w==null||w.field_72995_K||tile(w,func_174877_v())!=this)return null;
        GreenNetwork.Room room=GreenNetwork.room(w,func_174877_v());
        return room==null||!manual&&room.access!=0?null:tile(w,room.low);
    }
    boolean consumeWater(int n){
        if(water<n)return false;
        water-=n;func_70296_d();return true;
    }
    boolean consumeEnergy(int n){
        if(energy<n)return false;
        energy-=n;func_70296_d();return true;
    }
    ItemStackHandler storage(){
        if(inventory==null)inventory=new ItemStackHandler(5){
            @Override public boolean isItemValid(int slot,ItemStack s){
                return slot==0&&FluidUtil.getFluidContained(s).map(f->f.getFluid()==Fluids.field_204546_a).orElse(false);
            }
            @Override public int getSlotLimit(int slot){return slot==0?1:64;}
            @Override protected void onContentsChanged(int slot){GreenTile.this.func_70296_d();}
        };
        return inventory;
    }
    void drainCan(){
        if(inventory==null||inventory.getStackInSlot(0).func_190926_b())return;
        ItemStack can=inventory.getStackInSlot(0);
        if(can.func_190916_E()!=1)return;
        FluidActionResult result=FluidUtil.tryEmptyContainer(can,new Water(true),MAX_WATER,null,true);
        if(result.isSuccess())inventory.setStackInSlot(0,result.getResult());
    }
    boolean interactTank(PlayerEntity p,Hand h){return FluidUtil.interactWithFluidHandler(p,h,new Water(true));}
    final class Power implements IEnergyStorage {
        @Override public int getMaxEnergyStored(){return MAX_ENERGY;}
        @Override public boolean canReceive(){return true;}
        @Override public boolean canExtract(){return false;}
        @Override public int extractEnergy(int max,boolean simulate){return 0;}
        @Override public int getEnergyStored(){GreenTile t=central();return t==null?0:t.energy;}
        @Override public int receiveEnergy(int max,boolean simulate){
            GreenTile t=central();if(t==null||max<=0)return 0;
            int accepted=Math.min(2000,Math.min(max,MAX_ENERGY-t.energy));
            if(accepted>0&&!simulate){t.energy+=accepted;t.func_70296_d();}
            return accepted;
        }
    }
    final class Water implements IFluidHandler {
        final boolean manual;
        Water(){this(false);}
        Water(boolean manual){this.manual=manual;}
        @Override public int getTanks(){return 1;}
        @Override public int getTankCapacity(int n){return n==0?MAX_WATER:0;}
        @Override public FluidStack getFluidInTank(int n){
            GreenTile t=central(manual);
            return n!=0||t==null||t.water==0?FluidStack.EMPTY:new FluidStack(Fluids.field_204546_a,t.water);
        }
        @Override public boolean isFluidValid(int n,FluidStack stack){return n==0&&stack.getFluid()==Fluids.field_204546_a;}
        @Override public int fill(FluidStack stack,FluidAction action){
            GreenTile t=central(manual);if(t==null||!isFluidValid(0,stack)||stack.isEmpty())return 0;
            int accepted=Math.min(stack.getAmount(),MAX_WATER-t.water);
            if(action.execute()&&accepted>0){t.water+=accepted;t.func_70296_d();}
            return accepted;
        }
        @Override public FluidStack drain(FluidStack stack,FluidAction action){
            return isFluidValid(0,stack)?drain(stack.getAmount(),action):FluidStack.EMPTY;
        }
        @Override public FluidStack drain(int max,FluidAction action){
            GreenTile t=central(manual);if(t==null||max<=0||t.water==0)return FluidStack.EMPTY;
            int amount=Math.min(max,t.water);
            if(action.execute())t.consumeWater(amount);
            return new FluidStack(Fluids.field_204546_a,amount);
        }
    }
    boolean addLoot(ItemStack stack){
        for(int slot=1;slot<=4&&!stack.func_190926_b();slot++){
            ItemStack prior=storage().getStackInSlot(slot);
            if(!prior.func_190926_b()&&(!ItemStack.func_179545_c(stack,prior)||!ItemStack.func_77970_a(stack,prior)))continue;
            int n=Math.min(stack.func_190916_E(),stack.func_77976_d()-prior.func_190916_E());
            if(n<=0)continue;
            ItemStack out=stack.func_77946_l();out.func_190920_e(prior.func_190916_E()+n);
            storage().setStackInSlot(slot,out);stack.func_190918_g(n);
        }
        return stack.func_190926_b();
    }
    final class Hatch implements IItemHandler {
        @Override public int getSlots(){return 4;}
        @Override public ItemStack getStackInSlot(int n){return central()==null?ItemStack.field_190927_a:storage().getStackInSlot(n+1);}
        @Override public int getSlotLimit(int n){return 64;}
        @Override public boolean isItemValid(int n,ItemStack s){return false;}
        @Override public ItemStack insertItem(int n,ItemStack s,boolean test){return s;}
        @Override public ItemStack extractItem(int n,int amount,boolean test){
            return central()==null?ItemStack.field_190927_a:storage().extractItem(n+1,amount,test);
        }
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability,Direction side){
        World w=func_145831_w();
        if(w==null||w.field_72995_K||func_145837_r())return super.getCapability(capability,side);
        Kind k=kind();
        if(k==Kind.GEARBOX&&capability==CapabilityEnergy.ENERGY){
            if(power==null)power=LazyOptional.of(Power::new);
            return power.cast();
        }
        if(k==Kind.VALVE&&capability==CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY){
            if(fluids==null)fluids=LazyOptional.of(Water::new);
            return fluids.cast();
        }
        if(k==Kind.BUTTERFLY_HATCH&&capability==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY){
            if(drops==null)drops=LazyOptional.of(Hatch::new);
            return drops.cast();
        }
        if(k!=null&&k.relay()&&(capability==CapabilityEnergy.ENERGY||capability==CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY||
               capability==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)){
            GreenNetwork.Room room=GreenNetwork.room(w,func_174877_v());
            Direction dir=room==null?null:room.through(func_174877_v(),k);
            if(dir!=null&&(side==null||side==dir.func_176734_d())){
                if(links==null)links=new GreenLink[6];
                if(links[dir.ordinal()]==null)links[dir.ordinal()]=new GreenLink(this,dir);
                return links[dir.ordinal()].view(capability);
            }
        }
        return super.getCapability(capability,side);
    }
    @Override public void invalidateCaps(){
        super.invalidateCaps();
        if(power!=null){power.invalidate();power=null;}
        if(fluids!=null){fluids.invalidate();fluids=null;}
        if(drops!=null){drops.invalidate();drops=null;}
        if(links!=null){for(GreenLink link:links)if(link!=null)link.invalidate();links=null;}
    }
    float transmission(){return "minecraft:glass".equals(visible)?.5f:.25f;}
    void refreshSkin(GreenTile master){
        Kind k=kind();
        if(k==null||k==Kind.DOOR||k==Kind.SPRINKLER)return;
        String value=skin.isEmpty()?(k==Kind.GLASS?master.glass:master.plain):skin;
        if(!visible.equals(value)){
            visible=value;func_70296_d();
            BlockState state=func_195044_w();
            func_145831_w().func_184138_a(func_174877_v(),state,state,2);
        }
    }
    @Override public CompoundNBT func_189515_b(CompoundNBT data){
        super.func_189515_b(data);
        if(builder!=null)data.func_186854_a("Builder",builder);
        if(access!=0)data.func_74768_a("Access",access);
        if(water>0)data.func_74768_a("Water",water);
        if(energy>0)data.func_74768_a("Energy",energy);
        if(work>0)data.func_74768_a("Work",work);
        if(temperature!=0)data.func_74776_a("Temperature",temperature);
        if(humidity!=0)data.func_74776_a("Humidity",humidity);
        if(inventory!=null)data.func_218657_a("Items",inventory.serializeNBT());
        if(!plain.isEmpty())data.func_74778_a("Plain",plain);
        if(!glass.isEmpty())data.func_74778_a("Glass",glass);
        if(!skin.isEmpty())data.func_74778_a("Skin",skin);
        if(!visible.isEmpty())data.func_74778_a("Visible",visible);
        return data;
    }
    @Override public void func_230337_a_(BlockState state,CompoundNBT data){
        super.func_230337_a_(state,data);
        builder=data.func_186855_b("Builder")?data.func_186857_a("Builder"):null;
        access=Math.min(2,Math.max(0,data.func_74762_e("Access")));
        water=Math.max(0,Math.min(MAX_WATER,data.func_74762_e("Water")));
        energy=Math.max(0,Math.min(MAX_ENERGY,data.func_74762_e("Energy")));
        work=Math.max(0,Math.min(25,data.func_74762_e("Work")));
        temperature=data.func_74760_g("Temperature");humidity=data.func_74760_g("Humidity");
        if(data.func_74764_b("Items"))storage().deserializeNBT(data.func_74775_l("Items"));else inventory=null;
        plain=data.func_74779_i("Plain");glass=data.func_74779_i("Glass");
        skin=data.func_74779_i("Skin");visible=data.func_74779_i("Visible");
    }
    @Override public CompoundNBT func_189517_E_(){
        CompoundNBT data=super.func_189515_b(new CompoundNBT());
        data.func_74778_a("Visible",visible);return data;
    }
    @Override public SUpdateTileEntityPacket func_189518_D_(){return new SUpdateTileEntityPacket(func_174877_v(),0,func_189517_E_());}
    @Override public void onDataPacket(NetworkManager n,SUpdateTileEntityPacket packet){
        visible=packet.func_148857_g().func_74779_i("Visible");requestModelDataUpdate();
        if(func_145831_w()!=null)func_145831_w().func_184138_a(func_174877_v(),func_195044_w(),func_195044_w(),2);
    }
}
