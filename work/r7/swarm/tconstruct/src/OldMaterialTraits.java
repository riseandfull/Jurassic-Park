package local.tinker;

import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.tools.context.*;
import slimeknights.tconstruct.library.tools.definition.PartRequirement;
import slimeknights.tconstruct.library.tools.helper.*;
import slimeknights.tconstruct.library.tools.nbt.*;
import slimeknights.tconstruct.library.tools.stat.*;
import slimeknights.tconstruct.tools.stats.HeadMaterialStats;

/** 同名材料在 3.x 有新的含义。这里的额外效果只挂载在本补丁的旧式工具定义上。 */
public final class OldMaterialTraits extends Modifier {
    static final ResourceLocation FLAGS=new ResourceLocation(LegacyTools.ID,"old_traits");
    static final ResourceLocation CHARGE=new ResourceLocation(LegacyTools.ID,"electrum_charge");
    static final ResourceLocation BACON=new ResourceLocation("tconstruct","bacon");
    static final int ECO=1,SPLINTERS=2,STONE=4,CHEAP=8,CRUDE=16,CRUDE2=32,BONE=64,FRACTURE=128,
        MAGNET=256,MAGNET2=512,XP=1024,DENSE=2048,POISON=4096,COLD=8192,COBALT=16384,
        SHARP=32768,STIFF=65536,PIG=131072,SHOCK=262144;
    static final String[] NAMES={"生态","木刺","吝啬","廉价","粗糙","粗糙 II","骨片","断裂","磁力","磁力 II",
        "博学","致密","有毒","冷血","动量","锋刃","硬挺","培根","蓄电"};
    static final String[] HINTS={
        "携带时平均每分钟恢复一点耐久。","采掘或攻击后有 1% 的概率被木刺扎伤。",
        "石制头部会降低 20% 耐久。","修理时多恢复 5% 耐久。",
        "对无护甲目标增加 5% 基础伤害。","对无护甲目标增加 10% 基础伤害。",
        "连续命中同一目标叠加伤害，持续两秒。","工具基础攻击力增加 1.5。",
        "击中或采掘后短暂吸引掉落物。","击中或采掘后在更大范围吸引掉落物。",
        "击杀与采掘可能获得额外经验。","耐久越高，越有机会节省损耗。",
        "目标中毒约五秒。","满生命目标受到额外 50% 基础伤害。",
        "快速连续采掘时逐渐提速，最多 32 层。","目标在六秒内持续流血。",
        "使用战斗牌格挡近战时额外减少一点伤害。","采掘或击杀有机会掉落培根。",
        "手持移动时蓄电。充满后命中可额外造成五点伤害。"};
    OldMaterialTraits(){super(0xaa864f);}
    static void init(IEventBus bus){
        OldMaterialEffects.init(bus);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW,OldMaterialTraits::killXP);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOW,OldMaterialTraits::blockXP);
    }
    public static int part(String id,boolean head){
        switch(id){
            case "tconstruct:wood":return ECO|(head?0:SPLINTERS);
            case "tconstruct:stone":return head?STONE:CHEAP;
            case "tconstruct:flint":return head?CRUDE2:CRUDE;
            case "tconstruct:bone":return head?BONE:FRACTURE;
            case "tconstruct:iron":return head?MAGNET2:MAGNET;
            case "tconstruct:copper":return XP;
            case "tconstruct:bronze":return DENSE;
            case "tconstruct:lead":return POISON;
            case "tconstruct:manyullyn":return head?0:COLD;
            case "tconstruct:cobalt":return head?COBALT:0;
            case "tconstruct:steel":return head?SHARP:STIFF;
            case "tconstruct:pig_iron":return head?PIG:0;
            case "tconstruct:electrum":return SHOCK;
            default:return 0;
        }
    }
    public static int flags(IToolContext context){return context.getVolatileData().getInt(FLAGS);}
    @Override public void addVolatileData(ToolRebuildContext context,int level,ModDataNBT data){
        List<PartRequirement> parts=context.getDefinition().getData().getParts();
        int mask=0,count=Math.min(parts.size(),context.getMaterialsList().size());
        for(int i=0;i<count;i++)mask|=part(context.getMaterial(i).getIdentifier().toString(),HeadMaterialStats.ID.equals(parts.get(i).getStatType()));
        // 相同特性只取一次，头部强化档优先，换件时从当前部件重新算。
        data.putInt(FLAGS,normalize(mask));
    }
    static int normalize(int mask){
        if((mask&CRUDE2)!=0)mask&=~CRUDE;
        if((mask&MAGNET2)!=0)mask&=~MAGNET;
        return mask;
    }
    @Override public void addToolStats(ToolRebuildContext context,int level,ModifierStatsBuilder data){
        int mask=flags(context);
        if((mask&STONE)!=0)ToolStats.DURABILITY.multiply(data,.8);
        if((mask&FRACTURE)!=0)ToolStats.ATTACK_DAMAGE.add(data,1.5);
    }
    @Override public float getRepairFactor(IModifierToolStack tool,int level,float factor){
        return (flags(tool)&CHEAP)!=0?factor*1.05f:factor;
    }
    @Override public ITextComponent getDisplayName(IModifierToolStack tool,int level){
        int mask=flags(tool),count=Integer.bitCount(mask);
        if(count==0)return getDisplayName();
        String first=NAMES[Integer.numberOfTrailingZeros(mask)];
        return new StringTextComponent(first+(count>1?" 等 "+count+" 项旧特性":"（旧式）"));
    }
    @Override public List<ITextComponent> getDescriptionList(IModifierToolStack tool,int level){
        int mask=flags(tool);
        if(mask==0)return super.getDescriptionList(tool,level);
        List<ITextComponent> lines=new ArrayList<>();
        for(int i=0;i<NAMES.length;i++)if((mask&(1<<i))!=0){
            String label=NAMES[i]+((1<<i)==SHOCK?" "+(int)tool.getPersistentData().getFloat(CHARGE)+"%":"");
            lines.add(new StringTextComponent(label+"  "+HINTS[i]));
        }
        return lines;
    }
    @Override public int onDamageTool(IModifierToolStack tool,int level,int amount,LivingEntity holder){
        if(amount<=0||(flags(tool)&DENSE)==0)return amount;
        float ratio=.8f*tool.getCurrentDurability()/Math.max(1,tool.getStats().getInt(ToolStats.DURABILITY));
        return RANDOM.nextFloat()<ratio*ratio*ratio?Math.max(0,amount-Math.max(1,amount/2)):amount;
    }
    @Override public void onInventoryTick(IModifierToolStack tool,int level,World world,LivingEntity holder,int slot,
                                           boolean selected,boolean correctSlot,ItemStack stack){
        if(world.field_72995_K)return;
        int mask=flags(tool);
        if((mask&ECO)!=0&&tool.getDamage()>0&&holder.func_70681_au().nextInt(1200)==0)ToolDamageUtil.repair(tool,1);
        if(!selected||(mask&SHOCK)==0||tool.isBroken())return;
        // 使用本刻位移，避免在换维度、切换玩家或读档后凭空蓄电。
        double x=holder.func_226277_ct_()-holder.field_70169_q,y=holder.func_226278_cu_()-holder.field_70167_r,z=holder.func_226281_cx_()-holder.field_70166_s;
        double distance=Math.sqrt(x*x+y*y+z*z);
        float current=tool.getPersistentData().getFloat(CHARGE);
        if(distance<.1||current>=100||!Double.isFinite(distance))return;
        float next=Math.min(100,current+(float)Math.min(5,distance)*2);
        tool.getPersistentData().putFloat(CHARGE,next);
        if(next>=100)world.func_184133_a(null,holder.func_233580_cy_(),SoundEvents.field_206941_N,SoundCategory.PLAYERS,.6f,1.15f);
    }
    @Override public void onBreakSpeed(IModifierToolStack tool,int level,PlayerEvent.BreakSpeed event,Direction side,boolean effective,float factor){
        if((flags(tool)&COBALT)==0)return;
        int n=OldMaterialEffects.level(event.getPlayer(),OldMaterialEffects.MOMENTUM,0);
        if(n>0)event.setNewSpeed(event.getNewSpeed()+event.getOriginalSpeed()*n/80f);
    }
    @Override public float getEntityDamage(IModifierToolStack tool,int level,ToolAttackContext context,float base,float damage){
        LivingEntity target=context.getLivingTarget();
        if(target==null||damage<=0)return damage;
        int mask=flags(tool);
        if(target.func_70658_aO()==0){
            if((mask&CRUDE2)!=0)damage+=base*.10f;
            else if((mask&CRUDE)!=0)damage+=base*.05f;
        }
        if((mask&COLD)!=0&&target.func_110143_aJ()>=target.func_110138_aP())damage+=base*.5f;
        if((mask&BONE)!=0)damage+=.3f*(1+OldMaterialEffects.level(target,OldMaterialEffects.BONE,-1));
        return damage;
    }
    private static void shared(int mask,LivingEntity actor){
        if(actor==null||actor.field_70170_p.field_72995_K)return;
        if((mask&(MAGNET|MAGNET2))!=0)OldMaterialEffects.apply(actor,OldMaterialEffects.MAGNET,30,(mask&MAGNET2)!=0?2:1);
        if((mask&SPLINTERS)!=0&&actor.func_70681_au().nextInt(100)==0){
            int delay=actor.field_70172_ad;
            try{ToolAttackUtil.attackEntitySecondary(new OldMaterialEffects.Source("jurassic_tconstruct.splinter").pierce(),.1f,actor,actor,true);}
            finally{actor.field_70172_ad=delay;}
        }
    }
    private static void bacon(World world,BlockPos pos,float p){
        if(world.field_72995_K||world.field_73012_v.nextFloat()>=p)return;
        Item food=ForgeRegistries.ITEMS.getValue(BACON);
        if(food!=null&&food!=Items.field_190931_a)Block.func_180635_a(world,pos,new ItemStack(food));
    }
    @Override public int afterEntityHit(IModifierToolStack tool,int level,ToolAttackContext context,float dealt){
        LivingEntity actor=context.getAttacker(),target=context.getLivingTarget();
        if(target==null||dealt<=0||target.field_70170_p.field_72995_K)return 0;
        int mask=flags(tool);shared(mask,actor);
        if((mask&BONE)!=0)OldMaterialEffects.apply(target,OldMaterialEffects.BONE,40,Math.min(5,1+OldMaterialEffects.level(target,OldMaterialEffects.BONE,-1)));
        if((mask&POISON)!=0&&target.func_70089_S())target.func_195064_c(new EffectInstance(Effects.field_76436_u,101));
        if((mask&SHARP)!=0)OldMaterialEffects.apply(target,OldMaterialEffects.BLEED,121,0);
        if((mask&SHOCK)!=0&&target.func_70089_S()&&tool.getPersistentData().getFloat(CHARGE)>=100){
            if(ToolAttackUtil.attackEntitySecondary(new EntityDamageSource("lightningBolt",actor),5,target,target,true)){
                tool.getPersistentData().putFloat(CHARGE,0);
                target.field_70170_p.func_184133_a(null,target.func_233580_cy_(),SoundEvents.field_203275_iq,SoundCategory.PLAYERS,.35f,1.4f);
            }
        }
        if((mask&PIG)!=0&&!target.func_70089_S())bacon(target.field_70170_p,target.func_233580_cy_(),.05f);
        return 0;
    }
    @Override public void afterBlockBreak(IModifierToolStack tool,int level,ToolHarvestContext context){
        int mask=flags(tool);LivingEntity actor=context.getLiving();
        shared(mask,actor);
        if((mask&PIG)!=0)bacon(context.getWorld(),context.getPos(),.005f);
        if((mask&COBALT)!=0&&actor!=null){
            int n=Math.min(32,OldMaterialEffects.level(actor,OldMaterialEffects.MOMENTUM,0)+1);
            int time=Math.max(1,(int)(300/Math.max(.1f,tool.getStats().getFloat(ToolStats.MINING_SPEED))));
            OldMaterialEffects.apply(actor,OldMaterialEffects.MOMENTUM,time,n);
        }
    }
    static boolean copper(PlayerEntity player){
        if(player==null)return false;
        ItemStack held=player.func_184614_ca();
        if(held.func_190926_b()||!held.func_77942_o()||!(held.func_77973_b() instanceof slimeknights.tconstruct.library.tools.item.ModifiableItem))return false;
        ResourceLocation key=held.func_77973_b().getRegistryName();
        if(key==null||!LegacyTools.ID.equals(key.func_110624_b()))return false;
        ToolStack tool=ToolStack.from(held);
        return !tool.isBroken()&&(flags(tool)&XP)!=0;
    }
    static void killXP(LivingExperienceDropEvent e){
        if(!copper(e.getAttackingPlayer()))return;
        int xp=e.getDroppedExperience();
        if(xp>0)e.setDroppedExperience(1+Math.round(1.25f*xp+RANDOM.nextFloat()*.25f));
        else if(xp==0&&RANDOM.nextFloat()<.03f)e.setDroppedExperience(1);
    }
    static void blockXP(BlockEvent.BreakEvent e){
        if(!copper(e.getPlayer())||e.getPlayer().field_71075_bZ.field_75098_d)return;
        if(RANDOM.nextFloat()<.33f)e.setExpToDrop(e.getExpToDrop()+1);
    }
}
