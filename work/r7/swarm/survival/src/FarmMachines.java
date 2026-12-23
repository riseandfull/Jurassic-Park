package local.survival;

import static local.survival.Survival.*;
import static local.survival.Farmstead.*;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.container.SimpleNamedContainerProvider;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.state.*;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.tags.ItemTags;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.items.*;
import net.minecraftforge.registries.*;

public final class FarmMachines {
    static final DeferredRegister<TileEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,ID);
    static final List<RegistryObject<Block>> MACHINES=new ArrayList<>();
    static final RegistryObject<TileEntityType<Machine>> TYPE=TILES.register("farm_machine",()->
        TileEntityType.Builder.<Machine>func_223042_a(Machine::new,MACHINES.stream().map(RegistryObject::get).toArray(Block[]::new)).func_206865_a(null));
    static final DirectionProperty FACE=BlockStateProperties.field_208157_J;
    static void setup(IEventBus bus){
        for(String name:new String[]{"presser","apiary","groundtrap","watertrap","market"}){
            RegistryObject<Block> b=BLOCKS.register(name,()->new Bench(name));
            if(!name.equals("market"))MACHINES.add(b);
            ITEMS.register(name,()->new BlockItem(b.get(),prop()));
        }
        TILES.register(bus);
    }
    static String[] pressing(ItemStack input){
        if(input.func_190926_b())return null;
        if(input.func_77973_b().func_206844_a(ItemTags.field_200038_h))return new String[]{"minecraft:paper"};
        return PRESS.get(id(input));
    }
    static final class Bench extends Block {
        final String name;
        Bench(String name){
            super(AbstractBlock.Properties.func_200950_a(Blocks.field_196662_n).func_200943_b(2));
            this.name=name;func_180632_j(func_176223_P().func_206870_a(FACE,Direction.NORTH));
        }
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> builder){builder.func_206894_a(FACE);}
        @Override public BlockState func_196258_a(BlockItemUseContext ctx){return func_176223_P().func_206870_a(FACE,ctx.func_195992_f().func_176734_d());}
        @Override public boolean hasTileEntity(BlockState state){return !"market".equals(name);}
        @Override public TileEntity createTileEntity(BlockState state,IBlockReader w){return hasTileEntity(state)?new Machine():null;}
        @Override public void func_196243_a(BlockState state,World w,BlockPos pos,BlockState next,boolean moving){
            if(!w.field_72995_K&&next.func_177230_c()!=this){
                TileEntity te=w.func_175625_s(pos);
                if(te instanceof Machine){
                    Machine m=(Machine)te;
                    for(int i=0;i<m.slots.getSlots();i++)Block.func_180635_a(w,pos,m.slots.getStackInSlot(i));
                }
            }
            super.func_196243_a(state,w,pos,next,moving);
        }
        @Override public ActionResultType func_225533_a_(BlockState state,World w,BlockPos pos,PlayerEntity player,Hand hand,BlockRayTraceResult hit){
            if(w.field_72995_K)return ActionResultType.SUCCESS;
            if(name.equals("market")){
                new FarmMarket(w,pos).open(player);return ActionResultType.SUCCESS;
            }
            TileEntity te=w.func_175625_s(pos);
            if(!(te instanceof Machine))return ActionResultType.PASS;
            Machine m=(Machine)te;
            String tip=name.equals("apiary")?"左上放蜂后":name.endsWith("trap")?"左上放诱饵":"左上放原料";
            player.func_213829_a(new SimpleNamedContainerProvider((id,inventory,p)->new FarmMenu(id,inventory,m),
              new TranslationTextComponent(func_149739_a()).func_240702_b_(" · "+tip)));
            return ActionResultType.SUCCESS;
        }
    }
    // 统一输入槽 0，压榨机的产物固定在 1、2，其余设备有 18 个独立产物槽。
    public static final class Machine extends TileEntity implements ITickableTileEntity {
        int progress,goal,cooldown;
        String previous="";
        final ItemStackHandler slots=new ItemStackHandler(19){
            @Override public boolean isItemValid(int index,ItemStack input){return index==0&&accepts(input);}
            @Override protected void onContentsChanged(int slot){if(slot==0)cooldown=0;func_70296_d();}
        };
        final LazyOptional<IItemHandler> automation=LazyOptional.of(()->new IItemHandler(){
            @Override public int getSlots(){return kind().equals("presser")?3:19;}
            @Override public ItemStack getStackInSlot(int i){return slots.getStackInSlot(i);}
            @Override public int getSlotLimit(int i){return slots.getSlotLimit(i);}
            @Override public boolean isItemValid(int i,ItemStack s){return slots.isItemValid(i,s);}
            @Override public ItemStack insertItem(int i,ItemStack s,boolean simulate){
                return isItemValid(i,s)?slots.insertItem(i,s,simulate):s;
            }
            @Override public ItemStack extractItem(int i,int amount,boolean simulate){
                if(i==0&&accepts(slots.getStackInSlot(0)))return ItemStack.field_190927_a;
                return slots.extractItem(i,amount,simulate);
            }
        });
        public Machine(){super(TYPE.get());}
        @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side){
            if(cap==CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)return automation.cast();
            return super.getCapability(cap,side);
        }
        @Override public void func_145843_s(){automation.invalidate();super.func_145843_s();}
        @Override public CompoundNBT func_189515_b(CompoundNBT tag){
            tag=super.func_189515_b(tag);
            tag.func_218657_a("Items",slots.serializeNBT());
            tag.func_74768_a("Progress",progress);tag.func_74778_a("Ingredient",previous);
            return tag;
        }
        @Override public void func_230337_a_(BlockState state,CompoundNBT tag){
            super.func_230337_a_(state,tag);
            if(tag.func_74764_b("Items"))slots.deserializeNBT(tag.func_74775_l("Items"));
            progress=tag.func_74762_e("Progress");previous=tag.func_74779_i("Ingredient");
            cooldown=0;
        }
        String kind(){
            Block block=func_195044_w().func_177230_c();
            return block instanceof Bench?((Bench)block).name:"";
        }
        boolean accepts(ItemStack input){
            if(input.func_190926_b())return false;
            switch(kind()){
                case "presser":return pressing(input)!=null;
                case "apiary":return input.func_77973_b()==item("queenbeeitem")&&input.func_77952_i()<input.func_77958_k();
                case "watertrap":return input.func_77973_b()==item("fishtrapbaititem");
                case "groundtrap":return input.func_77973_b()==item("grainbaititem")||input.func_77973_b()==item("fruitbaititem")||input.func_77973_b()==item("veggiebaititem");
            }
            return false;
        }
        // 旧陷阱只数同高度十字两格范围的八个位置，产量加成也计入相邻斜角。
        int duration(String kind){
            if(kind.equals("presser"))return 125;
            int count=0,time=3500;
            for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
                if(x*x+z*z>4)continue;
                BlockPos pos=field_174879_c.func_177982_a(x,0,z);
                if(!field_145850_b.func_175667_e(pos))continue;
                Block b=field_145850_b.func_180495_p(pos).func_177230_c();
                boolean nearby;
                switch(kind){
                    case "apiary":nearby=b instanceof FlowerBlock||b instanceof CropsBlock||b.getRegistryName().func_110623_a().endsWith("garden");break;
                    case "groundtrap":nearby=b==Blocks.field_150346_d||b==Blocks.field_196658_i;break;
                    default:nearby=b==Blocks.field_150355_j;
                }
                if((x==0||z==0)&&nearby)count++;
                if(x==1&&z==1)continue;
                if(nearby)time=(int)(time*.95);
                if(b==func_195044_w().func_177230_c())time=(int)(time/.85);
            }
            return kind.equals("apiary")||count>=5?time:0;
        }
        boolean fits(int i,Item item){
            ItemStack slot=slots.getStackInSlot(i);
            return slot.func_190926_b()||slot.func_77973_b()==item&&slot.func_190916_E()<slot.func_77976_d();
        }
        void give(int i,Item item){
            ItemStack slot=slots.getStackInSlot(i);
            if(slot.func_190926_b())slots.setStackInSlot(i,new ItemStack(item));
            else slot.func_190917_f(1);
        }
        int outputSlot(Item item){
            int first=-1;
            for(int i=1;i<=18;i++){
                if(!fits(i,item))continue;
                if(!slots.getStackInSlot(i).func_190926_b())return i;
                if(first<0)first=i;
            }
            return first;
        }
        boolean finish(String kind,ItemStack input){
            if(kind.equals("presser")){
                String[] products=pressing(input);
                if(products==null)return false;
                for(int j=0;j<products.length;j++)if(!fits(j+1,item(products[j])))return false;
                for(int j=0;j<products.length;j++)give(j+1,item(products[j]));
            }else{
                Item result=catchItem(kind,input,field_145850_b.field_73012_v);
                int index=outputSlot(result);
                if(index<0)return false;
                give(index,result);
            }
            if(kind.equals("apiary"))input.func_196085_b(input.func_77952_i()+1);
            else input.func_190918_g(1);
            slots.setStackInSlot(0,input.func_190926_b()?ItemStack.field_190927_a:input);
            return true;
        }
        @Override public void func_73660_a(){
            if(field_145850_b==null||field_145850_b.field_72995_K)return;
            ItemStack input=slots.getStackInSlot(0);
            if(!accepts(input)){
                if(progress!=0){progress=0;func_70296_d();}
                previous="";goal=0;cooldown=0;return;
            }
            String kind=kind();
            if(!previous.equals(id(input))){progress=0;cooldown=0;previous=id(input);}
            if(--cooldown<=0){goal=duration(kind);cooldown=20;}
            if(goal<=0){progress=0;return;}
            if(++progress>=goal){
                if(duration(kind)<=0){progress=0;goal=0;cooldown=0;}
                else progress=finish(kind,input)?0:goal-1;
                func_70296_d();
            }else if(progress%20==0)func_70296_d();
        }
    }
    static final String[] GRAIN="turkeyrawitem minecraft:beef minecraft:chicken minecraft:leather minecraft:feather minecraft:egg minecraft:bone minecraft:chicken minecraft:chicken turkeyrawitem minecraft:feather".split(" ");
    static final String[] FRUIT="minecraft:rabbit minecraft:leather minecraft:feather minecraft:egg minecraft:bone minecraft:rabbit_foot minecraft:rabbit_hide minecraft:chicken minecraft:chicken minecraft:chicken minecraft:feather".split(" ");
    static final String[] VEGGIE="venisonrawitem minecraft:mutton minecraft:porkchop minecraft:leather minecraft:feather minecraft:egg minecraft:bone minecraft:chicken minecraft:chicken minecraft:chicken minecraft:feather".split(" ");
    static final String[] FISH=("minecraft:cod minecraft:salmon minecraft:tropical_fish minecraft:pufferfish "+
        "anchovyrawitem bassrawitem carprawitem catfishrawitem charrrawitem clamrawitem crabrawitem crayfishrawitem eelrawitem frograwitem grouperrawitem herringrawitem jellyfishrawitem mudfishrawitem octopusrawitem perchrawitem scalloprawitem shrimprawitem snailrawitem snapperrawitem tilapiarawitem troutrawitem tunarawitem turtlerawitem walleyerawitem minecraft:cod minecraft:cod greenheartfishitem").split(" ");
    static Item catchItem(String kind,ItemStack input,Random rand){
        if(kind.equals("apiary")){
            if(input.func_77952_i()+1==17)return item("grubitem");
            int roll=rand.nextInt(100);
            return item(roll<50?"waxcombitem":roll<95?"honeycombitem":"grubitem");
        }
        String[] choices=kind.equals("watertrap")?FISH:input.func_77973_b()==item("fruitbaititem")?FRUIT:input.func_77973_b()==item("veggiebaititem")?VEGGIE:GRAIN;
        return item(choices[rand.nextInt(choices.length)]);
    }
}
