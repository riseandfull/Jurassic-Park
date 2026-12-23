package local.jurassic;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.merchant.villager.VillagerEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileItemEntity;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.*;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import static local.jurassic.Jurassic.*;

final class Behaviour {
    static final ForgeConfigSpec.Builder CONFIG=new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.BooleanValue HUNGRY=CONFIG.comment("野生食肉恐龙只在饥饿时捕猎").define("huntWhenHungry",false);
    static final ForgeConfigSpec.BooleanValue SPAWN=CONFIG.comment("在新生成的适宜群系自然生成恐龙").define("dinosaurSpawning",false);
    static final ForgeConfigSpec.BooleanValue GRAZE=CONFIG.comment("植物食性恐龙会吃掉附近草丛和远古植物，仍须开启 mobGriefing").define("grazing",true);
    static final ForgeConfigSpec.BooleanValue BLOOM=CONFIG.comment("允许远古植物、泥炭及苔藓的自然分布").define("ancientPlants",true);
    static final ForgeConfigSpec.BooleanValue fossilGeneration=CONFIG.comment("生成恐龙化石矿层").define("fossilGeneration",true);
    static final ForgeConfigSpec.BooleanValue nestFossilGeneration=CONFIG.comment("生成巢穴化石").define("nestFossilGeneration",true);
    static final ForgeConfigSpec.BooleanValue trackwayGeneration=CONFIG.comment("生成足迹化石").define("trackwayGeneration",true);
    static final ForgeConfigSpec.BooleanValue plantFossilGeneration=CONFIG.comment("生成植物化石与煤层共生矿").define("plantFossilGeneration",true);
    static final ForgeConfigSpec.BooleanValue amberGeneration=CONFIG.comment("生成琥珀矿").define("amberGeneration",true);
    static final ForgeConfigSpec.BooleanValue gypsumGeneration=CONFIG.comment("生成石膏矿").define("gypsumGeneration",true);
    static final ForgeConfigSpec.BooleanValue petrifiedTreeGeneration=CONFIG.comment("生成硅化树干").define("petrifiedTreeGeneration",true);
    static final ForgeConfigSpec.BooleanValue mossGeneration=CONFIG.comment("生成苔藓").define("mossGeneration",true);
    static final ForgeConfigSpec.BooleanValue peatGeneration=CONFIG.comment("生成泥炭").define("peatGeneration",true);
    static final ForgeConfigSpec.BooleanValue flowerGeneration=CONFIG.comment("生成远古花卉").define("flowerGeneration",true);
    static final ForgeConfigSpec.BooleanValue gracilariaGeneration=CONFIG.comment("生成江蓠海藻").define("gracilariaGeneration",true);
    static final ForgeConfigSpec.BooleanValue YIELD=CONFIG.comment("普通化石研磨存在失败率，新鲜骨骼始终成功").define("classicFossilYield",true);
    static final ForgeConfigSpec.BooleanValue MATE=CONFIG.comment("仅允许不同性别成体繁育").define("requireOppositeSex",true);
    static final RegistryObject<EntityType<Venom>> VENOM=TYPES.register("venom",()->EntityType.Builder.<Venom>func_220322_a(Venom::new,EntityClassification.MISC).func_220321_a(.25f,.25f).func_233606_a_(6).func_233608_b_(2).func_206830_a(ID+":venom"));
    static void init(){ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON,CONFIG.build());}
    static final class Venom extends ProjectileItemEntity {
        Venom(EntityType<? extends Venom> t,World w){super(t,w);}
        Venom(World w,Dino d){super(VENOM.get(),d,w);}
        @Override public net.minecraft.network.IPacket<?> func_213297_N(){return net.minecraftforge.fml.network.NetworkHooks.getEntitySpawningPacket(this);}
        @Override protected Item func_213885_i(){return Items.field_151123_aH;}
        @Override protected void func_70227_a(RayTraceResult result){
            if(field_70170_p.field_72995_K)return;
            Entity shooter=func_234616_v_();
            if(result instanceof EntityRayTraceResult&&shooter instanceof Dino){
                Entity victim=((EntityRayTraceResult)result).func_216348_a();
                if(victim instanceof LivingEntity&&!((Dino)shooter).life.friendly(victim)&&victim.func_70097_a(DamageSource.func_76356_a(this,shooter),4)){
                    LivingEntity target=(LivingEntity)victim;
                    target.func_195064_c(new EffectInstance(Effects.field_76440_q,300,1,false,false));
                    target.func_195064_c(new EffectInstance(Effects.field_76431_k,300,1,false,false));
                }
            }
            field_70170_p.func_72960_a(this,(byte)3);func_70106_y();
        }
        @Override public void func_70103_a(byte event){
            if(event==3)for(int i=0;i<10;i++)field_70170_p.func_195594_a(net.minecraft.particles.ParticleTypes.field_197592_C,func_226277_ct_(),func_226278_cu_(),func_226281_cx_(),field_70146_Z.nextGaussian()*.08,.03,field_70146_Z.nextGaussian()*.08);
            else super.func_70103_a(event);
        }
    }
    static boolean valid(Dino d,LivingEntity e){
        if(e==null||e.field_70170_p!=d.field_70170_p||!e.func_70089_S()||d.life.friendly(e)||d.func_70068_e(e)>1024||e.func_175149_v())return false;
        if(e instanceof PlayerEntity&&(d.field_70170_p.func_175659_aa()==Difficulty.PEACEFUL||((PlayerEntity)e).field_71075_bZ.field_75098_d))return false;
        return !(e instanceof Dino)||!((Dino)e).life.dead();
    }
    // 旧版按恐龙种类登记猎物。危险感知与捕猎共用同一张表，睡觉和逃跑不依赖视线。
    static boolean hunts(Dino hunter,Dino animal){
        if(!hunter.k.carnivore||hunter.k==animal.k||hunter.life.dead()||hunter.life.friendly(animal))return false;
        return hunter.k==Kind.TYRANNOSAURUS||animal.k!=Kind.BRACHIOSAURUS&&animal.k!=Kind.TYRANNOSAURUS;
    }
    static MobEntity danger(Dino d){
        if(d.life.dead())return null;
        double x=d.func_226277_ct_(),y=d.func_226278_cu_(),z=d.func_226281_cx_();
        AxisAlignedBB area=new AxisAlignedBB(x-10,y-5,z-10,x+10,y+5,z+10);
        MobEntity nearest=null;double best=Double.MAX_VALUE;
        for(MobEntity other:d.field_70170_p.func_217357_a(MobEntity.class,area)){
            if(other==d||!other.func_70089_S()||other instanceof Dino&&((Dino)other).life.dead())continue;
            if(other.func_70638_az()!=d&&d.func_110144_aD()!=other&&!(other instanceof Dino&&hunts((Dino)other,d)))continue;
            double distance=d.func_70068_e(other);
            if(distance<best){nearest=other;best=distance;}
        }
        return nearest;
    }
    static void warnHerd(Dino d,MobEntity threat){
        if(d.k!=Kind.GALLIMIMUS||threat==null||d.life.dead())return;
        // 2.0.2 只给似鸡龙启用 FleeEntityAI。受命留在原处的个体仍会警戒。
        for(Dino member:d.field_70170_p.func_217357_a(Dino.class,d.func_174813_aQ().func_186662_g(16))){
            Life l=member.life;
            if(member.k!=d.k||l.dead()||!Objects.equals(l.owner,d.life.owner)||l.friendly(threat))continue;
            if(l.leader!=null&&d.life.leader!=null&&l.leader!=d.life.leader)continue;
            if(l.threat==threat&&l.avoid>50)continue;
            l.wake();if(l.order==Life.SIT)continue;
            l.avoid=Math.max(l.avoid,100);l.threat=threat;
            member.func_70624_b(null);
        }
    }
    // 幼体按食性接受食物引导。沿用原版 TemptGoal 的选择、距离、速度与惊吓判定。
    static final class Lure extends net.minecraft.entity.ai.goal.TemptGoal{
        final Dino dinosaur;
        Lure(Dino d){
            super(d,.6,net.minecraft.item.crafting.Ingredient.func_199804_a(d.k.feed()),!d.k.carnivore);
            dinosaur=d;
        }
        @Override protected boolean func_188508_a(ItemStack stack){
            return Feeding.value(stack,dinosaur.k.carnivore)>0;
        }
        boolean eligible(){
            return dinosaur.life.get(Dino.GROWN)<500&&!dinosaur.life.locked()&&dinosaur.life.avoid==0&&dinosaur.func_70638_az()==null;
        }
        @Override public boolean func_75250_a(){return eligible()&&super.func_75250_a();}
        @Override public boolean func_75253_b(){return eligible()&&super.func_75253_b();}
    }
    static boolean prey(Dino d,LivingEntity e){
        if(!valid(d,e)||!d.func_70685_l(e))return false;
        if(e instanceof Dino)return hunts(d,(Dino)e);
        return e instanceof AnimalEntity||e instanceof VillagerEntity||e instanceof PlayerEntity||d.k==Kind.TYRANNOSAURUS&&e instanceof IMob;
    }
    static void alarm(Dino d,LivingEntity attacker){
        if(!valid(d,attacker))return;
        double r=d.life.stage()<=1?24:14;
        for(Dino a:d.field_70170_p.func_217357_a(Dino.class,d.func_174813_aQ().func_186662_g(r))){
            if(a.k!=d.k||a.life.dead()||a.life.order==Life.SIT||!valid(a,attacker))continue;
            a.life.wake();
            if(a.k==Kind.GALLIMIMUS||a.life.stage()<2||a.k==Kind.PARASAUROLOPHUS&&d.life.stage()>=2){
                a.life.avoid=160;a.life.threat=attacker;a.func_70624_b(null);
            }else if(a==d||d.life.stage()<2||a.k.carnivore)a.func_70624_b(attacker);
        }
    }
    static void social(Dino d){
        Life l=d.life;
        PlayerEntity p=l.master();
        if(p!=null&&l.defender()&&l.stage()>1&&p.func_70068_e(d)<1024){
            LivingEntity danger=p.func_70643_av(),enemy=p.func_110144_aD();
            if(valid(d,danger)&&p.field_70173_aa-p.func_142015_aE()<100)d.func_70624_b(danger);
            else if(valid(d,enemy)&&p.field_70173_aa-p.func_142013_aG()<100)d.func_70624_b(enemy);
        }
        LivingEntity t=d.func_70638_az();
        if(!valid(d,t)||l.avoid>0){if(t!=null)d.func_70624_b(null);t=null;}
        if(t!=null||l.avoid>0)return;
        if(l.order==Life.WANDER&&(l.leader==null||!l.leader.func_70089_S()||l.leader.life.dead()||d.func_70068_e(l.leader)>625||d.field_70173_aa%100==0)){
            List<Dino> group=d.field_70170_p.func_175647_a(Dino.class,d.func_174813_aQ().func_186662_g(22),
                a->a.k==d.k&&!a.life.dead()&&a.life.order==Life.WANDER&&Objects.equals(a.life.owner,l.owner));
            group.sort(Comparator.comparingInt((Dino a)->-a.life.get(Dino.GROWN)).thenComparingInt(a->a.func_145782_y()));
            int index=group.indexOf(d),cap=Life.HERD[l.key];
            l.leader=index<=0?d:group.get(index/cap*cap);
        }
        if(!d.k.carnivore||l.owner!=null||l.stage()<2||HUNGRY.get()&&!d.appetite.hungry())return;
        if(l.leader!=null&&valid(d,l.leader.func_70638_az())){d.func_70624_b(l.leader.func_70638_az());return;}
        double dist=256;LivingEntity choice=null;
        for(LivingEntity e:d.field_70170_p.func_217357_a(LivingEntity.class,d.func_174813_aQ().func_186662_g(16))){
            double dd=d.func_70068_e(e);
            if(dd<dist&&prey(d,e)){choice=e;dist=dd;}
        }
        if(choice!=null)d.func_70624_b(choice);
    }
    static void special(Dino d){
        Life l=d.life;
        LivingEntity t=d.func_70638_az();
        if(!valid(d,t))return;
        double distance=d.func_70032_d(t);
        if(d.k==Kind.DILOPHOSAURUS&&distance>=2.5&&distance<=10&&d.func_70685_l(t)){
            d.func_70671_ap().func_75651_a(t,30,30);
            if(l.attackDelay==0){l.attackDelay=40;l.action(Life.SPIT);}
            if(l.attackDelay==32){
                Venom v=new Venom(d.field_70170_p,d);
                v.func_70186_c(t.func_226277_ct_()-v.func_226277_ct_(),t.func_226280_cw_()-v.func_226278_cu_()+distance*.085,t.func_226281_cx_()-v.func_226281_cx_(),1.4f,2);
                d.field_70170_p.func_217376_c(v);
            }
        }
        if(d.k==Kind.VELOCIRAPTOR){
            if(distance>=5&&distance<=6&&d.func_233570_aj_()&&l.attackDelay==0&&d.func_70685_l(t)){
                l.attackDelay=45;l.action(Life.PREPARE);d.func_70661_as().func_75499_g();
            }
            if(l.attackDelay==37&&d.func_233570_aj_()&&distance<9){
                Vector3d v=t.func_213303_ch().func_178787_e(t.func_213322_ci().func_186678_a(4)).func_178788_d(d.func_213303_ch());
                d.func_213293_j(v.field_72450_a*.16,.46+Math.max(-.08,Math.min(.2,v.field_72448_b*.08)),v.field_72449_c*.16);
                d.field_70160_al=true;l.action(Life.LEAP);
            }
            if(l.attackDelay<34&&l.attackDelay>20&&l.get(Dino.ACTION)==Life.LEAP&&d.func_233570_aj_())l.action(Life.LAND);
        }
    }
    static final class Direct extends Goal{
        final Dino d;
        Direct(Dino d){this.d=d;func_220684_a(EnumSet.of(Flag.MOVE,Flag.LOOK,Flag.JUMP));}
        @Override public boolean func_75250_a(){
            Life l=d.life;
            return !d.func_70090_H()&&(l.locked()||l.avoid>0||l.get(Dino.ACTION)==Life.PREPARE||l.get(Dino.ACTION)==Life.SPIT);
        }
        @Override public void func_75249_e(){d.func_70661_as().func_75499_g();}
        @Override public void func_75246_d(){
            Life l=d.life;
            if(l.avoid>0&&l.threat!=null&&d.field_70173_aa%10==0){
                Vector3d v=d.func_213303_ch().func_178788_d(l.threat.func_213303_ch()).func_72432_b().func_186678_a(9);
                d.func_70661_as().func_75492_a(d.func_226277_ct_()+v.field_72450_a,d.func_226278_cu_(),d.func_226281_cx_()+v.field_72449_c,1.4);
            }else if(l.locked())d.func_70661_as().func_75499_g();
        }
    }
    static final class Follow extends Goal{
        final Dino d;LivingEntity leader;final boolean owner;
        Follow(Dino d,boolean owner){this.d=d;this.owner=owner;func_220684_a(EnumSet.of(Flag.MOVE));}
        @Override public boolean func_75250_a(){
            Life l=d.life;
            if(l.locked()||d.func_70638_az()!=null||l.order!=(owner?Life.FOLLOW:Life.WANDER))return false;
            leader=owner?l.master():l.leader;
            if(leader==null||leader==d||!leader.func_70089_S()||leader.field_70170_p!=d.field_70170_p)return false;
            return d.func_70068_e(leader)>Math.pow((owner?3:6)+d.func_213311_cf(),2);
        }
        @Override public void func_75246_d(){if(d.field_70173_aa%10==0)d.func_70661_as().func_75497_a(leader,owner?1.15:.95);}
        @Override public void func_75251_c(){d.func_70661_as().func_75499_g();}
    }
    static final class Forage extends Goal{
        final Dino d;BlockPos grass;Dino body;int retry,age;
        Forage(Dino d){this.d=d;func_220684_a(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        boolean edible(BlockPos p){
            World w=d.field_70170_p;if(!w.func_175667_e(p))return false;
            Block b=w.func_180495_p(p).func_177230_c();
            return b==Blocks.field_150349_c||b==Blocks.field_196554_aH||b==Blocks.field_196804_gh||b instanceof Lab.Paleo||b instanceof Botany.Tall||b instanceof Botany.Crop;
        }
        @Override public boolean func_75250_a(){
            if(d.life.locked()||d.field_70173_aa<retry||!d.appetite.hungry())return false;
            retry=d.field_70173_aa+50;age=0;grass=null;body=null;
            if(d.k.carnivore){
                double best=256;
                for(Dino other:d.field_70170_p.func_217357_a(Dino.class,d.func_174813_aQ().func_186662_g(16))){
                    if(other!=d&&other.life.dead()&&d.func_70068_e(other)<best){body=other;best=d.func_70068_e(other);}
                }
                return body!=null;
            }
            if(!GRAZE.get()||!net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(d.field_70170_p,d))return false;
            for(int i=0;i<96;i++){
                Random r=d.func_70681_au();BlockPos p=d.func_233580_cy_().func_177982_a(r.nextInt(17)-8,r.nextInt(3)-1,r.nextInt(17)-8);
                if(edible(p)){grass=p;return true;}
            }
            return false;
        }
        @Override public boolean func_75253_b(){return age<210&&d.appetite.hungry()&&(body!=null?body.func_70089_S()&&body.life.dead():grass!=null&&edible(grass));}
        @Override public void func_75246_d(){
            if(grass==null&&body==null)return;
            Vector3d p=body==null?Vector3d.func_237489_a_(grass):body.func_213303_ch();
            if(d.func_195048_a(p)<=d.appetite.reachSq()){
                if(body!=null)body.life.harvest(DamageSource.func_76358_a(d));
                else if(edible(grass)&&net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(d.field_70170_p,d)){
                    String n=d.field_70170_p.func_180495_p(grass).func_177230_c().getRegistryName().func_110623_a();
                    if(d.field_70170_p.func_225521_a_(grass,false,d)){d.appetite.eat(1300);Botany.effect(d,n);}
                }
                age=211;
            }else if(age++%16==0)d.func_70661_as().func_75492_a(p.field_72450_a,p.field_72448_b,p.field_72449_c,1);
        }
        @Override public void func_75251_c(){d.func_70661_as().func_75499_g();}
    }
}

