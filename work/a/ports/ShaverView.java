package jurassic.local;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.monster.ZombieEntity;
import net.minecraft.entity.passive.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.entity.EntityLeaveWorldEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

/** 使用旧包贴图绘制已剪个体，保留原实体的鞍、装备、姿态、名字与骑乘数据。 */
@Mod.EventBusSubscriber(modid="shear",value=Dist.CLIENT)
public final class ShaverView{
    static final Set<UUID> active=new HashSet<>();
    static boolean painting;
    static EntityRendererManager manager;
    static LivingRenderer<?,?>[] variants;
    static void mark(UUID id,boolean cut){if(cut)active.add(id);else active.remove(id);}
    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggedOutEvent e){active.clear();variants=null;manager=null;}
    @SubscribeEvent public static void removed(EntityLeaveWorldEvent e){if(e.getWorld().field_72995_K)active.remove(e.getEntity().func_110124_au());}
    static ResourceLocation skin(int n){return new ResourceLocation("shear","textures/entity/"+ShaverState.NAMES[n]+"_sheared.png");}
    @SubscribeEvent public static void smoke(net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent e){
        LivingEntity mob=e.getEntityLiving();
        if(!mob.field_70170_p.field_72995_K||mob.func_200600_R()!=net.minecraft.entity.EntityType.field_233592_ba_||!active.contains(mob.func_110124_au()))return;
        mob.field_70170_p.func_195594_a(net.minecraft.particles.ParticleTypes.field_197601_L,
            mob.func_226277_ct_()+mob.func_70681_au().nextDouble()-.5,mob.func_226278_cu_()+mob.func_70681_au().nextDouble()*2,
            mob.func_226281_cx_()+mob.func_70681_au().nextDouble()-.5,0,0,0);
    }
    static void prepare(EntityRendererManager rm){
        manager=rm;
        variants=new LivingRenderer<?,?>[]{
            new ChickenRenderer(rm){@Override public ResourceLocation func_110775_a(ChickenEntity e){return skin(0);}},
            new CowRenderer(rm){@Override public ResourceLocation func_110775_a(CowEntity e){return skin(1);}},
            new PigRenderer(rm){@Override public ResourceLocation func_110775_a(PigEntity e){return skin(2);}},
            new ZombieRenderer(rm){@Override public ResourceLocation func_110775_a(ZombieEntity e){return skin(3);}},
            new RabbitRenderer(rm){@Override public ResourceLocation func_110775_a(RabbitEntity e){return skin(4);}},
            new PolarBearRenderer(rm){@Override public ResourceLocation func_110775_a(PolarBearEntity e){return skin(5);}}
        };
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    @SuppressWarnings({"rawtypes","unchecked"})
    public static void render(RenderLivingEvent.Pre<?,?> e){
        LivingEntity mob=e.getEntity();
        if(painting||active.isEmpty()||!active.contains(mob.func_110124_au()))return;
        int n=ShaverState.index(mob.func_200600_R());if(n<0||n>=6)return;
        EntityRendererManager rm=Minecraft.func_71410_x().func_175598_ae();
        if(manager!=rm||variants==null)prepare(rm);
        painting=true;
        try{
            ((LivingRenderer)variants[n]).func_225623_a_(mob,mob.field_70177_z,e.getPartialRenderTick(),e.getMatrixStack(),e.getBuffers(),e.getLight());
            e.setCanceled(true);
        }finally{painting=false;}
    }
}

