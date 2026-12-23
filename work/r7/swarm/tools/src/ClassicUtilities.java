package jurassic.utilities;

import com.wuest.prefab.ModRegistry;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.NetworkDirection;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

/** 自定义房屋仍由官方初始房图纸打开，建造请求只传外观和可选项，不接受任意方块或坐标。 */
@Mod(ClassicUtilities.ID)
public final class ClassicUtilities {
    static final String ID="jurassicutilities";
    static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(new ResourceLocation(ID,"house"),
        ()->"1","1"::equals,"1"::equals);
    static final Map<ServerPlayerEntity,Target> targets=new WeakHashMap<>();
    public ClassicUtilities(){
        CHANNEL.registerMessage(0,Design.class,Design::write,Design::read,ClassicUtilities::request,Optional.of(NetworkDirection.PLAY_TO_SERVER));
        MinecraftForge.EVENT_BUS.register(this);
    }
    static final class Target {
        final BlockPos pos;
        final ServerWorld world;
        final Hand hand;
        final ItemStack item;
        Target(ServerPlayerEntity p,BlockPos pos,Hand hand){
            this.pos=pos;this.world=p.func_71121_q();this.hand=hand;this.item=p.func_184586_b(hand);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void use(PlayerInteractEvent.RightClickBlock event){
        if(!(event.getPlayer() instanceof ServerPlayerEntity)||event.getWorld().func_201670_d())return;
        ServerPlayerEntity p=(ServerPlayerEntity)event.getPlayer();
        if(event.getFace()==Direction.UP&&event.getItemStack().func_77973_b()==ModRegistry.StartHouse.get()&&
            event.getUseItem()!=net.minecraftforge.eventbus.api.Event.Result.DENY)
            targets.put(p,new Target(p,event.getPos(),event.getHand()));
    }
    @SubscribeEvent
    public void disconnect(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event){
        if(event.getPlayer() instanceof ServerPlayerEntity)targets.remove(event.getPlayer());
    }
    static boolean build(ServerPlayerEntity p,Design design){
        Target t=targets.remove(p);
        if(t==null||!design.valid()||!p.func_70089_S()||p.func_175149_v()||p.func_71121_q()!=t.world||
            p.func_184586_b(t.hand)!=t.item||t.item.func_190926_b()||t.item.func_77973_b()!=ModRegistry.StartHouse.get())return false;
        BlockPos pos=t.pos;
        double reach=p.func_233637_b_(net.minecraftforge.common.ForgeMod.REACH_DISTANCE.get())+1;
        if(p.func_70092_e(pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5)>reach*reach||
            !t.world.func_175667_e(pos)||t.world.func_175623_d(pos))return false;
        return new HousePlan(p,t,design).place();
    }
    private static void request(Design design,Supplier<NetworkEvent.Context> ctx){
        NetworkEvent.Context context=ctx.get();
        context.enqueueWork(()->{
            ServerPlayerEntity p=context.getSender();
            if(p!=null&&!build(p,design))
                p.func_146105_b(new StringTextComponent("无法在这里建造。请握住图纸重新选择地面，避开容器、保护区和高度边界。"),false);
        });
        context.setPacketHandled(true);
    }
    static final class Design {
        static final int LIGHT=1,BED=2,BENCH=4,CHEST=8,STOCK=16,FARM=32,MINE=64,FLAT=128;
        int width=9,depth=9,stone=0,roof=0,wood=0,front=2,flags=255;
        boolean has(int bit){return (flags&bit)!=0;}
        boolean valid(){
            return width>=5&&width<=16&&depth>=5&&depth<=16&&stone>=0&&stone<3&&roof>=0&&roof<3
                &&wood>=0&&wood<6&&front>=0&&front<4&&flags>=0&&flags<=255;
        }
        void write(PacketBuffer b){for(int value:new int[]{width,depth,stone,roof,wood,front,flags})b.writeByte(value);}
        static Design read(PacketBuffer b){
            Design d=new Design();
            d.width=b.readUnsignedByte();d.depth=b.readUnsignedByte();d.stone=b.readUnsignedByte();d.roof=b.readUnsignedByte();
            d.wood=b.readUnsignedByte();d.front=b.readUnsignedByte();d.flags=b.readUnsignedByte();
            return d;
        }
    }
}
