package jurassic.ports;

import java.util.*;
import forestry.api.apiculture.*;
import net.minecraft.inventory.container.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.Biomes;
import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.IBeeHousing;
import forestry.api.apiculture.IBeekeepingLogic;
import forestry.api.apiculture.genetics.*;
import genetics.api.GeneticHelper;
import genetics.api.GeneticsAPI;
import genetics.api.alleles.*;
import genetics.api.individual.*;
import genetics.api.mutation.*;
import genetics.api.root.components.ComponentKeys;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.*;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

// 基于原版 TileSampler、TileImprinter、GeneSampleInfo 等的本地移植。对象和序列化均交由 Forestry 6 处理。
@Mod("gendustry")
public final class Gendustry {
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,"gendustry");
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"gendustry");
    static final DeferredRegister<TileEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,"gendustry");
    static final Map<String,RegistryObject<Block>> STATIONS=new LinkedHashMap<>();
    static final RegistryObject<Item> SAMPLE=ITEMS.register("gene_sample",()->new Card(false));
    static final RegistryObject<Item> TEMPLATE=ITEMS.register("gene_template",()->new Card(true));
    static final RegistryObject<Item> BLANK=part("blank_sample");
    static final RegistryObject<Item> LAB=part("labware");
    static final RegistryObject<Item> PROCESSOR=part("genetics_processor");
    static final RegistryObject<Item> POWER=part("power_module");
    static final RegistryObject<Item> WASTE=part("waste");
    static final RegistryObject<Item> IMPORT=part("import_cover"),EXPORT=part("eject_cover"),SENSOR=part("error_sensor_cover");
    static final RegistryObject<TileEntityType<Unit>> TILE=TILES.register("machine",()->TileEntityType.Builder.func_223042_a(Unit::new,
        STATIONS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).func_206865_a(null));
    static RegistryObject<Item> part(String id){return ITEMS.register(id,()->new Item(new Item.Properties().func_200916_a(ItemGroup.field_78040_i)));}
    static final String[] MODULES="prod life flowering territory humidifier dryer heater cooler sealing light sky hell auto sieve desert plains jungle stabilizer winter ocean scrubber".split(" ");
    static final int[] MAX={8,4,8,4,8,8,8,8,1,1,1,1,1,1,1,1,1,1,1,1,1};
    static final double[] COST={1.2,1.05,1.1,1.05,1.05,1.05,1.05,1.05,1.05,1.05,1.05,1.5,1.1,1.25,1.2,1.2,1.2,2,1.2,1.2,1.3};
    static final class Upgrade extends Item{
        final int key;
        Upgrade(int key){super(new Item.Properties().func_200916_a(ItemGroup.field_78040_i).func_200917_a(MAX[key]));this.key=key;}
    }
    static final class HiveMenu extends ChestContainer{
        HiveMenu(int id,net.minecraft.entity.player.PlayerInventory inv,Apiary hive){super(ContainerType.field_221509_c,id,inv,hive,3);}
        @Override protected Slot func_75146_a(Slot slot){
            if(slot.field_75224_c instanceof Apiary){
                Apiary a=(Apiary)slot.field_75224_c;int i=slot.getSlotIndex();
                slot=new Slot(a,i,slot.field_75223_e,slot.field_75221_f){
                    @Override public boolean func_75214_a(ItemStack s){return a.func_94041_b(i,s);}
                    @Override public int func_75219_a(){return i==0?1:64;}
                };
            }
            return super.func_75146_a(slot);
        }
    }
    // 复用 Forestry 的蜂群、交配计时、产出和工作条件，升级卡只提供修饰参数。
    static final class Apiary extends net.minecraft.inventory.Inventory implements IBeeHousing,IBeeHousingInventory,IBeeModifier,IBeeListener,net.minecraft.inventory.ISidedInventory{
        final Unit unit;
        final forestry.core.errors.ErrorLogic errors=new forestry.core.errors.ErrorLogic();
        IBeekeepingLogic logic;
        CompoundNBT saved=new CompoundNBT();
        com.mojang.authlib.GameProfile owner;
        Apiary(Unit unit){super(27);this.unit=unit;}
        public World getWorldObj(){return unit.func_145831_w();}
        public BlockPos getCoordinates(){return unit.func_174877_v();}
        public com.mojang.authlib.GameProfile getOwner(){return owner;}
        public forestry.api.core.IErrorLogic getErrorLogic(){return errors;}
        public Iterable<IBeeModifier> getBeeModifiers(){return Collections.singletonList(this);}
        public Iterable<IBeeListener> getBeeListeners(){return Collections.singletonList(this);}
        public IBeeHousingInventory getBeeInventory(){return this;}
        public IBeekeepingLogic getBeekeepingLogic(){
            if(logic==null){
                logic=BeeManager.beeRootDefinition.maybe().get().createBeekeepingLogic(this);
                if(saved.func_186856_d()!=0)logic.read(saved);
            }
            return logic;
        }
        public net.minecraft.util.math.vector.Vector3d getBeeFXCoordinates(){return net.minecraft.util.math.vector.Vector3d.func_237489_a_(getCoordinates());}
        public int getBlockLightValue(){return isSelfLighted()?15:getWorldObj().func_201696_r(getCoordinates().func_177984_a());}
        public boolean canBlockSeeTheSky(){return isSunlightSimulated()||getWorldObj().func_226660_f_(getCoordinates().func_177984_a());}
        public boolean isRaining(){return !isSealed()&&getWorldObj().func_175727_C(getCoordinates().func_177984_a());}
        int level(int key){
            int total=0;
            for(int i=2;i<9;i++){
                ItemStack s=func_70301_a(i);
                if(s.func_77973_b() instanceof Upgrade&&((Upgrade)s.func_77973_b()).key==key)total+=s.func_190916_E();
            }
            return Math.min(MAX[key],total);
        }
        boolean biomeCard(int i){return i==11||i==14||i==15||i==16||i==18||i==19;}
        int energy(){
            double fe=20;
            for(int i=0;i<MAX.length;i++)fe*=Math.pow(COST[i],level(i));
            return (int)Math.ceil(fe);
        }
        public float getProductionModifier(IGenome g,float f){return (float)Math.pow(1.2,level(0));}
        public float getLifespanModifier(IGenome g,IGenome b,float f){return (float)Math.pow(1.5,-level(1));}
        public float getFloweringModifier(IGenome g,float f){return level(20)>0?0:(float)Math.pow(1.2,level(2));}
        public float getTerritoryModifier(IGenome g,float f){return Math.min(5F,(float)Math.pow(1.5,level(3)));}
        public float getGeneticDecay(IGenome g,float f){return level(17)>0?0:1;}
        public float getMutationModifier(IGenome g,IGenome b,float f){return 1;}
        public boolean isSelfLighted(){return level(9)>0;}
        public boolean isSealed(){return level(8)>0;}
        public boolean isSunlightSimulated(){return level(10)>0;}
        public boolean isHellish(){return level(11)>0||getBiome().func_201856_r()==Biome.Category.NETHER;}
        public Biome getBiome(){
            RegistryKey<Biome> biome=level(11)>0?Biomes.field_235254_j_:level(14)>0?Biomes.field_76769_d:level(15)>0?Biomes.field_76772_c:level(16)>0?Biomes.field_76782_w:level(18)>0?Biomes.field_76768_g:level(19)>0?Biomes.field_76771_b:null;
            if(biome!=null){
                Biome override=getWorldObj().func_241828_r().func_243612_b(net.minecraft.util.registry.Registry.field_239720_u_).func_230516_a_(biome);
                if(override!=null)return override;
            }
            return getWorldObj().func_226691_t_(getCoordinates());
        }
        public forestry.api.core.EnumTemperature getTemperature(){
            return isHellish()?forestry.api.core.EnumTemperature.HELLISH:forestry.api.core.EnumTemperature.getFromValue(getBiome().func_242445_k()+.25f*(level(6)-level(7)));
        }
        public forestry.api.core.EnumHumidity getHumidity(){return forestry.api.core.EnumHumidity.getFromValue(getBiome().func_76727_i()+.25f*(level(4)-level(5)));}
        public void wearOutEquipment(int n){}
        public void onQueenDeath(){}
        public boolean onPollenRetrieved(IIndividual pollen){
            if(level(13)==0||!(pollen instanceof forestry.api.arboriculture.genetics.ITree))return false;
            forestry.api.arboriculture.genetics.ITreeRoot root=forestry.api.arboriculture.TreeManager.treeRootDefinition.maybe().orElse(null);
            return root!=null&&addProduct(root.createStack((forestry.api.arboriculture.genetics.ITree)pollen,forestry.api.arboriculture.genetics.EnumGermlingType.POLLEN),false);
        }
        public ItemStack getQueen(){return func_70301_a(0);}
        public ItemStack getDrone(){return func_70301_a(1);}
        public void setQueen(ItemStack s){func_70299_a(0,s);}
        public void setDrone(ItemStack s){func_70299_a(1,s);}
        public boolean addProduct(ItemStack s,boolean all){
            if(s.func_190926_b())return true;
            int free=0;
            for(int i=9;i<27;i++){
                ItemStack old=func_70301_a(i);
                if(old.func_190926_b())free+=s.func_77976_d();
                else if(old.func_77969_a(s)&&ItemStack.func_77970_a(old,s))free+=old.func_77976_d()-old.func_190916_E();
            }
            if(free<s.func_190916_E())return false;
            ItemStack left=s.func_77946_l();
            for(int pass=0;pass<2;pass++)for(int i=9;i<27&&!left.func_190926_b();i++){
                ItemStack old=func_70301_a(i);
                if(pass==1&&old.func_190926_b())func_70299_a(i,left.func_77979_a(left.func_77976_d()));
                else if(pass==0&&old.func_77969_a(left)&&ItemStack.func_77970_a(old,left)){
                    int n=Math.min(old.func_77976_d()-old.func_190916_E(),left.func_190916_E());old.func_190917_f(n);left.func_190918_g(n);
                }
            }
            unit.func_70296_d();return true;
        }
        @Override public boolean func_70300_a(PlayerEntity p){return unit.func_145831_w()!=null&&getWorldObj().func_175625_s(getCoordinates())==unit&&p.func_195048_a(getBeeFXCoordinates())<64;}
        @Override public boolean func_94041_b(int i,ItemStack s){
            if(i>=9||s.func_190926_b())return false;
            if(i>=2){
                if(!(s.func_77973_b() instanceof Upgrade))return false;
                int key=((Upgrade)s.func_77973_b()).key;
                for(int j=2;j<9;j++)if(j!=i&&func_70301_a(j).func_77973_b() instanceof Upgrade){
                    int other=((Upgrade)func_70301_a(j).func_77973_b()).key;
                    if(key==other||biomeCard(key)&&biomeCard(other))return false;
                }
                return true;
            }
            IBeeRoot root=BeeManager.beeRootDefinition.maybe().orElse(null);
            if(root==null)return false;
            Object t=root.getType(s).orElse(null);
            return i==0?s.func_190916_E()==1&&(t==EnumBeeType.QUEEN||t==EnumBeeType.PRINCESS):t==EnumBeeType.DRONE;
        }
        public int[] func_180463_a(Direction d){return d==Direction.DOWN?java.util.stream.IntStream.range(9,27).toArray():d==Direction.UP?new int[]{0,1}:new int[]{2,3,4,5,6,7,8};}
        public boolean func_180462_a(int i,ItemStack s,Direction d){return func_94041_b(i,s);}
        public boolean func_180461_b(int i,ItemStack s,Direction d){return i>=9;}
        @Override public void func_70296_d(){super.func_70296_d();if(unit!=null)unit.func_70296_d();}
        void save(CompoundNBT n){
            if(owner!=null&&owner.getId()!=null){n.func_186854_a("keeper",owner.getId());n.func_74778_a("keeperName",owner.getName());}
            for(int i=0;i<27;i++)if(!func_70301_a(i).func_190926_b())n.func_218657_a("slot"+i,func_70301_a(i).func_77955_b(new CompoundNBT()));
            n.func_218657_a("logic",logic==null?saved:logic.write(new CompoundNBT()));
        }
        void read(CompoundNBT n){
            if(n.func_186855_b("keeper"))owner=new com.mojang.authlib.GameProfile(n.func_186857_a("keeper"),n.func_74779_i("keeperName"));
            for(int i=0;i<27;i++)if(n.func_74764_b("slot"+i))func_70299_a(i,ItemStack.func_199557_a(n.func_74775_l("slot"+i)));
            logic=null;saved=n.func_74775_l("logic");
        }
        void tick(){
            if(!BeeManager.beeRootDefinition.maybe().isPresent())return;
            if(level(12)>0){
                for(int i=9;i<27;i++){
                    ItemStack stack=func_70301_a(i);
                    if(stack.func_190926_b())continue;
                    for(int dest=0;dest<=1;dest++)if(func_70301_a(dest).func_190926_b()&&func_94041_b(dest,stack)){
                        func_70299_a(dest,func_70298_a(i,1));break;
                    }
                }
            }
            int fe=energy();
            if(getQueen().func_190926_b()||!func_94041_b(0,getQueen())||unit.power.getEnergyStored()<fe)return;
            IBeekeepingLogic l=getBeekeepingLogic();
            if(l.canWork()){l.doWork();unit.power.spend(fe);unit.func_70296_d();}
        }
    }


    public Gendustry(){
        for(int i=0;i<MODULES.length;i++){final int k=i;ITEMS.register("upgrade_"+MODULES[i],()->new Upgrade(k));}
        for(String name:Arrays.asList("sampler","transposer","imprinter","replicator","mutatron","industrial_apiary","mutagen_producer","mutatron_adv","extractor","liquifier")){
            RegistryObject<Block> block=BLOCKS.register(name,()->new Machine(name));
            STATIONS.put(name,block);
            ITEMS.register(name,()->new BlockItem(block.get(),new Item.Properties().func_200916_a(ItemGroup.field_78040_i)){
                @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> l,ITooltipFlag f){
                    l.add(msg("use."+name));l.add(msg("power"));
                }
            });
        }
        for(String key:new String[]{"mutagen_tank","bee_receptacle","env_processor","climate_module","upgrade_frame"})part(key);
        GendustryMedia.FLUIDS.register(FMLJavaModLoadingContext.get().getModEventBus());
        for(int i=0;i<16;i++){
            String id=GendustryBeePlugin.IDS[i];part("honey_comb_"+id);part("honey_drop_"+id);
        }
        GendustryTools.init(FMLJavaModLoadingContext.get().getModEventBus());
        GendustryMenu.init(FMLJavaModLoadingContext.get().getModEventBus());
        BLOCKS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        TILES.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
    static ITextComponent msg(String key,Object... args){return new TranslationTextComponent("gendustry."+key,args);}
    static void tell(PlayerEntity p,String key,Object... args){p.func_146105_b(msg(key,args),true);}
    static final class Card extends Item {
        final boolean template;
        Card(boolean template){super(new Properties().func_200916_a(ItemGroup.field_78040_i).func_200917_a(template?1:64));this.template=template;}
        @Override public boolean func_77636_d(ItemStack s){return !entries(s).isEmpty();}
        @Override public void func_77624_a(ItemStack stack,World world,List<ITextComponent> info,ITooltipFlag flags){
            CompoundNBT card=entries(stack);
            if(card.isEmpty()){info.add(msg(template?"blank_template":"blank"));return;}
            try{
                genetics.api.root.IIndividualRoot<?> r=GendustryGenes.root(stack);
                if(r!=null)info.add(new StringTextComponent((r instanceof IBeeRoot?"蜜蜂":r instanceof forestry.api.arboriculture.genetics.ITreeRoot?"树木":"蝴蝶")+"  "+card.func_186856_d()+" / "+GendustryGenes.size(r)));
            }catch(RuntimeException bad){info.add(msg("invalid"));}
            info.add(msg("card",card.func_186856_d()));
            for(String key:card.func_150296_c()){
                if(info.size()>18)break;
                info.add(new StringTextComponent(key+"  "+card.func_74779_i(key)));
            }
        }
    }
    // 存储稳定的染色体名称及注册名，避免跨版本重新排列编号后错位。
    static CompoundNBT entries(ItemStack item){
        CompoundNBT t=item.func_179543_a("GendustryBee");
        return t==null?new CompoundNBT():GendustryGenes.normalize(item,t);
    }
    static final class Machine extends Block {
        final String name;
        @Override public void func_196243_a(BlockState s,World w,BlockPos pos,BlockState next,boolean moving){
            if(!w.field_72995_K&&next.func_177230_c()!=this){
                TileEntity te=w.func_175625_s(pos);
                if(te instanceof Unit){
                    Unit u=(Unit)te;
                    if(u.hive!=null)net.minecraft.inventory.InventoryHelper.func_180175_a(w,pos,u.hive);
                    if(u.work!=null)net.minecraft.inventory.InventoryHelper.func_180175_a(w,pos,u.work);
                    u.covers.drop();
                }
            }
            super.func_196243_a(s,w,pos,next,moving);
        }
        Machine(String id){super(AbstractBlock.Properties.func_200945_a(Material.field_151576_e).func_200948_a(2f,6f));name=id;}
        @Override public boolean hasTileEntity(BlockState state){return true;}
        @Override public TileEntity createTileEntity(BlockState state,IBlockReader world){return new Unit(name);}
        @Override public boolean func_149744_f(BlockState state){return true;}
        @Override public int func_180656_a(BlockState state,IBlockReader w,BlockPos pos,Direction dir){
            TileEntity te=w.func_175625_s(pos);
            return te instanceof Unit?((Unit)te).covers.signal(dir.func_176734_d()):0;
        }
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            if(!w.field_72995_K&&hand==Hand.MAIN_HAND&&!p.func_175149_v()&&w.func_175660_a(p,pos)){
                TileEntity tile=w.func_175625_s(pos);
                if(tile instanceof Unit)((Unit)tile).operate(p,name,hit.func_216354_b());
            }
            return ActionResultType.SUCCESS;
        }
    }
    static final class Power extends EnergyStorage {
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
        LazyOptional<net.minecraftforge.fluids.capability.IFluidHandler> fluid=LazyOptional.of(()->this.work.media);
        final Map<Direction,LazyOptional<net.minecraftforge.items.IItemHandler>> handles=new HashMap<>();
        Apiary hive;
        Apiary apiary(){if(hive==null)hive=new Apiary(this);return hive;}
        GendustryWork work;
        String type="";
        int previous;
        // 沿用原 RSMode 顺序。0 始终，1 通电，2 断电，3 停止。
        int redstoneMode;
        boolean redstoneBlocked(){
            boolean powered=func_145831_w().func_175640_z(func_174877_v());
            if(work!=null)return powered;
            return redstoneMode==3||redstoneMode==1&&!powered||redstoneMode==2&&powered;
        }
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
            if(work==null)nbt.func_74774_a("rsmode",(byte)redstoneMode);
            if(hive!=null&&work==null){CompoundNBT v=new CompoundNBT();hive.save(v);nbt.func_218657_a("apiary",v);}
            if(work!=null){CompoundNBT v=new CompoundNBT();work.save(v);nbt.func_218657_a("production",v);}
            covers.save(nbt);nbt.func_74768_a("FE",power.getEnergyStored());return nbt;
        }
        @Override public void func_230337_a_(BlockState state,CompoundNBT nbt){
            super.func_230337_a_(state,nbt);
            if(state.func_177230_c() instanceof Machine)configure(((Machine)state.func_177230_c()).name);
            if(work==null){
                // 已有本地版的旧机台总会保存 FE，升级后保留其原先通电停机的行为。
                redstoneMode=nbt.func_74764_b("rsmode")?nbt.func_74771_c("rsmode"):
                    (nbt.func_74764_b("FE")||nbt.func_74764_b("apiary")?2:0);
                if(redstoneMode<0||redstoneMode>3)redstoneMode=3;
            }
            if(work==null&&nbt.func_74764_b("apiary")){apiary().func_174888_l();apiary().read(nbt.func_74775_l("apiary"));}
            if(work!=null&&nbt.func_74764_b("production"))work.load(nbt.func_74775_l("production"));
            covers.read(nbt);power.restore(nbt.func_74762_e("FE"));
        }
        @Override public void func_73660_a(){
            World w=field_145850_b;
            if(w==null||w.field_72995_K)return;
            if(type.isEmpty()&&func_195044_w().func_177230_c() instanceof Machine)configure(((Machine)func_195044_w().func_177230_c()).name);
            if(previous!=power.getEnergyStored()){previous=power.getEnergyStored();func_70296_d();}
            boolean stop=redstoneBlocked();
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
