package jurassic.ports;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.fluid.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.*;
import static jurassic.ports.Gendustry.*;

/** 旧机器的三种游戏液体，输入和输出接口分离，外部管道不能从消耗槽反抽。 */
final class GendustryMedia implements IFluidHandler{
    static final DeferredRegister<Fluid> FLUIDS=DeferredRegister.create(ForgeRegistries.FLUIDS,"gendustry");
    static final class Liquid{
        final String key;
        final RegistryObject<FlowingFluid> still,flowing;
        final RegistryObject<FlowingFluidBlock> block;
        final RegistryObject<Item> bucket;
        Liquid(String id){
            key=id;
            still=FLUIDS.register(id,()->new ForgeFlowingFluid.Source(properties()));
            flowing=FLUIDS.register("flowing_"+id,()->new ForgeFlowingFluid.Flowing(properties()));
            block=BLOCKS.register(id,()->new FlowingFluidBlock(still,AbstractBlock.Properties.func_200945_a(Material.field_151586_h).func_200942_a().func_200943_b(100F).func_222380_e()));
            bucket=ITEMS.register(id+"_bucket",()->new BucketItem(still,new Item.Properties().func_200919_a(Items.field_151133_ar).func_200917_a(1).func_200916_a(ItemGroup.field_78026_f)));
        }
        ForgeFlowingFluid.Properties properties(){
            return new ForgeFlowingFluid.Properties(still,flowing,FluidAttributes.builder(new ResourceLocation("gendustry","block/"+key+"_still"),new ResourceLocation("gendustry","block/"+key+"_flowing"))).block(block).bucket(bucket);
        }
    }
    static final Liquid MUTAGEN=new Liquid("mutagen"),DNA=new Liquid("liquiddna"),PROTEIN=new Liquid("protein");
    static final Liquid[] TYPES={MUTAGEN,DNA,PROTEIN};
    final FluidTank[] tanks;
    final Liquid[] types;
    final boolean source;
    final Unit unit;
    GendustryMedia(Unit u,String name){
        unit=u;
        source=name.equals("mutagen_producer")||name.equals("extractor")||name.equals("liquifier");
        if(name.equals("replicator"))types=new Liquid[]{DNA,PROTEIN};
        else if(name.equals("extractor"))types=new Liquid[]{DNA};
        else if(name.equals("liquifier"))types=new Liquid[]{PROTEIN};
        else if(name.startsWith("mutatron")||name.equals("mutagen_producer"))types=new Liquid[]{MUTAGEN};
        else types=new Liquid[0];
        tanks=new FluidTank[types.length];
        for(int i=0;i<types.length;i++){
            Liquid l=types[i];
            tanks[i]=new FluidTank(i==1?50000:source&&l!=MUTAGEN?5000:10000,s->!s.isEmpty()&&s.getFluid()==l.still.get()){
                @Override protected void onContentsChanged(){unit.func_70296_d();}
            };
        }
    }
    @Override public int getTanks(){return tanks.length;}
    @Override public int getTankCapacity(int i){return i>=0&&i<tanks.length?tanks[i].getCapacity():0;}
    @Override public FluidStack getFluidInTank(int i){return i>=0&&i<tanks.length?tanks[i].getFluid().copy():FluidStack.EMPTY;}
    @Override public boolean isFluidValid(int i,FluidStack s){return i>=0&&i<tanks.length&&tanks[i].isFluidValid(s);}
    @Override public int fill(FluidStack s,FluidAction action){
        if(!source)for(FluidTank t:tanks)if(t.isFluidValid(s))return t.fill(s,action);
        return 0;
    }
    @Override public FluidStack drain(int n,FluidAction a){return source&&n>0?tanks[0].drain(n,a):FluidStack.EMPTY;}
    @Override public FluidStack drain(FluidStack s,FluidAction a){return source&&isFluidValid(0,s)?tanks[0].drain(s,a):FluidStack.EMPTY;}
    int amount(int i){return i<tanks.length?tanks[i].getFluidAmount():0;}
    boolean process(int n,boolean execute){
        if(tanks.length==0)return n==0;
        FluidAction action=execute?FluidAction.EXECUTE:FluidAction.SIMULATE;
        if(source)return n>0&&tanks[0].getSpace()>=n&&tanks[0].fill(new FluidStack(types[0].still.get(),n),action)==n;
        if(amount(0)<1000||tanks.length==2&&amount(1)<5000)return false;
        tanks[0].drain(1000,action);if(tanks.length==2)tanks[1].drain(5000,action);return true;
    }
    void save(CompoundNBT n){for(int i=0;i<tanks.length;i++)n.func_218657_a("tank"+i,tanks[i].writeToNBT(new CompoundNBT()));}
    void load(CompoundNBT n){
        for(int i=0;i<tanks.length;i++){
            FluidStack s=FluidStack.loadFluidStackFromNBT(n.func_74775_l("tank"+i));
            tanks[i].setFluid(FluidStack.EMPTY);
            if(isFluidValid(i,s))tanks[i].fill(s,FluidAction.EXECUTE);
        }
    }
    static int yieldFor(String machine,ItemStack s){
        if(s.func_190926_b())return 0;
        String id=String.valueOf(s.func_77973_b().getRegistryName());
        switch(machine){
            case "mutagen_producer":switch(id){
                case "minecraft:redstone":return 100;
                case "minecraft:redstone_block":return 900;
                case "minecraft:glowstone_dust":return 200;
                case "minecraft:glowstone":return 800;
            }break;
            case "liquifier":switch(id){
                case "minecraft:porkchop":return 500;
                case "minecraft:cod":return 250;
                case "minecraft:beef":return 450;
                case "minecraft:chicken":return 350;
            }break;
            case "extractor":switch(id){
                case "forestry:sapling":case "forestry:sapling_ge":return 100;
                case "forestry:pollen_fertile":return 400;
                case "forestry:butterfly_ge":return 200;
                case "forestry:serum_ge":return 800;
                case "forestry:caterpillar_ge":return 1000;
                case "forestry:bee_queen_ge":return 600;
                case "forestry:bee_drone_ge":return 100;
                case "forestry:bee_princess_ge":return 500;
                case "gendustry:gene_sample":return entries(s).isEmpty()?0:50;
            }break;
        }
        return 0;
    }
}

