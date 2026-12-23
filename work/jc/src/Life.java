package local.jurassic;

import java.util.*;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.fml.network.*;
import static local.jurassic.Jurassic.*;
import static local.jurassic.Jurassic.Dino.*;

// 将原 Dino 的时间、性别、认主、背包与遗骸状态集中保存。原增长单位为 8 游戏刻。
final class Life {
    static final int[] DAYS={85,40,35,45,45,60,45}, PACK={54,27,27,36,36,54,27}, HERD={4,10,32,32,15,2,8};
    static final float[] HEALTH={20,10,5,10,10,10,10}, SPEED={.3f,.35f,.3f,.35f,.3f,.35f,.35f}, HIT={5,2,1,2,2,5,1};
    static final Map<String,net.minecraftforge.fml.RegistryObject<SoundEvent>> EXTRA=new HashMap<>();
    static void noise(Dino d,String key,float volume){
        net.minecraftforge.fml.RegistryObject<SoundEvent> event=EXTRA.get(d.k.id+"_"+key);
        if(event!=null)d.func_184185_a(event.get(),volume,1f);
    }
    static final String[] ORDERS={"自由活动","跟随主人","原地停留"};
    static final String[] STAGES={"幼崽","幼年","亚成年","成年"};
    static final int WANDER=0,FOLLOW=1,SIT=2;
    static final int MALE=1,SLEEP=2,DEAD=4,REST=8,SITTING=16;
    static final int IDLE=0,EAT=1,DRINK=2,SPIT=3,PREPARE=4,LEAP=5,LAND=6,ROAR=7,CALL=8,PECK=9,LOOK=10,HEAD=11,HURT=12,ATTACK=13;
    static final String[] CLIPS={"idle","eat","drink","spit","prepare","leap","land","roar","call","peck","look","head","hurt","attack"};
    static final int[] DURATION={1,32,28,23,9,12,9,35,18,24,32,20,9,14};
    static void define(EntityDataManager data){
        data.func_187214_a(FLAGS,0);data.func_187214_a(GROWN,1000);data.func_187214_a(ACTION,IDLE);data.func_187214_a(START,0);data.func_187214_a(SEQUENCE,"");data.func_187214_a(VITAL,0);
    }
    final Dino d;
    final int key,full,capacity;
    final Inventory bag;
    UUID owner;
    static final net.minecraftforge.fml.RegistryObject<SoundEvent> STOMP=sound("stomp");
    int footstep;
    int order,awake,remaining,quality=100,lastSize=-1,pause,attackDelay,avoid;
    boolean justBorn;
    LivingEntity threat;
    Dino leader;
    Life(Dino d){
        this.d=d;key=d.k.ordinal();full=DAYS[key]*24000;capacity=PACK[key];
        bag=new Inventory(capacity){
            @Override public boolean func_70300_a(PlayerEntity p){
                return owner(p)&&d.func_70089_S()&&!dead()&&d.func_70068_e(p)<Math.pow(d.func_213311_cf()+6,2);
            }
        };
        if(!d.field_70170_p.field_72995_K)flag(MALE,d.func_70681_au().nextBoolean());
    }
    int get(DataParameter<Integer> i){return d.func_184212_Q().func_187225_a(i);}
    void set(DataParameter<Integer> i,int n){if(get(i)!=n)d.func_184212_Q().func_187227_b(i,n);}
    void flag(int bit,boolean b){set(FLAGS,b?get(FLAGS)|bit:get(FLAGS)&~bit);}
    boolean has(int bit){return (get(FLAGS)&bit)!=0;}
    boolean dead(){return has(DEAD);}
    boolean resting(){return has(REST)||has(SLEEP);}
    boolean locked(){return dead()||resting()||order==SIT;}
    boolean owner(PlayerEntity p){return p!=null&&p.func_110124_au().equals(owner);}
    boolean friendly(Entity e){
        if(e==d)return true;
        if(e instanceof PlayerEntity)return owner((PlayerEntity)e);
        if(e instanceof Dino){Dino other=(Dino)e;return d.k==other.k||owner!=null&&other.life!=null&&owner.equals(other.life.owner);}
        return owner!=null&&e instanceof net.minecraft.entity.passive.TameableEntity&&owner.equals(((net.minecraft.entity.passive.TameableEntity)e).func_184753_b());
    }
    boolean imprintable(){return d.k!=Kind.TYRANNOSAURUS&&d.k!=Kind.BRACHIOSAURUS;}
    boolean defender(){return d.k==Kind.VELOCIRAPTOR||d.k==Kind.TRICERATOPS||d.k==Kind.DILOPHOSAURUS;}
    PlayerEntity master(){return owner==null?null:d.field_70170_p.func_217371_b(owner);}
    float fraction(){return get(GROWN)/1000f;}
    int stage(){
        // 与 2.0.2 一样，取整后的百分比严格大于 25、50 和 75 才跨阶段。
        int percent=get(GROWN)/10;
        return percent>75?3:percent>50?2:percent>25?1:0;
    }
    void action(int n){
        if(d.field_70170_p.field_72995_K||dead())return;
        if(n==SPIT||n==ATTACK||n==ROAR||n==CALL)noise(d,n==CALL&&d.k==Kind.VELOCIRAPTOR?"bark":CLIPS[n],.88f);
        set(ACTION,n);set(START,(int)d.field_70170_p.func_82737_E());
    }
    void wake(){flag(SLEEP,false);flag(REST,false);awake=400;pause=0;}
    void changeOrder(PlayerEntity p,int n){
        if(n<0||n>=ORDERS.length||!owner(p)||dead())return;
        order=n;flag(SITTING,n==SIT);wake();d.func_70661_as().func_75499_g();d.func_70624_b(null);leader=null;
        p.func_146105_b(new StringTextComponent(d.func_145748_c_().getString()+" · "+ORDERS[n]),true);
    }
    String status(){
        return (has(MALE)?"雄性":"雌性")+" · "+(dead()?"遗骸":STAGES[stage()])+" "+get(GROWN)/10+"% · "+(has(SLEEP)?"睡眠":owner==null?"未认主":ORDERS[order]);
    }
    ActionResultType interact(PlayerEntity p,Hand hand){
        if(dead())return ActionResultType.PASS;
        if(hand!=Hand.MAIN_HAND||!p.func_225608_bj_()&&!p.func_184586_b(hand).func_190926_b())return ActionResultType.PASS;
        if(d.field_70170_p.field_72995_K)return ActionResultType.SUCCESS;
        if(!owner(p)){
            p.func_146105_b(new StringTextComponent(imprintable()?"这只恐龙没有认你为主人":"该物种不会认主"),true);
            return ActionResultType.CONSUME;
        }
        if(p.func_225608_bj_()){
            if(stage()<3){p.func_146105_b(new StringTextComponent("成长超过 75% 后才能驮运物品"),true);return ActionResultType.CONSUME;}
            ContainerType<?> type=capacity==54?ContainerType.field_221512_f:capacity==36?ContainerType.field_221510_d:ContainerType.field_221509_c;
            p.func_213829_a(new SimpleNamedContainerProvider((id,inv,user)->new ChestContainer(type,id,inv,bag,capacity/9),d.func_145748_c_()));
        }else if(p instanceof ServerPlayerEntity){
            WIRE.send(PacketDistributor.PLAYER.with(()->(ServerPlayerEntity)p),new Open(d.func_145782_y(),order));
        }
        return ActionResultType.CONSUME;
    }
    void spawn(ItemStack egg,PlayerEntity p,boolean adult){
        CompoundNBT tag=egg.func_77978_p();
        if(adult){
            int mode=Hatch.gender(egg);
            if(mode!=0)flag(MALE,mode==1);
            quality=100;
            if(p!=null&&p.func_225608_bj_())d.func_70873_a(-full);
        }else{
            if(tag!=null&&tag.func_74764_b("Gender"))flag(MALE,tag.func_74767_n("Gender"));
            quality=Genetics.quality(egg);
            d.func_70873_a(-full);
            if(p!=null&&!p.func_225608_bj_()&&imprintable())owner=p.func_110124_au();
        }
        grow();
    }
    void grow(){
        int age=Math.min(0,Math.max(-full,d.func_70874_b()));
        int current=(int)(1000L*(full+age)/full);
        set(GROWN,current);
        if(lastSize==current)return;
        lastSize=current;
        double a=current/1000.;
        float ratio=d.func_110143_aJ()/Math.max(1,d.func_110138_aP());
        d.func_110148_a(Attributes.field_233818_a_).func_111128_a(HEALTH[key]+(d.k.hp-HEALTH[key])*a);
        d.func_110148_a(Attributes.field_233821_d_).func_111128_a(SPEED[key]+(d.k.speed-SPEED[key])*a);
        d.func_110148_a(Attributes.field_233823_f_).func_111128_a(HIT[key]+(d.k.damage-HIT[key])*a);
        if(ratio>0)d.func_70606_j(Math.min(d.func_110138_aP(),ratio*d.func_110138_aP()));
        d.func_213323_x_();
    }
    void publish(){
        Feeding.Appetite a=d.appetite;
        int value=100*a.energy/a.maximum|100*a.water/a.maximum<<7|quality<<14;
        if(owner!=null)value|=1<<21;
        if(leader!=null&&leader!=d)value|=1<<22;
        if(avoid>0)value|=1<<23;
        if(d.func_70638_az()!=null)value|=1<<24;
        if(a.hungry())value|=1<<25;
        set(VITAL,value);
        if(!d.genes.equals(d.func_184212_Q().func_187225_a(SEQUENCE)))d.func_184212_Q().func_187227_b(SEQUENCE,d.genes);
    }
    void tick(int before){
        if(d.field_70170_p.field_72995_K)return;
        if(d.field_70173_aa%20==1)publish();
        if(attackDelay>0)attackDelay--;
        if(dead()){if(before<0)d.func_70873_a(before);return;}
        if(justBorn){justBorn=false;d.func_70873_a(-full);grow();}
        if(before<0){
            if(!d.field_70170_p.func_82736_K().func_223586_b(Park.GROWTH))d.func_70873_a(before);
            else if(d.boost>0&&d.field_70173_aa%8==0){
                int extra=Math.min(960,d.boost);
                d.func_70873_a(Math.min(0,d.func_70874_b()+extra*8));
                if(Park.active(d.field_70170_p))d.appetite.energy=Math.max(0,d.appetite.energy-(extra+1)/10);
            }
        }
        // 血清叠加至更长的持续时间。每八刻的瞬时加成最多 960，关闭成长时仍会衰减。
        if(d.boost>0&&d.field_70173_aa%8==0)d.boost=Math.max(0,d.boost-10);
        if(lastSize<0||d.field_70173_aa%8==0||before<0&&d.func_70874_b()>=0)grow();
        if(!locked()&&(d.k==Kind.TYRANNOSAURUS||d.k==Kind.BRACHIOSAURUS)&&d.func_233570_aj_()&&d.field_191988_bg>0){
            if(footstep<=0){
                d.func_184185_a(STOMP.get(),.1f+.9f*fraction(),1.15f-.2f*fraction());
                footstep=d.k==Kind.BRACHIOSAURUS?65:50;
            }
            footstep=(int)(footstep-d.field_191988_bg*9.5);
        }
        if(!locked()&&d.field_70173_aa%62==0)noise(d,"breath",.36f);
        if(awake>0)awake--;
        if(pause>0&&--pause==0)flag(REST,false);
        if(avoid>0&&--avoid==0)threat=null;
        if(get(ACTION)>0&&(int)d.field_70170_p.func_82737_E()-get(START)>=DURATION[get(ACTION)])set(ACTION,IDLE);
        if(!has(SLEEP)||d.field_70173_aa%4==0)d.appetite.tick();
        if(d.field_70173_aa%20==0){
            int time=(int)Math.floorMod(d.field_70170_p.func_72820_D(),24000L);
            boolean night=d.k==Kind.DILOPHOSAURUS?time<6480||time>22480:time>16000;
            MobEntity danger=Behaviour.danger(d);
            if(danger!=null)Behaviour.warnHerd(d,danger);
            boolean canRest=danger==null&&avoid==0&&!d.func_70090_H()&&d.func_233570_aj_()&&awake==0&&d.func_70638_az()==null&&!d.appetite.hungry()&&d.appetite.water>d.appetite.maximum/3;
            flag(SLEEP,canRest&&night);
            if(!canRest)flag(REST,false);
            if(locked()){d.func_70661_as().func_75499_g();d.func_70624_b(null);}
            else if(get(ACTION)==IDLE&&d.func_70638_az()==null){
                int r=d.func_70681_au().nextInt(32);
                if(r==0&&canRest&&order==WANDER){flag(REST,true);pause=90;}
                else if(r<5)action(r==1&&d.k==Kind.GALLIMIMUS?PECK:r==2?CALL:r==3?LOOK:r==4?HEAD:ROAR);
            }
            if(!locked())Behaviour.social(d);
        }
        if(!locked())Behaviour.special(d);
    }
    void injury(DamageSource src){
        if(d.field_70170_p.field_72995_K)return;
        wake();action(HURT);
        Entity attacker=src.func_76346_g();
        if(attacker instanceof LivingEntity&&!friendly(attacker))Behaviour.alarm(d,(LivingEntity)attacker);
    }
    void drop(){
        for(int i=0;i<capacity;i++){
            ItemStack s=bag.func_70304_b(i);if(!s.func_190926_b())d.func_199701_a_(s);
        }
    }
    void die(){
        if(dead()||d.field_70170_p.field_72995_K)return;
        remaining=Math.max(1,(int)Math.sqrt(d.func_213311_cf()*d.func_213302_cg())*2);
        attackDelay=0;flag(DEAD,true);flag(SLEEP,false);flag(REST,false);set(START,(int)d.field_70170_p.func_82737_E());
        d.func_70606_j(d.func_110138_aP());d.func_70624_b(null);d.func_70661_as().func_75499_g();d.func_94061_f(true);
        d.func_213323_x_();drop();d.func_184185_a(d.k.death.get(),1f,1f);
    }
    boolean harvest(DamageSource src){
        if(d.field_70170_p.field_72995_K)return true;
        Entity attacker=src.func_76346_g();
        if(src==DamageSource.field_76380_i||attacker instanceof PlayerEntity&&((PlayerEntity)attacker).field_71075_bZ.field_75098_d){d.func_70106_y();return true;}
        if(!(attacker instanceof LivingEntity)||attackDelay>0)return false;
        attackDelay=6;
        if(remaining-->0&&d.field_70170_p.func_82736_K().func_223586_b(GameRules.field_223602_e)){
            int n=1+d.func_70681_au().nextInt(2)+net.minecraft.enchantment.EnchantmentHelper.func_185283_h((LivingEntity)attacker);
            if(attacker instanceof Dino&&((Dino)attacker).k.carnivore)((Dino)attacker).appetite.eat(1800);
            else {
                ItemStack meat=new ItemStack(item(d.k.id+(d.func_70027_ad()?"_steak":"_meat")),n);
                if(!d.func_70027_ad()){meat.func_196082_o().func_74778_a("Genetics",d.genes);meat.func_196082_o().func_74768_a("DNAQuality",quality);}
                d.func_199701_a_(meat);
            }
        }
        if(remaining<0){
            if(d.func_70089_S()&&d.field_70170_p.func_82736_K().func_223586_b(GameRules.field_223602_e))Specimens.skeleton(d);
            d.func_70106_y();
        }
        return true;
    }
    void save(CompoundNBT n){
        n.func_74757_a("IsMale",has(MALE));n.func_74757_a("IsCarcass",dead());n.func_74757_a("IsSleeping",has(SLEEP));
        n.func_74768_a("Order",order);n.func_74768_a("StayAwake",awake);n.func_74768_a("CarcassHealth",remaining);
        n.func_74768_a("DNAQuality",quality);n.func_74768_a("DinosaurAge",(full+Math.min(0,d.func_70874_b()))/8);
        if(owner!=null)n.func_186854_a("OwnerUUID",owner);
        CompoundNBT cargo=new CompoundNBT();
        for(int i=0;i<capacity;i++)if(!bag.func_70301_a(i).func_190926_b())cargo.func_218657_a("slot"+i,bag.func_70301_a(i).func_77955_b(new CompoundNBT()));
        n.func_218657_a("DinosaurInventory",cargo);
    }
    void load(CompoundNBT n){
        flag(MALE,n.func_74764_b("IsMale")?n.func_74767_n("IsMale"):(d.func_110124_au().getLeastSignificantBits()&1)==0);
        flag(DEAD,n.func_74767_n("IsCarcass"));flag(SLEEP,n.func_74767_n("IsSleeping"));
        remaining=Math.max(0,n.func_74762_e("CarcassHealth"));awake=Math.max(0,n.func_74762_e("StayAwake"));
        owner=n.func_186855_b("OwnerUUID")?n.func_186857_a("OwnerUUID"):null;
        order=owner==null?0:Math.floorMod(n.func_74762_e("Order"),3);flag(SITTING,order==SIT);
        quality=n.func_74764_b("DNAQuality")?Math.min(100,Math.max(0,n.func_74762_e("DNAQuality"))):100;
        if(!n.func_74764_b("DinosaurAge")&&d.func_70874_b()<0)d.func_70873_a((int)Math.max(-full,(long)d.func_70874_b()*full/24000));
        bag.func_174888_l();CompoundNBT cargo=n.func_74775_l("DinosaurInventory");
        for(int i=0;i<capacity;i++)if(cargo.func_74764_b("slot"+i))bag.func_70299_a(i,ItemStack.func_199557_a(cargo.func_74775_l("slot"+i)));
        grow();if(dead())d.func_94061_f(true);
    }

    static final net.minecraftforge.fml.network.simple.SimpleChannel WIRE=NetworkRegistry.newSimpleChannel(
        new ResourceLocation(ID,"orders"),()->"1","1"::equals,"1"::equals);
    static class GuidePacket {final int target;GuidePacket(int n){target=n;}}
    static void showGuide(PlayerEntity p,Dino d){
        if(!(p instanceof ServerPlayerEntity))return;
        if(d!=null)d.life.publish();
        WIRE.send(PacketDistributor.PLAYER.with(()->(ServerPlayerEntity)p),new GuidePacket(d==null?-1:d.func_145782_y()));
    }
    static class Open {final int id,order;Open(int id,int n){this.id=id;order=n;}}
    static final class SetOrder extends Open{SetOrder(int id,int n){super(id,n);}}
    static void death(net.minecraftforge.event.entity.living.LivingDeathEvent e){
        if(!(e.getEntityLiving() instanceof Dino)||e.getEntityLiving().field_70170_p.field_72995_K)return;
        Dino d=(Dino)e.getEntityLiving();
        if(e.getSource()==DamageSource.field_76380_i){d.life.drop();return;}
        e.setCanceled(true);
        if(d.life.dead())d.func_70606_j(1);else d.life.die();
    }
    static void init(){
        for(String id:new String[]{"dilophosaurus_spit","parasaurolophus_call","tyrannosaurus_breath","tyrannosaurus_roar","velociraptor_attack","velociraptor_bark","velociraptor_breath"})EXTRA.put(id,sound(id));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST,Life::death);
        WIRE.registerMessage(2,GuidePacket.class,(m,b)->b.writeInt(m.target),b->new GuidePacket(b.readInt()),(m,c)->{
            NetworkEvent.Context ctx=c.get();ctx.enqueueWork(()->GuideView.open(m.target));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        WIRE.registerMessage(0,Open.class,(m,b)->{b.writeInt(m.id);b.writeInt(m.order);},b->new Open(b.readInt(),b.readInt()),(m,c)->{
            NetworkEvent.Context ctx=c.get();ctx.enqueueWork(()->OrderView.open(m));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        WIRE.registerMessage(1,SetOrder.class,(m,b)->{b.writeInt(m.id);b.writeInt(m.order);},b->new SetOrder(b.readInt(),b.readInt()),(m,c)->{
            NetworkEvent.Context ctx=c.get();ctx.enqueueWork(()->{
                ServerPlayerEntity p=ctx.getSender();
                if(p==null||!p.func_70089_S()||p.func_175149_v())return;
                Entity e=p.field_70170_p.func_73045_a(m.id);
                if(e instanceof Dino&&e.func_70089_S()&&p.func_70068_e(e)<Math.pow(6+e.func_213311_cf(),2)&&p.func_70685_l(e))((Dino)e).life.changeOrder(p,m.order);
            });ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    static final class OrderView extends net.minecraft.client.gui.screen.Screen{
        final Open m;
        OrderView(Open o){super(new StringTextComponent("恐龙指令"));m=o;}
        static void open(Open o){net.minecraft.client.Minecraft.func_71410_x().func_147108_a(new OrderView(o));}
        @Override protected void func_231160_c_(){
            for(int i=0;i<3;i++){
                final int n=i;
                func_230480_a_(new net.minecraft.client.gui.widget.button.Button(field_230708_k_/2-73,field_230709_l_/2-37+i*25,146,20,new StringTextComponent((m.order==i?"✓  ":"")+ORDERS[i]),b->{
                    WIRE.sendToServer(new SetOrder(m.id,n));field_230706_i_.func_147108_a(null);
                }));
            }
        }
        @Override public void func_230430_a_(com.mojang.blaze3d.matrix.MatrixStack s,int x,int y,float t){
            func_230446_a_(s);func_238471_a_(s,field_230712_o_,"恐龙指令",field_230708_k_/2,field_230709_l_/2-63,0xffdfa2);super.func_230430_a_(s,x,y,t);
        }
    }
}

