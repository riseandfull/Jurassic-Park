package local.tinker;

import net.minecraft.block.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SUpdateTileEntityPacket;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.*;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.*;

/** 三种旧工作台都保存当前材料。模具箱收纳 256 件，采下时把库存附在物品上。 */
public final class LegacyWorkshop extends Block {
    public static final int STENCIL=0,BUILDER=1,CHEST=2;
    static final RegistryObject<Block> CUT=LegacyGadgets.block("stencil_table",()->new LegacyWorkshop(STENCIL));
    static final RegistryObject<Block> BUILD=LegacyGadgets.block("part_builder",()->new LegacyWorkshop(BUILDER));
    static final RegistryObject<Block> BOX=LegacyGadgets.block("pattern_chest",()->new LegacyWorkshop(CHEST));
    static final DeferredRegister<TileEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,LegacyTools.ID);
    static final DeferredRegister<ContainerType<?>> MENUS=DeferredRegister.create(ForgeRegistries.CONTAINERS,LegacyTools.ID);
    static final RegistryObject<TileEntityType<Bench>> TILE=TILES.register("workshop",()->
        TileEntityType.Builder.<Bench>func_223042_a(Bench::new,CUT.get(),BUILD.get(),BOX.get()).func_206865_a(null));
    static final RegistryObject<ContainerType<WorkshopMenu>> MENU=MENUS.register("workshop",()->
        IForgeContainerType.create((id,inv,buf)->new WorkshopMenu(id,inv,null,buf.readUnsignedByte())));
    static void init(IEventBus bus){OldPatterns.init();TILES.register(bus);MENUS.register(bus);}
    public final int kind;
    private LegacyWorkshop(int type){
        super(AbstractBlock.Properties.func_200950_a(Blocks.field_196662_n).func_200948_a(2.5f,2.5f).func_226896_b_());
        kind=type;
    }
    @Override public VoxelShape func_220053_a(BlockState state,IBlockReader w,BlockPos p,ISelectionContext c){
        return kind==CHEST?func_208617_a(0,0,0,16,14,16):VoxelShapes.func_197868_b();
    }
    @Override public boolean hasTileEntity(BlockState s){return true;}
    @Override public TileEntity createTileEntity(BlockState s,IBlockReader w){return new Bench();}
    @Override public ActionResultType func_225533_a_(BlockState state,World world,BlockPos pos,PlayerEntity player,Hand hand,BlockRayTraceResult hit){
        if(!world.field_72995_K&&player instanceof ServerPlayerEntity){
            TileEntity tile=world.func_175625_s(pos);
            if(!(tile instanceof Bench))return ActionResultType.FAIL;
            NetworkHooks.openGui((ServerPlayerEntity)player,
                new SimpleNamedContainerProvider((id,inv,p)->new WorkshopMenu(id,inv,(Bench)tile,kind),new TranslationTextComponent(func_149739_a())),
                buf->buf.writeByte(kind));
        }
        return ActionResultType.SUCCESS;
    }
    @Override public void func_196243_a(BlockState state,World world,BlockPos pos,BlockState next,boolean moving){
        if(kind!=CHEST&&state.func_177230_c()!=next.func_177230_c()&&!world.field_72995_K){
            TileEntity tile=world.func_175625_s(pos);
            if(tile instanceof Bench){
                Bench bench=(Bench)tile;
                for(int i=0;i<4;i++)Block.func_180635_a(world,pos,bench.get(i));
            }
        }
        super.func_196243_a(state,world,pos,next,moving);
    }
    public static final class Bench extends TileEntity {
        public Bench(){super(TILE.get());}
        private int selected;
        public int selected(){return selected;}
        void select(int index){if(index>=0&&index<20){selected=index;changed();}}
        public int kind(){
            Block block=func_195044_w().func_177230_c();
            return block instanceof LegacyWorkshop?((LegacyWorkshop)block).kind:STENCIL;
        }
        public final ItemStackHandler contents=new ItemStackHandler(256){
            @Override public int getSlotLimit(int slot){return kind()==CHEST||slot==0&&kind()==BUILDER?1:64;}
            @Override public boolean isItemValid(int slot,ItemStack s){
                if(s.func_190926_b())return false;
                if(kind()==CHEST)return accepts(s,slot);
                if(kind()==STENCIL)return slot==0&&OldPatterns.pattern(s);
                return slot==0?s.func_77973_b() instanceof OldPatterns:slot>0&&slot<3&&!OldPatterns.pattern(s);
            }
            @Override protected void onContentsChanged(int slot){changed();}
        };
        public ItemStack get(int slot){return contents.getStackInSlot(slot);}
        public void put(int slot,ItemStack stack){contents.setStackInSlot(slot,stack);}
        void changed(){
            func_70296_d();
            if(field_145850_b==null||field_145850_b.field_72995_K||kind()==CHEST)return;
            BlockState state=func_195044_w();
            field_145850_b.func_184138_a(field_174879_c,state,state,3);
        }
        public boolean accepts(ItemStack s,int except){
            boolean stencil=OldPatterns.pattern(s);
            if(!stencil&&!OldPatterns.cast(s))return false;
            for(int i=0;i<256;i++){
                ItemStack old=get(i);
                if(i!=except&&!old.func_190926_b()&&(stencil!=OldPatterns.pattern(old)||old.func_77973_b()==s.func_77973_b()))return false;
            }
            return true;
        }
        int find(Item item){
            for(int i=0;i<256;i++)if(get(i).func_77973_b()==item)return i;
            return -1;
        }
        public Bench nearby(){
            if(field_145850_b!=null)for(Direction face:Direction.values()){
                BlockPos at=field_174879_c.func_177972_a(face);
                if(!field_145850_b.isAreaLoaded(at,0))continue;
                TileEntity te=field_145850_b.func_175625_s(at);
                if(te instanceof Bench&&((Bench)te).kind()==CHEST)return (Bench)te;
            }
            return null;
        }
        public boolean exchange(int id){
            if(kind()!=BUILDER||id<0||id>=20||get(0).func_190916_E()>1)return false;
            Bench adjacent=nearby();
            if(adjacent==null)return false;
            int slot=adjacent.find(OldPatterns.stencil(id).func_77973_b());
            if(slot<0||!get(0).func_190926_b()&&!adjacent.accepts(get(0),slot))return false;
            ItemStack old=get(0);
            put(0,adjacent.get(slot));
            adjacent.put(slot,old);
            return true;
        }
        private OldPatterns.Output output(){
            if(kind()==STENCIL){
                if(!OldPatterns.pattern(get(0))||OldPatterns.index(get(0))==selected)return OldPatterns.Output.EMPTY;
                return new OldPatterns.Output(OldPatterns.stencil(selected),ItemStack.field_190927_a,0,0);
            }
            if(kind()!=BUILDER||field_145850_b==null)return OldPatterns.Output.EMPTY;
            OldPatterns.Output out=OldPatterns.make(field_145850_b,get(0),get(1),get(2));
            if(!out.shards.func_190926_b()&&!get(3).func_190926_b()&&(
                !net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(get(3),out.shards)
                ||get(3).func_190916_E()+out.shards.func_190916_E()>get(3).func_77976_d()))return OldPatterns.Output.EMPTY;
            return out;
        }
        public ItemStack preview(){return output().result;}
        public ItemStack take(boolean toChest){
            if(field_145850_b==null||field_145850_b.field_72995_K)return ItemStack.field_190927_a;
            OldPatterns.Output out=output();
            if(out.result.func_190926_b())return ItemStack.field_190927_a;
            if(kind()==STENCIL){
                contents.extractItem(0,1,false);
                if(toChest){
                    Bench box=nearby();
                    if(box!=null&&box.accepts(out.result,-1)){
                        int empty=box.find(Items.field_190931_a);
                        if(empty>=0){box.put(empty,out.result);return ItemStack.field_190927_a;}
                    }
                }
            }else{
                contents.extractItem(1,out.useFirst,false);
                contents.extractItem(2,out.useSecond,false);
                if(!out.shards.func_190926_b()){
                    out.shards.func_190917_f(get(3).func_190916_E());
                    put(3,out.shards);
                }
            }
            return out.result;
        }
        @Override public CompoundNBT func_189515_b(CompoundNBT n){
            super.func_189515_b(n);
            n.func_218657_a("Storage",contents.serializeNBT());
            n.func_74768_a("Selected",selected);
            return n;
        }
        @Override public void func_230337_a_(BlockState state,CompoundNBT n){
            super.func_230337_a_(state,n);
            if(n.func_74764_b("Storage")){
                CompoundNBT store=n.func_74775_l("Storage");
                store.func_74768_a("Size",256);
                contents.deserializeNBT(store);
            }
            selected=Math.max(0,Math.min(19,n.func_74762_e("Selected")));
        }
        @Override public CompoundNBT func_189517_E_(){
            CompoundNBT n=func_189515_b(new CompoundNBT());
            if(kind()==CHEST)n.func_82580_o("Storage");
            return n;
        }
        @Override public SUpdateTileEntityPacket func_189518_D_(){return new SUpdateTileEntityPacket(field_174879_c,0,func_189517_E_());}
        @Override public void onDataPacket(NetworkManager manager,SUpdateTileEntityPacket packet){func_230337_a_(func_195044_w(),packet.func_148857_g());}
        @Override public AxisAlignedBB getRenderBoundingBox(){return new AxisAlignedBB(field_174879_c).func_72314_b(.1,.5,.1);}
    }
}
