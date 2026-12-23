package local.tinker;

import java.util.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.tools.context.*;
import slimeknights.tconstruct.library.tools.helper.ToolAttackUtil;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.nbt.*;
import slimeknights.tconstruct.library.tools.stat.*;

/** 旧包中缺少同名新版实现的材料特性。由官方重建、攻击和采掘事件分派，不直接替换玩家背包。 */
public final class LegacyTrait extends Modifier {
    private static final DeferredRegister<Modifier> TRAITS=DeferredRegister.create(Modifier.class,LegacyTools.ID);
    private static final Map<String,RegistryObject<LegacyTrait>> ALL=new LinkedHashMap<>();
    private static final String LOCK=LegacyTools.ID+":enderference_until";
    private static final ResourceLocation DUR=LegacyTools.id("alien_durability"), DAMAGE=LegacyTools.id("alien_attack"), SPEED=LegacyTools.id("alien_speed");
    private final String trait;
    private LegacyTrait(String name,int color){super(color);trait=name;}
    private static void trait(String name,int color){ALL.put(name,TRAITS.register(name,()->new LegacyTrait(name,color)));}
    static void init(IEventBus bus) {
        TRAITS.register("old_materials",OldMaterialTraits::new);
        OldMaterialTraits.init(bus);
        trait("prickly",0x00a10f);trait("spiky",0x00a10f);
        trait("duritos",0x69277f);trait("aquadynamic",0x46bcbc);
        trait("alien",0xdde2b5);trait("enderference",0x8961ba);
        trait("squeaky",0xd6cd46);trait("crumbling",0xd260f5);trait("unnatural",0xc067de);
        trait("aridiculous",0xb85340);trait("hellish",0xbd4337);
        trait("slimey_green",0x70cc42);trait("slimey_blue",0x5eb8e5);
        trait("superheat",0xff7035);trait("flammable",0xfc7646);trait("petramor",0xe88a1e);
        TRAITS.register(bus);
        MinecraftForge.EVENT_BUS.addListener(LegacyTrait::teleport);
    }
    static boolean has(IModifierToolStack tool,String name) {return tool.getModifierLevel(ALL.get(name).get())>0;}
    static void teleport(EnderTeleportEvent event) {
        LivingEntity target=event.getEntityLiving();
        if(target.getPersistentData().func_74763_f(LOCK)>target.field_70170_p.func_82737_E())event.setCanceled(true);
    }
    @Override public int onDamageTool(IModifierToolStack tool,int level,int amount,LivingEntity holder) {
        if(!trait.equals("duritos") || amount<=0)return amount;
        float roll=holder==null?java.util.concurrent.ThreadLocalRandom.current().nextFloat():holder.func_70681_au().nextFloat();
        return roll<.1f?amount*2:roll<.5f?0:amount;
    }
    @Override public void addToolStats(ToolRebuildContext context,int level,ModifierStatsBuilder data) {
        if(!trait.equals("alien"))return;
        IModDataReadOnly memory=context.getPersistentData();
        ToolStats.DURABILITY.add(data,memory.getInt(DUR));
        ToolStats.ATTACK_DAMAGE.add(data,memory.getInt(DAMAGE)*.005f);
        ToolStats.MINING_SPEED.add(data,memory.getInt(SPEED)*.007f);
    }
    @Override public void onInventoryTick(IModifierToolStack tool,int level,World world,LivingEntity holder,int slot,
                                           boolean selected,boolean correctSlot,ItemStack stack) {
        if(!trait.equals("alien") || world.field_72995_K || !(holder instanceof PlayerEntity) || holder instanceof FakePlayer ||
                holder.field_70173_aa%72!=0 || !(tool instanceof ToolStack))return;
        ModDataNBT memory=tool.getPersistentData();
        if(memory.getInt(DUR)+memory.getInt(DAMAGE)+memory.getInt(SPEED)>=800)return;
        // 原版每把工具分配 800 点，单点分别是 1 耐久、0.005 攻击或 0.007 采掘。
        int type=holder.func_70681_au().nextInt(3);
        ResourceLocation stat=type==0?DUR:type==1?DAMAGE:SPEED;
        memory.putInt(stat,memory.getInt(stat)+1);
        ((ToolStack)tool).rebuildStats();
    }
    private static float arid(World world,BlockPos pos) {
        Biome b=world.func_226691_t_(pos);
        return (float)(Math.pow(1.25,3*(.5f+b.func_242445_k()-b.func_76727_i()))-1.25)-(world.func_72896_J()?b.func_76727_i()/2:0);
    }
    @Override public void onBreakSpeed(IModifierToolStack tool,int level,PlayerEvent.BreakSpeed event,Direction side,boolean effective,float factor) {
        PlayerEntity player=event.getPlayer();
        World world=player.field_70170_p;
        switch(trait) {
            case "aquadynamic":
                float coeff=1+(player.func_70090_H()?5.5f:0)+(world.func_72896_J()?world.func_226691_t_(player.func_233580_cy_()).func_76727_i()/1.6f:0);
                event.setNewSpeed(event.getNewSpeed()+event.getOriginalSpeed()*coeff);break;
            case "aridiculous":
                event.setNewSpeed(Math.max(.01f,event.getNewSpeed()+event.getOriginalSpeed()*arid(world,event.getPos())*.1f));break;
            case "crumbling":
                if(!event.getState().func_235783_q_())event.setNewSpeed(event.getNewSpeed()*Math.max(1f,tool.getStats().getFloat(ToolStats.MINING_SPEED)*.5f));
                break;
            case "unnatural":
                if(effective)event.setNewSpeed(event.getNewSpeed()+Math.max(0,tool.getStats().getInt(ToolStats.HARVEST_LEVEL)-event.getState().getHarvestLevel()));
                break;
        }
    }
    @Override public float getEntityDamage(IModifierToolStack tool,int level,ToolAttackContext context,float base,float damage) {
        LivingEntity player=context.getAttacker();
        Entity target=context.getTarget();
        switch(trait) {
            case "squeaky":
                if(!player.field_70170_p.field_72995_K)player.field_70170_p.func_184133_a(null,player.func_233580_cy_(),
                    LegacyTools.SQUEAK.get(),SoundCategory.PLAYERS,1,.8f+.4f*player.func_70681_au().nextFloat());
                return 0;
            case "superheat":if(target.func_70027_ad())return damage+base*.35f;break;
            case "hellish":
                String id=target.func_200600_R().getRegistryName().toString();
                if(!id.matches("minecraft:(blaze|ghast|magma_cube|wither_skeleton|piglin|piglin_brute|zombified_piglin|hoglin|strider)"))return damage+2;
                break;
            case "aridiculous":return Math.max(0,damage+2*arid(player.field_70170_p,player.func_233580_cy_()));
        }
        return damage;
    }
    @Override public float beforeEntityHit(IModifierToolStack tool,int level,ToolAttackContext context,float damage,float base,float knockback) {
        Entity target=context.getTarget();
        if(trait.equals("enderference") && target.func_200600_R()==EntityType.field_200803_q)
            target.getPersistentData().func_74772_a(LOCK,target.field_70170_p.func_82737_E()+100);
        return knockback;
    }
    @Override public void failedEntityHit(IModifierToolStack tool,int level,ToolAttackContext context) {
        if(trait.equals("enderference"))context.getTarget().getPersistentData().func_82580_o(LOCK);
    }
    private void slime(World world,BlockPos pos) {
        if(!trait.startsWith("slimey_") || world.field_72995_K || world.field_73012_v.nextFloat()>=.0033f)return;
        EntityType<?> type=ForgeRegistries.ENTITIES.getValue(new ResourceLocation(trait.equals("slimey_blue")?"tconstruct:sky_slime":"minecraft:slime"));
        if(type==null)return;
        Entity entity=type.func_200721_a(world);
        if(entity==null)return;
        entity.func_70107_b(pos.func_177958_n()+.5,pos.func_177956_o()+.1,pos.func_177952_p()+.5);
        world.func_217376_c(entity);
    }
    @Override public int afterEntityHit(IModifierToolStack tool,int level,ToolAttackContext context,float dealt) {
        LivingEntity target=context.getLivingTarget(),actor=context.getAttacker();
        if(target==null)return 0;
        if(trait.equals("prickly")&&target.func_70089_S()&&dealt>0) {
            float amount=Math.max(0,.5f+(float)actor.func_70681_au().nextGaussian()*.75f);
            if(amount>0)ToolAttackUtil.attackEntitySecondary(DamageSource.func_92087_a(actor),amount,target,target,true);
        }
        if(!target.func_70089_S())slime(target.field_70170_p,target.func_233580_cy_());
        return 0;
    }
    @Override public void afterBlockBreak(IModifierToolStack tool,int level,ToolHarvestContext context) {
        if(trait.equals("petramor") && context.getState().func_185904_a()==Material.field_151576_e && context.getWorld().field_73012_v.nextFloat()<.1f)
            ToolDamageUtil.repair(tool,5);
        if(context.isEffective())slime(context.getWorld(),context.getPos());
    }
}
