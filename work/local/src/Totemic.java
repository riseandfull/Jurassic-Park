package local.heritage;
import java.util.*;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.projectile.*;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.state.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.*;
import net.minecraft.entity.monster.*;
import net.minecraft.network.datasync.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.potion.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod("totemic")
public class Totemic {
    static final DeferredRegister<Item> I=DeferredRegister.create(ForgeRegistries.ITEMS,"totemic");
    static final DeferredRegister<Block> B=DeferredRegister.create(ForgeRegistries.BLOCKS,"totemic");
    static final DeferredRegister<SoundEvent> S=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,"totemic");
    static final List<RegistryObject<Block>> pieces=new ArrayList<>();
    static final List<RegistryObject<SoundEvent>> sounds=new ArrayList<>();
    static final String[] modes={"图腾基座","马","鱿鱼","烈焰人","豹猫","蝙蝠","蜘蛛","牛"};
    static final String[] names={"base","horse","squid","blaze","ocelot","bat","spider","cow","drum","chime"};
    static final String[] rhythm={"鼓","笛","摇铃","风铃","叮当舞装"};
    static final RegistryObject<Item> flute=I.register("flute",()->new Instrument(1));
    static final RegistryObject<Item> infused=I.register("flute_infused",()->new Instrument(1));
    static Item.Properties props(){return new Item.Properties().func_200916_a(ItemGroup.field_78040_i);}
    static void tip(PlayerEntity p,String s){if(p!=null)p.func_146105_b(new StringTextComponent(s),true);}

    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITIES,"totemic");
    static final RegistryObject<EntityType<Buffalo>> BUFF=TYPES.register("buffalo",()->EntityType.Builder.<Buffalo>func_220322_a(Buffalo::new,EntityClassification.CREATURE).func_220321_a(1.35f,1.95f).func_233606_a_(5).func_233608_b_(5).func_206830_a("totemic:buffalo"));
    static final RegistryObject<EntityType<Baykok>> BOSS=TYPES.register("baykok",()->EntityType.Builder.<Baykok>func_220322_a(Baykok::new,EntityClassification.MONSTER).func_220321_a(.75f,2.25f).func_233606_a_(5).func_233608_b_(3).func_206830_a("totemic:baykok"));
    static final RegistryObject<Item> BUFF_EGG=I.register("buffalo_spawn_egg",()->new net.minecraftforge.common.ForgeSpawnEggItem(BUFF,2759698,8937278,props()));
    static final RegistryObject<Item> BOSS_EGG=I.register("baykok_spawn_egg",()->new net.minecraftforge.common.ForgeSpawnEggItem(BOSS,0xE0E0E0,16308946,props()));
    static final RegistryObject<Item> HIDE=I.register("buffalo_hide",()->new Item(props())),TOOTH=I.register("buffalo_teeth",()->new Item(props())),MEAT=I.register("buffalo_meat",()->food(3,.35f)),STEAK=I.register("buffalo_cooked_meat",()->food(9,.9f)),BOW=I.register("baykok_bow",SpiritBow::new);
    static final RegistryObject<Block> TIPI=B.register("tipi",TotemicTipi::new);
    static final RegistryObject<EntityType<SpiritArrow>> ARROW=TYPES.register("invis_arrow",()->EntityType.Builder.<SpiritArrow>func_220322_a(SpiritArrow::new,EntityClassification.MISC).func_220321_a(.5f,.5f).func_233606_a_(8).func_233608_b_(20).func_206830_a("totemic:invis_arrow"));
    static Item food(int n,float s){return new Item(props().func_221540_a(new Food.Builder().func_221456_a(n).func_221454_a(s).func_221451_a().func_221453_d()));}
    public static class SpiritArrow extends ArrowEntity implements net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData {
        int shooter;
        SpiritArrow(EntityType<? extends SpiritArrow> type,World world){super(type,world);}
        SpiritArrow(World w,LivingEntity entity){
            this(ARROW.get(),w);
            func_212361_a(entity);shooter=entity.func_145782_y();
            func_70107_b(entity.func_226277_ct_(),entity.func_226280_cw_()-.1,entity.func_226281_cx_());
            if(entity instanceof PlayerEntity)field_70251_a=AbstractArrowEntity.PickupStatus.ALLOWED;
        }
        @Override public net.minecraft.network.IPacket<?> func_213297_N(){return net.minecraftforge.fml.network.NetworkHooks.getEntitySpawningPacket(this);}
        @Override public void writeSpawnData(net.minecraft.network.PacketBuffer b){Entity owner=func_234616_v_();b.writeInt(owner==null?shooter:owner.func_145782_y());}
        @Override public void readSpawnData(net.minecraft.network.PacketBuffer b){shooter=b.readInt();}
        @Override protected void func_184548_a(LivingEntity victim){
            super.func_184548_a(victim);
            if(func_234616_v_() instanceof Baykok)victim.func_195064_c(new EffectInstance(Effects.field_76421_d,20,1));
        }
    }
    static class SpiritBow extends BowItem {
        SpiritBow(){super(props().func_200915_b(576));}
        @Override public boolean func_77636_d(ItemStack stack){return true;}
        @Override public int func_77619_b(){return 5;}
        @Override public AbstractArrowEntity customArrow(AbstractArrowEntity a){
            Entity owner=a.func_234616_v_();
            if(a.getClass()==ArrowEntity.class&&owner instanceof PlayerEntity){
                PlayerEntity pl=(PlayerEntity)owner;ItemStack ammo=pl.func_213356_f(pl.func_184607_cu());
                if(ammo.func_190926_b()||ammo.func_77973_b()==Items.field_151032_g)a=new SpiritArrow(a.field_70170_p,pl);
            }
            a.func_70239_b(2.5);a.getPersistentData().func_74757_a("TotemicArrow",true);return a;
        }
    }
    static void attributes(net.minecraftforge.event.entity.EntityAttributeCreationEvent e){
        e.put(BUFF.get(),net.minecraft.entity.passive.CowEntity.func_234188_eI_().func_233815_a_(Attributes.field_233818_a_,15).func_233815_a_(Attributes.field_233821_d_,.15).func_233813_a_());
        e.put(BOSS.get(),net.minecraft.entity.monster.AbstractSkeletonEntity.func_234275_m_().func_233815_a_(Attributes.field_233818_a_,200).func_233815_a_(Attributes.field_233821_d_,.4).func_233815_a_(Attributes.field_233819_b_,40).func_233813_a_());
    }
    // 旧 EntitySpawn 对每头骷髅追加三级索敌。1.16 把原有变种拆成三个实体类型。
    // 按实例去重，不写入存档。实体重新反序列化时会重新获得 AI，跨维度复用同一对象时不重复添加。
    static final Set<AbstractSkeletonEntity> hunters=Collections.newSetFromMap(new WeakHashMap<>());
    static class HuntBuffalo extends NearestAttackableTargetGoal<Buffalo>{
        HuntBuffalo(AbstractSkeletonEntity mob){super(mob,Buffalo.class,true);}
    }
    static void onJoin(net.minecraftforge.event.entity.EntityJoinWorldEvent event){
        if(event.getWorld().field_72995_K||event.isCanceled())return;
        Entity e=event.getEntity();
        if(e.getClass()!=SkeletonEntity.class&&e.getClass()!=StrayEntity.class&&e.getClass()!=WitherSkeletonEntity.class)return;
        AbstractSkeletonEntity mob=(AbstractSkeletonEntity)e;
        if(hunters.add(mob))mob.field_70715_bh.func_75776_a(3,new HuntBuffalo(mob));
    }
    public static class Buffalo extends net.minecraft.entity.passive.CowEntity {
        private static final DataParameter<Integer> GROWTH=EntityDataManager.func_187226_a(Buffalo.class,DataSerializers.field_187192_b);
        @Override protected void func_70088_a(){super.func_70088_a();field_70180_af.func_187214_a(GROWTH,0);}
        public int getBuffaloAge(){return field_70180_af.func_187225_a(GROWTH);}
        public float getRelativeAge(){return getBuffaloAge()/12000.0f;}
        private void setBuffaloAge(int ticks){
            int age=MathHelper.func_76125_a(ticks,0,12000);
            field_70180_af.func_187227_b(GROWTH,age);
            func_110148_a(Attributes.field_233818_a_).func_111128_a(15+age/600.);
        }
        @Override protected float func_70599_aP(){return .4f;}
        @Override public float func_70647_i(){return super.func_70647_i()-.2f;}
        @Override protected int func_70693_a(PlayerEntity p){int bonus=3*getBuffaloAge()/12000;return 2+bonus+field_70146_Z.nextInt(3+bonus);}
        Buffalo(EntityType<? extends Buffalo> type,World w){super(type,w);}
        @Override public Buffalo func_241840_a(ServerWorld w,AgeableEntity other){return BUFF.get().func_200721_a(w);}
        @Override public boolean func_70878_b(net.minecraft.entity.passive.AnimalEntity mate){return mate instanceof Buffalo&&super.func_70878_b(mate);}
        @Override public void func_70071_h_(){
            super.func_70071_h_();
            if(!field_70170_p.field_72995_K&&field_70173_aa%5==0&&getBuffaloAge()<12000&&!func_70631_g_()){
                float fraction=func_110143_aJ()/func_110138_aP();
                setBuffaloAge(getBuffaloAge()+5);
                func_70606_j(func_110138_aP()*fraction);
            }
        }
        @Override public void func_213281_b(CompoundNBT n){super.func_213281_b(n);n.func_74768_a("buffaloAge",getBuffaloAge());}
        @Override public void func_70037_a(CompoundNBT n){super.func_70037_a(n);setBuffaloAge(n.func_74762_e("buffaloAge"));}
        @Override protected void func_213333_a(DamageSource src,int looting,boolean byPlayer){
            int bonus=3*getBuffaloAge()/12000;
            int hide=field_70146_Z.nextInt(2+bonus)+field_70146_Z.nextInt(1+looting);
            for(int i=0;i<hide;i++){func_199703_a(HIDE.get());if(field_70146_Z.nextInt(3)<2)func_199703_a(TOOTH.get());}
            int meat=field_70146_Z.nextInt(2+bonus)+(bonus>=2?1:0)+field_70146_Z.nextInt(2+2*looting);
            for(int i=0;i<meat;i++)func_199703_a(func_70027_ad()?STEAK.get():MEAT.get());
        }
    }
    public static class Baykok extends net.minecraft.entity.monster.AbstractSkeletonEntity {
        @Override protected SoundEvent func_190727_o(){return SoundEvents.field_187868_fj;}
        final net.minecraft.world.server.ServerBossInfo bar=new net.minecraft.world.server.ServerBossInfo(new TranslationTextComponent("entity.totemic.baykok"),BossInfo.Color.WHITE,BossInfo.Overlay.PROGRESS);
        Baykok(EntityType<? extends Baykok> type,World w){
            super(type,w);func_110163_bv();field_70728_aV=65;bar.func_186741_a(true);
            func_184201_a(net.minecraft.inventory.EquipmentSlotType.MAINHAND,new ItemStack(BOW.get()));
            func_184642_a(net.minecraft.inventory.EquipmentSlotType.MAINHAND,0f);
        }
        @Override public void func_85036_m(){}
        @Override protected void func_184651_r(){
            field_70714_bg.func_75776_a(0,new SwimGoal(this));
            field_70714_bg.func_75776_a(2,new RangedAttackGoal(this,1,12,30,40));
            field_70714_bg.func_75776_a(5,new RandomWalkingGoal(this,1));
            field_70714_bg.func_75776_a(6,new LookAtGoal(this,PlayerEntity.class,8));
            field_70714_bg.func_75776_a(7,new LookRandomlyGoal(this));
            field_70715_bh.func_75776_a(1,new HurtByTargetGoal(this));
            field_70715_bh.func_75776_a(2,new NearestAttackableTargetGoal<PlayerEntity>(this,PlayerEntity.class,false));
        }
        @Override public float func_70647_i(){return super.func_70647_i()-.15f;}
        @Override protected boolean func_204609_dp(){return false;}
        @Override public void func_184178_b(net.minecraft.entity.player.ServerPlayerEntity p){super.func_184178_b(p);bar.func_186760_a(p);}
        @Override public void func_184203_c(net.minecraft.entity.player.ServerPlayerEntity p){super.func_184203_c(p);bar.func_186761_b(p);}
        @Override public void func_70071_h_(){super.func_70071_h_();if(!field_70170_p.field_72995_K)bar.func_186735_a(func_110143_aJ()/func_110138_aP());}
        @Override protected void func_213333_a(DamageSource src,int looting,boolean byPlayer){
            func_199703_a(BOW.get());
            func_70099_a(new ItemStack(Items.field_151103_aS,2+field_70146_Z.nextInt(7+looting)),0);
            int flesh=field_70146_Z.nextInt(3+looting);
            if(flesh>0)func_70099_a(new ItemStack(Items.field_151078_bh,flesh),0);
            func_70099_a(new ItemStack(Items.field_151032_g,3+field_70146_Z.nextInt(8+looting)),0);
            func_199703_a(field_70146_Z.nextInt(100)<25+4*looting?Items.field_196183_dw:Items.field_196182_dv);
        }
        @Override public void func_82196_d(LivingEntity target,float power){
            SpiritArrow arrow=new SpiritArrow(field_70170_p,this);
            double x=target.func_226277_ct_()-func_226277_ct_(),z=target.func_226281_cx_()-func_226281_cx_();
            int difficulty=field_70170_p.func_175659_aa().func_151525_a();
            arrow.func_70186_c(x,target.func_226278_cu_()+target.func_213302_cg()/3-arrow.func_226278_cu_()+Math.sqrt(x*x+z*z)*.125,z,2+power,4.5f-difficulty);
            arrow.func_70239_b(2*power+1+.25*field_70146_Z.nextGaussian()+.4*difficulty);
            func_184185_a(SoundEvents.field_187866_fi,1,1/(field_70146_Z.nextFloat()*.4f+.8f));
            field_70170_p.func_217376_c(arrow);
        }
    }
    static int buffaloDance(ServerWorld w,BlockPos pos){
        int count=0;
        for(net.minecraft.entity.passive.CowEntity cow:w.func_175647_a(net.minecraft.entity.passive.CowEntity.class,new AxisAlignedBB(pos).func_186662_g(8),c->(c.getClass()==net.minecraft.entity.passive.CowEntity.class||c.getClass()==net.minecraft.entity.passive.MooshroomEntity.class)&&c.func_70089_S())){
            Buffalo b=BUFF.get().func_200721_a(w);
            b.func_70012_b(cow.func_226277_ct_(),cow.func_226278_cu_(),cow.func_226281_cx_(),cow.field_70177_z,0);
            if(cow.func_145818_k_())b.func_200203_b(cow.func_200201_e());
            b.func_70873_a(cow.func_70874_b());b.func_70606_j(cow.func_110143_aJ()/cow.func_110138_aP()*b.func_110138_aP());
            if(w.func_217376_c(b)){cow.func_70106_y();if(++count==2)break;}
        }
        return count;
    }
    static void summon(ServerWorld w,BlockPos pos,PlayerEntity p){
        if(w.func_175659_aa()==Difficulty.PEACEFUL){tip(p,"和平模式下无法召唤 Baykok");return;}
        Baykok boss=BOSS.get().func_200721_a(w);
        for(Direction dir:Direction.Plane.HORIZONTAL){
            BlockPos spot=pos.func_177972_a(dir);
            boss.func_70012_b(spot.func_177958_n()+.5,spot.func_177956_o(),spot.func_177952_p()+.5,0,0);
            if(w.func_226669_j_(boss)&&w.func_217376_c(boss)){tip(p,"Baykok 已现身");return;}
        }
        tip(p,"基座周围没有足够空间");
    }
    static class Views {
        static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e){
            TotemicScreen.setup(e);
            net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(ARROW.get(),m->new net.minecraft.client.renderer.entity.ArrowRenderer<SpiritArrow>(m){
                @Override public ResourceLocation func_110775_a(SpiritArrow e){return new ResourceLocation("totemic","textures/entity/baykok_arrow.png");}
                @Override public void func_225623_a_(SpiritArrow a,float y,float t,com.mojang.blaze3d.matrix.MatrixStack p,net.minecraft.client.renderer.IRenderTypeBuffer b,int light){
                    PlayerEntity self=net.minecraft.client.Minecraft.func_71410_x().field_71439_g;
                    if(self!=null&&self.func_145782_y()==a.shooter)super.func_225623_a_(a,y,t,p,b,light);
                }
            });
            net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(BUFF.get(),m->new net.minecraft.client.renderer.entity.MobRenderer<Buffalo,Body>(m,new Body(),.7f){
                @Override public ResourceLocation func_110775_a(Buffalo b){return new ResourceLocation("totemic","textures/entity/buffalo.png");}
                @Override protected void func_225620_a_(Buffalo b,com.mojang.blaze3d.matrix.MatrixStack p,float t){float s=1+.5f*b.getRelativeAge();p.func_227862_a_(s,s,s);}
            });
            net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(BOSS.get(),TotemicBaykok.Renderer::new);
        }
    }
    static final class Body extends net.minecraft.client.renderer.entity.model.EntityModel<Buffalo>{
        final Map<String,ModelRenderer> parts=new LinkedHashMap<>();
        Body(){
            field_78090_t=128;field_78089_u=128;
            // 原野牛模型的分件几何
            box("tailhairs",47,109,-1.0f, 0.0f, -10.5f, 2, 1, 1,0.0f, 7.0f, 12.0f,1.48353f, 0.0f, 0.0f);
            box("hoof1",80,116,-0.5f, 8.0f, 0.0f, 3, 6, 3,4.0f, 10.0f, -5.0f,0.0f, 0.0f, 0.0f);
            box("leg1",80,100,-1.0f, 0.0f, -3.0f, 4, 11, 5,4.0f, 10.0f, -5.0f,0.1396263f, 0.0f, 0.0f);
            box("leg3",1,111,-1.0f, 0.0f, -3.0f, 4, 8, 4,4.0f, 10.0f, 10.0f,0.0f, 0.0f, 0.0f);
            box("hoof3",0,100,-0.5f, 8.0f, -2.0f, 3, 6, 3,4.0f, 10.0f, 10.0f,0.0f, 0.0f, 0.0f);
            box("leg2",80,100,-3.0f, 0.0f, -3.0f, 4, 11, 5,-4.0f, 10.0f, -5.0f,0.1396263f, 0.0f, 0.0f);
            box("hoof2",80,116,-2.5f, 8.0f, 0.0f, 3, 6, 3,-4.0f, 10.0f, -5.0f,0.0f, 0.0f, 0.0f);
            box("leg4",1,111,-3.0f, 0.0f, -3.0f, 4, 8, 4,-4.0f, 10.0f, 10.0f,0.0f, 0.0f, 0.0f);
            box("hoof4",0,100,-2.5f, 8.0f, -2.0f, 3, 6, 3,-4.0f, 10.0f, 10.0f,0.0f, 0.0f, 0.0f);
            box("back",69,4,-5.5f, 0.0f, -8.5f, 11, 10, 12,0.0f, 7.0f, 2.0f,1.48353f, 0.0f, 0.0f);
            box("tail",40,100,-1.0f, 0.0f, -9.5f, 2, 1, 8,0.0f, 7.0f, 12.0f,1.48353f, 0.0f, 0.0f);
            box("body",18,4,-6.0f, -10.0f, -9.0f, 12, 10, 13,0.0f, 7.0f, 2.0f,1.48353f, 0.0f, 0.0f);
            box("head",26,34,-4.5f, -7.0f, -7.0f, 9, 7, 9,0.0f, 6.0f, -7.0f,1.570796f, 0.0f, 0.0f);
            box("hornbase2",18,95,3.5f, -4.0f, -1.0f, 4, 2, 2,0.0f, 6.0f, -7.0f,1.570796f, 0.0f, 0.0f);
            box("horn3",18,73,5.5f, -4.0f, 5.0f, 1, 1, 1,0.0f, 6.0f, -7.0f,1.570796f, 0.0f, 0.0f);
            box("horn1",18,86,6.5f, -4.0f, 0.0f, 2, 2, 4,0.0f, 6.0f, -7.0f,1.570796f, 0.0f, 0.0f);
            box("horn2",18,80,5.5f, -4.0f, 2.0f, 2, 2, 3,0.0f, 6.0f, -7.0f,1.570796f, 0.0f, 0.0f);
            box("hornbase1",18,95,-7.5f, -4.0f, -1.0f, 4, 2, 2,0.0f, 6.0f, -7.0f,1.570796f, 0.0f, 0.0f);
            box("horn4",18,86,-8.5f, -4.0f, 0.0f, 2, 2, 4,0.0f, 6.0f, -7.0f,1.570796f, 0.0f, 0.0f);
            box("horn5",18,80,-7.5f, -4.0f, 2.0f, 2, 2, 3,0.0f, 6.0f, -7.0f,1.570796f, 0.0f, 0.0f);
            box("horn6",18,73,-6.5f, -4.0f, 5.0f, 1, 1, 1,0.0f, 6.0f, -7.0f,1.570796f, 0.0f, 0.0f);
        }
        void box(String key,int u,int v,float x,float y,float z,int a,int b,int c,float px,float py,float pz,float rx,float ry,float rz){
            ModelRenderer part=new ModelRenderer(this,u,v);
            part.func_228301_a_(x,y,z,a,b,c,0);part.field_78800_c=px;part.field_78797_d=py;part.field_78798_e=pz;
            part.field_78795_f=rx;part.field_78796_g=ry;part.field_78808_h=rz;parts.put(key,part);
        }
        @Override public void func_225597_a_(Buffalo d,float swing,float weight,float age,float yaw,float pitch){
            for(Map.Entry<String,ModelRenderer> e:parts.entrySet()){
                String key=e.getKey();ModelRenderer b=e.getValue();
                if(key.equals("head")||key.startsWith("horn")){
                    b.field_78795_f=1.5707964f+pitch*.017453f;b.field_78796_g=yaw*.017453f;
                }else if(key.startsWith("leg")||key.startsWith("hoof")){
                    int n=key.charAt(key.length()-1)-48;
                    b.field_78795_f=(float)Math.cos(swing*.6662f)*1.4f*weight*((n==1||n==4)?1:-1)+(key.startsWith("leg")&&n<=2?.139626f:0);
                }
            }
        }
        @Override public void func_225598_a_(com.mojang.blaze3d.matrix.MatrixStack m,com.mojang.blaze3d.vertex.IVertexBuilder v,int light,int overlay,float r,float g,float b,float a){
            if(!field_217114_e){
                for(ModelRenderer box:parts.values())box.func_228309_a_(m,v,light,overlay,r,g,b,a);
                return;
            }
            // 保留旧模型幼崽的头角尺寸和足底位置，身体独立缩小一半。
            for(int group=0;group<2;group++){
                m.func_227860_a_();
                if(group==0)m.func_227861_a_(0,.375,.25);
                else {m.func_227862_a_(.5f,.5f,.5f);m.func_227861_a_(0,1.5,0);}
                for(Map.Entry<String,ModelRenderer> part:parts.entrySet()){
                    boolean head=part.getKey().equals("head")||part.getKey().startsWith("horn");
                    if(head==(group==0))part.getValue().func_228309_a_(m,v,light,overlay,r,g,b,a);
                }
                m.func_227865_b_();
            }
        }
    }



    static final net.minecraftforge.fml.network.simple.SimpleChannel WIRE=net.minecraftforge.fml.network.NetworkRegistry.newSimpleChannel(new ResourceLocation("totemic","wheel"),()->"1","1"::equals,"1"::equals);
    static final class Turn{final boolean forward;Turn(boolean b){forward=b;}}
    public Totemic(){
        WIRE.registerMessage(0,Turn.class,(msg,b)->b.writeBoolean(msg.forward),b->new Turn(b.readBoolean()),(msg,ctx)->{
            net.minecraftforge.fml.network.NetworkEvent.Context c=ctx.get();PlayerEntity p=c.getSender();
            if(p!=null)c.enqueueWork(()->{
                ItemStack held=p.func_184614_ca();
                if(p.func_225608_bj_()&&held.func_77973_b() instanceof Knife)Knife.step(p,held,msg.forward?1:-1);
            });
            c.setPacketHandled(true);
        },Optional.of(net.minecraftforge.fml.network.NetworkDirection.PLAY_TO_SERVER));
        net.minecraftforge.eventbus.api.IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        TotemicWood.init();TotemicTipi.SIDE.getId();TotemicMusic.init(bus);
        TYPES.register(bus);bus.addListener(Totemic::attributes);
        if(net.minecraftforge.fml.loading.FMLEnvironment.dist==net.minecraftforge.api.distmarker.Dist.CLIENT){
            TotemicSettings.activate();
            bus.addListener(Views::setup);
        }
        I.register("tipi",()->new BlockItem(TIPI.get(),props().func_200917_a(1)));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(Totemic::onJoin);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(Totemic::arrow);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(Totemic::creativeStaff);

        for(int i=0;i<names.length;i++){
            final int index=i;
            RegistryObject<Block> obj=B.register("totem_"+names[i],()->index<8?new Carving(index):new Pole(index));
            pieces.add(obj);
            I.register("totem_"+names[i],()->new BlockItem(obj.get(),props()));
        }
        for(String n:new String[]{"drum","flute","rattle","wind_chime"})
            sounds.add(S.register(n,()->new SoundEvent(new ResourceLocation("totemic",n))));
        I.register("rattle",()->new Instrument(2));
        I.register("totempedia",()->new Instrument(-1));
        I.register("whittling_knife",Knife::new);
        I.register(FMLJavaModLoadingContext.get().getModEventBus());
        B.register(FMLJavaModLoadingContext.get().getModEventBus());
        S.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
    static void creativeStaff(net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock e){
        // 创造模式通常直接拆除，服务端在拆除前让权杖先处理基座。
        PlayerEntity p=e.getPlayer();World w=e.getWorld();BlockPos pos=e.getPos();
        if(w.field_72995_K||!p.field_71075_bZ.field_75098_d||p.func_184614_ca().func_77973_b()!=TotemicWood.STAFF.get()||piece(w,pos)!=0)return;
        BlockState state=w.func_180495_p(pos);
        state.func_177230_c().func_196270_a(state,w,pos,p);
        e.setCanceled(true);
    }
    static void arrow(net.minecraftforge.event.entity.EntityJoinWorldEvent e){
        if(e.getWorld().field_72995_K)return;
        if(e.getEntity() instanceof net.minecraft.entity.monster.SkeletonEntity){
            net.minecraft.entity.monster.SkeletonEntity sk=(net.minecraft.entity.monster.SkeletonEntity)e.getEntity();
            if(skeletons.add(sk))sk.field_70715_bh.func_75776_a(3,new NearestAttackableTargetGoal<Buffalo>(sk,Buffalo.class,true));
        }
        if(!(e.getEntity() instanceof AbstractArrowEntity))return;
        Entity a=e.getEntity();CompoundNBT n=a.getPersistentData();
        if(n.func_74767_n("TotemicArrow")){n.func_82580_o("TotemicArrow");a.func_213317_d(a.func_213322_ci().func_186678_a(4.0/3.0));}
    }
    static final Set<Entity> skeletons=Collections.newSetFromMap(new WeakHashMap<Entity,Boolean>());
    static int piece(World w,BlockPos p){
        Block b=w.func_180495_p(p).func_177230_c();return b instanceof Pole?((Pole)b).idx:-1;
    }
    static class Knife extends Item {
        Knife(){super(props().func_200915_b(254));}
        static int index(ItemStack v){return v.func_77942_o()?Math.floorMod(v.func_77978_p().func_74762_e("Mode"),8):0;}
        @Override public ITextComponent func_200295_i(ItemStack stack){
            return new StringTextComponent("图腾刻刀 · "+modes[index(stack)]);
        }
        static void step(PlayerEntity p,ItemStack stack,int amount){
            int i=Math.floorMod(index(stack)+amount,8);
            stack.func_196082_o().func_74768_a("Mode",i);tip(p,"雕刻模式 · "+modes[i]);
        }
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand h){
            ItemStack stack=p.func_184586_b(h);
            if(!w.field_72995_K)step(p,stack,1);
            return ActionResult.func_226248_a_(stack);
        }
        @Override public ActionResultType func_195939_a(ItemUseContext c){
            World w=c.func_195991_k();BlockPos pos=c.func_195995_a();PlayerEntity p=c.func_195999_j();
            if(p==null)return ActionResultType.PASS;
            if(p.func_225608_bj_()){
                if(!w.field_72995_K)step(p,c.func_195996_i(),1);
                return ActionResultType.SUCCESS;
            }
            BlockState log=w.func_180495_p(pos);
            if(!log.func_235714_a_(BlockTags.field_200031_h))return ActionResultType.PASS;
            int i=index(c.func_195996_i());
            if(!w.field_72995_K){
                int wood=TotemicWood.wood(log.func_177230_c());
                w.func_175656_a(pos,pieces.get(i).get().func_176223_P().func_206870_a(Pole.WOOD,wood));
                c.func_195996_i().func_222118_a(1,p,ent->ent.func_213334_d(c.func_221531_n()));
                tip(p,"已雕刻 · "+modes[i]);
            }
            return ActionResultType.SUCCESS;
        }
    }
    static class Carving extends Pole {
        Carving(int index){super(index);}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(WOOD);}
    }
    static class Pole extends Block {
        static final IntegerProperty WOOD=IntegerProperty.func_177719_a("wood",0,6);
        final int idx;
        Pole(int i){super(AbstractBlock.Properties.func_200945_a(Material.field_151575_d).func_200948_a(2,3).func_226896_b_());idx=i;}
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos p,ISelectionContext c){
            int pad=idx==0?2:3;
            return Block.func_208617_a(pad,0,pad,16-pad,idx==8?13:16,16-pad);
        }
        @Override public BlockRenderType func_149645_b(BlockState s){return idx==9?BlockRenderType.INVISIBLE:BlockRenderType.MODEL;}
        @Override public boolean hasTileEntity(BlockState s){return idx==0||idx>=8;}
        @Override public TileEntity createTileEntity(BlockState s,IBlockReader r){return hasTileEntity(s)?new TotemicMusic():null;}
        @Override public boolean func_196260_a(BlockState s,IWorldReader w,BlockPos p){
            if(idx!=9)return true;
            BlockPos q=p.func_177984_a();BlockState above=w.func_180495_p(q);
            return w.func_175623_d(p.func_177977_b())&&(above.func_224755_d(w,q,Direction.DOWN)||above.func_235714_a_(BlockTags.field_206952_E));
        }
        @Override public void func_220069_a(BlockState s,World w,BlockPos pos,Block b,BlockPos other,boolean moving){
            if(!w.field_72995_K&&idx==9&&!func_196260_a(s,w,pos))w.func_175655_b(pos,true);
        }
        @Override public void func_196270_a(BlockState s,World w,BlockPos p,PlayerEntity pl){
            if(w.field_72995_K||!(w.func_175625_s(p) instanceof TotemicMusic))return;
            TotemicMusic music=(TotemicMusic)w.func_175625_s(p);
            if(idx==0&&pl.func_184614_ca().func_77973_b()==TotemicWood.STAFF.get()){
                music.reset();TotemicMusic.particles((ServerWorld)w,p,ParticleTypes.field_197601_L,16);tip(pl,"已取消仪式");
            }else if(idx==8)music.hit(pl);
        }
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos p,PlayerEntity pl,Hand h,BlockRayTraceResult hit){
            if(idx<8)return ActionResultType.PASS;
            if(!w.field_72995_K&&w.func_175625_s(p) instanceof TotemicMusic)((TotemicMusic)w.func_175625_s(p)).hit(pl);
            return ActionResultType.SUCCESS;
        }
    }
    static class Instrument extends Item {
        final int id;
        Instrument(int i){super(props().func_200917_a(1));id=i;}
        @Override public boolean func_77636_d(ItemStack st){return this==infused.get();}
        @Override public boolean onEntitySwing(ItemStack st,LivingEntity e){
            if(id==2&&e instanceof PlayerEntity&&!e.field_70170_p.field_72995_K)perform((PlayerEntity)e,st);
            return false;
        }
        void perform(PlayerEntity p,ItemStack stack){
            ServerWorld w=(ServerWorld)p.field_70170_p;
            long now=w.func_82737_E();CompoundNBT n=stack.func_196082_o();
            long next=n.func_74763_f("NextNote");if(next>now&&next<=now+20)return;
            n.func_74772_a("NextNote",now+(id==2?16:20));
            play(w,p,p.func_233580_cy_(),id,TotemicMusic.OUTPUT[id]+(this==infused.get()?w.field_73012_v.nextInt(3):0));
            if(this==infused.get()&&!p.func_225608_bj_())TotemicMusic.tempt(w,p);
        }
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand h){
            ItemStack stack=p.func_184586_b(h);
            if(id<0){if(w.field_72995_K)TotemicScreen.open();}
            else if(!w.field_72995_K)perform(p,stack);
            return ActionResult.func_226248_a_(stack);
        }
    }
    static BlockPos find(World w,BlockPos center){
        BlockPos best=null;int dist=999;
        for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++)for(int y=-5;y<=5;y++){
            int d=x*x+z*z+y*y;if(d>=dist)continue;
            BlockPos pos=center.func_177982_a(x,y,z);
            if(w.func_175667_e(pos)&&piece(w,pos)==0){best=pos;dist=d;if(d==0)return pos;}
        }
        return best;
    }
    static void play(ServerWorld w,PlayerEntity player,BlockPos at,int note,int amount){
        if(note<0||note>=5||amount<=0)return;
        if(note<4)w.func_184133_a(null,at,sounds.get(note).get(),SoundCategory.PLAYERS,.8f,.93f+w.field_73012_v.nextFloat()*.14f);
        TotemicMusic.particles(w,at,ParticleTypes.field_197597_H,4);
        BlockPos pos=find(w,at);
        if(pos==null||!(w.func_175625_s(pos) instanceof TotemicMusic)){
            if(player!=null&&player.func_225608_bj_()&&note!=4)tip(player,"五格内没有图腾基座");
            return;
        }
        ((TotemicMusic)w.func_175625_s(pos)).accept(player,note,amount);
    }
}
