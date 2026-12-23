package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.blocks.ActuallyBlocks;
import de.ellpeck.actuallyadditions.mod.items.ActuallyItems;
import de.ellpeck.actuallyadditions.mod.inventory.ActuallyContainers;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.loot.*;
import net.minecraft.nbt.*;
import net.minecraft.state.properties.ChestType;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.items.*;
import java.util.*;
import java.util.function.Supplier;

/** 与 r59 一样每页 13×9 格。翻页由服务端重新打开对应区间，自动化始终可访问整个箱子。 */
public final class Crates {
    public static final int PAGE=117;
    private static final List<Supplier<Block>> BLOCKS=new ArrayList<>();
    private static final List<Supplier<TileEntityType<?>>> TYPES=new ArrayList<>();
    public static final RegistryObject<ContainerType<Menu>> MENU=ActuallyContainers.CONTAINERS.register("storage_crate",
        ()->IForgeContainerType.create((id,inventory,b)->new Menu(id,inventory,null,b.readVarInt(),b.readVarInt())));
    public static void init(){
        String[] upgrades={"chest_to_crate_upgrade","small_to_medium_crate_upgrade","medium_to_large_crate_upgrade"};
        for(String id:new String[]{"small_crate","medium_crate","large_crate"}){
            final int tier=BLOCKS.size();
            Supplier<Block> box=ActuallyBlocks.BLOCKS.register(id,()->new Box(tier));
            BLOCKS.add(box);
            TYPES.add(ActuallyBlocks.TILES.register(id,()->TileEntityType.Builder.of(()->new Storage(tier),box.get()).build(null)));
            ActuallyItems.ITEMS.register(id,()->new BlockItem(box.get(),ActuallyItems.defaultProps().stacksTo(1)));
            ActuallyItems.ITEMS.register(upgrades[tier],()->new Upgrade(tier));
        }
    }

    private static final class Box extends Block {
        final int tier;
        Box(int tier){
            super(Properties.of(Material.WOOD).strength(2.5F).sound(SoundType.WOOD));
            this.tier=tier;
        }
        @Override public boolean hasTileEntity(BlockState state){return true;}
        @Override public TileEntity createTileEntity(BlockState state,IBlockReader level){return new Storage(tier);}
        @Override public ActionResultType use(BlockState state,World level,BlockPos pos,PlayerEntity player,Hand hand,BlockRayTraceResult hit){
            if(player.getItemInHand(hand).getItem() instanceof Upgrade)return ActionResultType.PASS;
            TileEntity tile=level.getBlockEntity(pos);
            if(tile instanceof Storage && player instanceof ServerPlayerEntity)((Storage)tile).open((ServerPlayerEntity)player,0);
            return ActionResultType.SUCCESS;
        }
        @Override public void setPlacedBy(World level,BlockPos pos,BlockState state,LivingEntity user,ItemStack stack){
            super.setPlacedBy(level,pos,state,user,stack);
            TileEntity tile=level.getBlockEntity(pos);
            if(!level.isClientSide && tile instanceof Storage&&stack.hasTag()&&stack.getTag().contains("Items",9))
                ((Storage)tile).restore(stack.getTag());
        }
        @Override public List<ItemStack> getDrops(BlockState state,LootContext.Builder ctx){
            TileEntity tile=ctx.getOptionalParameter(LootParameters.BLOCK_ENTITY);
            if(tile instanceof Storage){
                Storage box=(Storage)tile;
                int index=box.keeper();
                if(index>=0){
                    ItemStack packed=new ItemStack(this);
                    box.store(packed.getOrCreateTag(),index);
                    return Collections.singletonList(packed);
                }
            }
            return super.getDrops(state,ctx);
        }
        @Override public void onRemove(BlockState state,World level,BlockPos pos,BlockState replacement,boolean moved){
            if(!replacement.is(this)&&!level.isClientSide){
                TileEntity tile=level.getBlockEntity(pos);
                if(tile instanceof Storage){
                    Storage box=(Storage)tile;
                    if(box.keeper()<0)for(int i=0;i<box.inv.getSlots();i++){
                        ItemStack stack=box.inv.getStackInSlot(i);
                        if(!stack.isEmpty())InventoryHelper.dropItemStack(level,pos.getX(),pos.getY(),pos.getZ(),stack);
                    }
                }
            }
            super.onRemove(state,level,pos,replacement,moved);
        }
    }

    public static final class Storage extends TileEntity implements INamedContainerProvider {
        public final int tier;
        public final ItemStackHandler inv;
        private LazyOptional<IItemHandler> handler;
        public Storage(int tier){
            super(TYPES.get(tier).get());
            this.tier=tier;
            this.inv=new ItemStackHandler(PAGE*(tier+1)){
                @Override protected void onContentsChanged(int slot){Storage.this.setChanged();}
                @Override public boolean isItemValid(int slot,ItemStack stack){
                    return !(stack.getItem() instanceof BlockItem&&((BlockItem)stack.getItem()).getBlock() instanceof Box&&stack.hasTag()&&stack.getTag().contains("Items",9));
                }
            };
            handler=LazyOptional.of(()->inv);
        }
        int keeper(){
            for(int i=0;i<inv.getSlots();i++)if(inv.getStackInSlot(i).getItem()==ActuallyItems.CRATE_KEEPER.get())return i;
            return -1;
        }
        // 351 格的槽号不能使用原版 byte。升级时同一格式的物品可直接进入更大的容器。
        void store(CompoundNBT tag,int skip){
            ListNBT list=new ListNBT();
            for(int i=0;i<inv.getSlots();i++)if(i!=skip&&!inv.getStackInSlot(i).isEmpty()){
                CompoundNBT entry=inv.getStackInSlot(i).save(new CompoundNBT());
                entry.putInt("Slot",i);list.add(entry);
            }
            tag.put("Items",list);
        }
        void restore(CompoundNBT tag){
            ListNBT list=tag.getList("Items",10);
            for(int i=0;i<inv.getSlots();i++)if(!inv.getStackInSlot(i).isEmpty())inv.setStackInSlot(i,ItemStack.EMPTY);
            for(int i=0;i<list.size();i++){
                CompoundNBT entry=list.getCompound(i);
                int index=entry.contains("Slot")?entry.getInt("Slot"):i;
                if(index>=0&&index<inv.getSlots())inv.setStackInSlot(index,ItemStack.of(entry));
            }
        }
        @Override public CompoundNBT save(CompoundNBT tag){super.save(tag);store(tag,-1);return tag;}
        @Override public void load(BlockState state,CompoundNBT tag){super.load(state,tag);restore(tag);}
        @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side){
            if(cap==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)return handler.cast();
            return super.getCapability(cap,side);
        }
        @Override public void invalidateCaps(){super.invalidateCaps();if(handler!=null)handler.invalidate();}
        @Override public void reviveCaps(){super.reviveCaps();handler=LazyOptional.of(()->inv);}
        @Override public ITextComponent getDisplayName(){return getBlockState().getBlock().getName();}
        @Override public Container createMenu(int id,PlayerInventory inventory,PlayerEntity player){return new Menu(id,inventory,this,tier+1,0);}
        void open(ServerPlayerEntity player,int page){
            if(page<0||page>tier)return;
            NetworkHooks.openGui(player,new SimpleNamedContainerProvider((id,p,u)->new Menu(id,p,this,tier+1,page),getDisplayName()),
                buffer->{buffer.writeVarInt(tier+1);buffer.writeVarInt(page);});
        }
    }
    public static final class Menu extends Container {
        public final int pages,page;
        private final Storage box;
        Menu(int id,PlayerInventory player,Storage box,int pages,int page){
            super(MENU.get(),id);
            this.box=box;this.pages=pages;this.page=page;
            ItemStackHandler inv=box==null?new ItemStackHandler(PAGE*pages):box.inv;
            for(int row=0;row<9;row++)for(int col=0;col<13;col++)
                addSlot(new SlotItemHandler(inv,PAGE*page+row*13+col,5+18*col,3+18*row));
            for(int row=0;row<3;row++)for(int col=0;col<9;col++)
                addSlot(new Slot(player,9+9*row+col,41+18*col,166+18*row));
            for(int i=0;i<9;i++)addSlot(new Slot(player,i,41+18*i,222));
        }
        @Override public boolean stillValid(PlayerEntity player){
            if(box==null)return true;
            BlockPos pos=box.getBlockPos();
            return !box.isRemoved()&&player.level.getBlockEntity(pos)==box&&player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64;
        }
        @Override public boolean clickMenuButton(PlayerEntity player,int page){
            if(!(player instanceof ServerPlayerEntity)||box==null||!stillValid(player)||page<0||page>=pages||!player.inventory.getCarried().isEmpty())return false;
            box.open((ServerPlayerEntity)player,page);
            return true;
        }
        @Override public ItemStack quickMoveStack(PlayerEntity player,int index){
            if(index<0||index>=slots.size())return ItemStack.EMPTY;
            Slot slot=slots.get(index);
            if(!slot.hasItem())return ItemStack.EMPTY;
            ItemStack stack=slot.getItem(),before=stack.copy();
            if(!(index<PAGE?moveItemStackTo(stack,PAGE,slots.size(),true):moveItemStackTo(stack,0,PAGE,false)))return ItemStack.EMPTY;
            if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
            slot.onTake(player,stack);
            return before;
        }
    }
    public static final class Upgrade extends Item{
        final int next;
        Upgrade(int next){super(ActuallyItems.defaultProps());this.next=next;}
        @Override public ActionResultType useOn(ItemUseContext context){
            World w=context.getLevel();BlockPos pos=context.getClickedPos();PlayerEntity p=context.getPlayer();
            if(p==null||!p.isShiftKeyDown()||!w.mayInteract(p,pos)||!p.mayUseItemAt(pos,context.getClickedFace(),context.getItemInHand()))return ActionResultType.PASS;
            BlockState state=w.getBlockState(pos);
            TileEntity tile=w.getBlockEntity(pos);
            if(next==0){
                if(!state.is(Blocks.CHEST)||state.getValue(ChestBlock.TYPE)!=ChestType.SINGLE||!(tile instanceof ChestTileEntity))return ActionResultType.PASS;
            }else if(!(tile instanceof Storage)||((Storage)tile).tier+1!=next)return ActionResultType.PASS;
            if(w.isClientSide)return ActionResultType.SUCCESS;
            ChestTileEntity chest=next==0?(ChestTileEntity)tile:null;
            if(chest!=null&&!chest.canOpen(p))return ActionResultType.FAIL;
            IItemHandlerModifiable old=chest==null?((Storage)tile).inv:new net.minecraftforge.items.wrapper.InvWrapper(chest);
            ItemStack[] backup=new ItemStack[old.getSlots()];
            for(int i=0;i<backup.length;i++){backup[i]=old.getStackInSlot(i).copy();old.setStackInSlot(i,ItemStack.EMPTY);}
            if(!w.setBlockAndUpdate(pos,BLOCKS.get(next).get().defaultBlockState())||!(w.getBlockEntity(pos) instanceof Storage)){
                for(int i=0;i<backup.length;i++){
                    if(w.getBlockEntity(pos)==tile)old.setStackInSlot(i,backup[i]);
                    else if(!backup[i].isEmpty())InventoryHelper.dropItemStack(w,pos.getX(),pos.getY(),pos.getZ(),backup[i]);
                }
                return ActionResultType.FAIL;
            }
            Storage result=(Storage)w.getBlockEntity(pos);
            for(int i=0;i<backup.length;i++)result.inv.setStackInSlot(i,backup[i]);
            result.setChanged();
            if(!p.abilities.instabuild)context.getItemInHand().shrink(1);
            return ActionResultType.SUCCESS;
        }
    }
}
