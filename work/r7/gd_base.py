from pathlib import Path
p=Path("work/sh/ports/Gendustry.java")
s=p.read_text(encoding="utf-8-sig")
s=s.replace('    static final RegistryObject<TileEntityType<Unit>> TILE=', '''    static final RegistryObject<Item> WASTE=part("waste");
    static final RegistryObject<Item> IMPORT=part("import_cover"),EXPORT=part("eject_cover"),SENSOR=part("error_sensor_cover");
    static final RegistryObject<TileEntityType<Unit>> TILE=''')
s=s.replace('double fe=8;', 'double fe=20;')
s=s.replace('if(i>=2)return s.func_77973_b() instanceof Upgrade;', '''if(i>=2){
                if(!(s.func_77973_b() instanceof Upgrade))return false;
                int key=((Upgrade)s.func_77973_b()).key;
                for(int j=2;j<9;j++)if(j!=i&&func_70301_a(j).func_77973_b() instanceof Upgrade){
                    int other=((Upgrade)func_70301_a(j).func_77973_b()).key;
                    if(key==other||biomeCard(key)&&biomeCard(other))return false;
                }
                return true;
            }''').replace('        int energy(){','        boolean biomeCard(int i){return i==11||i==14||i==15||i==16||i==18||i==19;}\n        int energy(){')
s=s.replace('"mutatron","industrial_apiary"','"mutatron","industrial_apiary","mutagen_producer","mutatron_adv","extractor","liquifier"')
s=s.replace('        BLOCKS.register(FMLJavaModLoadingContext', '''        for(String key:new String[]{"mutagen_tank","bee_receptacle","env_processor","climate_module","upgrade_frame"})part(key);
        GendustryMedia.FLUIDS.register(FMLJavaModLoadingContext.get().getModEventBus());
        GendustryMenu.init(FMLJavaModLoadingContext.get().getModEventBus());
        BLOCKS.register(FMLJavaModLoadingContext''')
s=s.replace('            info.add(msg("card",card.func_186856_d()));','''            try{
                genetics.api.root.IIndividualRoot<?> r=GendustryGenes.root(stack);
                if(r!=null)info.add(new StringTextComponent((r instanceof IBeeRoot?"蜜蜂":r instanceof forestry.api.arboriculture.genetics.ITreeRoot?"树木":"蝴蝶")+"  "+card.func_186856_d()+" / "+GendustryGenes.size(r)));
            }catch(RuntimeException bad){info.add(msg("invalid"));}
            info.add(msg("card",card.func_186856_d()));''')
s=s[:s.index('    static Map<IChromosomeType,IAllele> read')] + s[s.index('    static final class Machine extends Block'):]
s=s.replace('if(te instanceof Unit&&((Unit)te).hive!=null)net.minecraft.inventory.InventoryHelper.func_180175_a(w,pos,((Unit)te).hive);','''if(te instanceof Unit){
                    Unit u=(Unit)te;
                    if(u.hive!=null)net.minecraft.inventory.InventoryHelper.func_180175_a(w,pos,u.hive);
                    if(u.work!=null)net.minecraft.inventory.InventoryHelper.func_180175_a(w,pos,u.work);
                    u.covers.drop();
                }''')
s=s.replace('return new Unit();','return new Unit(name);')
s=s.replace('        @Override public ActionResultType func_225533_a_', '''        @Override public boolean func_149744_f(BlockState state){return true;}
        @Override public int func_180656_a(BlockState state,IBlockReader w,BlockPos pos,Direction dir){
            TileEntity te=w.func_175625_s(pos);
            return te instanceof Unit?((Unit)te).covers.signal(dir.func_176734_d()):0;
        }
        @Override public ActionResultType func_225533_a_''')
s=s.replace('if(tile instanceof Unit)((Unit)tile).operate(p,name);','if(tile instanceof Unit)((Unit)tile).operate(p,name,hit.func_216354_b());')
s=s[:s.index('    static final class Power extends EnergyStorage')]+'''    static final class Power extends EnergyStorage {
        Power(){super(100000,1000,0);}
        void configure(int total,int input){capacity=total;maxReceive=input;energy=Math.min(energy,capacity);}
        void restore(int n){energy=Math.min(capacity,Math.max(n,0));}
        void spend(int n){if(n<0||n>energy)throw new IllegalArgumentException();energy-=n;}
        boolean deposit(int n){if(n<=0||n>capacity-energy)return false;energy+=n;return true;}
    }
    public static final class Unit extends TileEntity implements ITickableTileEntity {
        final Power power=new Power();
        final GendustryCovers covers=new GendustryCovers(this);
        LazyOptional<IEnergyStorage> energy=LazyOptional.of(()->power);
        LazyOptional<net.minecraftforge.fluids.capability.IFluidHandler> fluid=LazyOptional.of(()->work.media);
        final Map<Direction,LazyOptional<net.minecraftforge.items.IItemHandler>> handles=new HashMap<>();
        Apiary hive;
        Apiary apiary(){if(hive==null)hive=new Apiary(this);return hive;}
        GendustryWork work;
        String type="";
        int previous;
        public Unit(){super(TILE.get());}
        Unit(String id){this();configure(id);}
        void configure(String name){
            if(type.equals(name))return;
            type=name;
            if(name.equals("industrial_apiary")){power.configure(100000,1000);work=null;}
            else work=new GendustryWork(this,name);
        }
        net.minecraft.inventory.ISidedInventory inventory(){return work==null?apiary():work;}
        @Override public <T> LazyOptional<T> getCapability(Capability<T> cap,Direction side){
            if(cap==net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY){
                return handles.computeIfAbsent(side,k->LazyOptional.of(()->k==null?
                    new net.minecraftforge.items.wrapper.InvWrapper(inventory()){
                        @Override public ItemStack extractItem(int slot,int count,boolean sim){
                            return (work==null?slot>=9:slot==3||slot==5)?super.extractItem(slot,count,sim):ItemStack.field_190927_a;
                        }
                    }:new net.minecraftforge.items.wrapper.SidedInvWrapper(inventory(),k))).cast();
            }
            if(cap==net.minecraftforge.fluids.capability.CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY&&work!=null&&work.media.getTanks()>0)return fluid.cast();
            if(cap==CapabilityEnergy.ENERGY)return energy.cast();
            return super.getCapability(cap,side);
        }
        @Override public void invalidateCaps(){super.invalidateCaps();energy.invalidate();fluid.invalidate();handles.values().forEach(LazyOptional::invalidate);handles.clear();}
        @Override public void reviveCaps(){super.reviveCaps();energy=LazyOptional.of(()->power);fluid=LazyOptional.of(()->work.media);}
        @Override public CompoundNBT func_189515_b(CompoundNBT nbt){
            super.func_189515_b(nbt);
            if(hive!=null&&work==null){CompoundNBT v=new CompoundNBT();hive.save(v);nbt.func_218657_a("apiary",v);}
            if(work!=null){CompoundNBT v=new CompoundNBT();work.save(v);nbt.func_218657_a("production",v);}
            covers.save(nbt);nbt.func_74768_a("FE",power.getEnergyStored());return nbt;
        }
        @Override public void func_230337_a_(BlockState state,CompoundNBT nbt){
            super.func_230337_a_(state,nbt);
            if(state.func_177230_c() instanceof Machine)configure(((Machine)state.func_177230_c()).name);
            if(work==null&&nbt.func_74764_b("apiary")){apiary().func_174888_l();apiary().read(nbt.func_74775_l("apiary"));}
            if(work!=null&&nbt.func_74764_b("production"))work.load(nbt.func_74775_l("production"));
            covers.read(nbt);power.restore(nbt.func_74762_e("FE"));
        }
        @Override public void func_73660_a(){
            World w=field_145850_b;
            if(w==null||w.field_72995_K)return;
            if(type.isEmpty()&&func_195044_w().func_177230_c() instanceof Machine)configure(((Machine)func_195044_w().func_177230_c()).name);
            if(previous!=power.getEnergyStored()){previous=power.getEnergyStored();func_70296_d();}
            boolean stop=w.func_175640_z(field_174879_c);
            covers.tick(stop);
            if(work!=null){work.tick(stop);return;}
            if(power.getEnergyStored()<8||stop)return;
            if(this.hive!=null&&!this.hive.func_191420_l()){this.hive.tick();return;}
            TileEntity above=w.func_175625_s(field_174879_c.func_177984_a());
            if(!(above instanceof IBeeHousing))return;
            IBeekeepingLogic logic=((IBeeHousing)above).getBeekeepingLogic();
            if(logic!=null&&logic.canWork()){logic.doWork();power.spend(8);above.func_70296_d();}
        }
        void operate(PlayerEntity p,String id,Direction face){
            ItemStack main=p.func_184614_ca();
            if(covers.click(p,main,face))return;
            if(main.func_77973_b()==Items.field_151137_ax||main.func_77973_b()==Items.field_221858_em){
                if(power.deposit(main.func_77973_b()==Items.field_151137_ax?25000:Math.min(225000,power.getMaxEnergyStored()))){
                    if(!p.func_184812_l_())main.func_190918_g(1);func_70296_d();
                }
                tell(p,"charge",power.getEnergyStored(),power.getMaxEnergyStored());return;
            }
            if(work!=null&&work.media.getTanks()>0&&net.minecraftforge.fluids.FluidUtil.interactWithFluidHandler(p,Hand.MAIN_HAND,work.media))return;
            if(p.func_225608_bj_()){tell(p,"status",power.getEnergyStored(),msg("use."+id));return;}
            if(work==null){if(apiary().owner==null)apiary().owner=p.func_146103_bH();}
            else work.owner=p.func_146103_bH();
            func_70296_d();GendustryMenu.open(p,this);
        }
    }
}
'''
s=s.replace('        LazyOptional<net.minecraftforge.fluids.capability.IFluidHandler> fluid=LazyOptional.of(()->work.media);','        LazyOptional<net.minecraftforge.fluids.capability.IFluidHandler> fluid=LazyOptional.of(()->this.work.media);')
p.write_text(s,encoding="utf-8")
p=Path("work/sh/ports/rebuild.py")
s=p.read_text(encoding="utf-8-sig").replace("str(P/(klass+'.java'))","*map(str,sorted(P.glob(klass+'*.java')))")
s=s.replace('   cp+=\';\'+str(args.forestry)','   cp+=\';\'+str(args.forestry)+\';\'+str(args.jei)')
p.write_text(s,encoding="utf-8")
