package local.jurassic;

import java.util.*;
import net.minecraft.network.datasync.*;
import java.util.function.Supplier;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.registry.WorldGenRegistries;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStage;
import net.minecraft.world.gen.feature.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.*;

@Mod(Jurassic.ID)
public final class Jurassic {
    public static final String ID="jurassicraft";
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,ID);
    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITIES,ID);
    static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,ID);
    static final Map<String,RegistryObject<Item>> items=new LinkedHashMap<>();
    static final Map<String,RegistryObject<Block>> blocks=new LinkedHashMap<>();
    static final Map<ConfiguredFeature<?,?>,java.util.function.BooleanSupplier> ores=new LinkedHashMap<>();
    static Item.Properties props(ItemGroup group){return new Item.Properties().func_200916_a(group);}
    static Item.Properties props(){return props(Catalog.ITEMS);}
    static Item item(String n){return items.get(n).get();}
    static void add(String n,Supplier<Item> i){items.put(n,ITEMS.register(n,i));}
    static void block(String n,Supplier<Block> b){
        RegistryObject<Block> obj=BLOCKS.register(n,b);
        blocks.put(n,obj);
        add(n,()->new BlockItem(obj.get(),props(Catalog.blockGroup(n))));
    }
    static final String[] MACHINES={"fossil_grinder","dna_extractor","dna_sequencer","dna_synthesizer","embryonic_machine","embryo_calcification_machine","incubator","dna_combinator_hybridizer","cleaning_station"};
    static final String[] STAGES={"_skull","_tissue","_dna","_genome","_sample","_embryo","_egg","_hatched_egg"};
    public Jurassic(){
        IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        for(String b:new String[]{"amber_ore","fossil_block_0","fossil_block_1","fossil_block_2","fossil_block_3","gypsum_stone","gypsum_bricks","gypsum_cobblestone","plant_fossil_block","ginkgo_planks","calamites_planks"}){
            if(b.equals("amber_ore"))block(b,Excavation::amber);
            else if(b.startsWith("fossil_block_"))block(b,()->Excavation.deposit(false));
            else if(b.equals("gypsum_stone"))block(b,Excavation::gypsum);
            else if(b.equals("plant_fossil_block"))block(b,Excavation::plant);
            else block(b,()->new Block(AbstractBlock.Properties.func_200945_a(b.endsWith("planks")?Material.field_151575_d:Material.field_151576_e).func_200948_a(2.5F,5F)));
        }
        for(String n:new String[]{"amber","iron_rod","iron_blades","keyboard","computer_screen","basic_circuit","advanced_circuit","dna_analyzer","hard_drive","storage_disc","empty_test_tube","plant_fossil","petri_dish","amber_cane","amber_keychain"})add(n,()->new Item(props(Catalog.supply(n))));
        for(int i=0;i<MACHINES.length;i++){final int step=i;block(MACHINES[i],()->new Lab.Machine(step));}
        for(Kind k:Kind.values()){
            k.type=TYPES.register(k.id,()->EntityType.Builder.<Dino>func_220322_a((type,w)->new Dino(type,w,k),EntityClassification.CREATURE)
                .func_220321_a(k.w,k.h).func_233606_a_(12).func_206830_a(ID+":"+k.id));
            k.normal=sound(k.id+"_living"); k.hurt=sound(k.id+"_hurt"); k.death=sound(k.id+"_death");
            for(String s:STAGES)add(k.id+s,()->s.equals("_hatched_egg")?new Hatch(k):
                s.equals("_egg")?new Item(props(Catalog.DNA).func_200917_a(1)):new Item(props(s.equals("_skull")?Catalog.FOSSILS:Catalog.DNA)));
            add(k.id+"_meat",()->food(3,.3f));add(k.id+"_steak",()->food(8,.8f));
            add(k.id+"_spawn_egg",()->new Hatch(k,true));
        }
        Life.init();Behaviour.init();Prehistory.init(bus);Gallery.init(bus);Jeep.init();Figures.init();Genetics.init();Specimens.init();Feeding.init(bus); Decor.init(bus);Lab.init(bus);
        ITEMS.register(bus);BLOCKS.register(bus);TYPES.register(bus);SOUNDS.register(bus);
        bus.addListener(this::attributes);bus.addListener(this::setup);
        MinecraftForge.EVENT_BUS.addListener(this::biome);
        if(FMLEnvironment.dist==Dist.CLIENT)Client.init(bus);
    }
    static Item food(int n,float s){return new Item(props(Catalog.FOODS).func_221540_a(new Food.Builder().func_221456_a(n).func_221454_a(s).func_221451_a().func_221453_d()));}
    static RegistryObject<SoundEvent> sound(String id){return SOUNDS.register(id,()->new SoundEvent(new ResourceLocation(ID,id)));}
    // 数据取自 2.0.2 七种恐龙的属性定义。幼年碰撞体随成长变化。
    enum Kind {
        BRACHIOSAURUS(6.5f,7f,.9f,1.5f,2.5f,.3f,150,.32,15,false),
        DILOPHOSAURUS(1.25f,2f,.3f,.4f,.95f,.22f,30,.4,6,true),
        GALLIMIMUS(1.5f,2.25f,.3f,.55f,.85f,.2f,30,.4,5,false),
        PARASAUROLOPHUS(2.5f,3.5f,.5f,.8f,1.6f,.4f,55,.41,8,false),
        TRICERATOPS(2.5f,3f,.35f,.6f,1.35f,.325f,70,.35,10,false),
        TYRANNOSAURUS(4f,4f,.45f,.8f,2.4f,.35f,80,.42,20,true),
        VELOCIRAPTOR(1f,1.8f,.5f,.5f,1.3f,.3f,35,.4,8,true);
        final String id=name().toLowerCase(Locale.ROOT);
        final float w,h,bw,bh,scale,young;
        final double hp,speed,damage;
        final boolean carnivore;
        RegistryObject<EntityType<Dino>> type;
        RegistryObject<SoundEvent> normal,hurt,death;
        Kind(float w,float h,float bw,float bh,float s,float y,double hp,double speed,double a,boolean c){
            this.w=w;this.h=h;this.bw=bw;this.bh=bh;scale=s;young=y;this.hp=hp;this.speed=speed;damage=a;carnivore=c;
        }
        Item feed(){return carnivore?Items.field_151082_bd:Items.field_151015_O;}
    }
    void attributes(EntityAttributeCreationEvent event){
        for(Kind k:Kind.values())event.put(k.type.get(),MobEntity.func_233666_p_()
            .func_233815_a_(Attributes.field_233818_a_,k.hp).func_233815_a_(Attributes.field_233821_d_,k.speed)
            .func_233815_a_(Attributes.field_233823_f_,k.damage).func_233813_a_());
    }
    static void ore(String name,int height,int times,int size,java.util.function.BooleanSupplier enabled){
        ConfiguredFeature<?,?> f=Feature.field_202290_aj.func_225566_b_(new OreFeatureConfig(OreFeatureConfig.FillerBlockType.field_241882_a,blocks.get(name).get().func_176223_P(),size))
            .func_242733_d(height).func_242728_a().func_242731_b(times);
        ores.put(Registry.func_218322_a(WorldGenRegistries.field_243653_e,new ResourceLocation(ID,name),f),enabled);
    }
    void setup(FMLCommonSetupEvent e){
        e.enqueueWork(()->{
            Park.METABOLISM.toString();
            Prehistory.setup();
            ore("amber_ore",20,8,3,Behaviour.amberGeneration::get);
            ore("gypsum_stone",128,32,10,Behaviour.gypsumGeneration::get);
            // 植物化石由 Prehistory 在煤层形成后伴生，只替换旧模组指定的煤矿。
        });
    }
    void biome(BiomeLoadingEvent e){
        if(e.getCategory()==Biome.Category.NETHER||e.getCategory()==Biome.Category.THEEND)return;
        if(Behaviour.SPAWN.get()){
            String c=e.getCategory().name();
            int[] rate={5,10,25,15,10,5,10};
            for(Kind k:Kind.values()){
                boolean yes=k==Kind.DILOPHOSAURUS?c.equals("FOREST"):k==Kind.VELOCIRAPTOR?c.matches("JUNGLE|FOREST"):k==Kind.GALLIMIMUS?c.matches("PLAINS|SAVANNA|DESERT"):c.matches("PLAINS|FOREST");
                if(yes)e.getSpawns().getSpawner(EntityClassification.CREATURE).add(new net.minecraft.world.biome.MobSpawnInfo.Spawners(k.type.get(),rate[k.ordinal()],1,Math.min(4,Life.HERD[k.ordinal()])));
            }
        }
        if(Prehistory.sites!=null)e.getGeneration().getFeatures(GenerationStage.Decoration.VEGETAL_DECORATION).add(()->Prehistory.sites);
        ores.forEach((f,enabled)->{
            if(enabled.getAsBoolean())e.getGeneration().getFeatures(GenerationStage.Decoration.UNDERGROUND_ORES).add(()->f);
        });
    }
    public static final class Dino extends AnimalEntity {
        final Kind k;
        // 饥饿时优先接受手喂。饱食时交回原版动物交互，允许繁育与幼体成长。
        @Override public ActionResultType func_230254_b_(PlayerEntity player,Hand hand){
            ItemStack s=player.func_184586_b(hand);
            if(life.dead())return ActionResultType.PASS;
            if(hand==Hand.MAIN_HAND&&(s.func_190926_b()||player.func_225608_bj_()))return life.interact(player,hand);
            int amount=Feeding.value(s,k.carnivore);
            if(amount>0&&!field_70170_p.field_72995_K&&appetite.hungry()){
                // 2.0.2 的手喂只面向主人。未认主的恐龙仍可由饲喂器或落地物供食。
                if(!life.owner(player)){
                    player.func_146105_b(new net.minecraft.util.text.StringTextComponent("仅限主人手喂，可用饲喂器或将食物放在地上"),true);
                    return ActionResultType.CONSUME;
                }
                appetite.eat(amount);Botany.effect(this,Specimens.id(s.func_77973_b()));
                if(!player.field_71075_bZ.field_75098_d)s.func_190918_g(1);
                player.func_146105_b(new net.minecraft.util.text.StringTextComponent(func_145748_c_().getString()+appetite.status()),true);
                return ActionResultType.CONSUME;
            }
            return super.func_230254_b_(player,hand);
        }

        // 在实体父类完成字段注册后再为子类分配同步编号。
    static final DataParameter<Integer> FLAGS=EntityDataManager.func_187226_a(Dino.class,DataSerializers.field_187192_b),
            GROWN=EntityDataManager.func_187226_a(Dino.class,DataSerializers.field_187192_b),
            ACTION=EntityDataManager.func_187226_a(Dino.class,DataSerializers.field_187192_b),
            START=EntityDataManager.func_187226_a(Dino.class,DataSerializers.field_187192_b),
            VITAL=EntityDataManager.func_187226_a(Dino.class,DataSerializers.field_187192_b);
        static final DataParameter<String> SEQUENCE=EntityDataManager.func_187226_a(Dino.class,DataSerializers.field_187194_d);
        final Life life;
        String genes;int boost;
        @Override protected void func_70088_a(){super.func_70088_a();Life.define(field_70180_af);}
        @Override public void func_184206_a(net.minecraft.network.datasync.DataParameter<?> key){
            super.func_184206_a(key);
            if(life!=null&&field_70170_p.field_72995_K&&(key==Dino.GROWN||key==Dino.FLAGS))func_213323_x_();
        }
        @Override public ItemStack getPickedResult(net.minecraft.util.math.RayTraceResult target){
            return new ItemStack(item(k.id+"_spawn_egg"));
        }
        @Override public boolean func_70104_M(){
            return super.func_70104_M()&&(life==null||!life.dead()&&!life.has(Life.SLEEP));
        }
        @Override public void func_82167_n(Entity other){
            super.func_82167_n(other);
            if(field_70170_p.field_72995_K||life==null||!life.has(Life.SLEEP)||field_70145_X||other.field_70145_X||func_184223_x(other))return;
            // 1.16 共用一个 Dino 类，以物种而不是运行时类名区分同类。
            if(!(other instanceof Dino)||((Dino)other).k!=k)life.wake();
        }
        @Override public boolean func_225503_b_(float distance,float factor){
            if(k==Kind.VELOCIRAPTOR&&life!=null&&(life.get(ACTION)==Life.LEAP||life.get(ACTION)==Life.LAND)&&life.attackDelay>0)return false;
            return super.func_225503_b_(distance,factor);
        }
        @Override public boolean func_70097_a(DamageSource src,float n){
            if(life!=null&&life.dead())return life.harvest(src);
            boolean result=super.func_70097_a(src,n);
            if(result&&life!=null&&!life.dead())life.injury(src);
            return result;
        }
        @Override public boolean func_70652_k(Entity e){
            if(life.locked()||life.friendly(e))return false;
            life.action(Life.ATTACK);func_184609_a(Hand.MAIN_HAND);
            return super.func_70652_k(e);
        }
        @Override public boolean func_184652_a(PlayerEntity p){return life!=null&&!life.dead()&&func_213311_cf()<1.5f&&super.func_184652_a(p);}
        @Override public boolean func_70631_g_(){return life==null?super.func_70631_g_():life.stage()<3;}
        @Override public void func_70624_b(LivingEntity target){
            if(target!=null&&life!=null&&(life.locked()||life.avoid>0||life.friendly(target)))target=null;
            super.func_70624_b(target);
        }
        final Feeding.Appetite appetite;
        @Override public void func_70071_h_(){int before=func_70874_b();super.func_70071_h_();life.tick(before);}
        @Override public void func_213281_b(net.minecraft.nbt.CompoundNBT n){super.func_213281_b(n);appetite.write(n);life.save(n);n.func_74778_a("Genetics",genes);n.func_74768_a("GrowthSpeedOffset",boost);}
        @Override public void func_70037_a(net.minecraft.nbt.CompoundNBT n){super.func_70037_a(n);appetite.read(n);life.load(n);genes=Park.read(n,field_70146_Z);boost=Math.max(0,n.func_74762_e("GrowthSpeedOffset"));}
        Dino(EntityType<? extends AnimalEntity> t,World w,Kind k){
            super(t,w); this.k=k;life=new Life(this);genes=Park.random(field_70146_Z); field_70714_bg.func_75776_a(2,new Park.Drink(this)); appetite=new Feeding.Appetite(this); field_70714_bg.func_75776_a(3,appetite);
            // 构造期间原版已调用注册目标的回调，依赖物种的目标在这里设置。
            field_70714_bg.func_75776_a(0,new SwimGoal(this));
            field_70714_bg.func_75776_a(0,new Behaviour.Direct(this));
            field_70714_bg.func_75776_a(1,new MeleeAttackGoal(this,1.1,true));
            field_70714_bg.func_75776_a(2,new BreedGoal(this,1));
            field_70714_bg.func_75776_a(3,new Behaviour.Follow(this,true));
            field_70714_bg.func_75776_a(4,new Behaviour.Forage(this));
            field_70714_bg.func_75776_a(4,new Behaviour.Follow(this,false));
            field_70714_bg.func_75776_a(1,new Behaviour.Lure(this));
            field_70714_bg.func_75776_a(4,new FollowParentGoal(this,1.1));
            field_70714_bg.func_75776_a(5,new WaterAvoidingRandomWalkingGoal(this,.8));
            field_70714_bg.func_75776_a(6,new LookAtGoal(this,PlayerEntity.class,10));
            field_70714_bg.func_75776_a(7,new LookRandomlyGoal(this));
            field_70715_bh.func_75776_a(1,new HurtByTargetGoal(this));
        }
        @Override public EntitySize func_213305_a(Pose pose){
            if(k==null||life==null)return super.func_213305_a(pose);
            float a=life.fraction();
            return EntitySize.func_220314_b(k.bw+(k.w-k.bw)*a,(k.bh+(k.h-k.bh)*a)*(life.dead()||life.resting()?.55f:1f));
        }
        @Override public boolean func_70878_b(AnimalEntity other){
            return other instanceof Dino&&other.func_200600_R()==func_200600_R()&&!life.dead()&&!((Dino)other).life.dead()
                &&(!Behaviour.MATE.get()||life.has(Life.MALE)!=((Dino)other).life.has(Life.MALE))&&super.func_70878_b(other);
        }
        @Override public boolean func_70877_b(ItemStack s){return s.func_77973_b()==k.feed();}
        @Override public Dino func_241840_a(ServerWorld w,AgeableEntity other){Dino young=k.type.get().func_200721_a(w);
            if(other instanceof Dino){String b=((Dino)other).genes;StringBuilder c=new StringBuilder();for(int i=0;i<10;i++)c.append((field_70146_Z.nextBoolean()?genes:b).charAt(i));young.genes=c.toString();}
            young.life.justBorn=true;
            if(life.owner!=null&&other instanceof Dino&&life.owner.equals(((Dino)other).life.owner))young.life.owner=life.owner;
            return young;}
        @Override protected SoundEvent func_184639_G(){return life!=null&&life.locked()?null:k.normal.get();}
        @Override protected SoundEvent func_184601_bQ(DamageSource s){return k.hurt.get();}
        @Override protected SoundEvent func_184615_bR(){return k.death.get();}
    }
    static final class Hatch extends Item {
        final Kind kind;final boolean adult;
        Hatch(Kind k){this(k,false);}
        Hatch(Kind k,boolean a){super(a?props(Catalog.ITEMS):props(Catalog.DNA).func_200917_a(1));kind=k;adult=a;}
        static int gender(ItemStack s){
            return s.func_77978_p()==null?0:Math.floorMod(s.func_77978_p().func_74762_e("GenderMode"),3);
        }
        static final String[] GENDER={"随机","雄性","雌性"};
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand hand){
            ItemStack stack=p.func_184586_b(hand);
            if(!adult)return ActionResult.func_226250_c_(stack);
            if(!w.field_72995_K){
                int mode=(gender(stack)+1)%3;
                stack.func_196082_o().func_74768_a("GenderMode",mode);
                p.func_146105_b(new net.minecraft.util.text.StringTextComponent("恐龙性别 · "+GENDER[mode]),true);
            }
            return ActionResult.func_226248_a_(stack);
        }
        @Override public ActionResultType func_111207_a(ItemStack s,PlayerEntity p,LivingEntity target,Hand hand){
            return adult?ActionResultType.SUCCESS:ActionResultType.PASS;
        }
        @Override public ActionResultType func_195939_a(ItemUseContext c){
            World w=c.func_195991_k();
            BlockPos at=c.func_195995_a(),p=at.func_177972_a(c.func_196000_l());
            PlayerEntity player=c.func_195999_j();
            ItemStack stack=c.func_195996_i();
            if(player!=null&&(!player.func_175151_a(p,c.func_196000_l(),stack)||!w.func_175660_a(player,at)))return ActionResultType.PASS;
            BlockState ground=w.func_180495_p(at);
            if(w.field_72995_K)return ActionResultType.SUCCESS;
            // 创造蛋和实验室孵化的幼体共用放生入口，只有前者能改刷怪笼。
            if(adult&&ground.func_177230_c() instanceof SpawnerBlock&&w.func_175625_s(at) instanceof net.minecraft.tileentity.MobSpawnerTileEntity){
                net.minecraft.tileentity.MobSpawnerTileEntity tile=(net.minecraft.tileentity.MobSpawnerTileEntity)w.func_175625_s(at);
                tile.func_145881_a().func_200876_a(kind.type.get());
                tile.func_70296_d();
                w.func_184138_a(at,ground,ground,3);
                if(player==null||!player.field_71075_bZ.field_75098_d)stack.func_190918_g(1);
                return ActionResultType.CONSUME;
            }
            Dino d=kind.type.get().func_200721_a(w);
            if(d==null)return ActionResultType.FAIL;
            d.life.spawn(stack,player,adult);
            d.genes=Park.read(stack.func_77978_p(),w.field_73012_v);
            if(stack.func_82837_s())d.func_200203_b(stack.func_200301_q());
            double dy=c.func_196000_l()==Direction.UP&&ground.func_177230_c() instanceof FenceBlock?.5:0.;
            float yaw=w.field_73012_v.nextFloat()*360f;
            d.func_70012_b(p.func_177958_n()+.5,p.func_177956_o()+dy,p.func_177952_p()+.5,yaw,0);
            d.func_70034_d(yaw);d.func_181013_g(yaw);
            if(!w.func_226669_j_(d)||!w.func_217376_c(d))return ActionResultType.FAIL;
            if(d.life.owner!=null)c.func_195999_j().func_146105_b(new net.minecraft.util.text.StringTextComponent(d.func_145748_c_().getString()+" 已认主，空手右键发布指令"),true);
            if(c.func_195999_j()==null||!c.func_195999_j().field_71075_bZ.field_75098_d)c.func_195996_i().func_190918_g(1);
            return ActionResultType.CONSUME;
        }
    }
}

