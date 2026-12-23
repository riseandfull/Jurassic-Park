package squeek.applecore;

import java.util.*;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.*;
import net.minecraft.command.arguments.EntityArgument;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.network.*;
import net.minecraftforge.fml.network.simple.SimpleChannel;
import squeek.applecore.api.AppleCoreAPI;

@Mod("applecore")
public final class AppleCore {
    static final SimpleChannel WIRE=NetworkRegistry.newSimpleChannel(new ResourceLocation("applecore","stats"),()->"1","1"::equals,"1"::equals);
    private final Map<PlayerEntity,Status> sent=new WeakHashMap<>();
    public AppleCore(){
        WIRE.registerMessage(0,Status.class,(s,b)->{b.writeInt(s.id);b.writeFloat(s.saturation);b.writeFloat(s.exhaustion);},
            b->new Status(b.readInt(),b.readFloat(),b.readFloat()),(s,c)->{
                NetworkEvent.Context ctx=c.get();
                ctx.enqueueWork(()->AppleDisplay.receive(s));
                ctx.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        MinecraftForge.EVENT_BUS.register(this);
    }
    static final class Status {
        final int id;
        final float saturation,exhaustion;
        Status(int entity,float sat,float exh){id=entity;saturation=sat;exhaustion=exh;}
    }
    @SubscribeEvent public void clone(PlayerEvent.Clone event){
        PlayerEntity p=event.getPlayer();
        if(p.func_71024_bL() instanceof PlayerFoodStats)((PlayerFoodStats)p.func_71024_bL()).owner=p;
    }
    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayerEntity))return;
        ServerPlayerEntity p=(ServerPlayerEntity)event.player;
        if(p.field_71135_a==null)return;
        float sat=p.func_71024_bL().func_75115_e(),exh=AppleCoreAPI.accessor.getExhaustion(p);
        Status last=sent.get(p);
        if(last!=null&&last.saturation==sat&&Math.abs(last.exhaustion-exh)<.01f&&p.field_70173_aa%200!=0)return;
        Status update=new Status(p.func_145782_y(),sat,exh);
        sent.put(p,update);
        WIRE.send(PacketDistributor.PLAYER.with(()->p),update);
    }
    @SubscribeEvent public void commands(RegisterCommandsEvent event){
        event.getDispatcher().register(Commands.func_197057_a("hunger").requires(s->s.func_197034_c(4))
            // 纯数字也能是玩家名。先保留原参数范围，是否指定玩家由参数个数确定。
            .then(Commands.func_197056_a("player",EntityArgument.func_197096_c())
                .executes(AppleCore::self)
                .then(Commands.func_197056_a("value",IntegerArgumentType.integer(0,20))
                    .executes(c->set(c.getSource(),EntityArgument.func_197089_d(c,"player"),IntegerArgumentType.getInteger(c,"value"))))));
    }
    private static int self(CommandContext<CommandSource> ctx)throws CommandSyntaxException{
        String value=ctx.getNodes().get(ctx.getNodes().size()-1).getRange().get(ctx.getInput());
        StringReader in=new StringReader(value);
        int hunger=IntegerArgumentType.integer(0,20).parse(in);
        if(in.canRead())throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.readerInvalidInt().create(value);
        return set(ctx.getSource(),ctx.getSource().func_197035_h(),hunger);
    }
    private static int set(CommandSource source,ServerPlayerEntity p,int hunger){
        AppleCoreAPI.mutator.setHunger(p,hunger);
        if(p.func_71024_bL().func_75115_e()>hunger)AppleCoreAPI.mutator.setSaturation(p,hunger);
        source.func_197030_a(new TranslationTextComponent("applecore.commands.hunger.set.hunger.to",p.func_145748_c_(),hunger),true);
        return 1;
    }
    @SubscribeEvent public void before(BlockEvent.CropGrowEvent.Pre e){
        if(!(e.getWorld() instanceof World))return;
        World world=(World)e.getWorld();Event.Result vote=AppleCoreAPI.dispatcher.validatePlantGrowth(e.getState().func_177230_c(),world,e.getPos(),e.getState(),world.field_73012_v);
        if(vote!=Event.Result.DEFAULT&&e.getResult()!=Event.Result.DENY)e.setResult(vote);
    }
    @SubscribeEvent public void after(BlockEvent.CropGrowEvent.Post e){
        if(e.getWorld() instanceof World)AppleCoreAPI.dispatcher.announcePlantGrowth(e.getOriginalState().func_177230_c(),(World)e.getWorld(),e.getPos(),e.getState(),e.getOriginalState());
    }
}
