package jurassic.local;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.command.Commands;
import net.minecraft.command.arguments.EntityArgument;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.network.*;
import flaxbeard.cyberware.api.*;
import static jurassic.local.Cyberware.*;
import static jurassic.local.CyberwareAnatomy.*;

final class CyberwareLife {
    static void init(){MinecraftForge.EVENT_BUS.register(new CyberwareLife());}
    static final class Body {
        final int id,appearance;final CompoundNBT state;
        Body(int id,int mask,CompoundNBT d){this.id=id;appearance=mask;state=d;}
    }
    static void network(){
        CHANNEL.registerMessage(4,Body.class,(m,b)->{b.writeInt(m.id);b.writeInt(m.appearance);b.func_150786_a(m.state);},b->new Body(b.readInt(),b.readInt(),b.func_150793_b()),(m,source)->{
            NetworkEvent.Context ctx=source.get();ctx.enqueueWork(()->CyberwareDisplay.update(m));ctx.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    static void sync(PlayerEntity p,CompoundNBT d){
        if(!(p instanceof ServerPlayerEntity)||d==null)return;
        int mask=visual(d);int id=p.func_145782_y();
        CompoundNBT view=d.func_74737_b();view.func_74768_a("displayLimit",CyberwareRules.MAX.get());view.func_74768_a("displayCritical",CyberwareRules.LOW.get());
        CHANNEL.send(PacketDistributor.PLAYER.with(()->(ServerPlayerEntity)p),new Body(id,mask,view));
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(()->p),new Body(id,mask,null));
    }
    @SubscribeEvent public void track(PlayerEvent.StartTracking e){
        if(!(e.getPlayer() instanceof ServerPlayerEntity)||!(e.getTarget() instanceof PlayerEntity))return;
        PlayerEntity target=(PlayerEntity)e.getTarget();
        CHANNEL.send(PacketDistributor.PLAYER.with(()->(ServerPlayerEntity)e.getPlayer()),new Body(target.func_145782_y(),visual(data(target,false)),null));
    }
    @SubscribeEvent public void enter(PlayerEvent.PlayerLoggedInEvent event){login(event.getPlayer());}
    @SubscribeEvent public void dimension(PlayerEvent.PlayerChangedDimensionEvent event){login(event.getPlayer());}
    @SubscribeEvent public void respawn(PlayerEvent.PlayerRespawnEvent event){login(event.getPlayer());}
    static void login(PlayerEntity p){if(p instanceof ServerPlayerEntity)Cyberware.sync(p,data(p,true));}
    static void revive(PlayerEntity p,CompoundNBT d){
        if(d==null)return;
        CompoundNBT target=data(p,true);target.func_197643_a(d.func_74737_b());
        // 新身体补齐缺失的原生部位，避免在重生点因关键部位缺失而反复死亡。
        int missing=0;for(int i=0;i<12;i++)if(!EQUIV[i].isEmpty()&&has(target,EQUIV[i]))missing|=1<<i;
        target.func_74768_a("missing",missing);target.func_74768_a("power",Math.max(200,power(target)));
    }
    static void equip(CyberZombie z){
        CyberwareBridge bridge=new CyberwareBridge(z);CompoundNBT d=bridge.state();ICyberwareUserData live=CyberwareAPI.getCapability(z);
        if(live!=null)live.setImmune();
        if(d.func_74767_n("built"))return;
        d.func_74757_a("built",true);d.func_74768_a("power",200);
        Random rng=z.func_70681_au();int n=1+rng.nextInt(3);
        for(int j=0;j<n;j++){
            Implant item=DROPS.get(rng.nextInt(DROPS.size())).get();
            for(ItemStack[] set:item.required(new ItemStack(item)))if(set.length>0){
                Implant base=(Implant)set[0].func_77973_b();
                if(reason(d,set[0]).isEmpty())set(d,base.key,set[0],1);
            }
            ItemStack s=new ItemStack(item);if(reason(d,s).isEmpty())set(d,item.key,s,1);
        }
        if(d.func_74762_e("count")==0)set(d,"battery",stack("battery"),1);

    }
    static ItemStack loot(CyberZombie z){
        equip(z);CompoundNBT d=new CyberwareBridge(z).state();
        String k=d.func_74779_i("slot"+z.func_70681_au().nextInt(Math.max(1,d.func_74762_e("count"))));
        return PARTS.containsKey(k)?stack(k):stack("battery");
    }
    @SubscribeEvent public void hostile(LivingEvent.LivingUpdateEvent e){
        LivingEntity z=e.getEntityLiving();if(!(z instanceof CyberZombie)||z.field_70170_p.field_72995_K||z.field_70173_aa%40!=0)return;
        CompoundNBT d=new CyberwareBridge(z).state();
        if(has(d,"right_arm")||has(d,"muscles")||has(d,"claws"))boost(z,Effects.field_76420_g,60,0);
        if(has(d,"reflexes")||has(d,"right_leg")||has(d,"left_leg"))boost(z,Effects.field_76424_c,60,0);
        if(has(d,"platelets")||has(d,"medkit"))z.func_70691_i(1);
        if(has(d,"bone_lacing"))boost(z,Effects.field_76429_m,60,0);
    }
    static final UUID BONE=UUID.fromString("8bce997a-4c3a-11e6-beb8-9e71128cae77");
    static void attributes(PlayerEntity p,CompoundNBT d){
        ModifiableAttributeInstance hp=p.func_110148_a(Attributes.field_233818_a_);
        if(hp==null)return;
        int add=4*rank(d,"bone_lacing");
        AttributeModifier current=hp.func_111127_a(BONE);
        if((current==null?0:current.func_111164_d())==add)return;
        if(current!=null)hp.func_188479_b(BONE);
        if(add>0)hp.func_233767_b_(new AttributeModifier(BONE,"Cyberware bone lacing",add,AttributeModifier.Operation.ADDITION));
        if(p.func_110143_aJ()>p.func_110138_aP())p.func_70606_j(p.func_110138_aP());
    }
    static void essentials(PlayerEntity p,CompoundNBT d){
        attributes(p,d);
        if(p.func_184812_l_()||p.func_175149_v())return;
        int mask=lost(d);
        if((mask&(2|4|64|128))!=0||essence(d)<=0){
            fatal(p);return;
        }
        if((mask&8)!=0){p.func_70050_g(0);p.func_70097_a(DamageSource.field_76369_e,2);}
        if((mask&1)!=0||has(d,"cybereyes")&&!use(d,"cybereyes",1))boost(p,Effects.field_76440_q,55,0);
        if(has(d,"cyberheart")&&!use(d,"cyberheart",2)){fatal(p);return;}
        int legs=Integer.bitCount(mask&(1024|2048));
        if(legs>0)boost(p,Effects.field_76421_d,45,legs==2?9:2);
        if((mask&768)!=0)boost(p,Effects.field_76437_t,45,0);
        if((has(d,"left_arm")||has(d,"right_arm"))&&power(d)==0)boost(p,Effects.field_76419_f,45,1);
        if((has(d,"left_leg")||has(d,"right_leg"))&&power(d)==0)boost(p,Effects.field_76421_d,45,1);
        if(has(d,"contextualizer")&&d.func_74763_f("toolUntil")>0&&d.func_74763_f("toolUntil")<p.field_70170_p.func_82737_E()){
            if(p.field_71071_by.field_70461_c==d.func_74762_e("toolNew"))p.field_71071_by.field_70461_c=d.func_74762_e("toolPrev");
            d.func_82580_o("toolUntil");d.func_82580_o("toolNew");d.func_82580_o("toolPrev");
            if(p instanceof ServerPlayerEntity)((ServerPlayerEntity)p).field_71135_a.func_147359_a(new net.minecraft.network.play.server.SHeldItemChangePacket(p.field_71071_by.field_70461_c));
        }
    }
    static final class Missing extends DamageSource{Missing(){super("cyberware.essential");func_76348_h();func_151518_m();}}
    static void fatal(PlayerEntity p){
        p.func_70097_a(new Missing(),Float.MAX_VALUE);
    }
    @SubscribeEvent public void jump(LivingEvent.LivingJumpEvent event){
        if(!(event.getEntityLiving() instanceof PlayerEntity))return;
        PlayerEntity p=(PlayerEntity)event.getEntityLiving();if(p.func_184812_l_())return;
        int legs=Integer.bitCount(lost(data(p,false))&3072);if(legs==0)return;
        Vector3d v=p.func_213322_ci();p.func_213317_d(new Vector3d(v.field_72450_a,legs==2?0:v.field_72448_b*.65,v.field_72449_c));
    }
    @SubscribeEvent public void eating(LivingEntityUseItemEvent.Tick e){
        if(!(e.getEntityLiving() instanceof PlayerEntity)||!e.getItem().func_77973_b().func_219971_r())return;
        PlayerEntity p=(PlayerEntity)e.getEntityLiving();CompoundNBT d=data(p,false);
        if(d==null||present(d,4)||p.func_184812_l_())return;
        d.func_74768_a("food",p.func_71024_bL().func_75116_a());d.func_74776_a("sat",p.func_71024_bL().func_75115_e());
    }
    @SubscribeEvent public void ate(LivingEntityUseItemEvent.Finish e){
        if(!(e.getEntityLiving() instanceof PlayerEntity)||!e.getItem().func_77973_b().func_219971_r())return;
        PlayerEntity p=(PlayerEntity)e.getEntityLiving();CompoundNBT d=data(p,false);
        if(d==null||present(d,4)||p.func_184812_l_()||!d.func_74764_b("food"))return;
        p.func_71024_bL().func_75114_a(d.func_74762_e("food"));p.func_71024_bL().func_75119_b(d.func_74760_g("sat"));d.func_82580_o("food");
    }
    static boolean unusable(PlayerEntity p,Hand h){
        if(p.func_184812_l_()||p.func_175149_v())return false;
        boolean left=(p.func_184591_cq()==HandSide.LEFT)==(h==Hand.MAIN_HAND);
        return (lost(data(p,false))&(left?256:512))!=0;
    }
    @SubscribeEvent public void hands(PlayerInteractEvent e){
        if(!e.isCancelable()||e.getEntityLiving()==null||!unusable(e.getPlayer(),e.getHand()))return;
        if(e instanceof PlayerInteractEvent.RightClickBlock){
            Block b=e.getPlayer().field_70170_p.func_180495_p(e.getPos()).func_177230_c();
            if(b==ROBOT.get()||b==CHAMBER.get())return;
        }
        e.setCanceled(true);
    }
    @SubscribeEvent public void attack(AttackEntityEvent e){if(unusable(e.getPlayer(),Hand.MAIN_HAND))e.setCanceled(true);}
    @SubscribeEvent public void mining(PlayerInteractEvent.LeftClickBlock e){
        PlayerEntity p=e.getPlayer();CompoundNBT d=data(p,false);
        if(!(p instanceof ServerPlayerEntity)||!has(d,"contextualizer")||e.isCanceled()||p.func_225608_bj_()||power(d)<=0)return;
        BlockState state=p.field_70170_p.func_180495_p(e.getPos());int current=p.field_71071_by.field_70461_c,best=current;
        float speed=p.func_184614_ca().func_150997_a(state);
        for(int n=0;n<9;n++){
            ItemStack s=p.field_71071_by.func_70301_a(n);float rate=s.func_150997_a(state);
            if(!s.func_190926_b()&&rate>speed){best=n;speed=rate;}
        }
        if(best!=current&&use(d,"contextualizer",1)){
            if(!d.func_74764_b("toolUntil"))d.func_74768_a("toolPrev",current);
            d.func_74768_a("toolNew",best);p.field_71071_by.field_70461_c=best;
            ((ServerPlayerEntity)p).field_71135_a.func_147359_a(new net.minecraft.network.play.server.SHeldItemChangePacket(best));
        }
        if(d.func_74764_b("toolNew"))d.func_74772_a("toolUntil",p.field_70170_p.func_82737_E()+80);
    }
    static int reset(PlayerEntity p){
        ICyberwareUserData data=CyberwareAPI.getCapability(p);if(data==null)return 0;
        data.resetWare();message(p,"已恢复原生部位并重置义体");return 1;
    }
    @SubscribeEvent public void commands(RegisterCommandsEvent e){
        e.getDispatcher().register(Commands.func_197057_a("clearcyberware").requires(c->c.func_197034_c(2))
            .executes(c->reset(c.getSource().func_197035_h())).then(Commands.func_197056_a("player",EntityArgument.func_197096_c()).executes(c->reset(EntityArgument.func_197089_d(c,"player")))));
    }
}
