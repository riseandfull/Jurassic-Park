package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.api.misc.IDisplayStandItem;
import de.ellpeck.actuallyadditions.mod.ActuallyAdditions;
import de.ellpeck.actuallyadditions.mod.items.*;
import net.minecraft.block.*;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.*;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.potion.*;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.api.distmarker.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;

@Mod.EventBusSubscriber(modid=ActuallyAdditions.MODID)
public final class Equipment {
    private static final String FLIGHT="AAWingsGranted";
    private static final String[] IDS={"speed","haste","strength","jump_boost","regeneration","resistance","fire_resistance","water_breathing","invisibility","night_vision"};
    public static void init(){
        for(int i=0;i<IDS.length;i++){
            final int index=i;
            ActuallyItems.ITEMS.register("ring_of_"+IDS[i],()->new Ring(index,false));
            ActuallyItems.ITEMS.register("advanced_ring_of_"+IDS[i],()->new Ring(index,true));
        }
        ActuallyItems.ITEMS.register("ring_of_liquid_banning",ItemWaterRemovalRing::new);
        ActuallyItems.ITEMS.register("spawner_shard",()->new Item(ActuallyItems.defaultProps()));
        ActuallyItems.ITEMS.register("spawner_changer",Changer::new);
    }
    private static final class Ring extends Item implements IDisplayStandItem{
        final int index;
        final boolean advanced;
        Ring(int index,boolean advanced){
            super(ActuallyItems.defaultProps().stacksTo(1).rarity(index==0||index==6?Rarity.UNCOMMON:index==1||index==5||index==8?Rarity.EPIC:Rarity.RARE));
            this.index=index;
            this.advanced=advanced;
        }
        private Effect effect(){
            switch(index){
                case 0:return Effects.MOVEMENT_SPEED;
                case 1:return Effects.DIG_SPEED;
                case 2:return Effects.DAMAGE_BOOST;
                case 3:return Effects.JUMP;
                case 4:return Effects.REGENERATION;
                case 5:return Effects.DAMAGE_RESISTANCE;
                case 6:return Effects.FIRE_RESISTANCE;
                case 7:return Effects.WATER_BREATHING;
                case 8:return Effects.INVISIBILITY;
                default:return Effects.NIGHT_VISION;
            }
        }
        private void apply(LivingEntity target){
            Effect e=effect();
            int duration=index==4?50:index==9?300:10;
            int level=advanced&&index<=5?1:0;
            EffectInstance prev=target.getEffect(e);
            if(prev!=null&&(prev.getAmplifier()>level||(index==4&&prev.getDuration()>1)))return;
            target.addEffect(new EffectInstance(e,duration,level,true,false));
        }
        @Override public void inventoryTick(ItemStack stack,World world,Entity holder,int slot,boolean selected){
            if(!world.isClientSide&&holder instanceof PlayerEntity&&(advanced||((PlayerEntity)holder).getMainHandItem()==stack))apply((LivingEntity)holder);
        }
        @Override public boolean update(ItemStack stack,TileEntity tile,int elapsed){
            World world=tile.getLevel();
            if(world==null||world.isClientSide)return false;
            int range=advanced?96:16;
            BlockPos origin=tile.getBlockPos();
            AxisAlignedBB bounds=new AxisAlignedBB(origin.offset(-range,-range,-range),origin.offset(range,range,range));
            List<LivingEntity> entities=world.getEntitiesOfClass(LivingEntity.class,bounds,e->e.isAlive()&&!e.isSpectator());
            if(entities.isEmpty())return false;
            if(advanced)for(LivingEntity e:entities)apply(e);
            else{
                LivingEntity target=null;
                for(LivingEntity e:entities)if(e.hasEffect(effect())){target=e;break;}
                if(target!=null&&world.random.nextInt(100)==0){
                    // 普通台座偶尔重新选择目标，不移除玩家原有的高等级或长效药水。
                    EffectInstance prev=target.getEffect(effect());
                    if(prev!=null&&prev.isAmbient()&&!prev.isVisible()&&prev.getAmplifier()==0&&prev.getDuration()<=(index==4?50:index==9?300:10))
                        target.removeEffect(effect());
                    target=null;
                }
                if(target==null)target=entities.get(world.random.nextInt(entities.size()));
                apply(target);
            }
            return true;
        }
        @Override public int getUsePerTick(ItemStack stack,TileEntity tile,int elapsed){return 325;}
        @OnlyIn(Dist.CLIENT)
        @Override public void appendHoverText(ItemStack stack,World level,List<ITextComponent> lines,ITooltipFlag flag){
            lines.add(new StringTextComponent(advanced?"放在背包中生效":"主手持有时生效").withStyle(TextFormatting.GOLD));
            lines.add(new StringTextComponent("置于展示台时消耗 325 CF/刻").withStyle(TextFormatting.GRAY));
        }
    }

    @SubscribeEvent public static void flight(TickEvent.PlayerTickEvent event){
        PlayerEntity p=event.player;
        if(event.phase!=TickEvent.Phase.END || !(p instanceof ServerPlayerEntity) || !p.isAlive())return;
        CompoundNBT tag=p.getPersistentData();
        if(p.isCreative()||p.isSpectator()){tag.remove(FLIGHT);return;}
        boolean has=!ItemWingsOfTheBats.getWingItem(p).isEmpty();
        if(has&&!p.abilities.mayfly){
            p.abilities.mayfly=true;tag.putBoolean(FLIGHT,true);p.onUpdateAbilities();
        }else if(!has&&tag.getBoolean(FLIGHT)){
            // 原本就可以飞行的玩家不写标记，不能在丢下翅膀时撤销其他来源的能力。
            tag.remove(FLIGHT);p.abilities.mayfly=false;p.abilities.flying=false;p.onUpdateAbilities();
        }
    }
    @SubscribeEvent public static void drops(LivingDropsEvent event){
        LivingEntity e=event.getEntityLiving();
        if(e.level.isClientSide||!(event.getSource().getEntity() instanceof PlayerEntity))return;
        if(LegacySettings.solidXP.get()&&e instanceof CreatureEntity&&e.level.random.nextInt(10)<=event.getLootingLevel()*2){
            int amount=1+e.level.random.nextInt(2+event.getLootingLevel());
            event.getDrops().add(new ItemEntity(e.level,e.getX(),e.getY(),e.getZ(),new ItemStack(ActuallyItems.SOLIDIFIED_EXPERIENCE.get(),amount)));
        }
        if(e.getType()==EntityType.BAT)((ItemWingsOfTheBats)ActuallyItems.WINGS_OF_THE_BATS.get()).onEntityDropEvent(event);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void shard(BlockEvent.BreakEvent e){
        if(e.getState().is(Blocks.SPAWNER)&&!e.getPlayer().isCreative()&&e.getWorld() instanceof net.minecraft.world.server.ServerWorld && e.getPlayer().hasCorrectToolForDrops(e.getState()))
            Block.popResource((World)e.getWorld(),e.getPos(),new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(ActuallyAdditions.MODID,"spawner_shard"))));
    }
    private static final class Changer extends Item{
        Changer(){super(ActuallyItems.defaultProps().stacksTo(1).rarity(Rarity.EPIC));}
        private boolean denied(ResourceLocation key){
            return key==null||de.ellpeck.actuallyadditions.mod.config.CommonConfig.Machines.SPAWNER_BLACKLIST.get().contains(key.toString());
        }
        private EntityType<?> stored(ItemStack stack){
            if(!stack.hasTag())return null;
            ResourceLocation key=ResourceLocation.tryParse(stack.getTag().getString("Entity"));
            if(denied(key)||!ForgeRegistries.ENTITIES.containsKey(key))return null;
            EntityType<?> type=ForgeRegistries.ENTITIES.getValue(key);
            return type==EntityType.PLAYER||type==EntityType.ENDER_DRAGON||type==EntityType.WITHER?null:type;
        }
        @Override public ActionResultType interactLivingEntity(ItemStack stack,PlayerEntity user,LivingEntity target,Hand hand){
            if(stored(stack)!=null||!(target instanceof MobEntity)||!target.isAlive()||!target.canChangeDimensions()||target.getType()==EntityType.ENDER_DRAGON||target.getType()==EntityType.WITHER)return ActionResultType.PASS;
            if(target instanceof TameableEntity&&((TameableEntity)target).isTame()&&!((TameableEntity)target).isOwnedBy(user))return ActionResultType.FAIL;
            ResourceLocation id=target.getType().getRegistryName();
            if(denied(id))return ActionResultType.FAIL;
            if(!user.level.isClientSide){
                stack.getOrCreateTag().putString("Entity",id.toString());
                target.remove();
            }
            return ActionResultType.SUCCESS;
        }
        @Override public ActionResultType useOn(ItemUseContext ctx){
            BlockPos pos=ctx.getClickedPos();World w=ctx.getLevel();PlayerEntity p=ctx.getPlayer();
            ItemStack stack=ctx.getItemInHand();EntityType<?> type=stored(stack);
            if(p==null||type==null||!w.mayInteract(p,pos)||!p.mayUseItemAt(pos,ctx.getClickedFace(),stack))return ActionResultType.PASS;
            TileEntity tile=w.getBlockEntity(pos);
            if(!(tile instanceof MobSpawnerTileEntity))return ActionResultType.PASS;
            if(!w.isClientSide){
                net.minecraft.world.spawner.AbstractSpawner logic=((MobSpawnerTileEntity)tile).getSpawner();
                CompoundNBT n=logic.save(new CompoundNBT());n.remove("SpawnPotentials");
                CompoundNBT spawn=new CompoundNBT();spawn.putString("id",type.getRegistryName().toString());n.put("SpawnData",spawn);
                logic.load(n);logic.setEntityId(type);
                tile.setChanged();BlockState state=w.getBlockState(pos);w.sendBlockUpdated(pos,state,state,3);
                stack.removeTagKey("Entity");if(!p.isCreative())stack.shrink(1);
            }
            return ActionResultType.SUCCESS;
        }
        @OnlyIn(Dist.CLIENT)
        @Override public void appendHoverText(ItemStack stack,World level,List<ITextComponent> lines,ITooltipFlag flag){
            EntityType<?> type=stored(stack);
            lines.add(new StringTextComponent(type==null?"右键捕获生物，再对着刷怪笼使用。":"已记录 "+type.getDescription().getString()).withStyle(TextFormatting.GOLD));
        }
    }
}
