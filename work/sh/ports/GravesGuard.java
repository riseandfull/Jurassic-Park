package jurassic.ports;

import java.util.*;
import de.maxhenkel.gravestone.tileentity.GraveStoneTileEntity;
import de.maxhenkel.gravestone.corelib.death.Death;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.attributes.*;
import net.minecraft.entity.monster.MonsterEntity;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.datasync.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraft.world.server.*;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;

public final class GravesGuard extends MonsterEntity{
    static final DataParameter<Optional<UUID>> OWNER=EntityDataManager.func_187226_a(GravesGuard.class,DataSerializers.field_187203_m);
    UUID death,challenger;
    BlockPos home;
    int cooldown;
    final ServerBossInfo boss=new ServerBossInfo(new StringTextComponent("守墓者"),BossInfo.Color.PURPLE,BossInfo.Overlay.PROGRESS);
    public GravesGuard(EntityType<? extends GravesGuard> type,World w){super(type,w);field_70145_X=true;func_189654_d(true);func_110163_bv();func_98053_h(false);}
    @Override public net.minecraft.network.IPacket<?> func_213297_N(){return NetworkHooks.getEntitySpawningPacket(this);}
    @Override protected void func_70088_a(){super.func_70088_a();field_70180_af.func_187214_a(OWNER,Optional.empty());}
    UUID owner(){return field_70180_af.func_187225_a(OWNER).orElse(null);}
    @Override protected void func_184651_r(){}
    @Override protected SoundEvent func_184639_G(){return Graves.CLIPS.get("idle").get();}
    @Override protected SoundEvent func_184601_bQ(DamageSource source){return Graves.CLIPS.get("attack").get();}
    @Override protected SoundEvent func_184615_bR(){return Graves.CLIPS.get("death").get();}
    @Override public void func_184178_b(ServerPlayerEntity p){
        super.func_184178_b(p);boss.func_186739_a(func_145748_c_());if(GravesSettings.BAR.get())boss.func_186760_a(p);
    }
    @Override public void func_184203_c(ServerPlayerEntity p){super.func_184203_c(p);boss.func_186761_b(p);}
    void challenge(PlayerEntity p){challenger=p.func_110124_au();}
    void bind(GraveStoneTileEntity t,Death record,PlayerEntity p,int kit){
        home=t.func_174877_v().func_185334_h();death=record.getId();challenge(p);
        field_70180_af.func_187227_b(OWNER,Optional.ofNullable(record.getPlayerUUID()));
        func_70107_b(home.func_177958_n()+.5,home.func_177956_o()+.1,home.func_177952_p()+.5);
        func_200203_b(new TranslationTextComponent("graves.guardian",record.getPlayerName()==null?"":record.getPlayerName()));
        func_110148_a(Attributes.field_233818_a_).func_111128_a(GravesSettings.HP.get());
        func_110148_a(Attributes.field_233819_b_).func_111128_a(GravesSettings.RANGE.get());
        func_110148_a(Attributes.field_233821_d_).func_111128_a(GravesSettings.SPEED.get());
        func_110148_a(Attributes.field_233823_f_).func_111128_a(GravesSettings.DAMAGE.get());
        func_70606_j(func_110138_aP());
        if(kit>=1)equip(EquipmentSlotType.MAINHAND,new String[]{"","wooden","wooden","iron","golden","diamond"}[kit]+"_sword");
        if(kit>=2){
            String tier=new String[]{"","","leather","iron","golden","diamond"}[kit];
            equip(EquipmentSlotType.HEAD,tier+"_helmet");equip(EquipmentSlotType.CHEST,tier+"_chestplate");
            equip(EquipmentSlotType.LEGS,tier+"_leggings");equip(EquipmentSlotType.FEET,tier+"_boots");
        }
    }
    private void equip(EquipmentSlotType slot,String key){
        Item i=ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft",key));
        if(i!=null){func_184201_a(slot,new ItemStack(i));func_184642_a(slot,0);}
    }
    boolean matches(GraveStoneTileEntity t){
        CompoundNBT tag=t.getTileData();
        return home!=null&&home.equals(t.func_174877_v())&&death!=null&&t.getDeath()!=null&&death.equals(t.getDeath().getId())
            &&tag.func_186855_b(Graves.GUARD)&&tag.func_186857_a(Graves.GUARD).equals(func_110124_au())&&!tag.func_74767_n(Graves.DONE);
    }
    GraveStoneTileEntity bound(){
        if(home==null||!field_70170_p.func_175667_e(home))return null;
        TileEntity t=field_70170_p.func_175625_s(home);
        return t instanceof GraveStoneTileEntity&&matches((GraveStoneTileEntity)t)?(GraveStoneTileEntity)t:null;
    }
    void unlock(){GraveStoneTileEntity t=bound();if(t!=null)Graves.clear(t);boss.func_201360_b();}
    void retire(){unlock();func_70106_y();}
    @Override public void func_70645_a(DamageSource src){super.func_70645_a(src);if(!field_70170_p.field_72995_K&&!func_70089_S())unlock();}
    boolean target(LivingEntity e){
        if(e==null||!e.func_70089_S()||e.field_70170_p!=field_70170_p||e.func_175149_v()||(e instanceof PlayerEntity&&((PlayerEntity)e).func_184812_l_()))return false;
        double limit=GravesSettings.RANGE.get();
        return e.func_195048_a(Vector3d.func_237489_a_(home))<=limit*limit;
    }
    @Override public void func_70071_h_(){
        super.func_70071_h_();
        if(field_70170_p.field_72995_K||!func_70089_S())return;
        if(!Graves.enabled(field_70170_p)||bound()==null){retire();return;}
        boss.func_186735_a(func_110143_aJ()/func_110138_aP());
        boss.func_186758_d(GravesSettings.BAR.get());
        if(cooldown>0)--cooldown;
        PlayerEntity p=challenger==null?null:field_70170_p.func_217371_b(challenger);
        if(p!=null&&!p.func_70089_S()){retire();return;}
        LivingEntity victim=func_70643_av();
        if(!target(victim))victim=p;
        if(!target(victim)&&owner()!=null)victim=field_70170_p.func_217371_b(owner());
        if(!target(victim))victim=null;
        if(victim!=func_70638_az())func_70624_b(victim);
        double time=field_70173_aa*.06;
        Vector3d dest=Vector3d.func_237489_a_(home).func_72441_c(1.5*Math.sin(time),.4+.25*Math.sin(time*.75),1.5*Math.cos(time));
        if(victim!=null){
            func_70625_a(victim,36,36);field_70761_aq=field_70759_as=field_70177_z;
            dest=victim.func_213303_ch().func_72441_c(0,.25+.15*Math.sin(time),0);
            if(func_70068_e(victim)<4&&cooldown==0){
                cooldown=20;
                if(func_70652_k(victim)){func_184609_a(Hand.MAIN_HAND);func_184185_a(Graves.CLIPS.get("attack").get(),.6f,1);}
                if(!func_70089_S())return;
            }
        }
        Vector3d delta=dest.func_178788_d(func_213303_ch());
        double speed=Math.min(victim==null?.12:GravesSettings.SPEED.get(),Math.max(0,(delta.func_72433_c()-(victim==null?0:1.65))*.33));
        func_213317_d(func_213322_ci().func_186678_a(.62).func_178787_e(delta.func_72432_b().func_186678_a(speed*.38)));
    }
    @Override public void func_213281_b(CompoundNBT n){
        super.func_213281_b(n);
        if(home!=null)n.func_74772_a("gravePos",home.func_218275_a());
        if(owner()!=null)n.func_186854_a("GraveOwner",owner());
        if(challenger!=null)n.func_186854_a("Challenger",challenger);
        if(death!=null)n.func_186854_a("GraveDeath",death);
    }
    @Override public void func_70037_a(CompoundNBT n){
        super.func_70037_a(n);
        if(n.func_74764_b("gravePos"))home=BlockPos.func_218283_e(n.func_74763_f("gravePos"));
        if(n.func_186855_b("GraveOwner"))field_70180_af.func_187227_b(OWNER,Optional.of(n.func_186857_a("GraveOwner")));
        if(n.func_186855_b("Challenger"))challenger=n.func_186857_a("Challenger");
        if(n.func_186855_b("GraveDeath"))death=n.func_186857_a("GraveDeath");
    }
}

