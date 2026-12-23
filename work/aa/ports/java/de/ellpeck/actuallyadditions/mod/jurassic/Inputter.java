package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.blocks.ActuallyBlocks;
import de.ellpeck.actuallyadditions.mod.inventory.ActuallyContainers;
import de.ellpeck.actuallyadditions.mod.inventory.ContainerFilter;
import de.ellpeck.actuallyadditions.mod.inventory.slot.SlotFilter;
import de.ellpeck.actuallyadditions.mod.items.ActuallyItems;
import de.ellpeck.actuallyadditions.mod.items.DrillItem;
import de.ellpeck.actuallyadditions.mod.network.IDataHandler;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.*;
import net.minecraftforge.common.ToolType;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.items.*;
import java.util.*;
import java.util.function.Supplier;

/** r59 的物品输入输出器。左侧抽取，右侧送出，端点范围采用含起不含止的槽号。 */
public final class Inputter {
    static final Direction[] DIRECTIONS={Direction.UP,Direction.DOWN,Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
    static final Supplier<Block> BASIC=ActuallyBlocks.BLOCKS.register("inputter",()->new Device(false));
    static final Supplier<Block> ADVANCED=ActuallyBlocks.BLOCKS.register("inputter_advanced",()->new Device(true));
    static final Supplier<TileEntityType<?>> NORMAL=ActuallyBlocks.TILES.register("inputter",
        ()->TileEntityType.Builder.of(()->new Node(false),BASIC.get()).build(null));
    static final Supplier<TileEntityType<?>> FILTERED=ActuallyBlocks.TILES.register("inputter_advanced",
        ()->TileEntityType.Builder.of(()->new Node(true),ADVANCED.get()).build(null));
    public static final RegistryObject<ContainerType<Menu>> MENU=ActuallyContainers.CONTAINERS.register("inputter",
        ()->IForgeContainerType.create((id,inv,b)->new Menu(id,inv,null,b.readBoolean())));
    public static void init(){
        ActuallyItems.ITEMS.register("inputter",()->new BlockItem(BASIC.get(),ActuallyItems.defaultProps()));
        ActuallyItems.ITEMS.register("inputter_advanced",()->new BlockItem(ADVANCED.get(),ActuallyItems.defaultProps()));
    }

    /** 只允许当前菜单的持有者更改正在操作的方块，不依赖客户端提供坐标。 */
    public static final IDataHandler RANGE=(tag,context)->{
        ServerPlayerEntity p=context.getSender();
        if(p==null||!(p.containerMenu instanceof Menu)||tag.getInt("Window")!=p.containerMenu.containerId)return;
        Menu menu=(Menu)p.containerMenu;
        if(menu.stillValid(p))menu.applyRange(tag.getInt("Field"),tag.getInt("Value"));
    };

    static final class Device extends Block{
        final boolean advanced;
        Device(boolean advanced){
            super(AbstractBlock.Properties.of(Material.STONE).strength(1.5F,10).harvestTool(ToolType.PICKAXE));
            this.advanced=advanced;
        }
        @Override public boolean hasTileEntity(BlockState state){return true;}
        @Override public TileEntity createTileEntity(BlockState state,IBlockReader level){return new Node(advanced);}
        @Override public ActionResultType use(BlockState state,World level,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            if(level.isClientSide)return ActionResultType.SUCCESS;
            TileEntity tile=level.getBlockEntity(pos);
            if(!(tile instanceof Node)||!(p instanceof ServerPlayerEntity))return ActionResultType.PASS;
            NetworkHooks.openGui((ServerPlayerEntity)p,(Node)tile,b->b.writeBoolean(advanced));
            return ActionResultType.SUCCESS;
        }
        @Override public void onRemove(BlockState state,World level,BlockPos pos,BlockState next,boolean piston){
            if(!level.isClientSide&&!next.is(this)){
                TileEntity t=level.getBlockEntity(pos);
                if(t instanceof Node){
                    ItemStack contents=((Node)t).inv.extractItem(0,64,false);
                    if(!contents.isEmpty())InventoryHelper.dropItemStack(level,pos.getX(),pos.getY(),pos.getZ(),contents);
                }
            }
            super.onRemove(state,level,pos,next,piston);
        }
    }

    /** 过滤样品独立存放，不进入管道、容器转移或方块掉落。 */
    public static final class End {
        public int side=-1,start,end,flags=3;
        public final ItemStackHandler samples;
        End(Node node){
            samples=new ItemStackHandler(12){
                @Override protected void onContentsChanged(int slot){node.setChanged();}
            };
        }
        private boolean matches(ItemStack candidate,ItemStack sample){
            if(sample.isEmpty())return false;
            int tags=(flags>>3)&3;
            if(sample.getItem()!=candidate.getItem()){
                if(tags==0)return false;
                Set<ResourceLocation> a=sample.getItem().getTags(),b=candidate.getItem().getTags();
                if(a.isEmpty()||b.isEmpty())return false;
                if(tags==1?Collections.disjoint(a,b):!a.equals(b))return false;
            }
            if((flags&2)!=0&&sample.getDamageValue()!=candidate.getDamageValue())return false;
            if((flags&4)==0)return true;
            if((flags&2)!=0)return ItemStack.tagMatches(sample,candidate);
            CompoundNBT a=sample.hasTag()?sample.getTag().copy():new CompoundNBT();
            CompoundNBT b=candidate.hasTag()?candidate.getTag().copy():new CompoundNBT();
            a.remove("Damage");b.remove("Damage");return a.equals(b);
        }
        public boolean allows(ItemStack stack){
            if(stack.isEmpty())return false;
            boolean allow=(flags&1)!=0;
            for(int i=0;i<12;i++){
                ItemStack sample=samples.getStackInSlot(i);
                if(matches(stack,sample))return allow;
                if(SlotFilter.isFilter(sample)){
                    ItemStackHandler nested=new ItemStackHandler(ContainerFilter.SLOT_AMOUNT);
                    DrillItem.loadSlotsFromNBT(nested,sample);
                    for(int k=0;k<nested.getSlots();k++)if(matches(stack,nested.getStackInSlot(k)))return allow;
                }
            }
            return !allow;
        }
        void save(CompoundNBT n,String key){
            CompoundNBT d=new CompoundNBT();
            d.putInt("Side",side);d.putInt("Start",start);d.putInt("End",end);
            d.putInt("Flags",flags);d.put("Samples",samples.serializeNBT());n.put(key,d);
        }
        void load(CompoundNBT n,String key){
            if(!n.contains(key,10))return;
            CompoundNBT d=n.getCompound(key);
            side=MathHelper.clamp(d.getInt("Side"),-1,5);
            start=MathHelper.clamp(d.getInt("Start"),0,32767);
            end=MathHelper.clamp(d.getInt("End"),0,32767);
            flags=d.getInt("Flags")&31;
            CompoundNBT sample=d.getCompound("Samples");sample.putInt("Size",12);samples.deserializeNBT(sample);
        }
    }

    public static final class Node extends TileEntity implements ITickableTileEntity,INamedContainerProvider{
        public final boolean advanced;
        public final End pull=new End(this),push=new End(this);
        public final ItemStackHandler inv=new ItemStackHandler(1){
            @Override protected void onContentsChanged(int slot){setChanged();}
        };
        LazyOptional<IItemHandler> capability=LazyOptional.of(()->inv);
        Node(boolean advanced){super((advanced?FILTERED:NORMAL).get());this.advanced=advanced;}
        @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side){
            if(cap==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)return capability.cast();
            return super.getCapability(cap,side);
        }
        @Override public void invalidateCaps(){super.invalidateCaps();if(capability!=null)capability.invalidate();}
        @Override public void reviveCaps(){super.reviveCaps();capability=LazyOptional.of(()->inv);}
        @Override public CompoundNBT save(CompoundNBT n){
            super.save(n);n.put("Buffer",inv.serializeNBT());pull.save(n,"Pull");push.save(n,"Push");return n;
        }
        @Override public void load(BlockState state,CompoundNBT n){
            super.load(state,n);
            CompoundNBT slot=n.getCompound("Buffer");slot.putInt("Size",1);inv.deserializeNBT(slot);
            pull.load(n,"Pull");push.load(n,"Push");
        }
        @Override public ITextComponent getDisplayName(){return getBlockState().getBlock().getName();}
        @Override public Container createMenu(int id,PlayerInventory player,PlayerEntity p){return new Menu(id,player,this,advanced);}
        @Override public void tick(){
            if(level==null||level.isClientSide||level.hasNeighborSignal(worldPosition)
                ||pull.side==push.side&&pull.start==push.start&&pull.end==push.end)return;
            ItemStack held=inv.getStackInSlot(0);
            if(pull.side>=0&&(held.isEmpty()||held.getCount()<held.getMaxStackSize()))interact(pull,true);
            held=inv.getStackInSlot(0);
            if(push.side>=0&&!held.isEmpty()&&(!advanced||push.allows(held)))interact(push,false);
        }
        private void interact(End end,boolean taking){
            Direction dir=DIRECTIONS[end.side];BlockPos target=worldPosition.relative(dir);
            if(!level.hasChunkAt(target))return;
            TileEntity other=level.getBlockEntity(target);
            if(other==null||other.isRemoved())return;
            IItemHandler handler=other.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,dir.getOpposite()).orElse(null);
            if(handler==null||handler==inv)return;
            int limit=end.end==0?handler.getSlots():Math.min(end.end,handler.getSlots());
            for(int slot=end.start;slot<limit;slot++){
                if(taking){
                    ItemStack candidate=handler.getStackInSlot(slot);
                    if(candidate.isEmpty()||advanced&&!end.allows(candidate))continue;
                    if(move(handler,slot,inv,0))return;
                }else if(move(inv,0,handler,slot))return;
            }
        }
        // 先对两端试算可移动数量，实取后按实际余量退回来源，异常处理器也不会吞物品。
        private boolean move(IItemHandler src,int from,IItemHandler dst,int to){
            ItemStack probe=src.extractItem(from,64,true);
            if(probe.isEmpty())return false;
            int count=probe.getCount()-dst.insertItem(to,probe.copy(),true).getCount();
            if(count<=0)return false;
            ItemStack removed=src.extractItem(from,count,false);
            if(removed.isEmpty())return false;
            int n=removed.getCount();
            ItemStack extra=dst.insertItem(to,removed,false);
            boolean moved=extra.getCount()<n;
            if(!extra.isEmpty()){
                ItemStack rejected=src.insertItem(from,extra,false);
                if(!rejected.isEmpty())InventoryHelper.dropItemStack(level,worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),rejected);
            }
            return moved;
        }
    }

    public static final class Menu extends Container{
        final Node tile;
        public final boolean advanced;
        final IIntArray fields;
        Menu(int id,PlayerInventory player,Node tile,boolean advanced){
            super(MENU.get(),id);this.tile=tile;this.advanced=advanced;
            fields=tile==null?new IntArray(8):new IIntArray(){
                public int getCount(){return 8;}
                public void set(int i,int v){}
                public int get(int i){
                    End e=i<4?tile.pull:tile.push;
                    switch(i%4){case 0:return e.side+1;case 1:return e.start;case 2:return e.end;default:return e.flags;}
                }
            };
            addDataSlots(fields);
            addSlot(new SlotItemHandler(tile==null?new ItemStackHandler(1):tile.inv,0,80,advanced?33:21));
            if(advanced)for(int i=0;i<2;i++){
                ItemStackHandler inv=tile==null?new ItemStackHandler(12):(i==0?tile.pull:tile.push).samples;
                for(int j=0;j<12;j++)addSlot(new SlotItemHandler(inv,j,20+i*84+j/4*18,6+j%4*18){
                    @Override public boolean mayPlace(ItemStack stack){return false;}
                    @Override public boolean mayPickup(PlayerEntity player){return false;}
                });
            }
            int top=advanced?149:101;
            for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(player,9+9*row+col,8+col*18,top+row*18));
            for(int i=0;i<9;i++)addSlot(new Slot(player,i,8+18*i,top+58));
        }
        public int field(int index){return fields.get(index);}
        public boolean applyRange(int field,int value){
            if(tile==null||field<0||field>3||value<0||value>32767)return false;
            End e=field<2?tile.pull:tile.push;
            if((field&1)==0)e.start=value;else e.end=value;
            tile.setChanged();return true;
        }
        @Override public boolean clickMenuButton(PlayerEntity player,int id){
            if(tile==null||!stillValid(player)||id<0||id>11)return false;
            if(id<4){
                End e=id<2?tile.pull:tile.push;
                e.side=(e.side+((id&1)==0?7:9))%7-1;e.start=0;e.end=0;
            }else if(advanced){
                End e=id<8?tile.pull:tile.push;
                if(id%4==3)e.flags=(e.flags&7)|((((e.flags>>3)+1)%3)<<3);
                else e.flags^=1<<(id%4);
            }else return false;
            tile.setChanged();return true;
        }
        @Override public ItemStack clicked(int index,int button,ClickType type,PlayerEntity player){
            if(advanced&&index>0&&index<=24){
                if(type==ClickType.PICKUP||type==ClickType.QUICK_MOVE){
                    ItemStack item=player.inventory.getCarried().copy();
                    if(!item.isEmpty())item.setCount(1);
                    getSlot(index).set(item);
                    if(tile!=null)tile.setChanged();
                }
                return ItemStack.EMPTY;
            }
            return super.clicked(index,button,type,player);
        }
        @Override public boolean stillValid(PlayerEntity player){
            if(tile==null)return true;BlockPos pos=tile.getBlockPos();
            return !tile.isRemoved()&&player.level.getBlockEntity(pos)==tile&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64;
        }
        @Override public ItemStack quickMoveStack(PlayerEntity p,int index){
            int first=advanced?25:1;
            if(index<0||index>=slots.size()||index>0&&index<first)return ItemStack.EMPTY;
            Slot slot=getSlot(index);if(!slot.hasItem())return ItemStack.EMPTY;
            ItemStack original=slot.getItem(),copy=original.copy();
            if(!(index==0?moveItemStackTo(original,first,slots.size(),true):moveItemStackTo(original,0,1,false)))return ItemStack.EMPTY;
            if(original.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
            slot.onTake(p,original);return copy;
        }
    }
}
