package local.survival;

import static local.survival.Survival.*;
import java.util.EnumSet;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.monster.*;
import net.minecraft.entity.player.*;
import net.minecraft.entity.projectile.*;
import net.minecraft.item.*;
import net.minecraft.particles.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraft.world.biome.MobSpawnInfo;
import net.minecraft.world.gen.Heightmap;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.world.BiomeLoadingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

public final class Frost {
    static final RegistryObject<EntityType<Freeze>> FREEZE=ENTITIES.register("freeze",()->EntityType.Builder.<Freeze>func_220322_a(Freeze::new,EntityClassification.MONSTER)
        .func_220321_a(.6f,1.8f).func_233606_a_(5).func_233608_b_(3).func_206830_a(ID+":freeze"));
    static final RegistryObject<EntityType<Ball>> BALL=ENTITIES.register("iceball",()->EntityType.Builder.<Ball>func_220322_a(Ball::new,EntityClassification.MISC)
        .func_220321_a(.3125f,.3125f).func_233606_a_(5).func_233608_b_(3).func_206830_a(ID+":iceball"));
    static void setup(IEventBus bus,IEventBus game){
        ITEMS.register("freeze_spawn_egg",()->new ForgeSpawnEggItem(FREEZE,15530740,4431811,prop()));
        bus.addListener(Frost::attributes);game.addListener(Frost::biome);
        bus.addListener((FMLCommonSetupEvent e)->e.enqueueWork(()->EntitySpawnPlacementRegistry.func_209343_a(FREEZE.get(),EntitySpawnPlacementRegistry.PlacementType.ON_GROUND,
            Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,MonsterEntity::func_223325_c)));
    }
    static void attributes(EntityAttributeCreationEvent event){
        event.put(FREEZE.get(),BlazeEntity.func_234276_m_().func_233815_a_(Attributes.field_233821_d_,.23)
            .func_233815_a_(Attributes.field_233823_f_,3).func_233815_a_(Attributes.field_233819_b_,48).func_233813_a_());
    }
    static void biome(BiomeLoadingEvent event){
        String name=String.valueOf(event.getName());
        if(name.equals("minecraft:snowy_tundra")||name.equals("minecraft:snowy_mountains"))
            event.getSpawns().getSpawner(EntityClassification.MONSTER).add(new MobSpawnInfo.Spawners(FREEZE.get(),3,1,3));
    }
    public static final class Freeze extends BlazeEntity {
        Freeze(EntityType<? extends Freeze> type,World w){super(type,w);field_70728_aV=10;}
        @Override protected void func_184651_r(){
            field_70714_bg.func_75776_a(4,new Volley(this));
            field_70714_bg.func_75776_a(7,new RandomWalkingGoal(this,1));
            field_70714_bg.func_75776_a(8,new LookAtGoal(this,PlayerEntity.class,8));
            field_70714_bg.func_75776_a(8,new LookRandomlyGoal(this));
            field_70715_bh.func_75776_a(1,new HurtByTargetGoal(this));
            field_70715_bh.func_75776_a(2,new NearestAttackableTargetGoal<PlayerEntity>(this,PlayerEntity.class,true));
        }
        @Override public boolean func_230270_dK_(){return false;}
        @Override public void func_70636_d(){
            super.func_70636_d();
            if(field_70170_p.field_72995_K)field_70170_p.func_195594_a(ParticleTypes.field_197593_D,func_226277_ct_(),func_226278_cu_()+1,func_226281_cx_(),0,0,0);
        }
        @Override protected void func_213333_a(DamageSource source,int looting,boolean player){
            if(player){
                int n=field_70146_Z.nextInt(2+looting);
                if(n>0)func_70099_a(new ItemStack(TrailItems.ROD.get(),n),0);
            }
        }
        void fire(LivingEntity target){
            double spread=Math.sqrt(Math.sqrt(func_70068_e(target)))*.5;
            double x=target.func_226277_ct_()-func_226277_ct_()+field_70146_Z.nextGaussian()*spread;
            double z=target.func_226281_cx_()-func_226281_cx_()+field_70146_Z.nextGaussian()*spread;
            double y=target.func_226278_cu_()+target.func_213302_cg()/2-func_226278_cu_()-func_213302_cg()/2;
            Ball ball=new Ball(this,x,y,z);ball.func_70107_b(func_226277_ct_(),func_226278_cu_()+func_213302_cg()/2+.5,func_226281_cx_());
            field_70170_p.func_217379_c(1009,func_233580_cy_(),0);field_70170_p.func_217376_c(ball);
        }
    }
    static final class Volley extends Goal {
        final Freeze mob;int stage,wait;
        Volley(Freeze mob){this.mob=mob;func_220684_a(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean func_75250_a(){LivingEntity t=mob.func_70638_az();return t!=null&&t.func_70089_S();}
        @Override public void func_75249_e(){stage=0;}
        @Override public void func_75246_d(){
            LivingEntity t=mob.func_70638_az();if(t==null)return;
            double d=mob.func_70068_e(t);wait--;
            if(d<4||d>=256){
                if(d<4&&wait<=0){wait=20;mob.func_70652_k(t);}
                mob.func_70605_aq().func_75642_a(t.func_226277_ct_(),t.func_226278_cu_(),t.func_226281_cx_(),1);
            }else{
                if(wait<=0){
                    if(++stage==1)wait=60;
                    else if(stage<=4){wait=6;mob.fire(t);}
                    else{wait=100;stage=0;}
                }
                mob.func_70671_ap().func_75651_a(t,10,10);
            }
        }
    }
    public static final class Ball extends DamagingProjectileEntity implements IRendersAsItem {
        Ball(EntityType<? extends Ball> type,World w){super(type,w);}
        Ball(LivingEntity mob,double x,double y,double z){super(BALL.get(),mob,x,y,z,mob.field_70170_p);}
        @Override public ItemStack func_184543_l(){return new ItemStack(TrailItems.CHARGE.get());}
        @Override protected boolean func_184564_k(){return false;}
        @Override protected IParticleData func_195057_f(){return ParticleTypes.field_197593_D;}
        @Override protected void func_70227_a(RayTraceResult hit){
            if(field_70170_p.field_72995_K)return;
            if(hit instanceof EntityRayTraceResult)((EntityRayTraceResult)hit).func_216348_a().func_70097_a(DamageSource.field_76377_j,5);
            func_70106_y();
        }
    }
}
