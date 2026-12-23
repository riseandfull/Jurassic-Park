package jurassic.flight;

import java.util.*;
import net.minecraft.advancements.Advancement;
import net.minecraft.block.Blocks;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.entity.projectile.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.network.datasync.*;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.stats.Stats;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.network.*;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.minecraftforge.registries.*;

/** 根据原版 ViesCraft 0.2.9b 的 Viesdenburg 飞艇移植。服务端决定运动，客户端发送按键。 */
@Mod(Flight.ID)
public final class Flight {
    static final String ID="vc";
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.ENTITIES,ID);
    static final RegistryObject<EntityType<Ship>> TYPE=ENTITIES.register("viesdenburg",()->EntityType.Builder
        .<Ship>func_220322_a(Ship::new,EntityClassification.MISC).func_220321_a(1f,.35f)
        .setTrackingRange(8).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).func_206830_a("vc:viesdenburg"));
    static final RegistryObject<EntityType<Bundle>> BUNDLE=ENTITIES.register("enchantedebonheart",()->EntityType.Builder
        .<Bundle>func_220322_a(Bundle::new,EntityClassification.MISC).func_220321_a(.25f,.25f)
        .setTrackingRange(8).setUpdateInterval(2).func_206830_a("vc:enchantedebonheart"));
    static final ItemGroup GROUP=new ItemGroup("tabViesCraftItems"){
        @Override public ItemStack func_78016_d(){return new ItemStack(KIT.get());}
    }.setBackgroundImage(new ResourceLocation(ID,"textures/gui/container/creative_inventory/tab_viescraft.png"));
    static final RegistryObject<Item> BALLOON=ITEMS.register("airship_balloon",()->new Part("balloon",64,Rarity.UNCOMMON));
    static final RegistryObject<Item> ENGINE=ITEMS.register("airship_engine",()->new Part("engine",16,Rarity.RARE));
    static final RegistryObject<Item> IGNITION=ITEMS.register("airship_ignition",()->new Part("ignition",1,Rarity.RARE));
    static final RegistryObject<Item> KIT=ITEMS.register("item_viesdenburg",Kit::new);
    static final SimpleChannel WIRE=NetworkRegistry.newSimpleChannel(new ResourceLocation(ID,"pilot"),()->"1","1"::equals,"1"::equals);
    static final String FLAG="vc:launch";
    static Item.Properties props(){return new Item.Properties().func_200916_a(GROUP);}
    static final class Part extends Item {
        final String name;
        Part(String name,int count,Rarity rarity){super(props().func_200917_a(count).func_208103_a(rarity));this.name=name;}
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> tip,ITooltipFlag flag){
            tip.add(new TranslationTextComponent("vc.tip."+name));
        }
    }
    public static final class Bundle extends ProjectileItemEntity {
        public Bundle(EntityType<? extends Bundle> type,World w){super(type,w);}
        Bundle(World w,PlayerEntity p){super(BUNDLE.get(),p,w);}
        @Override protected float func_70185_h(){return .07f;}
        @Override protected Item func_213885_i(){return KIT.get();}
        @Override public IPacket<?> func_213297_N(){return NetworkHooks.getEntitySpawningPacket(this);}
    }
    static final class Controls {
        final int keys;
        Controls(int k){keys=k&127;}
    }
    public Flight(){
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,()->Pilot::activate);
        for(String id:new String[]{"create","airborn","water","lava"})
            ITEMS.register("achievements/achievement_airship_"+id,()->new Item(new Item.Properties().func_200917_a(1)));
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ENTITIES.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.addListener(Flight::impact);
        MinecraftForge.EVENT_BUS.addListener(Flight::crafted);
        WIRE.registerMessage(0,Controls.class,(msg,buf)->buf.writeByte(msg.keys),buf->new Controls(buf.readUnsignedByte()),(msg,s)->{
            NetworkEvent.Context c=s.get();ServerPlayerEntity p=c.getSender();
            if(p!=null)c.enqueueWork(()->{
                if(p.func_184187_bx() instanceof Ship){
                    Ship ship=(Ship)p.func_184187_bx();
                    if(ship.pilot()==p){
                        ship.keys=msg.keys&63;ship.validUntil=ship.field_70173_aa+15;
                        if((msg.keys&64)!=0&&p.field_71070_bA==p.field_71069_bz)ship.openCargo(p);
                    }
                }
            });
            c.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    static void crafted(PlayerEvent.ItemCraftedEvent e){
        if(e.getCrafting().func_77973_b()==KIT.get())award(e.getPlayer(),"create");
    }
    static final class Kit extends Item {
        Kit(){super(props().func_200917_a(1).func_208103_a(Rarity.EPIC));}
        @Override public void func_77624_a(ItemStack stack,World world,List<ITextComponent> tip,ITooltipFlag flag){
            tip.add(new TranslationTextComponent("vc.launch")); tip.add(new TranslationTextComponent("vc.fly"));
        }
        @Override public ActionResult<ItemStack> func_77659_a(World world,PlayerEntity p,Hand h){
            ItemStack stack=p.func_184586_b(h);
            if(!p.func_225608_bj_()){
                if(!world.field_72995_K)p.func_146105_b(new TranslationTextComponent("vc.launch"),true);
                return ActionResult.func_226250_c_(stack);
            }
            if(world instanceof ServerWorld){
                Bundle carrier=new Bundle(world,p);
                carrier.func_213884_b(stack.func_77946_l());
                carrier.getPersistentData().func_74757_a(FLAG,true);
                carrier.func_234612_a_(p,p.field_70125_A,p.field_70177_z,-20f,.7f,1f);
                if(((ServerWorld)world).func_217376_c(carrier)){
                    if(!p.func_184812_l_())stack.func_190918_g(1);
                    p.func_71029_a(Stats.field_75929_E.func_199076_b(this));
                    world.func_184133_a(null,p.func_233580_cy_(),SoundEvents.field_187601_be,SoundCategory.NEUTRAL,.5f,.4f/(world.field_73012_v.nextFloat()*.4f+.8f));
                }
            }
            return ActionResult.func_226248_a_(stack);
        }
    }
    static void burst(ServerWorld w,Vector3d pos){
        double x=pos.field_72450_a,y=pos.field_72448_b+.5,z=pos.field_72449_c;
        w.func_195598_a(ParticleTypes.field_197627_t,x,y,z,10,.25,0,.25,0);
        w.func_195598_a(ParticleTypes.field_197598_I,x,y,z,2,.25,.1,.25,.05);
        w.func_195598_a(ParticleTypes.field_197601_L,x,y,z,3,.25,0,.25,.02);
        w.func_184133_a(null,new BlockPos(pos),SoundEvents.field_187539_bB,SoundCategory.NEUTRAL,.5f,1.12f);
    }
    static void impact(ProjectileImpactEvent.Throwable event){
        ThrowableEntity carrier=event.getThrowable();
        World w=carrier.field_70170_p;
        if(!(w instanceof ServerWorld)||carrier.field_70128_L||(!(carrier instanceof Bundle)&&!carrier.getPersistentData().func_74767_n(FLAG)))return;
        event.setCanceled(true);
        Vector3d hit=event.getRayTraceResult().func_216347_e();
        Ship ship=new Ship(TYPE.get(),w);
        Entity owner=carrier.func_234616_v_();
        float yaw=owner==null?0:owner.field_70177_z;
        boolean launched=false;
        for(int y=0;y<3;y++){
            ship.func_70012_b(hit.field_72450_a,hit.field_72448_b+.05+y,hit.field_72449_c,yaw,0);
            if(!w.func_175667_e(ship.func_233580_cy_())||!w.func_226669_j_(ship))continue;
            if(owner instanceof PlayerEntity&&!w.func_175660_a((PlayerEntity)owner,ship.func_233580_cy_()))break;
            if(((ServerWorld)w).func_217376_c(ship)){launched=true;burst((ServerWorld)w,hit);}
            break;
        }
        if(!launched&&(!(owner instanceof PlayerEntity)||!((PlayerEntity)owner).func_184812_l_()))carrier.func_199703_a(KIT.get());
        carrier.func_70106_y();
    }
    static void award(Entity p,String name){
        if(!(p instanceof ServerPlayerEntity))return;
        Advancement a=p.func_184102_h().func_191949_aK().func_192778_a(new ResourceLocation(ID,"flight/"+name));
        if(a!=null)((ServerPlayerEntity)p).func_192039_O().func_192750_a(a,"goal");
    }
    public static final class Ship extends Entity {
        static final DataParameter<Integer> ROCK=EntityDataManager.func_187226_a(Ship.class,DataSerializers.field_187192_b);
        static final DataParameter<Float> FORCE=EntityDataManager.func_187226_a(Ship.class,DataSerializers.field_187193_c);
        final net.minecraft.inventory.Inventory hold=new net.minecraft.inventory.Inventory(9){
            @Override public boolean func_70300_a(PlayerEntity p){return Ship.this.func_70089_S()&&p.func_70068_e(Ship.this)<=64;}
        };
        int keys,validUntil,steps;
        float turning,damage,goalYaw,turnStep;
        int boardDelay;
        double goalX,goalY,goalZ;
        public Ship(EntityType<? extends Ship> type,World world){super(type,world);func_189654_d(true);}
        @Override protected void func_70088_a(){
            field_70180_af.func_187214_a(ROCK,0);field_70180_af.func_187214_a(FORCE,0f);
        }
        float roll(float partial){
            int value=field_70180_af.func_187225_a(ROCK);
            float age=Math.max(0,Math.abs(value)-partial),force=Math.max(0,field_70180_af.func_187225_a(FORCE)-partial);
            return Math.signum(value)*MathHelper.func_76126_a(age)*age*force/10;
        }
        @Override protected void func_70037_a(CompoundNBT n){damage=n.func_74760_g("Damage");hold.func_174888_l();
            if(n.func_74764_b("Cargo"))hold.func_70486_a(n.func_150295_c("Cargo",10));
            else for(int i=0;i<9;i++)if(n.func_74764_b("Cargo"+i))hold.func_70299_a(i,ItemStack.func_199557_a(n.func_74775_l("Cargo"+i)));}
        @Override protected void func_213281_b(CompoundNBT n){n.func_74776_a("Damage",damage);for(int i=0;i<9;i++)if(!hold.func_70301_a(i).func_190926_b())n.func_218657_a("Cargo"+i,hold.func_70301_a(i).func_77955_b(new CompoundNBT()));}
        @Override public IPacket<?> func_213297_N(){return NetworkHooks.getEntitySpawningPacket(this);}
        @Override public boolean func_70067_L(){return !field_70128_L;}
        @Override public boolean func_70104_M(){return true;}
        @Override public double func_70042_X(){return -.1;}
        static boolean small(Entity p){
            return p instanceof MobEntity&&!(p instanceof net.minecraft.entity.passive.WaterMobEntity)&&p.func_213311_cf()<1&&p.func_70089_S();
        }
        @Override protected boolean func_184219_q(Entity p){return func_184188_bt().size()<2&&(p instanceof PlayerEntity||small(p)&&!animal());}
        Entity pilot(){for(Entity e:func_184188_bt())if(e instanceof PlayerEntity)return e;return null;}
        boolean animal(){for(Entity e:func_184188_bt())if(e instanceof MobEntity)return true;return false;}
        void scoop(){
            if(boardDelay>0){boardDelay--;return;}
            if(func_184207_aI())return;
            for(MobEntity mob:field_70170_p.func_175647_a(MobEntity.class,func_174813_aQ().func_72314_b(.2,-.01,.2),
                m->small(m)&&!m.func_184218_aH()&&!m.func_110167_bD()&&!m.func_184207_aI())){
                if(mob.func_184220_m(this))return;
            }
        }
        void face(Entity e){
            e.func_181013_g(field_70177_z);
            float delta=MathHelper.func_76142_g(e.field_70177_z-field_70177_z);
            float change=MathHelper.func_76131_a(delta,-105f,105f)-delta;
            e.field_70126_B+=change;e.field_70177_z+=change;e.func_70034_d(e.field_70177_z);
        }
        @Override public void func_184190_l(Entity e){face(e);}
        @Override public void func_184232_k(Entity e){
            if(!func_184196_w(e))return;
            double off=func_184188_bt().size()<2?0:e==pilot()?.2:e instanceof MobEntity?-.4:-.6;
            double a=Math.toRadians(field_70177_z);e.func_70107_b(func_226277_ct_()-off*Math.sin(a),func_226278_cu_()+func_70042_X()+e.func_70033_W(),func_226281_cx_()+off*Math.cos(a));
            e.field_70177_z+=turnStep;
            face(e);
            if(e instanceof MobEntity&&func_184188_bt().size()>1){
                float side=(e.func_145782_y()&1)==0?90:-90;
                e.func_181013_g(field_70177_z+side);e.func_70034_d(e.func_70079_am()+side);
            }
        }
        void openCargo(PlayerEntity p){
            if(hold.func_70300_a(p)&&!p.func_175149_v())p.func_213829_a(new net.minecraft.inventory.container.SimpleNamedContainerProvider(
                (id,inv,owner)->new net.minecraft.inventory.container.DispenserContainer(id,inv,hold),new TranslationTextComponent("vc.cargo")));
        }
        void spill(){if(drops())net.minecraft.inventory.InventoryHelper.func_180175_a(field_70170_p,func_233580_cy_(),hold);hold.func_174888_l();}
        @Override public ActionResultType func_184230_a(PlayerEntity p,Hand h){
            if(p.func_175149_v())return ActionResultType.PASS;
            if(p.func_225608_bj_()){
                if(!field_70170_p.field_72995_K){
                    for(Entity e:func_184188_bt())if(e instanceof MobEntity){boardDelay=60;e.func_184210_p();return ActionResultType.CONSUME;}
                    for(net.minecraft.entity.passive.AnimalEntity pet:field_70170_p.func_175647_a(net.minecraft.entity.passive.AnimalEntity.class,func_174813_aQ().func_186662_g(4),a->a.func_110166_bE()==p&&a.func_213311_cf()<1&&!a.func_184218_aH())){
                        if(pet.func_184220_m(this)){pet.func_110160_i(true,true);return ActionResultType.CONSUME;}
                    }
                    openCargo(p);
                }
                return ActionResultType.SUCCESS;
            }
            if(!func_184219_q(p))return ActionResultType.PASS;
            if(!field_70170_p.field_72995_K){
                if(!p.func_184220_m(this))return ActionResultType.FAIL;
                if(pilot()==p){keys=0;p.func_146105_b(new TranslationTextComponent("vc.fly"),true);}
                award(p,"pilot");
            }
            return ActionResultType.SUCCESS;
        }
        boolean drops(){return field_70170_p.func_82736_K().func_223586_b(GameRules.field_223604_g);}
        @Override public boolean func_70097_a(DamageSource src,float amount){
            if(field_70128_L||func_180431_b(src))return false;
            if(src.func_76346_g()!=null&&src.func_76346_g()!=src.func_76364_f()&&func_184196_w(src.func_76346_g()))return false;
            if(field_70170_p.field_72995_K)return true;
            boolean creative=src.func_76346_g() instanceof PlayerEntity&&((PlayerEntity)src.func_76346_g()).func_184812_l_();
            damage+=amount*10;
            field_70180_af.func_187227_b(ROCK,field_70180_af.func_187225_a(ROCK)>0?-10:10);
            field_70180_af.func_187227_b(FORCE,damage);
            if(creative||damage>40){
                spill();if(!creative&&drops())func_199703_a(KIT.get());
                if(field_70170_p instanceof ServerWorld)burst((ServerWorld)field_70170_p,func_213303_ch());
                func_184226_ay();func_70106_y();
            }
            return true;
        }
        @Override public void func_180426_a(double x,double y,double z,float yaw,float pitch,int n,boolean teleport){
            goalX=x;goalY=y;goalZ=z;goalYaw=yaw;steps=teleport?1:Math.max(1,Math.min(n,3));
        }
        private void smooth(){
            turnStep=0;
            if(steps<=0)return;
            turnStep=MathHelper.func_76142_g(goalYaw-field_70177_z)/steps;
            field_70177_z+=turnStep;
            func_70107_b(func_226277_ct_()+(goalX-func_226277_ct_())/steps,func_226278_cu_()+(goalY-func_226278_cu_())/steps,
                func_226281_cx_()+(goalZ-func_226281_cx_())/steps);
            --steps;
        }
        boolean submerged(){
            // 旧版按艇身顶面横跨的所有水格及其实际液面判断，浅水和低水位的流动水只减速。
            AxisAlignedBB box=func_174813_aQ();
            double top=box.field_72337_e+.001;
            int y=MathHelper.func_76128_c(box.field_72337_e);
            for(int x=MathHelper.func_76128_c(box.field_72340_a);x<box.field_72336_d;x++)
                for(int z=MathHelper.func_76128_c(box.field_72339_c);z<box.field_72334_f;z++){
                    BlockPos pos=new BlockPos(x,y,z);
                    net.minecraft.fluid.FluidState fluid=field_70170_p.func_204610_c(pos);
                    if(fluid.func_206884_a(net.minecraft.tags.FluidTags.field_206959_a)&&y+fluid.func_215679_a(field_70170_p,pos)>top)return true;
                }
            return false;
        }
        void wreck(boolean lava){
            if(field_70128_L||field_70170_p.field_72995_K)return;
            for(Entity e:func_184188_bt())award(e,lava?"lava":"water");
            func_184226_ay();
            // 先结算爆炸，再回收零件及货舱，避免同一次爆炸摧毁刚生成的掉落物。
            field_70170_p.func_217385_a(this,func_226277_ct_(),func_226278_cu_()+func_213302_cg()/16,func_226281_cx_(),2,Explosion.Mode.NONE);
            spill();
            if(!lava&&drops()){
                int balloon=field_70146_Z.nextInt(100),engine=field_70146_Z.nextInt(100),extra=field_70146_Z.nextInt(100);
                int cart=field_70146_Z.nextInt(100),ignition=field_70146_Z.nextInt(100);
                if(balloon<74)func_199703_a(BALLOON.get());
                if(engine<54){
                    func_199703_a(ENGINE.get());
                    if(extra<34)func_199703_a(ENGINE.get());
                }
                if(cart<34)func_199703_a(Items.field_151143_au);
                if(ignition<14)func_199703_a(IGNITION.get());
            }
            func_70106_y();
        }
        @Override public void func_70071_h_(){
            super.func_70071_h_();
            if(field_70128_L)return;
            if(field_70170_p.field_72995_K){smooth();return;}
            int rock=field_70180_af.func_187225_a(ROCK);
            if(rock!=0)field_70180_af.func_187227_b(ROCK,rock-Integer.signum(rock));
            if(damage>0){damage=Math.max(0,damage-1);field_70180_af.func_187227_b(FORCE,damage);}
            boolean wet=func_70090_H();
            if(wet)for(Entity e:func_184188_bt())award(e,"water");
            if(func_180799_ab()){wreck(true);return;}
            if(wet&&submerged()){wreck(false);return;}
            if(pilot()==null||field_70173_aa>validUntil)keys=0;
            double drag=wet?.45:.9;
            int yaw=((keys>>3)&1)-((keys>>2)&1);
            turning=(float)(turning*drag+yaw*.18);
            field_70177_z+=turning;turnStep=turning;
            double radians=Math.toRadians(field_70177_z);
            double thrust=((keys&1)!=0?.0125:0)-((keys&2)!=0?.00625:0);
            if((keys&3)==0&&yaw!=0)thrust=.005;
            double lift=(((keys>>4)&1)-((keys>>5)&1))*.0035*3.0174532;
            Vector3d velocity=func_213322_ci();
            double y=wet?.045:pilot()==null?Math.max(-.2,velocity.field_72448_b-.001):velocity.field_72448_b*drag+lift;
            func_213293_j(velocity.field_72450_a*drag-Math.sin(radians)*thrust,y,velocity.field_72449_c*drag+Math.cos(radians)*thrust);
            field_70143_R=0;
            func_213315_a(MoverType.SELF,func_213322_ci());
            scoop();
        }
    }
}
