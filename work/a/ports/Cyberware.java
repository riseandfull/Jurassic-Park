package jurassic.local;

import java.util.*;
import flaxbeard.cyberware.api.*;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.monster.*;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.loot.*;
import net.minecraft.loot.conditions.RandomChance;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.potion.*;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.*;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;
import static jurassic.local.CyberwareAnatomy.*;

@Mod("cyberware")
public final class Cyberware {
    static final String ID="cyberware";
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,ID);
    static final DeferredRegister<TileEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.TILE_ENTITIES,ID);
    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITIES,ID);
    static final RegistryObject<Block> ROBOT=station("surgery"), CHAMBER=station("surgery_chamber"),CHARGER=station("charger");
    static final RegistryObject<TileEntityType<Charger>> STORAGE=TILES.register("charger",()->TileEntityType.Builder.func_223042_a(Charger::new,CHARGER.get()).func_206865_a(null));
    static final RegistryObject<EntityType<CyberZombie>> ZOMBIE=TYPES.register("cyberzombie",()->EntityType.Builder.<CyberZombie>func_220322_a(CyberZombie::new,EntityClassification.MONSTER)
        .func_220321_a(.6F,1.95F).func_233606_a_(8).func_206830_a("cyberware:cyberzombie"));
    static final RegistryObject<Item> DRUG=ITEMS.register("neuropozyne",()->new Consumable(false));
    static final RegistryObject<Item> CAPSULE=ITEMS.register("exp_capsule",()->new Consumable(true));
    static final Map<String,RegistryObject<Implant>> PARTS=new LinkedHashMap<>();
    static final List<RegistryObject<Implant>> DROPS=new ArrayList<>();
    static RegistryObject<Block> station(String id){
        RegistryObject<Block> obj=BLOCKS.register(id,()->id.equals("surgery_chamber")?new CyberwareChamber():new Station(id));
        ITEMS.register(id,()->new BlockItem(obj.get(),new Item.Properties().func_200916_a(ItemGroup.field_78040_i)){
            @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> l,ITooltipFlag f){l.add(new TranslationTextComponent("cyberware.tip."+id));}
        });
        return obj;
    }
    public Cyberware(){
        // 分类、精华消耗和掉落权重取自原包使用的 0.1.12 分支。
        String specs="cybereyes:10:25 night_vision:2:25 underwater_vision:2:25 hud:1:100 targeting:1:25 zoom:1:25 "+
            "cortical_stack:3:10 ender_jammer:10:25 transmitter:2:25 contextualizer:2:50 matrix:10:25 "+
            "cyberheart:5:50 dense_battery:15:10 creative_battery:0:0 defibrillator:10:50 platelets:5:25 medkit:15:25 coupler:10:100 "+
            "oxygen:15:25 hyperoxygenation:2:50 liver_filter:5:25 metabolic:5:50 battery:10:100 adrenaline:5:25 "+
            "solar_skin:15:100 spikes:12:25 synth_skin:0:25 reflexes:5:25 muscles:15:10 bone_lacing:3:25 bone_flex:5:25 "+
            "craft_hands:2:10 claws:2:10 mining:1:10 jump:3:25 spurs:1:25 left_arm:25:4 right_arm:25:4 left_leg:25:4 right_leg:25:4";
        for(String spec:specs.split(" ")){
            String[] p=spec.split(":");int cost=Integer.parseInt(p[1]),weight=Integer.parseInt(p[2]);
            RegistryObject<Implant> obj=ITEMS.register(p[0],()->p[0].equals("dense_battery")||p[0].equals("creative_battery")?new Battery(p[0],cost):new Implant(p[0],cost));PARTS.put(p[0],obj);
            for(int j=0;j<weight;j++)DROPS.add(obj);
        }
        IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        CyberwareAnatomy.init();CyberwareRules.register();CyberwareBridge.init(bus);CyberwareClinic.init(bus);
        BLOCKS.register(bus);ITEMS.register(bus);TILES.register(bus);TYPES.register(bus);
        CyberwareLife.init();network();bus.addListener(this::attributes);MinecraftForge.EVENT_BUS.register(this);
    }
    void attributes(EntityAttributeCreationEvent event){event.put(ZOMBIE.get(),ZombieEntity.func_234342_eQ_().func_233813_a_());}
    public static final class CyberZombie extends ZombieEntity {
        public CyberZombie(EntityType<? extends CyberZombie> t,World w){super(t,w);}
    }
    @Mod.EventBusSubscriber(modid="cyberware",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Client {
        @SubscribeEvent public static void setup(FMLClientSetupEvent e){
            e.enqueueWork(()->{CyberwareDisplay.setup();net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(Keys.CRAFT);net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(Keys.ZOOM);});
            RenderingRegistry.registerEntityRenderingHandler(ZOMBIE.get(),manager->new ZombieRenderer(manager){
                @Override public ResourceLocation func_110775_a(ZombieEntity monster){return new ResourceLocation("cyberware","textures/entity/cyberzombie.png");}
            });
        }
    }
    @SubscribeEvent public void spawn(EntityJoinWorldEvent event){
        Entity e=event.getEntity();
        if(e instanceof CyberZombie&&!e.field_70170_p.field_72995_K)CyberwareLife.equip((CyberZombie)e);
        if(!(event.getWorld() instanceof ServerWorld) || e.func_200600_R()!=EntityType.field_200725_aD || !(e instanceof ZombieEntity) || e.field_70173_aa>0 || e.func_145818_k_())return;
        ZombieEntity z=(ZombieEntity)e;
        if(z.getPersistentData().func_74767_n("CyberChecked"))return;
        z.getPersistentData().func_74757_a("CyberChecked",true);
        if(CyberwareRules.DISABLE.get()||!CyberwareRules.roll(CyberwareRules.SPAWN.get(),z.func_70681_au().nextFloat()) || z.func_184218_aH() || z.func_184207_aI())return;
        CyberZombie cy=new CyberZombie(ZOMBIE.get(),event.getWorld());
        cy.func_180432_n(z);
        cy.func_195064_c(new EffectInstance(Effects.field_76429_m,72000,0,false,false));
        if(((ServerWorld)event.getWorld()).func_217376_c(cy))event.setCanceled(true);
    }
    @SubscribeEvent public void drop(LivingDropsEvent e){
        LivingEntity z=e.getEntityLiving();
        if(z instanceof CyberZombie && CyberwareRules.roll(CyberwareRules.DROP.get(),z.func_70681_au().nextFloat())){
            ItemStack prize=CyberwareLife.loot((CyberZombie)z);
            e.getDrops().add(new ItemEntity(z.field_70170_p,z.func_226277_ct_(),z.func_226278_cu_(),z.func_226281_cx_(),prize));
        }
    }
    @SubscribeEvent public void loot(LootTableLoadEvent e){
        String key=e.getName().toString();
        if(!key.startsWith("minecraft:chests/"))return;
        String path=key.substring("minecraft:chests/".length());
        boolean nether=path.equals("nether_bridge");
        if(!nether && !Arrays.asList("simple_dungeon","abandoned_mineshaft","stronghold_library","stronghold_crossing","stronghold_corridor","desert_pyramid","jungle_temple").contains(path))return;
        e.getTable().addPool(LootPool.func_216096_a().name("cyberware_supplies").func_216046_a(ConstantRange.func_215835_a(1))
            .func_212840_b_(RandomChance.func_216004_a(nether?.30F:.15F)).func_216045_a(ItemLootEntry.func_216168_a(nether?ROBOT.get():DRUG.get())).func_216044_b());
    }
    static final net.minecraftforge.fml.network.simple.SimpleChannel CHANNEL=net.minecraftforge.fml.network.NetworkRegistry.newSimpleChannel(
        new ResourceLocation("cyberware","control"),()->"1","1"::equals,"1"::equals);
    static final class Action {
        final int mode;
        Action(int mode){this.mode=mode;}
    }
    static final class State {
        final int flags;
        State(int flags){this.flags=flags;}
    }
    static void uninstall(PlayerEntity p,CompoundNBT d,int index,String key){
        if(index<0||index>=d.func_74762_e("count")||!key.equals(d.func_74779_i("slot"+index))||!PARTS.containsKey(key))return;
        CyberwareAnatomy.remove(p,d,key,true);
    }
    static void network(){
        CyberwareLife.network();
        CHANNEL.registerMessage(0,Action.class,(msg,buf)->buf.writeInt(msg.mode),buf->new Action(buf.readInt()),(msg,source)->{
            net.minecraftforge.fml.network.NetworkEvent.Context ctx=source.get();
            ctx.enqueueWork(()->{
                ServerPlayerEntity p=ctx.getSender();
                if(p==null || p.func_175149_v() || !p.func_70089_S() || p.field_71070_bA!=p.field_71069_bz)return;
                CompoundNBT d=data(p,false);
                if(msg.mode==1 && use(d,"craft_hands",1)){
                    p.func_213829_a(new SimpleNamedContainerProvider((n,inv,player)->new WorkbenchContainer(n,inv),new TranslationTextComponent("item.cyberware.craft_hands")));
                }
            });
            ctx.setPacketHandled(true);
        },Optional.of(net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1,State.class,(msg,buf)->buf.writeInt(msg.flags),buf->new State(buf.readInt()),(msg,source)->{
            net.minecraftforge.fml.network.NetworkEvent.Context ctx=source.get();
            ctx.enqueueWork(()->Local.players=msg.flags);
            ctx.setPacketHandled(true);
        },Optional.of(net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_CLIENT));
    }
    static final class Local {static int players;}
    static void sync(PlayerEntity p,CompoundNBT d) {
        if(!(p instanceof ServerPlayerEntity))return;
        CyberwareLife.attributes(p,d);
        indicators(p,d);
        CyberwareLife.sync(p,d);
    }
    static void indicators(PlayerEntity p,CompoundNBT d){
        if(!(p instanceof ServerPlayerEntity))return;
        int flags=(has(d,"zoom") && power(d)>0?1:0) | (has(d,"craft_hands")?2:0) | (has(d,"left_arm")?4:0) | (miningHand(p,d)?8:0) | (has(d,"contextualizer")?16:0) | CyberwarePhysiology.signals(p,d);
        CHANNEL.send(net.minecraftforge.fml.network.PacketDistributor.PLAYER.with(()->(ServerPlayerEntity)p),new State(flags));
    }
    @Mod.EventBusSubscriber(modid="cyberware",value=Dist.CLIENT)
    public static final class Keys {
        static final net.minecraft.client.settings.KeyBinding CRAFT=new net.minecraft.client.settings.KeyBinding("key.cyberware.craft",331,"key.categories.cyberware");
        static final net.minecraft.client.settings.KeyBinding ZOOM=new net.minecraft.client.settings.KeyBinding("key.cyberware.zoom",327,"key.categories.cyberware");
        @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
            if(event.phase!=TickEvent.Phase.END)return;
            if(net.minecraft.client.Minecraft.func_71410_x().field_71439_g==null)Local.players=0;
            while(CRAFT.func_151468_f())if((Local.players&2)!=0)CHANNEL.sendToServer(new Action(1));
        }
        @SubscribeEvent public static void zoom(net.minecraftforge.client.event.EntityViewRenderEvent.FOVModifier event){
            if((Local.players&1)!=0 && ZOOM.func_151470_d())event.setFOV(event.getFOV()*.25);
        }
    }

    static class Implant extends Item implements ICyberware,ICyberware.ISidedLimb,ICyberwareTabItem {
        final String key;final int cost;
        Implant(String key,int cost){super(new Properties().func_200917_a(maximum(key)).func_200916_a(ItemGroup.field_78040_i));this.key=key;this.cost=cost;}
        public int getEssenceCost(ItemStack s){return cost;}
        public int getCapacity(ItemStack s){return capacityOf(key,s.func_190916_E());}
        public int getPowerConsumption(ItemStack s){return CyberwarePhysiology.consumption(key,s.func_190916_E());}
        public int getPowerProduction(ItemStack s){return CyberwarePhysiology.production(key);}
        public int installedStackSize(ItemStack s){return maximum(key);}
        public boolean isEssential(ItemStack s){return index(key)>=0;}
        public EnumSlot getSlot(ItemStack s){return EnumSlot.values()[section(key)];}
        public EnumCategory getCategory(ItemStack s){return EnumCategory.valueOf(getSlot(s).name());}
        public EnumSide getSide(ItemStack s){return key.startsWith("left_")?EnumSide.LEFT:EnumSide.RIGHT;}
        public ItemStack[][] required(ItemStack s){return CyberwareAnatomy.required(key);}
        public List<String> getInfo(ItemStack s){return Arrays.asList(new TranslationTextComponent("cyberware.effect."+key).getString());}
        public boolean isIncompatible(ItemStack s,ItemStack other){
            return other.func_77973_b() instanceof Implant?conflict(key,((Implant)other.func_77973_b()).key):
                other.func_77973_b() instanceof Native&&((Native)other.func_77973_b()).part==index(key);
        }
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> lines,ITooltipFlag f){
            lines.add(new TranslationTextComponent("cyberware.essence",cost));
            lines.add(new TranslationTextComponent("cyberware.effect."+key));
            if(eyeUpgrade(key))lines.add(new TranslationTextComponent("cyberware.eye"));
            if(key.equals("targeting"))lines.add(new StringTextComponent("另需辅助信息板"));
            if(section(key)==9)lines.add(new StringTextComponent("至少一条机械手臂，同类工具互斥"));
            if(key.equals("jump"))lines.add(new StringTextComponent("至少一条机械腿"));
            if(key.equals("oxygen"))lines.add(new StringTextComponent("储氧 "+(s.func_77942_o()&&s.func_77978_p().func_150297_b("air",99)?Math.max(0,Math.min(900,s.func_77978_p().func_74762_e("air"))):900)+" / 900"));
            if(getPowerProduction(s)>0)lines.add(new StringTextComponent("发电 "+getPowerProduction(s)+" / 秒"));
            if(maximum(key)>1)lines.add(new StringTextComponent("叠加上限 "+maximum(key)));
            if(this instanceof Battery)lines.add(new StringTextComponent("储能 "+((Battery)this).getStoredEnergy(s)+" / "+getCapacity(s)));
        }
    }
    static final class Consumable extends Item {
        final boolean capsule;
        Consumable(boolean xp){super(new Properties().func_200917_a(xp?1:16).func_200916_a(ItemGroup.field_78026_f));capsule=xp;}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand hand){
            ItemStack item=p.func_184586_b(hand);
            if(!w.field_72995_K){
                if(capsule){
                    int xp=item.func_196082_o().func_74762_e("xp");
                    if(xp<=0)return new ActionResult<>(ActionResultType.PASS,item);
                    p.func_195068_e(xp);
                }else data(p,true).func_74772_a("immune",w.func_82737_E()+6000);
                if(!p.func_184812_l_())item.func_190918_g(1);
            }
            return new ActionResult<>(ActionResultType.SUCCESS,item);
        }
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> lines,ITooltipFlag f){
            if(capsule && s.func_77942_o())lines.add(new StringTextComponent(s.func_77978_p().func_74762_e("xp")+" XP"));
            if(!capsule)lines.add(new TranslationTextComponent("cyberware.drug"));
        }
    }
    static CompoundNBT data(PlayerEntity p,boolean create){
        CompoundNBT saved=p.getPersistentData(),persist=saved.func_74775_l(PlayerEntity.PERSISTED_NBT_TAG);
        if(!persist.func_74764_b("cyberware")){
            if(!create)return null;
            CompoundNBT d=CyberwareRules.initial();
            persist.func_218657_a("cyberware",d);saved.func_218657_a(PlayerEntity.PERSISTED_NBT_TAG,persist);
        }
        return persist.func_74775_l("cyberware");
    }
    static boolean has(CompoundNBT d,String key){return d!=null && d.func_74767_n("part_"+key);}
    static int essence(CompoundNBT d){
        int sum=(d.func_74764_b("displayLimit")?d.func_74762_e("displayLimit"):CyberwareRules.MAX.get())+d.func_74762_e("adjust")-d.func_74762_e("addonCost");for(String key:PARTS.keySet())if(has(d,key))sum-=PARTS.get(key).get().cost;
        return sum;
    }
    static int capacity(CompoundNBT d){if(d==null)return 0;
        int n=200+d.func_74762_e("addonPower");
        for(String k:new String[]{"battery","dense_battery","defibrillator","metabolic","creative_battery"})if(has(d,k))n+=capacityOf(k,rank(d,k));
        return Math.min(1000000,Math.max(200,n));}
    static int power(CompoundNBT d){return d==null?0:has(d,"creative_battery")?capacity(d):Math.min(capacity(d),d.func_74762_e("power"));}
    static void change(CompoundNBT d,int amount){d.func_74768_a("power",Math.max(0,Math.min(capacity(d),power(d)+amount)));}
    static boolean use(CompoundNBT d,String key,int cost){
        if(!has(d,key)||power(d)<cost)return false;
        change(d,-cost);return true;
    }
    static boolean eyeUpgrade(String key){return Arrays.asList("night_vision","underwater_vision","hud","targeting","zoom").contains(key);}
    static void show(PlayerEntity p,CompoundNBT d){
        p.func_146105_b(new TranslationTextComponent("cyberware.readout",essence(d),power(d),capacity(d),d.func_74762_e("count")),true);
    }
    static class Station extends Block {
        final String kind;
        Station(String kind){super(AbstractBlock.Properties.func_200945_a(Material.field_151573_f).func_200948_a(4F,10F).func_226896_b_());this.kind=kind;}
        @Override public boolean hasTileEntity(BlockState state){return "charger".equals(kind);}
        @Override public TileEntity createTileEntity(BlockState state,IBlockReader w){return hasTileEntity(state)?new Charger():null;}
        @Override public ActionResultType func_225533_a_(BlockState state,World w,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            if(p.func_184586_b(hand).func_77973_b() instanceof BlockItem)return ActionResultType.PASS;
            if(!w.field_72995_K&&!w.func_175660_a(p,pos))return ActionResultType.FAIL;
            if(w.field_72995_K || p.func_175149_v())return ActionResultType.SUCCESS;
            CompoundNBT d=data(p,true);
            ItemStack held=p.func_184586_b(hand);
            if("charger".equals(kind)){
                TileEntity te=w.func_175625_s(pos);
                if(te instanceof Charger){
                    Charger c=(Charger)te;
                    if(held.func_77973_b()==Items.field_151137_ax && c.power.getEnergyStored()<=9800){
                        c.power.receiveEnergy(200,false);if(!p.func_184812_l_())held.func_190918_g(1);
                    }
                    if(held.func_77973_b() instanceof Battery){
                        Battery cap=(Battery)held.func_77973_b();
                        int remaining=cap.getCapacity(held)-cap.getStoredEnergy(held);
                        cap.add(held,null,CyberwareRules.recharge(c,remaining),false);
                    }else change(d,CyberwareRules.recharge(c,capacity(d)-power(d)));c.func_70296_d();
                }
                sync(p,d);show(p,d);return ActionResultType.SUCCESS;
            }
            BlockPos room=CyberwareChamber.pair(w,pos);
            boolean paired=room!=null&&w.func_175660_a(p,room);
            if(!paired){p.func_146105_b(new TranslationTextComponent("cyberware.pair"),true);return ActionResultType.SUCCESS;}
            int n=d.func_74762_e("count");
            if(held.func_77973_b() instanceof Implant||held.func_77973_b() instanceof Native){
                if(!CyberwareAnatomy.install(p,d,held))return ActionResultType.FAIL;
            }else if(p.func_225608_bj_()&&held.func_190926_b()&&n>0){
                String key=d.func_74779_i("slot"+(n-1));uninstall(p,d,n-1,key);
            }else if(held.func_190926_b()&&p instanceof ServerPlayerEntity){
                CyberwareClinic.open((ServerPlayerEntity)p,pos);return ActionResultType.SUCCESS;
            }
            sync(p,d);show(p,d);return ActionResultType.SUCCESS;
        }
    }
    public static final class Charger extends TileEntity implements ITickableTileEntity {
        final EnergyStorage power=new EnergyStorage(10000){
            @Override public int receiveEnergy(int amount,boolean sim){
                int got=super.receiveEnergy(amount,sim);if(got>0&&!sim)func_70296_d();return got;
            }
            @Override public int extractEnergy(int amount,boolean sim){
                int got=super.extractEnergy(amount,sim);if(got>0&&!sim)func_70296_d();return got;
            }
        };
        final LazyOptional<IEnergyStorage> cap=LazyOptional.of(()->power);
        public Charger(){super(STORAGE.get());}
        // 原包每个能量单位给站在充电台上的每个角色补充 20 点。未满一个单位时只补差额。
        @Override public void func_73660_a(){
            if(!(field_145850_b instanceof ServerWorld)||power.getEnergyStored()<CyberwareRules.FE.get())return;
            ServerWorld w=(ServerWorld)field_145850_b;
            AxisAlignedBB zone=new AxisAlignedBB(field_174879_c).func_72321_a(0,1.5,0);
            for(LivingEntity e:w.func_217357_a(LivingEntity.class,zone)){
                if(!e.func_70089_S()||e.func_175149_v())continue;
                ICyberwareUserData user=CyberwareAPI.getCapability(e);
                if(user==null||user.getStoredPower()>=user.getCapacity())continue;
                int n=CyberwareRules.recharge(this,Math.min(20,user.getCapacity()-user.getStoredPower()));
                if(n<=0)continue;
                user.addPower(n,ItemStack.field_190927_a);
                if(e.field_70173_aa%5==0)w.func_195598_a(net.minecraft.particles.ParticleTypes.field_197601_L,
                    field_174879_c.func_177958_n()+.5,field_174879_c.func_177956_o()+1,field_174879_c.func_177952_p()+.5,5,.17,.04,.17,.03);
                if(e instanceof ServerPlayerEntity&&(e.field_70173_aa%10==0||user.isAtCapacity(null)))sync((PlayerEntity)e,data((PlayerEntity)e,true));
            }
        }
        @Override public <T> LazyOptional<T> getCapability(Capability<T> type,Direction dir){
            return type==CapabilityEnergy.ENERGY?cap.cast():super.getCapability(type,dir);
        }
        @Override public CompoundNBT func_189515_b(CompoundNBT tag){
            super.func_189515_b(tag);tag.func_74768_a("energy",power.getEnergyStored());return tag;
        }
        @Override public void func_230337_a_(BlockState state,CompoundNBT tag){
            super.func_230337_a_(state,tag);power.extractEnergy(10000,false);power.receiveEnergy(tag.func_74762_e("energy"),false);
        }
        @Override public void func_145843_s(){super.func_145843_s();cap.invalidate();}
    }
    static void boost(LivingEntity p,Effect effect,int duration,int amplifier){
        EffectInstance cur=p.func_70660_b(effect);
        if(cur==null || cur.func_76459_b()<duration-10 && cur.func_76458_c()<=amplifier)
            p.func_195064_c(new EffectInstance(effect,duration,amplifier,false,false,false));
    }
    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent e){
        PlayerEntity p=e.player;
        if(e.phase!=TickEvent.Phase.END||!p.func_70089_S()||p.func_175149_v())return;
        if(p.field_70170_p.field_72995_K){
            if(p.func_175144_cb()&&p.func_70051_ag()&&p.func_233570_aj_()&&!p.func_70090_H()){
                int n=(Local.players>>>5)&3;
                if(n>0)p.func_213309_a(.075f,new net.minecraft.util.math.vector.Vector3d(0,0,.2*n));
            }
            return;
        }
        CompoundNBT d=data(p,false);if(d==null)return;
        boolean second=p.field_70173_aa%20==0;
        if(second){CyberwarePhysiology.generate(p,d);CyberwareLife.essentials(p,d);}
        if(!p.func_70089_S())return;
        if(d.func_74762_e("count")>0)CyberwarePhysiology.tick(p,d);
        if(!second)return;
        if(d.func_74762_e("count")==0&&lost(d)==0)return;
        World w=p.field_70170_p;int tick=p.field_70173_aa;
        if(tick%60==0 || tick==20)sync(p,d);else indicators(p,d);
        if(essence(d)<CyberwareRules.LOW.get() && tick%100==0 && d.func_74763_f("immune")<=w.func_82737_E())p.func_70097_a(DamageSource.field_76376_m,2);
        if(has(d,"hud") && tick%100==0)show(p,d);
        if(use(d,"night_vision",1))boost(p,Effects.field_76439_r,260,0);
        if(p.func_70090_H()){
            if(use(d,"underwater_vision",1)){boost(p,Effects.field_76439_r,260,0);boost(p,Effects.field_206827_D,50,0);}
        }
        if(use(d,"reflexes",1))boost(p,Effects.field_76424_c,60,rank(d,"reflexes")-1);
        if(use(d,"muscles",2))boost(p,Effects.field_76420_g,60,0);
        if(has(d,"targeting") && tick%40==0 && power(d)>0){
            for(MobEntity mob:w.func_217357_a(MobEntity.class,p.func_174813_aQ().func_186662_g(12))){
                if(mob instanceof IMob && p.func_70685_l(mob))boost(mob,Effects.field_188423_x,60,0);
            }
            change(d,-1);
        }
        if(has(d,"left_leg") || has(d,"right_leg"))boost(p,Effects.field_76424_c,60,has(d,"left_leg") && has(d,"right_leg")?1:0);
        if(has(d,"cybereyes") && tick%100==40 && !has(d,"synth_skin"))p.func_146105_b(new TranslationTextComponent("cyberware.power",power(d),capacity(d)),true);
    }
    @SubscribeEvent public void hurt(LivingHurtEvent e){
        if(e.getEntityLiving().field_70170_p.field_72995_K)return;
        Entity from=e.getSource().func_76346_g();
        if(e.getEntityLiving() instanceof PlayerEntity){
            PlayerEntity p=(PlayerEntity)e.getEntityLiving();CompoundNBT d=data(p,false);
            if(has(d,"bone_flex")&&e.getSource()==DamageSource.field_76379_h)e.setAmount(e.getAmount()*.3333F);
            if(d!=null&&!present(d,5)&&!e.getSource().func_76363_c())e.setAmount(e.getAmount()*1.5f);
            if(from instanceof LivingEntity && from!=p){
                if(has(d,"matrix")&&p.func_70681_au().nextFloat()<.20F&&use(d,"matrix",6)){e.setCanceled(true);return;}
                if(has(d,"spikes") && !e.getSource().func_76352_a())from.func_70097_a(DamageSource.field_76376_m,2F);
            }
        }
        if(from instanceof PlayerEntity && !e.getSource().func_76352_a()){
            PlayerEntity p=(PlayerEntity)from;CompoundNBT d=data(p,false);
            if(p.func_184614_ca().func_190926_b() && use(d,"claws",1))e.setAmount(e.getAmount()+5);
            if(has(d,"right_arm"))e.setAmount(e.getAmount()+2);
        }
    }
    static boolean miningHand(PlayerEntity p,CompoundNBT d){
        return has(d,"mining")&&has(d,p.func_184591_cq()==HandSide.RIGHT?"right_arm":"left_arm");
    }
    static boolean miningActive(PlayerEntity p,CompoundNBT d){
        return p.func_184614_ca().func_190926_b()&&(miningHand(p,d)||p.field_70170_p.field_72995_K&&(Local.players&8)!=0);
    }
    @SubscribeEvent public void harvest(PlayerEvent.HarvestCheck e){
        PlayerEntity p=e.getPlayer();
        if(miningActive(p,data(p,false))&&new ItemStack(Items.field_151050_s).func_150998_b(e.getTargetBlock()))e.setCanHarvest(true);
    }
    @SubscribeEvent public void mine(PlayerEvent.BreakSpeed e){
        PlayerEntity p=e.getPlayer();CompoundNBT d=data(p,false);
        if(miningActive(p,d))e.setNewSpeed(e.getNewSpeed()*new ItemStack(Items.field_151050_s).func_150997_a(e.getState()));
        if(has(d,"left_arm") || p.field_70170_p.field_72995_K && (Local.players&4)!=0)e.setNewSpeed(e.getNewSpeed()*1.5F);
        if((has(d,"contextualizer") || p.field_70170_p.field_72995_K && (Local.players&16)!=0) && !p.func_184614_ca().func_190926_b())e.setNewSpeed(e.getNewSpeed()*1.3F);
    }
    @SubscribeEvent public void jam(EnderTeleportEvent e){
        LivingEntity t=e.getEntityLiving();
        for(PlayerEntity p:t.field_70170_p.func_217357_a(PlayerEntity.class,t.func_174813_aQ().func_186662_g(25)))
            if(has(data(p,false),"ender_jammer") && p.func_70068_e(t)<=625){e.setCanceled(true);return;}
    }
    @SubscribeEvent public void save(LivingDeathEvent e){
        if(!(e.getEntityLiving() instanceof PlayerEntity) || e.getSource()==DamageSource.field_76380_i)return;
        PlayerEntity p=(PlayerEntity)e.getEntityLiving();CompoundNBT d=data(p,false);
        if(CyberwarePhysiology.revive(p,d))e.setCanceled(true);
    }
    @SubscribeEvent public void xp(LivingExperienceDropEvent e){
        if(!(e.getEntityLiving() instanceof PlayerEntity))return;
        PlayerEntity p=(PlayerEntity)e.getEntityLiving();CompoundNBT d=data(p,false);
        if(has(d,"cortical_stack") || has(d,"transmitter"))e.setDroppedExperience(0);
    }
    @SubscribeEvent public void clone(PlayerEvent.Clone e){
        PlayerEntity p=e.getOriginal();CompoundNBT d=data(p,false);
        if(!e.isWasDeath() || p.field_70170_p.field_72995_K)return;
        CyberwareLife.revive(e.getPlayer(),d);
        if(p.field_70170_p.func_82736_K().func_223586_b(GameRules.field_223600_c))return;
        if(has(d,"cortical_stack")){
            int lv=p.field_71068_ca;double xp=lv<17 ? (double)lv*(lv+6) : lv<32 ? (2.5*lv-40.5)*lv+360 : (4.5*lv-162.5)*lv+2220;
            xp+=Math.round(p.field_71106_cc*p.func_71050_bK());
            if(xp>0){ItemStack stack=new ItemStack(CAPSULE.get());stack.func_196082_o().func_74768_a("xp",(int)xp);p.func_71019_a(stack,false);}
        }else if(has(d,"transmitter"))e.getPlayer().func_195068_e((int)(.9*Math.min(100,7*p.field_71068_ca)));
    }
}
