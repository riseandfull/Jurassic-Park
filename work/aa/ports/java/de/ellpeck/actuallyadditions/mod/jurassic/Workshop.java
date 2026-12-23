package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.ActuallyAdditions;
import de.ellpeck.actuallyadditions.mod.blocks.ActuallyBlocks;
import de.ellpeck.actuallyadditions.mod.items.ActuallyItems;
import de.ellpeck.actuallyadditions.mod.inventory.ActuallyContainers;
import de.ellpeck.actuallyadditions.mod.crafting.ActuallyRecipes;
import de.ellpeck.actuallyadditions.mod.tile.CustomEnergyStorage;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.loot.*;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraft.world.gen.Heightmap;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.*;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.items.*;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;
import java.util.function.Supplier;

/** r59 中的独立设备。与作者分支共用 FE 和 Forge 物品处理接口。 */
public final class Workshop {
    enum Kind {SOLAR_PANEL,FISHING_NET,COMPOST,ITEM_REPAIRER}
    private static final Map<Kind,Supplier<TileEntityType<?>>> TYPES=new EnumMap<>(Kind.class);
    static final Map<Kind,Supplier<Block>> BLOCKS=new EnumMap<>(Kind.class);
    public static final RegistryObject<ContainerType<RepairMenu>> MENU=ActuallyContainers.CONTAINERS.register("item_repairer",
        ()->IForgeContainerType.create((id,inventory,b)->new RepairMenu(id,inventory,null)));
    static final RegistryObject<Item> MASH=ActuallyItems.ITEMS.register("mashed_food",()->new Item(ActuallyItems.defaultProps()));
    static final RegistryObject<Item> BIOMASS=ActuallyItems.ITEMS.register("biomass",()->new Item(ActuallyItems.defaultProps()));
    static final RegistryObject<Item> FERTILIZER=ActuallyItems.ITEMS.register("fertilizer",()->new BoneMealItem(ActuallyItems.defaultProps().rarity(Rarity.RARE)));
    static final RegistryObject<IRecipeSerializer<?>> MIX=ActuallyRecipes.SERIALIZERS.register("mashed_food",()->new SpecialRecipeSerializer<>(Mash::new));
    static final RegistryObject<IRecipeSerializer<?>> DOUGH=ActuallyRecipes.SERIALIZERS.register("rice_dough",()->new ShapelessRecipe.Serializer(){
        @Override public ShapelessRecipe fromJson(ResourceLocation id,com.google.gson.JsonObject data){
            return new RiceDough(super.fromJson(id,data));
        }
        @Override public ShapelessRecipe fromNetwork(ResourceLocation id,net.minecraft.network.PacketBuffer buffer){
            return new RiceDough(super.fromNetwork(id,buffer));
        }
    });
    // 旧版依赖注册顺序让三粒稻米对角线优先造纸。1.16 的配方管理器不保证顺序。
    public static final class RiceDough extends ShapelessRecipe {
        RiceDough(ShapelessRecipe src){super(src.getId(),src.getGroup(),src.getResultItem(),src.getIngredients());}
        @Override public IRecipeSerializer<?> getSerializer(){return DOUGH.get();}
        @Override public boolean matches(CraftingInventory grid,World world){
            if(!super.matches(grid,world))return false;
            int width=grid.getWidth();
            for(int y=0;y+2<grid.getHeight();y++)for(int x=0;x+2<width;x++){
                int i=x+y*width;
                if(!grid.getItem(i+width+1).isEmpty()&&
                    ((!grid.getItem(i).isEmpty()&&!grid.getItem(i+2*width+2).isEmpty())||
                     (!grid.getItem(i+2).isEmpty()&&!grid.getItem(i+2*width).isEmpty())))return false;
            }
            return true;
        }
    }
    public static void dispensers(){
        DispenserBlock.registerBehavior(FERTILIZER.get(),new de.ellpeck.actuallyadditions.mod.misc.DispenserHandlerFertilize());
    }
    public static void init(){
        for(Kind kind:Kind.values()){
            String id=kind.name().toLowerCase(Locale.ROOT);
            Supplier<Block> block=ActuallyBlocks.BLOCKS.register(id,()->new Station(kind));
            BLOCKS.put(kind,block);
            TYPES.put(kind,ActuallyBlocks.TILES.register(id,()->TileEntityType.Builder.of(()->new Machine(kind),block.get()).build(null)));
            ActuallyItems.ITEMS.register(id,()->new BlockItem(block.get(),ActuallyItems.defaultProps()));
        }
        ActuallyItems.ITEMS.register("biocoal",()->new Item(ActuallyItems.defaultProps()){
            @Override public int getBurnTime(ItemStack stack,IRecipeType<?> type){return 180;}
        });
    }

    /** 四份同种食物或植物配一把菜刀，只消耗刀的耐久。 */
    public static final class Mash extends SpecialRecipe {
        Mash(ResourceLocation id){super(id);}
        private static boolean eligible(Item item){
            if(item==null||item==Items.AIR||item.getRegistryName()==null)return false;
            if(!item.isEdible()&&!(item instanceof IPlantable)&&!(item instanceof IGrowable)){
                if(!(item instanceof BlockItem))return false;
                Block crop=((BlockItem)item).getBlock();
                if(!(crop instanceof IGrowable)&&!(crop instanceof IPlantable))return false;
            }
            return !LegacySettings.mashExcluded.get().contains(item.getRegistryName().toString());
        }
        static List<Item> ingredients(){
            List<Item> foods=new ArrayList<>();
            for(Item item:ForgeRegistries.ITEMS)if(eligible(item))foods.add(item);
            foods.sort(Comparator.comparing(i->i==Items.APPLE?"":i.getRegistryName().toString()));
            return foods;
        }
        static NonNullList<Ingredient> slots(Ingredient food){
            NonNullList<Ingredient> list=NonNullList.create();
            for(int i=0;i<4;i++)list.add(food);
            list.add(Ingredient.of(ForgeRegistries.ITEMS.getValue(new ResourceLocation(ActuallyAdditions.MODID,"knife"))));
            return list;
        }
        private List<Ingredient> handbook;
        List<Ingredient> handbook(){
            // 四格使用同一组候选，手册按同一时钟切换图标，防止显示成混合食材。
            if(handbook==null)handbook=slots(Ingredient.of(ingredients().toArray(new Item[0])));
            return handbook;
        }
        @Override public boolean matches(CraftingInventory grid,World level){
            Item food=null;int count=0;boolean knife=false;
            for(int i=0;i<grid.getContainerSize();i++){
                ItemStack stack=grid.getItem(i);
                if(stack.isEmpty())continue;
                Item item=stack.getItem();
                if(item.getRegistryName().equals(new ResourceLocation(ActuallyAdditions.MODID,"knife"))){
                    if(knife)return false;
                    knife=true;
                }else{
                    if(food!=null&&food!=item)return false;
                    if(!eligible(item))return false;
                    food=item;count++;
                }
            }
            return knife&&count==4;
        }
        @Override public boolean canCraftInDimensions(int width,int height){return width*height>=5;}
        @Override public ItemStack assemble(CraftingInventory grid){return getResultItem();}
        @Override public ItemStack getResultItem(){return new ItemStack(MASH.get(),8);}
        @Override public IRecipeSerializer<?> getSerializer(){return MIX.get();}
    }

    private static final class Station extends Block {
        final Kind kind;
        Station(Kind kind){
            super(Properties.of(kind==Kind.COMPOST||kind==Kind.FISHING_NET?Material.WOOD:Material.METAL).strength(2F).noOcclusion());
            this.kind=kind;
        }
        @Override public VoxelShape getShape(BlockState state,IBlockReader level,BlockPos pos,ISelectionContext context){
            switch(kind){
                case FISHING_NET:return box(1,0,1,15,2,15);
                case SOLAR_PANEL:return box(0,0,0,16,5,16);
                case COMPOST:return box(1,0,1,15,13,15);
                default:return box(0,0,0,16,16,16);
            }
        }
        @Override public boolean hasTileEntity(BlockState state){return true;}
        @Override public TileEntity createTileEntity(BlockState state,IBlockReader level){return new Machine(kind);}
        @Override public ActionResultType use(BlockState state,World level,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            if(level.isClientSide)return ActionResultType.SUCCESS;
            TileEntity tile=level.getBlockEntity(pos);
            if(!(tile instanceof Machine)||!(p instanceof ServerPlayerEntity))return ActionResultType.PASS;
            Machine machine=(Machine)tile;
            if(kind==Kind.ITEM_REPAIRER)NetworkHooks.openGui((ServerPlayerEntity)p,machine);
            else if(kind==Kind.COMPOST)machine.compostUse(p,hand);
            else if(kind==Kind.SOLAR_PANEL)p.displayClientMessage(new StringTextComponent("太阳能板  "+machine.energy.getEnergyStored()+" / 30000 CF"),true);
            else p.displayClientMessage(new StringTextComponent(level.getBlockState(pos.below()).is(Blocks.WATER)?"下次收网约 "+(machine.time+19)/20+" 秒":"请把渔网放在水面上"),true);
            return ActionResultType.SUCCESS;
        }
        @Override public void onRemove(BlockState state,World level,BlockPos pos,BlockState other,boolean piston){
            if(!other.is(this)&&!level.isClientSide){
                TileEntity tile=level.getBlockEntity(pos);
                if(tile instanceof Machine){
                    ItemStackHandler inv=((Machine)tile).inv;
                    for(int i=0;i<inv.getSlots();i++)if(!inv.getStackInSlot(i).isEmpty())
                        InventoryHelper.dropItemStack(level,pos.getX(),pos.getY(),pos.getZ(),inv.getStackInSlot(i));
                }
            }
            super.onRemove(state,level,pos,other,piston);
        }
    }

    public static final class Machine extends TileEntity implements ITickableTileEntity,INamedContainerProvider {
        private final Kind kind;
        public final ItemStackHandler inv;
        public final CustomEnergyStorage energy;
        public int time;
        private LazyOptional<IEnergyStorage> power;
        private LazyOptional<IItemHandler> contents;
        Machine(Kind kind){
            super(TYPES.get(kind).get());this.kind=kind;
            energy=kind==Kind.SOLAR_PANEL?new CustomEnergyStorage(30000,0,30000):new CustomEnergyStorage(300000,300000,0);
            inv=new ItemStackHandler(kind==Kind.ITEM_REPAIRER?2:kind==Kind.COMPOST?1:0){
                @Override public boolean isItemValid(int slot,ItemStack stack){
                    return slot==0&&(kind==Kind.COMPOST?required(stack)>0:canRepair(stack));
                }
                @Override protected int getStackLimit(int slot,ItemStack stack){
                    return kind==Kind.COMPOST?Math.max(required(stack),1):1;
                }
                @Override protected void onContentsChanged(int slot){
                    if(slot==0)time=0;
                    setChanged();
                }
            };
            setupCaps();
        }
        static int required(ItemStack stack){
            return stack.getItem()==MASH.get()?10:stack.getItem()==ActuallyItems.CANOLA_SEEDS.get()?20:0;
        }
        static boolean canRepair(ItemStack stack){
            ResourceLocation id=stack.getItem().getRegistryName();
            return !stack.isEmpty()&&stack.isDamageableItem()&&(stack.getItem().isRepairable(stack)||
                id!=null&&de.ellpeck.actuallyadditions.mod.config.CommonConfig.Machines.REPAIRER_EXTRA.get().contains(id.toString()));
        }
        private void setupCaps(){
            power=LazyOptional.of(()->energy);
            contents=LazyOptional.of(()->new IItemHandler(){
                @Override public int getSlots(){return inv.getSlots();}
                @Override public ItemStack getStackInSlot(int slot){return inv.getStackInSlot(slot);}
                @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return inv.insertItem(slot,stack,simulate);}
                @Override public ItemStack extractItem(int slot,int amount,boolean simulate){
                    if(kind==Kind.COMPOST?required(inv.getStackInSlot(slot))!=0:slot==0)return ItemStack.EMPTY;
                    return inv.extractItem(slot,amount,simulate);
                }
                @Override public int getSlotLimit(int slot){return kind==Kind.COMPOST?20:1;}
                @Override public boolean isItemValid(int slot,ItemStack stack){return inv.isItemValid(slot,stack);}
            });
        }
        @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side){
            if(cap==CapabilityEnergy.ENERGY&&(kind==Kind.ITEM_REPAIRER||kind==Kind.SOLAR_PANEL&&side!=Direction.UP))return power.cast();
            if(cap==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY&&inv.getSlots()>0)return contents.cast();
            return super.getCapability(cap,side);
        }
        @Override public void invalidateCaps(){super.invalidateCaps();if(power!=null)power.invalidate();if(contents!=null)contents.invalidate();}
        @Override public void reviveCaps(){super.reviveCaps();setupCaps();}
        @Override public CompoundNBT save(CompoundNBT tag){
            super.save(tag);tag.put("Inventory",inv.serializeNBT());tag.putInt("Process",time);energy.writeToNBT(tag);return tag;
        }
        @Override public void load(BlockState state,CompoundNBT tag){
            super.load(state,tag);
            if(tag.contains("Inventory",10)){CompoundNBT n=tag.getCompound("Inventory");n.putInt("Size",inv.getSlots());inv.deserializeNBT(n);}
            time=tag.getInt("Process");energy.readFromNBT(tag);
        }
        @Override public void tick(){
            if(level==null||level.isClientSide)return;
            int last=time;
            switch(kind){
                case SOLAR_PANEL:solar();break;
                case FISHING_NET:fish();break;
                case ITEM_REPAIRER:repair();break;
                case COMPOST:compost();break;
            }
            if(energy.isDirty()||last!=time){energy.clearDirty();setChanged();}
        }
        private void solar(){
            if(level.isDay()&&level.getHeight(Heightmap.Type.WORLD_SURFACE,worldPosition.getX(),worldPosition.getZ())==worldPosition.getY()+1&&energy.getEnergyStored()<=29992)
                energy.receiveEnergyInternal(8,false);
            if(energy.getEnergyStored()==0)return;
            for(Direction d:Direction.values()){
                if(d==Direction.UP||energy.getEnergyStored()<=0)continue;
                BlockPos at=worldPosition.relative(d);
                if(!level.hasChunkAt(at))continue;
                TileEntity tile=level.getBlockEntity(at);
                if(tile!=null)tile.getCapability(CapabilityEnergy.ENERGY,d.getOpposite()).ifPresent(target->{
                    int sent=target.receiveEnergy(energy.getEnergyStored(),false);
                    if(sent>0)energy.extractEnergyInternal(sent,false);
                });
            }
        }
        private void fish(){
            if(!level.getBlockState(worldPosition.below()).is(Blocks.WATER)||level.hasNeighborSignal(worldPosition))return;
            if(time<=0){time=15000+level.random.nextInt(7500);return;}
            if(--time>0)return;
            ServerWorld world=(ServerWorld)level;
            LootContext ctx=new LootContext.Builder(world).withRandom(level.random).withParameter(LootParameters.ORIGIN,Vector3d.atCenterOf(worldPosition.below()))
                .withParameter(LootParameters.TOOL,new ItemStack(Items.FISHING_ROD)).create(LootParameterSets.FISHING);
            TileEntity above=level.getBlockEntity(worldPosition.above());
            IItemHandler target=above==null?null:above.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,Direction.DOWN).orElse(null);
            for(ItemStack catchItem:world.getServer().getLootTables().get(LootTables.FISHING).getRandomItems(ctx)){
                ItemStack left=target==null?catchItem:ItemHandlerHelper.insertItemStacked(target,catchItem,false);
                if(!left.isEmpty()){
                    ItemEntity entity=new ItemEntity(world,worldPosition.getX()+.5,worldPosition.getY()+.4,worldPosition.getZ()+.5,left);
                    entity.lifespan=2000;world.addFreshEntity(entity);
                }
            }
        }
        private void repair(){
            ItemStack input=inv.getStackInSlot(0);
            if(!canRepair(input)||!inv.getStackInSlot(1).isEmpty()){time=0;return;}
            if(input.getDamageValue()<=0){
                inv.setStackInSlot(1,input.copy());inv.setStackInSlot(0,ItemStack.EMPTY);
            }else if(energy.getEnergyStored()>=1500){
                energy.extractEnergyInternal(1500,false);
                if(++time>=2){
                    // 匠魂 3 在 setDamage 内解除损坏状态，无需写旧版 Stats 子标签。
                    time=0;input.setDamageValue(input.getDamageValue()-1);
                }
            }
        }
        private void compost(){
            ItemStack input=inv.getStackInSlot(0);int n=required(input);
            if(n==0||input.getCount()!=n){time=0;return;}
            if(++time>=3000)inv.setStackInSlot(0,n==10?new ItemStack(FERTILIZER.get(),10):new ItemStack(BIOMASS.get()));
        }
        void compostUse(PlayerEntity p,Hand hand){
            ItemStack held=p.getItemInHand(hand),stored=inv.getStackInSlot(0);
            if(!stored.isEmpty()&&(required(stored)==0||p.isShiftKeyDown()&&held.isEmpty())){
                ItemStack out=inv.extractItem(0,64,false);if(!p.inventory.add(out))p.drop(out,false);
            }else if(!held.isEmpty()&&required(held)>0){
                ItemStack rest=inv.insertItem(0,held.copy(),false);
                if(!p.isCreative())p.setItemInHand(hand,rest);
            }
            ItemStack now=inv.getStackInSlot(0);
            p.displayClientMessage(new StringTextComponent(now.isEmpty()?"放入 10 份食物泥或 20 粒油菜种子":now.getHoverName().getString()+"  "+now.getCount()+"/"+required(now)+"   "+(time*100/3000)+"%"),true);
        }
        @Override public ITextComponent getDisplayName(){return getBlockState().getBlock().getName();}
        @Override public Container createMenu(int id,PlayerInventory player,PlayerEntity p){return kind==Kind.ITEM_REPAIRER?new RepairMenu(id,player,this):null;}
    }

    public static final class RepairMenu extends Container {
        private final Machine machine;
        private final IIntArray data;
        RepairMenu(int id,PlayerInventory player,Machine machine){
            super(MENU.get(),id);this.machine=machine;
            ItemStackHandler inv=machine==null?new ItemStackHandler(2):machine.inv;
            data=machine==null?new IntArray(2):new IIntArray(){
                public int get(int i){return (machine.energy.getEnergyStored()>>>(16*i))&65535;}
                public void set(int i,int value){}
                public int getCount(){return 2;}
            };
            addDataSlots(data);
            addSlot(new SlotItemHandler(inv,0,47,53){public boolean mayPlace(ItemStack s){return Machine.canRepair(s);}});
            addSlot(new SlotItemHandler(inv,1,109,53){public boolean mayPlace(ItemStack s){return false;}});
            for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(player,9+9*row+col,8+col*18,97+row*18));
            for(int i=0;i<9;i++)addSlot(new Slot(player,i,8+18*i,155));
        }
        int energy(){return (data.get(0)&65535)|((data.get(1)&65535)<<16);}
        @Override public boolean stillValid(PlayerEntity p){
            if(machine==null)return true;BlockPos pos=machine.getBlockPos();
            return !machine.isRemoved()&&p.level.getBlockEntity(pos)==machine&&p.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=64;
        }
        @Override public ItemStack quickMoveStack(PlayerEntity p,int index){
            if(index<0||index>=slots.size())return ItemStack.EMPTY;
            Slot slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;
            ItemStack stack=slot.getItem(),before=stack.copy();
            boolean moved=index<2?moveItemStackTo(stack,2,slots.size(),true):Machine.canRepair(stack)&&moveItemStackTo(stack,0,1,false);
            if(!moved)return ItemStack.EMPTY;
            if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
            slot.onTake(p,stack);return before;
        }
    }
}
