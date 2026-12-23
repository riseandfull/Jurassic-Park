package local.jurassic;
import java.util.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import static local.jurassic.Jurassic.*;

abstract class Bench extends TileEntity implements ISidedInventory,ITickableTileEntity {
    // 三排分别存放待处理材料、耗材及成品。正在处理的材料归设备持有，拆机时一并掉落。
    final NonNullList<ItemStack> tray=NonNullList.func_191197_a(27,ItemStack.field_190927_a);
    static final int[] IN={0,1,2,3,4,5,6,7,8},SUP={9,10,11,12,13,14,15,16,17},OUT={18,19,20,21,22,23,24,25,26};
    boolean auto;
    Bench(){super(Lab.DEVICE.get());}
    abstract void sync();
    public int func_70302_i_(){return 27;}
    public boolean func_191420_l(){for(ItemStack s:tray)if(!s.func_190926_b())return false;return true;}
    public ItemStack func_70301_a(int i){return tray.get(i);}
    public ItemStack func_70298_a(int i,int n){ItemStack s=ItemStackHelper.func_188382_a(tray,i,n);func_70296_d();return s;}
    public ItemStack func_70304_b(int i){ItemStack s=ItemStackHelper.func_188383_a(tray,i);func_70296_d();return s;}
    public void func_70299_a(int i,ItemStack s){tray.set(i,s);func_70296_d();}
    public void func_174888_l(){tray.clear();func_70296_d();}
    public boolean func_70300_a(PlayerEntity p){return field_145850_b.func_175625_s(field_174879_c)==this&&p.func_70092_e(field_174879_c.func_177958_n()+.5,field_174879_c.func_177956_o()+.5,field_174879_c.func_177952_p()+.5)<=64;}
    public int[] func_180463_a(Direction d){return d==Direction.UP?IN:d==Direction.DOWN?OUT:SUP;}
    public boolean func_180462_a(int i,ItemStack s,Direction d){return valid(i,s);}
    public boolean func_180461_b(int i,ItemStack s,Direction d){return i>=18;}
    int step(){return ((Lab.Machine)func_195044_w().func_177230_c()).step;}
    boolean valid(int i,ItemStack s){
        if(i<0||i>=18||s.func_190926_b()||!(func_195044_w().func_177230_c() instanceof Lab.Machine))return false;
        return valid(step(),i,s);
    }
    static boolean valid(int k,int i,ItemStack s){
        if(k<0||k>=MACHINES.length||s.func_190926_b())return false;
        if(i>=9)return i<18&&Specimens.supply(k,s.func_77973_b());
        return Lab.process(s.func_77973_b(),k,new Random(0))!=null&&(k!=3||Genetics.quality(s)==100);
    }
    @Override public boolean func_94041_b(int i,ItemStack s){return valid(i,s);}
    void open(PlayerEntity p){
        LabMenu.show(p,this);
    }
    // 第一通道沿用本地旧档的字段，额外通道供三路测序与五路孵化使用。
    final int[] heat={50,50,50,50,50};
    final ItemStack[] parallel={ItemStack.field_190927_a,ItemStack.field_190927_a,ItemStack.field_190927_a,ItemStack.field_190927_a};
    final long[] until=new long[4];
    boolean busy(){
        for(ItemStack s:parallel)if(!s.func_190926_b())return true;
        return false;
    }
    int lanes(){return step()==6?5:step()==2?3:1;}
    long end(int lane){return lane==0?((Lab.Device)this).finish:until[lane-1];}
    ItemStack active(int lane){return lane==0?((Lab.Device)this).sample:parallel[lane-1];}
    @Override public CompoundNBT func_189515_b(CompoundNBT n){
        super.func_189515_b(n);n.func_74757_a("Automatic",auto);
        n.func_74783_a("Temperatures",heat);
        n.func_74757_a("CycleDisc",cycleDisc);
        if(!customName.isEmpty())n.func_74778_a("CustomName",customName);
        n.func_218657_a("Reserved",ItemStackHelper.func_191282_a(new CompoundNBT(),costs));
        n.func_218657_a("Prepared",ItemStackHelper.func_191282_a(new CompoundNBT(),products));
        for(int i=0;i<4;i++)if(!parallel[i].func_190926_b()){
            n.func_218657_a("Batch"+i,parallel[i].func_77955_b(new CompoundNBT()));n.func_74772_a("Until"+i,until[i]);
        }
        return ItemStackHelper.func_191282_a(n,tray);
    }
    @Override public void func_230337_a_(net.minecraft.block.BlockState state,CompoundNBT n){
        super.func_230337_a_(state,n);auto=n.func_74767_n("Automatic");tray.clear();ItemStackHelper.func_191283_b(n,tray);
        cycleDisc=n.func_74767_n("CycleDisc");customName=n.func_74779_i("CustomName");
        costs.clear();products.clear();
        ItemStackHelper.func_191283_b(n.func_74775_l("Reserved"),costs);
        ItemStackHelper.func_191283_b(n.func_74775_l("Prepared"),products);
        int[] saved=n.func_74759_k("Temperatures");
        for(int i=0;i<5;i++)heat[i]=i<saved.length?Math.max(0,Math.min(100,saved[i])):50;
        for(int i=0;i<4;i++){
            parallel[i]=ItemStack.func_199557_a(n.func_74775_l("Batch"+i));until[i]=n.func_74763_f("Until"+i);
        }
    }
    int supply(Item it){for(int i:SUP)if(!tray.get(i).func_190926_b()&&tray.get(i).func_77973_b()==it)return i;return -1;}
    // 第一份和第二份耗材分别占一个保留位。产出确认后才结算，拆机时能找回带原标签的耗材。
    final NonNullList<ItemStack> costs=NonNullList.func_191197_a(10,ItemStack.field_190927_a);
    // 随机结果只在首次到期时生成一次，满槽等待、读档及调整温度均不重新抽取。
    final NonNullList<ItemStack> products=NonNullList.func_191197_a(5,ItemStack.field_190927_a);
    boolean cycleDisc;
    String customName="";
    ITextComponent title(){
        return customName.isEmpty()?new TranslationTextComponent("block.jurassicraft."+MACHINES[step()]):new StringTextComponent(customName);
    }
    void clearWork(int lane){
        costs.set(lane*2,ItemStack.field_190927_a);
        costs.set(lane*2+1,ItemStack.field_190927_a);
        products.set(lane,ItemStack.field_190927_a);
    }
    // 先在副本中规划两件产物的去向，再一次性提交，避免只返还母盘或覆盖已存在的样本。
    boolean insert(ItemStack[] slots,int[] indices,ItemStack stack){
        if(stack.func_190926_b())return true;
        ItemStack left=stack.func_77946_l();
        for(int i:indices){
            ItemStack existing=slots[i];
            if(existing.func_190926_b()||!existing.func_77985_e()||!ItemStack.func_179545_c(existing,left)
                ||!ItemStack.func_77970_a(existing,left)||!existing.areCapsCompatible(left))continue;
            int n=Math.min(left.func_190916_E(),Math.min(existing.func_77976_d(),func_70297_j_())-existing.func_190916_E());
            if(n<=0)continue;
            slots[i]=existing.func_77946_l();slots[i].func_190917_f(n);left.func_190918_g(n);
            if(left.func_190926_b())return true;
        }
        for(int i:indices)if(slots[i].func_190926_b()){
            slots[i]=left.func_77979_a(Math.min(left.func_77976_d(),func_70297_j_()));
            if(left.func_190926_b())return true;
        }
        return false;
    }
    void applyTray(ItemStack[] slots){
        for(int i=0;i<slots.length;i++)if(slots[i]!=tray.get(i))tray.set(i,slots[i]);
    }
    boolean finish(int lane,int step){
        ItemStack[] plan=tray.toArray(new ItemStack[0]);
        if(step==3&&!insert(plan,cycleDisc?IN:OUT,active(lane)))return false;
        if(!insert(plan,OUT,products.get(lane)))return false;
        applyTray(plan);clearWork(lane);
        if(lane==0)((Lab.Device)this).reset();
        else{parallel[lane-1]=ItemStack.field_190927_a;until[lane-1]=0;}
        return true;
    }
    boolean room(){
        for(int i:OUT){
            ItemStack s=tray.get(i);
            if(s.func_190926_b()||s.func_77985_e()&&s.func_190916_E()<Math.min(s.func_77976_d(),func_70297_j_()))return true;
        }
        return false;
    }
    public void func_73660_a(){
        if(field_145850_b==null||field_145850_b.field_72995_K||!(func_195044_w().func_177230_c() instanceof Lab.Machine))return;
        Lab.Device d=(Lab.Device)this;long now=field_145850_b.func_82737_E();int k=step();
        if(!auto&&!d.sample.func_190926_b())return;
        boolean changed=false;
        for(int lane=0;lane<lanes();lane++){
            ItemStack running=active(lane);
            if(!running.func_190926_b()){
                if(end(lane)>now)continue;
                if(products.get(lane).func_190926_b()){
                    products.set(lane,Specimens.finish(running,d.other,k,field_145850_b.field_73012_v,heat[lane]));
                    changed=true;
                }
                if(room()&&finish(lane,k))changed=true;
                continue;
            }
            if((now+field_174879_c.func_177958_n())%10!=0||!room())continue;
            for(int i:IN){
                ItemStack input=tray.get(i);if(!valid(i,input))continue;
                Item[] needed=Specimens.cost(k,input.func_77973_b());boolean enough=true;
                for(Item it:needed)if(supply(it)<0)enough=false;
                if(!enough)continue;
                if(k==8){
                    if(d.water<=0){
                        int a=supply(Items.field_151131_as);if(a<0)continue;
                        ItemStack[] plan=tray.toArray(new ItemStack[0]);
                        if(!insert(plan,OUT,new ItemStack(Items.field_151133_ar)))continue;
                        func_70298_a(a,1);plan[a]=tray.get(a);applyTray(plan);d.water=8;
                    }
                    d.water--;
                }
                clearWork(lane);
                int at=lane*2;
                for(Item it:needed){
                    ItemStack s=func_70298_a(supply(it),1);
                    if(k==7)d.other=s;else costs.set(at++,s);
                }
                if(lane==0){d.sample=func_70298_a(i,1);d.finish=now+Lab.TICKS[k];auto=true;}
                else{parallel[lane-1]=func_70298_a(i,1);until[lane-1]=now+Lab.TICKS[k];}
                changed=true;break;
            }
        }
        if(changed)sync();
    }
    private net.minecraftforge.common.util.LazyOptional<net.minecraftforge.items.IItemHandlerModifiable>[] ports;
    @Override public <T> net.minecraftforge.common.util.LazyOptional<T> getCapability(net.minecraftforge.common.capabilities.Capability<T> cap,Direction face){
        if(!func_145837_r()&&cap==net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY&&face!=null){
            if(ports==null)ports=net.minecraftforge.items.wrapper.SidedInvWrapper.create(this,Direction.UP,Direction.DOWN,Direction.NORTH);
            return ports[face==Direction.UP?0:face==Direction.DOWN?1:2].cast();
        }
        return super.getCapability(cap,face);
    }
    @Override public void invalidateCaps(){
        super.invalidateCaps();if(ports!=null){for(net.minecraftforge.common.util.LazyOptional<?> port:ports)port.invalidate();ports=null;}
    }
}
