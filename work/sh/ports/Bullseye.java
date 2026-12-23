package jurassic.ports;

import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererManager;
import net.minecraft.dispenser.IPosition;
import net.minecraft.dispenser.ProjectileDispenseBehavior;
import net.minecraft.entity.*;
import net.minecraft.entity.effect.LightningBoltEntity;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.entity.projectile.*;
import net.minecraft.item.*;
import net.minecraft.network.IPacket;
import net.minecraft.potion.EffectInstance;
import net.minecraft.potion.Effects;
import net.minecraft.state.Property;
import net.minecraft.util.*;
import net.minecraft.particles.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.Explosion;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.*;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.registries.*;

// 根据本机 Bullseye 1.0.2 中的弹种、伤害与配方，按 1.16.5 注册表拆分物品和弹体。
@Mod("bullseye")
public final class Bullseye {
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"bullseye");
    static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(ForgeRegistries.ENTITIES,"bullseye");
    static final List<Kind> ALL=new ArrayList<>();
    static final class Kind {
        final String name;
        final double damage;
        final DyeColor colour;
        final RegistryObject<Item> item;
        final RegistryObject<EntityType<Shot>> type;
        Kind(String name,double damage,DyeColor colour){
            this.name=name;
            this.damage=damage;
            this.colour=colour;
            item=ITEMS.register(name,()->new Ammo(this));
            type=ENTITIES.register(name,()->EntityType.Builder.<Shot>func_220322_a(
                (id,w)->new Shot(id,w,this),EntityClassification.MISC)
                .func_220321_a(0.5f,0.5f).setTrackingRange(4).setUpdateInterval(10)
                .func_206830_a("bullseye:"+name));
            ALL.add(this);
        }
    }
    static final DeferredRegister<ParticleType<?>> PARTICLES=DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES,"bullseye");
    static final RegistryObject<BasicParticleType> SNOW=PARTICLES.register("snowflake",()->new BasicParticleType(false){});
    public Bullseye(){
        BullseyeSettings.init();
        PARTICLES.register(FMLJavaModLoadingContext.get().getModEventBus());
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->BullseyeClient::activate);
        String[] ids={"training","egg","extinguishing","diamond","bomb","fire","ice","lightning"};
        double[] damage={0,0.25,1,5,1.25,1.5,1,0.5};
        for(int i=0;i<ids.length;i++)new Kind(ids[i]+"_arrow",damage[i],null);
        for(DyeColor colour:DyeColor.values())new Kind("dye_arrow_"+colour.func_176610_l(),1,colour);
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        ENTITIES.register(FMLJavaModLoadingContext.get().getModEventBus());
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::common);
    }
    private void common(FMLCommonSetupEvent event){
        event.enqueueWork(()->{
            for(Kind kind:ALL)net.minecraft.block.DispenserBlock.func_199774_a(kind.item.get(),new ProjectileDispenseBehavior(){
                @Override protected ProjectileEntity func_82499_a(World world,IPosition pos,ItemStack stack){
                    Shot arrow=new Shot(kind.type.get(),world,kind);
                    arrow.func_70107_b(pos.func_82615_a(),pos.func_82617_b(),pos.func_82616_c());
                    arrow.field_70251_a=AbstractArrowEntity.PickupStatus.ALLOWED;
                    return arrow;
                }
            });
        });
    }
    static final class Ammo extends ArrowItem {
        final Kind kind;
        Ammo(Kind k){super(new Item.Properties().func_200916_a(ItemGroup.field_78037_j));kind=k;}
        @Override public AbstractArrowEntity func_200887_a(World world,ItemStack stack,LivingEntity shooter){
            return new Shot(world,shooter,kind);
        }
        @Override public boolean func_77636_d(ItemStack stack){
            return kind.name.equals("fire_arrow")||kind.name.equals("ice_arrow")||kind.name.equals("lightning_arrow")||super.func_77636_d(stack);
        }
    }
    @Mod.EventBusSubscriber(modid="bullseye",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Client {
        @SubscribeEvent public static void snow(net.minecraftforge.client.event.ParticleFactoryRegisterEvent e){BullseyeClient.particles(e);}
        @SubscribeEvent public static void setup(FMLClientSetupEvent e){
            for(Kind k:ALL)RenderingRegistry.registerEntityRenderingHandler(k.type.get(),m->new ShotRenderer(m,k.name));
        }
        static final class ShotRenderer extends ArrowRenderer<Shot>{
            final ResourceLocation texture;
            ShotRenderer(EntityRendererManager m,String id){super(m);texture=new ResourceLocation("bullseye","textures/entity/projectile/"+id+".png");}
            @Override public ResourceLocation func_110775_a(Shot a){return texture;}
        }
    }
    public static final class Shot extends AbstractArrowEntity {
        private final Kind kind;
        Shot(EntityType<? extends Shot> type,World w,Kind k){
            super(type,w);kind=k;func_70239_b(k.damage);
        }
        Shot(World w,LivingEntity shooter,Kind k){
            super(k.type.get(),shooter,w);kind=k;func_70239_b(k.damage);
        }
        @Override public IPacket<?> func_213297_N(){return NetworkHooks.getEntitySpawningPacket(this);}
        @Override protected ItemStack func_184550_j(){return new ItemStack(kind.item.get());}
        private boolean allowed(BlockPos p){
            Entity owner=func_234616_v_();
            if(!field_70170_p.func_195588_v(p))return false;
            return !(owner instanceof PlayerEntity)||(((PlayerEntity)owner).func_175142_cm()&&field_70170_p.func_175660_a((PlayerEntity)owner,p));
        }
        @Override protected void func_213868_a(EntityRayTraceResult hit){
            if(kind.name.equals("training_arrow")){
                if(!field_70170_p.field_72995_K){
                    if(field_70251_a==PickupStatus.ALLOWED)func_199701_a_(func_184550_j());
                    func_70106_y();
                }
                return;
            }
            Vector3d pos=hit.func_216347_e();
            Entity victim=hit.func_216348_a();
            super.func_213868_a(hit);
            if(field_70170_p.field_72995_K)return;
            if(kind.name.equals("diamond_arrow"))return;
            impact(pos);
            if(kind.colour!=null){
                if(victim instanceof LivingEntity)armour((LivingEntity)victim,kind.colour);
                if(victim instanceof SheepEntity)((SheepEntity)victim).func_175512_b(kind.colour);
                if(victim instanceof WolfEntity)((WolfEntity)victim).func_175547_a(kind.colour);
            }else switch(kind.name){
                case "extinguishing_arrow":victim.func_70066_B();if(victim instanceof LivingEntity)armour((LivingEntity)victim,null);break;
                case "fire_arrow":victim.func_70015_d(10);break;
                case "ice_arrow":
                    victim.func_70066_B();
                    if(victim instanceof LivingEntity)((LivingEntity)victim).func_195064_c(new EffectInstance(Effects.field_76421_d,100,2));
                    break;
                default:burst(pos);
            }
            func_70106_y();
        }
        private void burst(Vector3d pos){
            World world=field_70170_p;
            double x=pos.field_72450_a,y=pos.field_72448_b,z=pos.field_72449_c;
            boolean editable=allowed(new BlockPos(pos));
            switch(kind.name){
                case "egg_arrow":
                    if(world.field_73012_v.nextInt(4)==0){
                        ChickenEntity chick=EntityType.field_200795_i.func_200721_a(world);
                        if(chick!=null){
                            chick.func_70873_a(-24000);
                            chick.func_70107_b(x,y+0.15,z);
                            world.func_217376_c(chick);
                        }
                    }
                    break;
                case "bomb_arrow":
                    world.func_217385_a(this,x,y,z,1.8f,editable&&BullseyeSettings.BOMB.get()?Explosion.Mode.BREAK:Explosion.Mode.NONE);
                    break;
                case "lightning_arrow":
                    LightningBoltEntity bolt=EntityType.field_200728_aG.func_200721_a(world);
                    if(bolt!=null){
                        bolt.func_70107_b(x,y,z);
                        boolean dry=!BullseyeSettings.LIGHTNING.get();
                        bolt.func_233623_a_(!editable||dry);
                        if(func_234616_v_() instanceof ServerPlayerEntity)bolt.func_204809_d((ServerPlayerEntity)func_234616_v_());
                        world.func_217376_c(bolt);
                        if(dry&&editable&&world instanceof ServerWorld){
                            for(Entity e:world.func_72839_b(bolt,new AxisAlignedBB(x-3,y-3,z-3,x+3,y+9,z+3)))
                                if(e!=this&&!net.minecraftforge.event.ForgeEventFactory.onEntityStruckByLightning(e,bolt))e.func_241841_a((ServerWorld)world,bolt);
                        }
                    }
                    break;
            }
        }
        @SuppressWarnings({"unchecked","rawtypes"})
        private void recolour(BlockPos p,BlockState state,boolean clear){
            ResourceLocation old=state.func_177230_c().getRegistryName();
            if(old==null||!"minecraft".equals(old.func_110624_b()))return;
            String id=old.func_110623_a();
            String base=id;
            for(DyeColor c:DyeColor.values()) {
                String prefix=c.func_176610_l()+"_";
                if(id.startsWith(prefix)){base=id.substring(prefix.length());break;}
            }
            boolean plain=base.equals("terracotta")||base.equals("glass")||base.equals("glass_pane");
            if(!plain&&!base.equals("wool")&&!base.equals("carpet")&&!base.equals("stained_glass")&&!base.equals("stained_glass_pane"))return;
            if(clear&&(base.equals("wool")||base.equals("carpet")))return;
            String key=clear?base.replace("stained_",""):kind.colour.func_176610_l()+"_"+(base.startsWith("glass")?"stained_":"")+base;
            Block block=ForgeRegistries.BLOCKS.getValue(new ResourceLocation("minecraft",key));
            if(block==null||block==Blocks.field_150350_a||block==state.func_177230_c())return;
            BlockState replacement=block.func_176223_P();
            for(Property prop:state.func_235904_r_())if(replacement.func_235901_b_(prop))replacement=replacement.func_206870_a(prop,state.func_177229_b(prop));
            field_70170_p.func_175656_a(p,replacement);
        }
        @Override protected void func_230299_a_(BlockRayTraceResult hit){
            super.func_230299_a_(hit);
            if(field_70170_p.field_72995_K||kind.name.equals("training_arrow")||kind.name.equals("diamond_arrow"))return;
            World w=field_70170_p;
            BlockPos p=hit.func_216350_a();
            BlockPos edge=p.func_177972_a(hit.func_216354_b());
            BlockState state=w.func_180495_p(p);
            impact(hit.func_216347_e());
            if(allowed(p)){
                if(kind.colour!=null)recolour(p,state,false);
                else switch(kind.name){
                    case "extinguishing_arrow":
                        for(int i=-2;i<=2;i++)for(int j=-2;j<=2;j++)for(int k=-2;k<=2;k++){
                            BlockPos q=p.func_177982_a(i,j-1,k);
                            if(!allowed(q))continue;
                            Block b=w.func_180495_p(q).func_177230_c();
                            if(b==Blocks.field_150480_ab||b==Blocks.field_235335_bO_)w.func_217377_a(q,false);
                            else if(b==Blocks.field_150478_aa||b==Blocks.field_196591_bQ||b==Blocks.field_235339_cQ_||b==Blocks.field_235340_cR_)w.func_217377_a(q,true);
                        }
                        recolour(p,state,true);
                        break;
                    case "fire_arrow":flame(p,edge,state);break;
                    case "ice_arrow":freeze(p,state);break;
                    default:burst(hit.func_216347_e());
                }
            }
            func_70106_y();
        }
        static void armour(LivingEntity target,DyeColor color){
            for(ItemStack s:target.func_184193_aE()){
                if(!(s.func_77973_b() instanceof IDyeableArmorItem))continue;
                IDyeableArmorItem leather=(IDyeableArmorItem)s.func_77973_b();
                if(color==null)leather.func_200884_g(s);else leather.func_200885_a(s,color.func_196055_e().field_76291_p);
            }
        }
        private void impact(Vector3d pos){
            if(!(field_70170_p instanceof ServerWorld)||kind.name.equals("diamond_arrow")||kind.name.equals("training_arrow"))return;
            ServerWorld w=(ServerWorld)field_70170_p;
            IParticleData special=null;SoundEvent sound=null;
            switch(kind.name){
                case "extinguishing_arrow":special=ParticleTypes.field_218422_X;sound=SoundEvents.field_187561_bM;break;
                case "ice_arrow":special=SNOW.get();sound=SoundEvents.field_187807_fF;break;
                case "fire_arrow":special=ParticleTypes.field_197594_E;sound=SoundEvents.field_187646_bt;break;
            }
            if(sound!=null)w.func_184133_a(null,new BlockPos(pos),sound,SoundCategory.BLOCKS,.5F,2.6F+(w.field_73012_v.nextFloat()-w.field_73012_v.nextFloat())*.8F);
            if(special!=null)w.func_195598_a(special,pos.field_72450_a,pos.field_72448_b+.25,pos.field_72449_c,8,.28,.1,.28,.025);
            w.func_195598_a(new ItemParticleData(ParticleTypes.field_197591_B,func_184550_j()),pos.field_72450_a,pos.field_72448_b,pos.field_72449_c,16,.08,.08,.08,.045);
        }
        void flame(BlockPos p,BlockPos edge,BlockState state){
            World w=field_70170_p;
            Block b=state.func_177230_c();
            if(b==Blocks.field_150432_aD||b==Blocks.field_185778_de)w.func_175656_a(p,Blocks.field_150355_j.func_176223_P());
            else if(b==Blocks.field_150403_cj)w.func_175656_a(p,Blocks.field_150432_aD.func_176223_P());
            else if(b==Blocks.field_196604_cC||b==Blocks.field_150433_aE)w.func_217377_a(p,false);
            else if(BullseyeSettings.FIRE.get()&&allowed(edge)&&w.func_180495_p(edge).func_196958_f()&&Blocks.field_150480_ab.func_176223_P().func_196955_c(w,edge))
                w.func_175656_a(edge,Blocks.field_150480_ab.func_176223_P());
        }
        void freeze(BlockPos p,BlockState state){
            World w=field_70170_p;
            if(state.func_203425_a(Blocks.field_150432_aD))w.func_175656_a(p,Blocks.field_150403_cj.func_176223_P());
            BlockPos up=p.func_177984_a();
            if(allowed(up)&&w.func_180495_p(up).func_196958_f()&&Blocks.field_150433_aE.func_176223_P().func_196955_c(w,up))
                w.func_175656_a(up,Blocks.field_150433_aE.func_176223_P());
        }
        void trail(){
            IParticleData type=null;
            switch(kind.name){
                case "fire_arrow":type=ParticleTypes.field_197631_x;break;
                case "ice_arrow":type=SNOW.get();break;
                case "lightning_arrow":type=ParticleTypes.field_197629_v;break;
                case "bomb_arrow":type=ParticleTypes.field_197601_L;break;
                default:return;
            }
            Vector3d v=func_213322_ci();
            for(int i=0;i<8;i++)field_70170_p.func_195594_a(type,func_226277_ct_()+v.field_72450_a*i/8,func_226278_cu_()+v.field_72448_b*i/8,func_226281_cx_()+v.field_72449_c*i/8,0,0,0);
        }
        // 以连续飞行线段检测源方块，避免高速飞箭跳过仅一格宽的水面。
        boolean liquid(Vector3d from,Vector3d to){
            boolean ice=kind.name.equals("ice_arrow"),fire=kind.name.equals("fire_arrow");
            if(!ice&&!fire&&!kind.name.equals("extinguishing_arrow"))return false;
            World w=field_70170_p;
            BlockRayTraceResult hit=w.func_217299_a(new RayTraceContext(from,to,RayTraceContext.BlockMode.COLLIDER,RayTraceContext.FluidMode.SOURCE_ONLY,this));
            if(hit.func_216346_c()!=RayTraceResult.Type.BLOCK)return false;
            BlockPos p=hit.func_216350_a();
            BlockState state=w.func_180495_p(p);
            if(!state.func_203425_a(ice||fire?Blocks.field_150355_j:Blocks.field_150353_l)||!state.func_204520_s().func_206889_d()||!allowed(p))return false;
            if(ice){
                w.func_180501_a(p,Blocks.field_185778_de.func_176223_P(),2);
                w.func_205220_G_().func_205360_a(p,Blocks.field_185778_de,60+w.field_73012_v.nextInt(61));
            }else if(!fire)w.func_175656_a(p,Blocks.field_150343_Z.func_176223_P());
            impact(hit.func_216347_e());func_70106_y();return true;
        }
        @Override public void func_70071_h_(){
            if(!field_70254_i&&func_70089_S()){
                if(field_70170_p.field_72995_K)trail();
                else if(liquid(func_213303_ch(),func_213303_ch().func_178787_e(func_213322_ci())))return;
            }
            super.func_70071_h_();
        }
    }
}

