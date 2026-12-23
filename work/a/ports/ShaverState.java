package jurassic.local;

import java.util.*;
import net.minecraft.block.Blocks;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.EatGrassGoal;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.network.*;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="shear")
public final class ShaverState{
    static final UUID RAGE=UUID.fromString("7e0c8c2a-deb7-4780-9358-8130f291b7d7");
    static final String TICKS="jurassicShearTicks";
    static final String[] NAMES={"chicken","cow","pig","pigman","rabbit","polar_bear","creeper"};
    static final float[] PITCH={1.4F,.6F,1F,.6F,1.2F,.5F};
    static final String[] DEFAULTS={"minecraft:feather","minecraft:leather","shear:pig_skin","minecraft:rotten_flesh","minecraft:rabbit_hide","shear:polar_bear_hide"};
    static final List<ForgeConfigSpec.BooleanValue> ENABLED=new ArrayList<>();
    static final List<ForgeConfigSpec.ConfigValue<String>> DROPS=new ArrayList<>();
    static final Set<MobEntity> ADDED=Collections.newSetFromMap(new WeakHashMap<MobEntity,Boolean>());
    static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(new ResourceLocation("shear","coat"),()->"2","2"::equals,"2"::equals);
    static void init(){
        ForgeConfigSpec.Builder b=new ForgeConfigSpec.Builder();
        for(int i=0;i<NAMES.length;i++){
            b.push(NAMES[i]);ENABLED.add(b.comment("允许使用金剪刀。").define("enabled",true));
            if(i<6)DROPS.add(b.comment("剪取掉落的物品注册名。").define("drop",DEFAULTS[i]));
            b.pop();
        }
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON,b.build());
        CHANNEL.registerMessage(0,Coat.class,(c,out)->{out.func_179252_a(c.id);out.writeBoolean(c.active);},
            in->new Coat(in.func_179253_g(),in.readBoolean()),(c,get)->{
                NetworkEvent.Context ctx=get.get();ctx.enqueueWork(()->ShaverView.mark(c.id,c.active));ctx.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    static int index(EntityType<?> t){
        if(t==EntityType.field_200795_i)return 0;if(t==EntityType.field_200796_j)return 1;
        if(t==EntityType.field_200784_X)return 2;if(t==EntityType.field_233592_ba_)return 3;
        if(t==EntityType.field_200736_ab)return 4;if(t==EntityType.field_200786_Z)return 5;
        return t==EntityType.field_200797_k?6:-1;
    }
    static Item item(int n,Item fallback){
        String id=DROPS.get(n).get().trim();
        if(id.equals("shear:pigSkin"))id="shear:pig_skin";
        if(id.equals("shear:polarBearHide"))id="shear:polar_bear_hide";
        ResourceLocation key=ResourceLocation.func_208304_a(id);
        Item selected=key==null?null:ForgeRegistries.ITEMS.getValue(key);
        return selected==null||selected==Items.field_190931_a?fallback:selected;
    }
    static final class Coat{
        final UUID id;final boolean active;
        Coat(UUID id,boolean active){this.id=id;this.active=active;}
    }
    static boolean active(LivingEntity e){return e.getPersistentData().func_74764_b(Shaver.START);}
    static void set(LivingEntity e,boolean cut){
        if(cut){e.getPersistentData().func_74768_a(TICKS,0);e.getPersistentData().func_74772_a(Shaver.START,Math.max(1,e.field_70170_p.func_82737_E()));attach(e);}
        else{
            e.getPersistentData().func_82580_o(Shaver.START);e.getPersistentData().func_82580_o(TICKS);
            if(index(e.func_200600_R())==3)e.func_110148_a(Attributes.field_233823_f_).func_188479_b(RAGE);
            if(index(e.func_200600_R())==5&&e.field_70170_p instanceof net.minecraft.world.server.ServerWorld)
                ((net.minecraft.world.server.ServerWorld)e.field_70170_p).func_195598_a(net.minecraft.particles.ParticleTypes.field_197612_e,e.func_226277_ct_(),e.func_226278_cu_()+.5,e.func_226281_cx_(),15,.5,.25,.5,.08);
        }
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(()->e),new Coat(e.func_110124_au(),cut));
    }
    @SubscribeEvent public static void track(PlayerEvent.StartTracking e){
        if(e.getPlayer() instanceof ServerPlayerEntity&&e.getTarget() instanceof LivingEntity&&active((LivingEntity)e.getTarget()))
            CHANNEL.send(PacketDistributor.PLAYER.with(()->(ServerPlayerEntity)e.getPlayer()),new Coat(e.getTarget().func_110124_au(),true));
    }
    @SubscribeEvent public static void load(EntityJoinWorldEvent e){
        if(!e.getWorld().field_72995_K&&e.getEntity() instanceof MobEntity&&active((MobEntity)e.getEntity()))attach((MobEntity)e.getEntity());
    }
    static void attach(LivingEntity e){
        int id=index(e.func_200600_R());
        if(id==3){
            ModifiableAttributeInstance attack=e.func_110148_a(Attributes.field_233823_f_);
            if(attack.func_111127_a(RAGE)==null)attack.func_233767_b_(new AttributeModifier(RAGE,"shear.pigman",20-attack.func_111125_b(),AttributeModifier.Operation.ADDITION));
            return;
        }
        if(id<0||id>=5||!(e instanceof MobEntity))return;
        MobEntity mob=(MobEntity)e;
        if(ADDED.add(mob))mob.field_70714_bg.func_75776_a(5,new Graze(mob));
    }
    static final class Graze extends EatGrassGoal{
        final MobEntity mob;
        Graze(MobEntity mob){super(mob);this.mob=mob;}
        @Override public boolean func_75250_a(){return active(mob)&&super.func_75250_a();}
        @Override public void func_75246_d(){
            World w=mob.field_70170_p;BlockPos pos=mob.func_233580_cy_();
            boolean ate=func_151499_f()==5&&(w.func_180495_p(pos).func_203425_a(Blocks.field_150349_c)||w.func_180495_p(pos.func_177977_b()).func_203425_a(Blocks.field_196658_i));
            super.func_75246_d();
            if(ate&&active(mob)&&!w.field_72995_K)set(mob,false);
        }
    }
}
