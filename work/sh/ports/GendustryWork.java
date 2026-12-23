package jurassic.ports;

import java.util.*;
import genetics.api.individual.*;
import genetics.api.mutation.IMutation;
import forestry.api.genetics.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fluids.*;
import static jurassic.ports.Gendustry.*;
import static jurassic.ports.GendustryGenes.*;

/** 按原包 tuning.cfg 的 RF/MJ 计算。已投入电量单独持久化，材料和液体在成功结算时一并扣除。 */
final class GendustryWork extends net.minecraft.inventory.Inventory implements ISidedInventory {
    final Unit u;
    final String machine;
    final GendustryMedia media;
    final int cost,activation,labRate;
    final double rate;
    int paid,selected=-1,status,outputMb;
    boolean checked,valid,paused;
    ItemStack[] inputs={ItemStack.field_190927_a,ItemStack.field_190927_a,ItemStack.field_190927_a};
    List<IMutation> options=Collections.emptyList();
    com.mojang.authlib.GameProfile owner;
    GendustryWork(Unit unit,String id){
        super(7);u=unit;machine=id;
        media=new GendustryMedia(unit,id);
        int mj=20000,a=10,lab=100,storage=100000,receive=500;
        double factor=.001;
        switch(id){
            case "mutagen_producer":mj=100000;a=25;factor=.0005;lab=0;storage=500000;break;
            case "mutatron_adv":a=20;factor=.00125;storage=160000;break;
            case "imprinter":mj=80000;a=20;factor=.0005;storage=400000;break;
            case "extractor":mj=80000;a=40;storage=400000;lab=10;break;
            case "liquifier":factor=.002;lab=0;a=20;receive=1000;break;
            case "transposer":factor=.002;lab=20;a=20;break;
            case "replicator":mj=250000;storage=500000;receive=1000;lab=0;a=50;break;
        }
        cost=mj*10;activation=a*10;labRate=lab;rate=factor;
        u.power.configure(storage*10,receive*10);
    }
    @Override public boolean func_70300_a(PlayerEntity p){
        BlockPos at=u.func_174877_v();
        return u.func_145831_w()!=null&&u.func_145831_w().func_175625_s(at)==u&&p.func_70092_e(at.func_177958_n()+.5,at.func_177956_o()+.5,at.func_177952_p()+.5)<=64;
    }
    @Override public void func_70296_d(){super.func_70296_d();if(u!=null)u.func_70296_d();}
    @Override public int[] func_180463_a(Direction face){
        return face==Direction.DOWN?new int[]{3,5}:face==Direction.UP?new int[]{0,1,2,4,6}:new int[]{2,4,1,0,6};
    }
    @Override public boolean func_180462_a(int i,ItemStack s,Direction side){return func_94041_b(i,s);}
    @Override public boolean func_180461_b(int i,ItemStack s,Direction side){return i==3||i==5;}
    @Override public boolean func_94041_b(int i,ItemStack s){
        if(s.func_190926_b())return false;
        Item it=s.func_77973_b();
        if(i==2)return labRate>0&&it==LAB.get();
        if(i==4)return media.getTanks()>0&&FluidUtil.getFluidHandler(s).isPresent();
        if(i==6)return it==Items.field_151137_ax||it==Items.field_221858_em;
        if(i<0||i>1)return false;
        try{
            if(media.source)return i==0&&GendustryMedia.yieldFor(machine,s)>0;
            switch(machine){
                case "sampler":return i==1?it==BLANK.get():!(it instanceof Card)&&root(s)!=null;
                case "imprinter":return i==1?it==TEMPLATE.get()&&!entries(s).isEmpty():!(it instanceof Card)&&root(s)!=null;
                case "transposer":return i==0?it instanceof Card&&!entries(s).isEmpty():it==BLANK.get()||it==TEMPLATE.get();
                case "replicator":return i==0&&it==TEMPLATE.get()&&!entries(s).isEmpty();
                case "mutatron":case "mutatron_adv":return parent(s,i==1);
                default:return false;
            }
        }catch(RuntimeException ignored){return false;}
    }
    void save(CompoundNBT n){
        for(int i=0;i<7;i++)if(!func_70301_a(i).func_190926_b())n.func_218657_a("s"+i,func_70301_a(i).func_77955_b(new CompoundNBT()));
        for(int i=0;i<3;i++)if(!inputs[i].func_190926_b())n.func_218657_a("key"+i,inputs[i].func_77955_b(new CompoundNBT()));
        n.func_74768_a("paid",paid);n.func_74768_a("index",selected);n.func_74757_a("paused",paused);
        if(owner!=null&&owner.getId()!=null){n.func_186854_a("uuid",owner.getId());n.func_74778_a("operator",owner.getName());}
        media.save(n);
    }
    void load(CompoundNBT n){
        for(int i=0;i<7;i++)func_70299_a(i,n.func_74764_b("s"+i)?ItemStack.func_199557_a(n.func_74775_l("s"+i)):ItemStack.field_190927_a);
        for(int i=0;i<3;i++)inputs[i]=n.func_74764_b("key"+i)?ItemStack.func_199557_a(n.func_74775_l("key"+i)):ItemStack.field_190927_a;
        media.load(n);selected=n.func_74764_b("index")?n.func_74762_e("index"):-1;paid=Math.max(0,Math.min(cost,n.func_74762_e("paid")));
        paused=n.func_74767_n("paused");checked=false;valid=false;
        if(n.func_186855_b("uuid"))owner=new com.mojang.authlib.GameProfile(n.func_186857_a("uuid"),n.func_74779_i("operator"));
    }
    boolean same(ItemStack a,ItemStack b){
        return a.func_190926_b()?b.func_190926_b():!b.func_190926_b()&&a.func_77969_a(b)&&ItemStack.func_77970_a(a,b);
    }
    boolean accepts(int i,ItemStack s){
        ItemStack old=func_70301_a(i);
        return s.func_190926_b()||old.func_190926_b()||same(old,s)&&old.func_190916_E()+s.func_190916_E()<=old.func_77976_d();
    }
    void put(int i,ItemStack s){
        if(s.func_190926_b())return;
        if(func_70301_a(i).func_190926_b())func_70299_a(i,s);else func_70301_a(i).func_190917_f(s.func_190916_E());
    }
    void transferContainer(){
        ItemStack input=func_70301_a(4);if(input.func_190926_b()||media.getTanks()==0)return;
        // 原装桶统一按一桶结算，先查看容器出口和储罐，不允许半桶入机或返回物覆盖。
        if(!media.source)for(GendustryMedia.Liquid l:GendustryMedia.TYPES)if(input.func_77973_b()==l.bucket.get()){
            ItemStack empty=new ItemStack(Items.field_151133_ar);
            FluidStack content=new FluidStack(l.still.get(),1000);
            if(accepts(5,empty)&&media.fill(content,net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE)==1000){
                media.fill(content,net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
                func_70298_a(4,1);put(5,empty);func_70296_d();
            }
            return;
        }
        FluidActionResult preview=media.source?FluidUtil.tryFillContainer(input,media,50000,null,false):FluidUtil.tryEmptyContainer(input,media,50000,null,false);
        if(!preview.isSuccess()||!accepts(5,preview.getResult()))return;
        FluidActionResult result=media.source?FluidUtil.tryFillContainer(input,media,50000,null,true):FluidUtil.tryEmptyContainer(input,media,50000,null,true);
        if(!result.isSuccess())return;
        func_70298_a(4,1);put(5,result.getResult());func_70296_d();
    }
    void charge(){
        ItemStack fuel=func_70301_a(6);if(!func_94041_b(6,fuel))return;
        int fe=fuel.func_77973_b()==Items.field_221858_em?225000:25000;
        if(u.power.deposit(fe)){func_70298_a(6,1);func_70296_d();}
    }
    void refresh(){
        boolean changed=false;
        for(int i=0;i<3;i++)if(!same(func_70301_a(i),inputs[i])){
            inputs[i]=copyOne(func_70301_a(i));changed=true;
            if(i<2)selected=-1;
        }
        if(changed){paid=0;checked=false;func_70296_d();}
        if(checked)return;
        checked=true;valid=false;options=Collections.emptyList();outputMb=0;status=1;
        ItemStack a=inputs[0],b=inputs[1];
        if(!func_94041_b(0,a)||!media.source&&!machine.equals("replicator")&&!func_94041_b(1,b))return;
        try{
            if(media.source)outputMb=GendustryMedia.yieldFor(machine,a);
            else switch(machine){
                case "sampler":if(member(a)==null)return;break;
                case "replicator":if(readCard(root(a),a).size()!=size(root(a))){status=7;return;}break;
                case "transposer":merge(b,a);break;
                case "imprinter":if(readCard(root(a),b).isEmpty())return;break;
                case "mutatron":case "mutatron_adv":
                    options=GendustryGenes.options(u,a,b);
                    if(options.isEmpty()){status=8;return;}
                    if(selected>=options.size())selected=-1;
                    break;
            }
            if(labRate>0&&!func_94041_b(2,inputs[2])){status=2;return;}
            valid=true;
        }catch(RuntimeException bad){status=7;}
    }
    ItemStack make(Random rng){
        ItemStack a=inputs[0],b=inputs[1];
        switch(machine){
            case "sampler":return sample(a,rng);
            case "transposer":return merge(b,a);
            case "imprinter":return fragile(a)&&rng.nextInt(100)<10?new ItemStack(WASTE.get()):imprint(a,b);
            case "replicator":return replicate(a);
            case "mutatron":case "mutatron_adv":{
                if(fragile(a)&&rng.nextInt(100)<10)return new ItemStack(WASTE.get());
                IMutation option=machine.equals("mutatron_adv")?options.get(selected):select(options,rng);
                ItemStack result=mutate(a,option);
                if(owner!=null&&option.getRoot() instanceof IForestrySpeciesRoot){
                    IBreedingTracker tracker=((IForestrySpeciesRoot)option.getRoot()).getBreedingTracker(u.func_145831_w(),owner);
                    if(tracker!=null)tracker.registerMutation(option);
                }
                return result;
            }
            case "extractor":return a.func_77973_b()==SAMPLE.get()&&rng.nextInt(100)<90?new ItemStack(BLANK.get()):ItemStack.field_190927_a;
            default:return ItemStack.field_190927_a;
        }
    }
    boolean choose(int index){
        refresh();
        if(!machine.equals("mutatron_adv")||index<0||index>=options.size()||paid!=0)return false;
        selected=index;func_70296_d();return true;
    }
    int speed(){return Math.max(activation,(int)(u.power.getEnergyStored()*rate));}
    void tick(boolean stop){
        if(stop||paused){status=5;return;}
        charge();transferContainer();refresh();
        if(!valid){if(status==5)checked=false;return;}
        if(machine.equals("mutatron_adv")&&(selected<0||selected>=options.size())){status=9;return;}
        if(!func_70301_a(3).func_190926_b()){status=4;return;}
        if(!media.process(outputMb,false)){status=media.source?4:3;return;}
        if(paid<cost){
            int fe=u.power.getEnergyStored();
            if(fe<Math.min(activation,cost-paid)){status=6;return;}
            int payment=Math.min(cost-paid,Math.min(speed(),fe));
            status=0;u.power.spend(payment);paid+=payment;func_70296_d();if(paid<cost)return;
        }
        Random rng=u.func_145831_w().field_73012_v;
        ItemStack out;
        try{
            out=make(rng);
            if(!media.source&&out.func_190926_b())throw new IllegalArgumentException();
        }catch(RuntimeException bad){
            org.apache.logging.log4j.LogManager.getLogger("Gendustry").warn("机器 {} 的游戏物品未通过读回，已保留原料",machine,bad);
            valid=false;status=7;return;
        }
        if(!accepts(3,out)||!media.process(outputMb,true)){status=4;return;}
        if(!machine.equals("transposer")&&!machine.equals("replicator"))func_70298_a(0,1);
        if(machine.equals("sampler")||machine.startsWith("mutatron")||machine.equals("transposer"))func_70298_a(1,1);
        if(labRate>0&&rng.nextInt(100)<labRate)func_70298_a(2,1);
        put(3,out);paid=0;status=10;selected=-1;checked=false;func_70296_d();
    }
}

