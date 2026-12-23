from pathlib import Path
p=Path('work/jc/src/Bench.java')
s=p.read_text(encoding='utf-8-sig')
s=s[:s.index('    boolean valid(')]+'''    boolean valid(int i,ItemStack s){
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
        p.func_213829_a(new SimpleNamedContainerProvider((id,inv,owner)->new ChestContainer(ContainerType.field_221509_c,id,inv,this,3),new StringTextComponent("上排原料 · 中排耗材 · 下排成品")));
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
        for(int i=0;i<4;i++)if(!parallel[i].func_190926_b()){
            n.func_218657_a("Batch"+i,parallel[i].func_77955_b(new CompoundNBT()));n.func_74772_a("Until"+i,until[i]);
        }
        return ItemStackHelper.func_191282_a(n,tray);
    }
    @Override public void func_230337_a_(net.minecraft.block.BlockState state,CompoundNBT n){
        super.func_230337_a_(state,n);auto=n.func_74767_n("Automatic");tray.clear();ItemStackHelper.func_191283_b(n,tray);
        int[] saved=n.func_74759_k("Temperatures");
        for(int i=0;i<5;i++)heat[i]=i<saved.length?Math.max(0,Math.min(100,saved[i])):50;
        for(int i=0;i<4;i++){
            parallel[i]=ItemStack.func_199557_a(n.func_74775_l("Batch"+i));until[i]=n.func_74763_f("Until"+i);
        }
    }
    int supply(Item it){for(int i:SUP)if(!tray.get(i).func_190926_b()&&tray.get(i).func_77973_b()==it)return i;return -1;}
    int empty(){for(int i:OUT)if(tray.get(i).func_190926_b())return i;return -1;}
    void deliver(ItemStack s){tray.set(empty(),s);}
    int spaces(){int out=0;for(int i:OUT)if(tray.get(i).func_190926_b())out++;return out;}
    public void func_73660_a(){
        if(field_145850_b==null||field_145850_b.field_72995_K||!(func_195044_w().func_177230_c() instanceof Lab.Machine))return;
        Lab.Device d=(Lab.Device)this;long now=field_145850_b.func_82737_E();int k=step();
        if(!auto&&!d.sample.func_190926_b())return;
        boolean changed=false;
        for(int lane=0;lane<lanes();lane++){
            ItemStack running=active(lane);
            if(!running.func_190926_b()){
                if(end(lane)>now||spaces()<(k==3?2:1))continue;
                ItemStack result=Specimens.finish(running,d.other,k,field_145850_b.field_73012_v,heat[lane]);
                if(k==3)deliver(running);
                deliver(result);
                if(lane==0)d.reset();else{parallel[lane-1]=ItemStack.field_190927_a;until[lane-1]=0;}
                changed=true;continue;
            }
            if((now+field_174879_c.func_177958_n())%10!=0||empty()<0)continue;
            for(int i:IN){
                ItemStack input=tray.get(i);if(!valid(i,input))continue;
                Item[] needed=Specimens.cost(k,input.func_77973_b());boolean enough=true;
                for(Item it:needed)if(supply(it)<0)enough=false;
                if(!enough)continue;
                if(k==8){
                    if(d.water<=0){
                        int a=supply(Items.field_151131_as);if(a<0)continue;
                        func_70298_a(a,1);deliver(new ItemStack(Items.field_151133_ar));d.water=8;
                    }
                    d.water--;
                }
                for(Item it:needed){
                    ItemStack s=func_70298_a(supply(it),1);if(k==7)d.other=s;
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
'''
p.write_text(s,encoding='utf-8')
p=p.with_name('Lab.java')
s=p.read_text(encoding='utf-8').replace('if(t instanceof Device&&!((Device)t).other.func_190926_b())','if(t instanceof Device)for(ItemStack stack:((Device)t).parallel)if(!stack.func_190926_b())Block.func_180635_a(w,pos,stack);\\n                if(t instanceof Device&&!((Device)t).other.func_190926_b())').replace('\\n                if(t instanceof Device&&!((Device)t).other','\n                if(t instanceof Device&&!((Device)t).other')
p.write_text(s,encoding='utf-8')

