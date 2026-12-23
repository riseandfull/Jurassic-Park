package local.survival;

import static local.survival.Survival.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.network.*;
import sereneseasons.api.season.*;
import sereneseasons.config.SeasonsConfig;
import sereneseasons.handler.season.SeasonHandler;
import sereneseasons.season.SeasonSavedData;

/** 对应旧 TANCommand 的两个名称、三个子命令。体温明细只发给主动打开它的玩家。 */
final class TrailCommands {
    static final Set<UUID> watching=ConcurrentHashMap.newKeySet();
    static void setup(IEventBus game){
        game.addListener(TrailCommands::register);
        game.addListener(TrailCommands::logout);
        NET.registerMessage(1,ClimateTrace.class,ClimateTrace::encode,ClimateTrace::decode,(trace,ctx)->{
            NetworkEvent.Context c=ctx.get();
            c.enqueueWork(()->ClimateTrace.client=trace.visible?trace:null);
            c.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    static void logout(PlayerEvent.PlayerLoggedOutEvent event){
        if(event.getPlayer() instanceof ServerPlayerEntity)watching.remove(event.getPlayer().func_110124_au());
    }
    static void register(RegisterCommandsEvent event){
        for(String name:new String[]{"toughasnails","tan"}){
            event.getDispatcher().register(Commands.func_197057_a(name).requires(s->s.func_197034_c(2))
                .then(Commands.func_197057_a("tempinfo").executes(c->toggle(c.getSource())))
                .then(Commands.func_197057_a("settemp").then(Commands.func_197056_a("temperature",IntegerArgumentType.integer(0,25))
                    .executes(c->setTemperature(c.getSource(),IntegerArgumentType.getInteger(c,"temperature")))))
                .then(Commands.func_197057_a("setseason").then(Commands.func_197056_a("season",StringArgumentType.word())
                    .suggests((c,b)->{
                        String start=b.getRemaining().toLowerCase(Locale.ROOT);
                        for(Season.SubSeason s:Season.SubSeason.values()){
                            String value=s.name().toLowerCase(Locale.ROOT);
                            if(value.startsWith(start))b.suggest(value);
                        }
                        return b.buildFuture();
                    }).executes(c->setSeason(c.getSource(),StringArgumentType.getString(c,"season"))))));
        }
    }
    static boolean watching(ServerPlayerEntity p){return watching.contains(p.func_110124_au());}
    static boolean connected(ServerPlayerEntity p){
        return p.field_71135_a!=null&&!(p instanceof net.minecraftforge.common.util.FakePlayer);
    }
    static void send(ServerPlayerEntity p,ClimateTrace trace,int body,int timer){
        if(!connected(p))return;
        trace.body=body;trace.timer=timer;
        NET.send(PacketDistributor.PLAYER.with(()->p),trace);
    }
    static void refresh(ServerPlayerEntity p,boolean update){
        CompoundNBT n=Climate.data(p);
        ClimateTrace trace=watching(p)?new ClimateTrace(true):null;
        int[] next=Climate.sample(p,p.func_233580_cy_(),n,trace);
        if(update){n.func_74768_a("target",next[0]);n.func_74768_a("change",next[1]);}
        int body=Climate.clamp(n.func_74762_e("body"));
        if(connected(p))NET.send(PacketDistributor.PLAYER.with(()->p),new Reading(body,next[0]));
        if(trace!=null)send(p,trace,body,n.func_74762_e("timer"));
    }
    static int toggle(CommandSource source)throws CommandSyntaxException{
        ServerPlayerEntity p=source.func_197035_h();
        requireTemperature();
        boolean show=watching.add(p.func_110124_au());
        if(show)refresh(p,false);
        else{watching.remove(p.func_110124_au());send(p,new ClimateTrace(false),0,0);}
        source.func_197030_a(new StringTextComponent(show?"已开启体温明细，再次输入 /tan tempinfo 关闭":"已关闭体温明细"),false);
        return 1;
    }
    static int setTemperature(CommandSource source,int value)throws CommandSyntaxException{
        ServerPlayerEntity p=source.func_197035_h();
        requireTemperature();
        p.func_195063_d(TrailItems.HYPO.get());p.func_195063_d(TrailItems.HYPER.get());
        CompoundNBT n=Climate.data(p);
        n.func_74768_a("body",value);n.func_74768_a("timer",0);
        refresh(p,true);
        source.func_197030_a(new StringTextComponent("体温已调为 "+value+" / 25"),false);
        return 1;
    }
    static void requireTemperature()throws CommandSyntaxException{
        if(!TrailSettings.TEMPERATURE.get())
            throw new SimpleCommandExceptionType(new StringTextComponent("当前世界已关闭体温系统")).create();
    }
    static int setSeason(CommandSource source,String name)throws CommandSyntaxException{
        World w=source.func_197035_h().field_70170_p;
        if(!SeasonsConfig.isDimensionWhitelisted(w.func_234923_W_()))
            throw new SimpleCommandExceptionType(new StringTextComponent("当前维度没有启用季节")).create();
        Season.SubSeason next;
        try{next=Season.SubSeason.valueOf(name.toUpperCase(Locale.ROOT));}
        catch(IllegalArgumentException bad){
            throw new SimpleCommandExceptionType(new StringTextComponent("没有这个节气，请按 Tab 查看可用名称")).create();
        }
        // 与官方命令共用同一份存档和同步通知，遵守节气天数配置。
        SeasonSavedData saved=SeasonHandler.getSeasonSavedData(w);
        saved.seasonCycleTicks=SeasonHelper.getSeasonState(w).getSubSeasonDuration()*next.ordinal();
        saved.func_76185_a();
        SeasonHandler.sendSeasonUpdate(w);
        source.func_197030_a(new StringTextComponent("节气已切换为 "+next.name().toLowerCase(Locale.ROOT)),false);
        return 1;
    }
}
