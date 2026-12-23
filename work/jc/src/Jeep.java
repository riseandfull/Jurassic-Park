package local.jurassic;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.*;
import net.minecraft.world.*;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.network.NetworkHooks;
import static local.jurassic.Jurassic.*;

public final class Jeep extends Entity {
    static final RegistryObject<EntityType<Jeep>> TYPE=TYPES.register("jeep_wrangler",()->EntityType.Builder.<Jeep>func_220322_a(Jeep::new,EntityClassification.MISC).func_220321_a(2.45f,2f).setTrackingRange(12).setUpdateInterval(1).setShouldReceiveVelocityUpdates(true).func_206830_a(ID+":jeep_wrangler"));
    static void init(){
        for(String n:new String[]{"car_tire","car_chassis","car_seats","car_windscreen","car_engine_system","unfinished_car"})add(n,()->new Item(props()));
        add("jeep_wrangler",Kit::new);
    }
    static final class Kit extends Item {
        Kit(){super(props().func_200917_a(1));}
        @Override public ActionResultType func_195939_a(ItemUseContext c){
            World w=c.func_195991_k();
            if(w.field_72995_K)return ActionResultType.SUCCESS;
            PlayerEntity p=c.func_195999_j();
            BlockPos b=c.func_195995_a().func_177972_a(c.func_196000_l());
            if(p==null||!w.func_175660_a(p,b))return ActionResultType.FAIL;
            Jeep car=TYPE.get().func_200721_a(w);
            car.func_70012_b(b.func_177958_n()+.5,b.func_177956_o(),b.func_177952_p()+.5,p.field_70177_z,0);
            if(!w.func_226669_j_(car)||!w.func_217376_c(car))return ActionResultType.FAIL;
            if(!p.func_184812_l_())c.func_195996_i().func_190918_g(1);
            return ActionResultType.CONSUME;
        }
    }
    static final RegistryObject<SoundEvent> ENGINE=sound("car_move");
    float health=40,repair,wheel,turn,spin;
    int delay;
    boolean loop;
    int steps;
    float goalYaw; double goalX,goalY,goalZ;
    Jeep(EntityType<? extends Jeep> t,World w){super(t,w);field_70138_W=1.5F;func_189654_d(true);}
    @Override protected void func_70088_a(){}
    @Override protected void func_70037_a(CompoundNBT n){health=n.func_74764_b("Health")?n.func_74760_g("Health"):40;repair=n.func_74760_g("HealAmount");delay=n.func_74762_e("HealDelay");}
    @Override protected void func_213281_b(CompoundNBT n){n.func_74776_a("Health",health);n.func_74776_a("HealAmount",repair);n.func_74768_a("HealDelay",delay);}
    @Override public IPacket<?> func_213297_N(){return NetworkHooks.getEntitySpawningPacket(this);}
    @Override public boolean func_70067_L(){return !field_70128_L;}
    @Override public boolean func_70104_M(){return true;}
    @Override protected boolean func_184219_q(Entity p){return func_184188_bt().size()<4;}
    @Override public void func_184232_k(Entity p){
        int seat=func_184188_bt().indexOf(p);if(seat<0)return;
        double x=(seat%2==0?-.5:.5),z=seat<2?.35:-1.32,r=Math.toRadians(field_70177_z);
        p.func_70107_b(func_226277_ct_()+x*Math.cos(r)-z*Math.sin(r),func_226278_cu_()+(seat<2?.80:1.05)+p.func_70033_W(),func_226281_cx_()+z*Math.cos(r)+x*Math.sin(r));
    }
    @Override public ActionResultType func_184230_a(PlayerEntity p,Hand h){
        if(p.func_175149_v()||p.func_225608_bj_())return ActionResultType.PASS;
        if(!field_70170_p.field_72995_K){
            if(p.func_184586_b(h).func_77973_b()==Items.field_151042_j&&health<40){
                health=Math.min(40,health+10);if(!p.func_184812_l_())p.func_184586_b(h).func_190918_g(1);
                Genetics.tip(p,"车况 "+(int)health+"/40");return ActionResultType.CONSUME;
            }
            if(!p.func_184220_m(this))return ActionResultType.FAIL;
            Genetics.tip(p,func_184188_bt().get(0)==p?"驾驶位 · W/S 前进倒车，A/D 转向，潜行离车":"乘客位 · 潜行离车");
        }
        return ActionResultType.SUCCESS;
    }
    @Override public boolean func_70097_a(DamageSource src,float amount){
        if(field_70128_L||func_180431_b(src))return false;
        if(field_70170_p.field_72995_K)return true;
        boolean player=src.func_76346_g() instanceof PlayerEntity;
        boolean creative=player&&((PlayerEntity)src.func_76346_g()).func_184812_l_();
        if(player){amount*=10;repair+=amount;delay=40;}health-=amount;
        if(health<=0||creative){
            func_184226_ay();
            if(!creative&&field_70170_p.func_82736_K().func_223586_b(GameRules.field_223604_g))func_199703_a(item("jeep_wrangler"));
            func_70106_y();
        }
        return true;
    }
    @Override public void func_180426_a(double x,double y,double z,float yaw,float pitch,int n,boolean teleport){
        goalX=x;goalY=y;goalZ=z;goalYaw=yaw;steps=teleport?1:Math.max(1,Math.min(n,3));
    }
    @Override public void func_70071_h_(){
        super.func_70071_h_();
        if(field_70170_p.field_72995_K){
            if(!loop){Engine.play(this);loop=true;}
            float distance=0;
            if(steps>0){
                turn=MathHelper.func_76142_g(goalYaw-field_70177_z)/steps;
                field_70177_z+=turn;
                double dx=(goalX-func_226277_ct_())/steps,dz=(goalZ-func_226281_cx_())/steps;
                distance=(float)(dz*Math.cos(Math.toRadians(field_70177_z))-dx*Math.sin(Math.toRadians(field_70177_z)))*2;
                func_70107_b(func_226277_ct_()+dx,func_226278_cu_()+(goalY-func_226278_cu_())/steps,func_226281_cx_()+dz);
                steps--;
            }else turn=0;
            spin+=(distance-spin)*.4f;wheel+=spin;
            return;
        }
        if(delay>0)delay--;
        else if(repair>0){float n=Math.min(1,repair);health=Math.min(40,health+n);repair-=n;}
        // 原版骑乘输入由服务端接收，只有驾驶位能控制车辆。
        Entity driver=func_184188_bt().isEmpty()?null:func_184188_bt().get(0);
        double power=0;
        if(driver instanceof PlayerEntity&&!func_70090_H()){ 
            PlayerEntity p=(PlayerEntity)driver;
            float steer=Math.signum(p.field_70702_br);
            power=p.field_191988_bg>0?.1:p.field_191988_bg<0?-.05:steer!=0?.05:0;
            field_70177_z-=26f*power*steer;
        }
        Vector3d v=func_213322_ci();double r=Math.toRadians(field_70177_z);
        func_213293_j((v.field_72450_a-Math.sin(r)*power)*.85,(v.field_72448_b-.1)*.85,(v.field_72449_c+Math.cos(r)*power)*.85);
        func_213315_a(MoverType.SELF,func_213322_ci());
    }
    static final class Engine extends net.minecraft.client.audio.TickableSound{
        final Jeep car;
        Engine(Jeep car){super(ENGINE.get(),SoundCategory.BLOCKS);this.car=car;field_147659_g=true;func_73660_a();}
        static void play(Jeep car){net.minecraft.client.Minecraft.func_71410_x().func_147118_V().func_147682_a(new Engine(car));}
        @Override public void func_73660_a(){
            if(!car.func_70089_S()||car.field_70170_p!=net.minecraft.client.Minecraft.func_71410_x().field_71441_e){car.loop=false;func_239509_o_();return;}
            field_147660_d=car.func_226277_ct_();field_147661_e=car.func_226278_cu_();field_147658_f=car.func_226281_cx_();
            field_147662_b=Math.min(1,Math.abs(car.spin)*2+.001f);field_147663_c=.5f+field_147662_b*.5f;
        }
    }
    static final class Render extends net.minecraft.client.renderer.entity.EntityRenderer<Jeep>{
        final Client.Body model=new Client.Body("jeep_wrangler");
        Render(net.minecraft.client.renderer.entity.EntityRendererManager m){super(m);field_76989_e=1.1f;}
        @Override public ResourceLocation func_110775_a(Jeep car){return new ResourceLocation(ID,"textures/entity/jeep_wrangler.png");}
        @Override public void func_225623_a_(Jeep car,float yaw,float part,com.mojang.blaze3d.matrix.MatrixStack m,net.minecraft.client.renderer.IRenderTypeBuffer buf,int light){
            model.func_225597_a_(null,0,0,0,0,0);
            for(Client.Part p:model.parts){
                if(p.name.startsWith("wheel holder"))p.bone.field_78795_f=car.wheel-car.spin*(1-part);
                if(p.name.equals("wheel holder front"))p.bone.field_78796_g=car.turn*.05f;
                if(p.name.equals("steering wheel main"))p.bone.field_78808_h=-car.turn*.27f;
            }
            m.func_227860_a_();m.func_227861_a_(0,1.5,0);
            m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(180-yaw));
            m.func_227862_a_(-1,-1,1);
            model.func_225598_a_(m,buf.getBuffer(net.minecraft.client.renderer.RenderType.func_228644_e_(func_110775_a(car))),light,net.minecraft.client.renderer.texture.OverlayTexture.field_229196_a_,1,1,1,1);
            m.func_227865_b_();super.func_225623_a_(car,yaw,part,m,buf,light);
        }
    }
}

