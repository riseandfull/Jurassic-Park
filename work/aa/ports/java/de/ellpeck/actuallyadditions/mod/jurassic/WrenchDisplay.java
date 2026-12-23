package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.ActuallyAdditions;
import de.ellpeck.actuallyadditions.mod.items.ItemLaserWrench;
import de.ellpeck.actuallyadditions.mod.network.*;
import net.minecraft.entity.player.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.NetworkDirection;

/** r59 的扳手显示模式属于玩家，换工具、换维度和重生时都保留。 */
@Mod.EventBusSubscriber(modid=ActuallyAdditions.MODID)
public final class WrenchDisplay {
    public static final String KEY="actuallyadditions:laser_wrench_mode";
    private static final String[] NAMES={"始终显示","始终隐藏","仅主手持激光扳手时显示"};
    private WrenchDisplay(){}

    private static int checked(int mode){return mode>=0&&mode<NAMES.length?mode:0;}
    public static int mode(PlayerEntity player){
        if(player==null)return 0;
        CompoundNBT saved=player.getPersistentData().getCompound(PlayerEntity.PERSISTED_NBT_TAG);
        return checked(saved.getInt(saved.contains(KEY,3)?KEY:"LaserWrenchMode"));
    }
    public static boolean visible(PlayerEntity player){
        int value=mode(player);
        return player!=null&&(value==0||value==2&&player.getMainHandItem().getItem() instanceof ItemLaserWrench);
    }
    private static void save(PlayerEntity player,int mode){
        CompoundNBT data=player.getPersistentData();
        CompoundNBT saved=data.getCompound(PlayerEntity.PERSISTED_NBT_TAG);
        saved.putInt(KEY,checked(mode));
        data.put(PlayerEntity.PERSISTED_NBT_TAG,saved);
    }
    public static void cycle(PlayerEntity player){
        if(!(player instanceof ServerPlayerEntity))return;
        int next=(mode(player)+1)%NAMES.length;
        save(player,next);
        send(player);
        if(!(player instanceof net.minecraftforge.common.util.FakePlayer))
            player.displayClientMessage(new StringTextComponent("中继器光束　"+NAMES[next]),true);
    }
    public static void send(PlayerEntity player){
        if(!(player instanceof ServerPlayerEntity))return;
        CompoundNBT tag=new CompoundNBT();
        tag.putInt("Mode",mode(player));
        PacketHandler.sendTo(new PacketServerToClient(tag,DISPLAY),(ServerPlayerEntity)player);
    }
    public static void restore(PlayerEntity player,int previous){
        CompoundNBT saved=player.getPersistentData().getCompound(PlayerEntity.PERSISTED_NBT_TAG);
        if(previous>=0&&previous<NAMES.length&&!saved.contains(KEY,3)&&!saved.contains("LaserWrenchMode",3))
            save(player,previous);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e){
        PlayerEntity player=e.getPlayer();
        if(!(player instanceof ServerPlayerEntity))return;
        restore(player,de.ellpeck.actuallyadditions.mod.data.PlayerData.getDataFromPlayer(player).oldWrenchMode());
        send(player);
    }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent e){send(e.getPlayer());}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){send(e.getPlayer());}
    // 原版会跳过手持物品时的潜行交互。仅为配置用物品恢复方块交互，尊重其它模组的拒绝。
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOW)
    public static void configure(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event){
        if(!event.getPlayer().isShiftKeyDown()||event.getItemStack().isEmpty()
            ||event.getItemStack().getItem()!=de.ellpeck.actuallyadditions.mod.config.CommonConfig.Other.relayConfigureItem
            ||event.getUseBlock()!=net.minecraftforge.eventbus.api.Event.Result.DEFAULT
            ||event.getUseItem()==net.minecraftforge.eventbus.api.Event.Result.DENY)return;
        if(event.getWorld().getBlockState(event.getPos()).getBlock() instanceof de.ellpeck.actuallyadditions.mod.blocks.BlockLaserRelay)
            event.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.ALLOW);
    }
    public static final IDataHandler DISPLAY=(tag,context)->{
        if(context.getDirection()==NetworkDirection.PLAY_TO_CLIENT)receive(tag.getInt("Mode"));
    };
    @OnlyIn(Dist.CLIENT)
    private static void receive(int mode){
        PlayerEntity player=net.minecraft.client.Minecraft.getInstance().player;
        if(player!=null)save(player,mode);
    }
    @OnlyIn(Dist.CLIENT)
    public static void hint(java.util.List<net.minecraft.util.text.ITextComponent> lines){
        PlayerEntity player=net.minecraft.client.Minecraft.getInstance().player;
        if(player!=null)lines.add(new StringTextComponent("中继器光束　"+NAMES[mode(player)]));
        lines.add(new StringTextComponent("无绑定时潜行右击空气切换显示模式。"));
    }
}
