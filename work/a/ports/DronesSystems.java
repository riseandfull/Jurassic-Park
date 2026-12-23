package jurassic.local;
import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.*;
import net.minecraft.entity.projectile.*;
import net.minecraft.item.*;
import net.minecraft.block.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.Tags;
import net.minecraftforge.fml.network.*;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import static jurassic.local.Drones.*;
import static jurassic.local.DronesFrame.*;

final class DronesSystems {
    final Copter d;
    final DronesFrame f;
    int lastSteer=-200,keys,monsters,oreCount,animals,players,remaining,seekIndex;
    BlockPos closestOre,skip;
    LivingEntity enemy;
    DronesSystems(Copter drone){d=drone;f=d.frame;}
    static final SimpleChannel WIRE=NetworkRegistry.newSimpleChannel(new ResourceLocation("drones","pilot"),()->"1","1"::equals,"1"::equals);
    static class Stick{
        final int id,keys;
        Stick(int i,int mask){id=i;keys=mask;}
    }
    static class Change{
        final int window;final String name;
        Change(int id,String n){window=id;name=n;}
    }
    static void init(){
        WIRE.registerMessage(0,Stick.class,(m,b)->{b.writeInt(m.id);b.writeByte(m.keys);},b->new Stick(b.readInt(),b.readUnsignedByte()),(m,c)->{
            NetworkEvent.Context ctx=c.get();ServerPlayerEntity p=ctx.getSender();
            if(p!=null)ctx.enqueueWork(()->{
                Entity e=p.field_70170_p.func_73045_a(m.id);
                if(!(e instanceof Copter)||p.func_175149_v()||p.func_70068_e(e)>16384)return;
                Copter d=(Copter)e;ItemStack s=p.func_184614_ca();
                if(!p.func_110124_au().equals(d.owner)||s.func_77973_b()!=RADIO.get()||!s.func_77942_o()||!s.func_77978_p().func_186855_b("drone")||
                    !e.func_110124_au().equals(s.func_77978_p().func_186857_a("drone"))||!d.has("control")||d.mode!=2)return;
                d.systems.lastSteer=d.field_70173_aa;d.systems.keys=m.keys&127;
            });ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        WIRE.registerMessage(1,Change.class,(m,b)->{b.writeInt(m.window);b.func_211400_a(m.name,32);},b->new Change(b.readInt(),b.func_150789_c(32)),(m,c)->{
            NetworkEvent.Context ctx=c.get();ServerPlayerEntity p=ctx.getSender();
            if(p!=null)ctx.enqueueWork(()->{
                if(!(p.field_71070_bA instanceof DronesMenu)||p.func_175149_v())return;
                DronesMenu menu=(DronesMenu)p.field_71070_bA;
                if(menu.field_75152_c==m.window&&menu.kind==1&&menu.func_75145_c(p))menu.drone.frame.title(m.name);
            });ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    Vector3d steer(PlayerEntity p){
        if(d.field_70173_aa-lastSteer>12)return Vector3d.field_186680_a;
        int fw=(keys&1)-((keys>>1)&1),side=((keys>>2)&1)-((keys>>3)&1),up=((keys>>4)&1)-((keys>>5)&1);
        double speed=(keys&64)!=0?.23:2;
        Vector3d forward=Vector3d.func_189986_a(p.field_70125_A,p.field_70177_z);
        Vector3d left=Vector3d.func_189986_a(0,p.field_70177_z-90);
        return forward.func_186678_a(fw).func_178787_e(left.func_186678_a(side)).func_72441_c(0,up,0).func_72432_b().func_186678_a(speed);
    }
    void charge(ServerWorld w){
        BlockPos at=d.func_233580_cy_();
        if(d.battery<f.capacity()&&d.has("solar")&&w.func_226660_f_(at)){
            long time=Math.floorMod(w.func_72820_D(),24000L);
            double factor=Math.max(0,1-Math.abs(time-6000)/7000.0);
            f.spend(-d.level*7.5*factor*(w.func_72896_J()?.45:1));
        }
        if(d.battery<f.capacity()&&d.has("heat")){
            int r=2+d.level;double gain=0;
            for(int a=-r;a<=r;a++)for(int b=-r;b<=r;b++)for(int c=-r;c<=r;c++){
                int sq=a*a+b*b+c*c;if(sq>=r*r)continue;
                BlockPos q=at.func_177982_a(a,b,c);if(!w.func_175667_e(q))continue;
                Block block=w.func_180495_p(q).func_177230_c();
                int heat=block==Blocks.field_150353_l?3:block==Blocks.field_150480_ab?1:block==Blocks.field_222433_lV?2:0;
                if(heat>0)gain+=heat*(1-sq/(double)(r*r))/6;
            }
            f.spend(-gain);
        }
        ItemStack fuel=d.slots.func_70301_a(8);
        if(!fuel.func_190926_b()&&((repair(fuel.func_77973_b())>0&&d.hp<f.health())||
           (energy(fuel.func_77973_b())>0&&d.battery+Math.min(f.capacity(),energy(fuel.func_77973_b()))<=f.capacity())))f.apply(fuel,null);
        double dist=Math.sqrt(d.func_70092_e(d.base.func_177958_n()+.5,d.base.func_177956_o()+.5,d.base.func_177952_p()+.5));
        if(d.has("return")&&dist>2&&f.power>0&&d.battery<Math.max(f.capacity()/10.0,20+1.3*f.cost(false)*dist/(20*f.speed()))){
            f.area=false;d.cursor=-1;d.mode=4;
        }
    }
    void mark(PlayerEntity p,BlockPos q,boolean finish){
        if(d.rank("mine")==0||p.func_175149_v())return;
        if(!finish||f.corner1==null){
            f.corner1=q;f.corner2=null;f.area=false;d.target=null;d.cursor=-1;d.mode=0;
            tell(p,"已设矿区第一角，潜行右键选对角");return;
        }
        if(Math.abs(f.corner1.func_177958_n()-q.func_177958_n())>=64||Math.abs(f.corner1.func_177956_o()-q.func_177956_o())>=64||
            Math.abs(f.corner1.func_177952_p()-q.func_177952_p())>=64){tell(p,"各边最长 64 格，请重选对角");return;}
        f.corner2=q;start();tell(p,"矿区已设定 · 开始采掘");
    }
    void tell(PlayerEntity p,String s){p.func_146105_b(new StringTextComponent(s),true);}
    int width,depth,height;
    void start(){
        if(f.corner1==null||f.corner2==null||d.rank("mine")==0)return;
        width=Math.abs(f.corner1.func_177958_n()-f.corner2.func_177958_n())+1;
        height=Math.abs(f.corner1.func_177956_o()-f.corner2.func_177956_o())+1;
        depth=Math.abs(f.corner1.func_177952_p()-f.corner2.func_177952_p())+1;
        if(width>64||height>64||depth>64||width<=0||height<=0||depth<=0){f.area=false;return;}
        remaining=width*depth*height;seekIndex=0;skip=null;f.area=true;d.mode=0;d.target=null;d.cursor=-1;
    }
    static int weight(BlockState state){
        Block b=state.func_177230_c();
        if(b==Blocks.field_150346_d||b==Blocks.field_150349_c||b==Blocks.field_150351_n||b instanceof SandBlock)return 1;
        if(b==Blocks.field_150348_b||b==Blocks.field_150322_A||b==Blocks.field_150347_e)return 2;
        if(b==Blocks.field_150424_aL||b==Blocks.field_150425_aM)return 5;
        if(b==Blocks.field_150365_q)return 3;if(b==Blocks.field_150366_p)return 4;
        if(b==Blocks.field_150426_aN)return 6;if(b==Blocks.field_150369_x||b==Blocks.field_196766_fg)return 7;
        if(b==Blocks.field_150450_ax)return 8;if(b==Blocks.field_150352_o||b==Blocks.field_235334_I_)return 9;
        if(b==Blocks.field_150343_Z)return 10;if(b==Blocks.field_150482_ag||b==Blocks.field_150412_bA)return 11;
        if(state.func_235714_a_(Tags.Blocks.ORES))return 9;
        if(state.func_235714_a_(Tags.Blocks.STONE))return 2;
        return 100;
    }
    boolean mineable(ServerWorld w,BlockPos q){
        if(q==null||!w.func_175667_e(q)||!w.func_175723_af().func_177746_a(q))return false;
        BlockState state=w.func_180495_p(q);
        return !state.hasTileEntity()&&state.func_185887_b(w,q)>=0&&weight(state)<=d.rank("mine")*3;
    }
    // 逐层蛇形遍历。每次最多检查 256 格，进入未加载区块前暂停，绝不为无人机强制加载地形。
    void seek(ServerWorld w,PlayerEntity p){
        if(f.corner1==null||f.corner2==null||d.rank("mine")==0){f.area=false;return;}
        if(width==0)start();
        if(!f.area||d.battery<=0||f.power==0)return;
        if(d.mode==3&&d.target!=null&&mineable(w,d.target)){
            if(++f.delay<50)return;
            f.delay=0;d.mode=0;
        }
        int x=Math.min(f.corner1.func_177958_n(),f.corner2.func_177958_n()),z=Math.min(f.corner1.func_177952_p(),f.corner2.func_177952_p());
        int y=Math.max(f.corner1.func_177956_o(),f.corner2.func_177956_o());
        for(int n=0;n<256&&remaining>0;n++){
            int j=seekIndex,row=j/width%depth,col=j%width;
            BlockPos at=new BlockPos(x+((row&1)==0?col:width-1-col),y-j/width/depth,z+row);
            if(!w.func_175667_e(at)){d.mode=0;return;}
            seekIndex++;remaining--;
            if(!mineable(w,at)||!w.func_175660_a(p,at))continue;
            d.target=at;d.mode=3;f.delay=0;return;
        }
        if(remaining<=0){d.mode=0;d.target=null;f.area=false;tell(p,"本轮矿区扫描完成");}
    }
    void extract(ServerWorld w,PlayerEntity p){
        if(!f.area||d.mode!=3||d.target==null||!mineable(w,d.target))return;
        BlockPos q=d.target;
        if(d.func_70092_e(q.func_177958_n()+.5,q.func_177956_o()+.5,q.func_177952_p()+.5)>3.4)return;
        d.mine(w,p);
    }
    LivingEntity find(ServerWorld w,PlayerEntity owner,boolean stats){
        int r=stats?f.radius():8*d.level;
        double best=r*r;LivingEntity chosen=null;
        if(stats){monsters=0;players=0;animals=0;}
        for(LivingEntity obj:w.func_217357_a(LivingEntity.class,d.func_174813_aQ().func_186662_g(r))){
            if(!obj.func_70089_S()||d.func_184188_bt().contains(obj)||obj==owner)continue;
            if(!(obj instanceof IMob)){if(stats){if(obj instanceof PlayerEntity)players++;else animals++;}continue;}
            if(stats)monsters++;
            double dist=d.func_70068_e(obj);if(dist>=best)continue;
            if(w.func_217299_a(new RayTraceContext(d.func_174824_e(1),obj.func_174824_e(1),RayTraceContext.BlockMode.COLLIDER,RayTraceContext.FluidMode.NONE,d)).func_216346_c()==RayTraceResult.Type.MISS){
                best=dist;chosen=obj;
            }
        }
        return chosen;
    }
    void fire(ServerWorld w,PlayerEntity p){
        if(!d.has("shooting")||!f.autoFight)return;
        LivingEntity nearest=find(w,p,false);if(nearest==null)return;
        double energy=f.attack()*4*f.core*f.efficiency();if(d.battery<energy)return;
        ArrowEntity shot=new ArrowEntity(w,d.func_226277_ct_(),d.func_226278_cu_()+.3,d.func_226281_cx_());
        shot.func_212361_a(p);shot.field_70251_a=AbstractArrowEntity.PickupStatus.DISALLOWED;
        Vector3d diff=nearest.func_174824_e(1).func_178788_d(shot.func_213303_ch());
        shot.func_70186_c(diff.field_72450_a,diff.field_72448_b+.03*diff.func_72433_c(),diff.field_72449_c,1.8F,.6F);
        shot.func_70239_b(f.attack()/1.8);if(w.func_217376_c(shot)){f.spend(energy);f.shots++;}
    }
    void scan(ServerWorld w,PlayerEntity p){
        if(d.has("scan")||d.has("scan2")||d.rank("weapon")>0){
            LivingEntity nearest=find(w,p,true);
            if(f.autoFight&&nearest!=null&&d.rank("weapon")>0&&!d.has("shooting")&&d.func_70068_e(nearest)<6)nearest.func_70097_a(DamageSource.func_76365_a(p),(float)f.attack());
            if((d.has("scan")||d.has("scan2"))&&d.field_70173_aa%100==0)tell(p,"敌对 "+monsters+(d.has("scan2")?" · 其他生物 "+animals+" · 玩家 "+players:""));
        }
        if(d.has("ore")&&d.field_70173_aa%100==40){
            oreCount=0;closestOre=null;int best=9999,r=f.radius();BlockPos at=d.func_233580_cy_();
            for(int x=-r;x<=r;x++)for(int y=-r;y<=r;y++)for(int z=-r;z<=r;z++){
                BlockPos q=at.func_177982_a(x,y,z);
                if(w.func_175667_e(q)&&w.func_180495_p(q).func_235714_a_(Tags.Blocks.ORES)){
                    oreCount++;int dist=x*x+y*y+z*z;if(dist<best){closestOre=q;best=dist;}
                }
            }
            tell(p,"附近矿石 "+oreCount+(closestOre==null?"":" · 最近 "+coord(closestOre)));
        }
    }
    static String coord(BlockPos p){return p==null?"—":p.func_177958_n()+" "+p.func_177956_o()+" "+p.func_177952_p();}
}
