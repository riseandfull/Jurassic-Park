package jurassic.creed;

import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.network.IPacket;
import net.minecraft.potion.*;
import net.minecraft.world.World;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.registries.*;

/** 七种独立弹道沿用原版箭碰撞与保存协议，弹头、伤害和回收规则由注册类型决定。 */
public final class CreedShot extends AbstractArrowEntity {
    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITIES,Creed.ID);
    static final RegistryObject<EntityType<Bomb>> BOMB=TYPES.register("mcbomb",()->EntityType.Builder
        .<Bomb>func_220322_a(Bomb::new,EntityClassification.MISC).func_220321_a(.25f,.25f)
        .setTrackingRange(8).setUpdateInterval(2).func_206830_a(Creed.ID+":mcbomb"));
    enum Kind {
        KNIFE("mcthrowingknife","knife",6,true,true),
        AXE("mctomahawk","tomahawk",8,true,true),
        POISON("mcpoison","poison",4,true,true),
        MEDICINE("mcmedicine","medicine",.1,true,false),
        BOLT("mcbolt","bolt",2,true,false),
        BULLET("mcbullet","bullet",6,false,false),
        DART("mcphantombladedarts","pbd",4.5,false,false);

        final String id,texture;
        final double damage;
        final boolean recover,thrown;
        final RegistryObject<EntityType<CreedShot>> type;
        Kind(String id,String texture,double damage,boolean recover,boolean thrown){
            this.id=id;this.texture=texture;this.damage=damage;this.recover=recover;this.thrown=thrown;
            type=TYPES.register(id,()->EntityType.Builder.<CreedShot>func_220322_a((t,w)->new CreedShot(t,w,this),EntityClassification.MISC)
                .func_220321_a(.5f,.5f).setTrackingRange(8).setUpdateInterval(2).func_206830_a(Creed.ID+":"+id));
        }
        static Kind byId(String id){
            for(Kind k:values())if(k.id.equals(id))return k;
            throw new IllegalArgumentException(id);
        }
    }
    static void register(net.minecraftforge.eventbus.api.IEventBus bus){
        Kind.values();
        TYPES.register(bus);
    }
    final Kind kind;
    ItemStack saved=ItemStack.field_190927_a;
    CreedShot(EntityType<? extends CreedShot> type,World w,Kind kind){
        super(type,w);this.kind=kind;func_70239_b(kind.damage);
    }
    CreedShot(World w,PlayerEntity owner,Kind kind,ItemStack source,boolean infinite){
        super(kind.type.get(),owner,w);this.kind=kind;func_70239_b(kind.damage);
        field_70251_a=!kind.recover?PickupStatus.DISALLOWED:infinite?PickupStatus.CREATIVE_ONLY:PickupStatus.ALLOWED;
        if(!source.func_190926_b()){
            saved=source.func_77946_l();saved.func_190920_e(1);
        }
    }
    @Override public IPacket<?> func_213297_N(){return NetworkHooks.getEntitySpawningPacket(this);}
    @Override protected ItemStack func_184550_j(){return saved.func_190926_b()?new ItemStack(Creed.item(kind.id)):saved.func_77946_l();}
    @Override public void func_213281_b(CompoundNBT n){
        super.func_213281_b(n);
        if(!saved.func_190926_b())n.func_218657_a("CreedAmmo",saved.func_77955_b(new CompoundNBT()));
    }
    @Override public void func_70037_a(CompoundNBT n){
        super.func_70037_a(n);
        ItemStack s=ItemStack.func_199557_a(n.func_74775_l("CreedAmmo"));
        if(s.func_77973_b()==Creed.item(kind.id)){s.func_190920_e(1);saved=s;}
        if(!kind.recover)field_70251_a=PickupStatus.DISALLOWED;
    }
    @Override protected void func_184548_a(LivingEntity target){
        super.func_184548_a(target);
        if(kind==Kind.POISON){
            for(Effect f:Creed.ailments())target.func_195064_c(new EffectInstance(f,5000,0));
        }else if(kind==Kind.MEDICINE&&target instanceof PlayerEntity)Creed.heal((PlayerEntity)target);
    }
    boolean spinning(){return kind==Kind.AXE&&!field_70254_i;}
    public static final class Bomb extends ProjectileItemEntity {
        Bomb(EntityType<? extends Bomb> t,World w){super(t,w);}
        Bomb(World w,LivingEntity owner){super(BOMB.get(),owner,w);}
        @Override protected Item func_213885_i(){return Creed.item("mcbomb");}
        @Override public IPacket<?> func_213297_N(){return NetworkHooks.getEntitySpawningPacket(this);}
    }
}
