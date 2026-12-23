package jurassic.field;

import java.util.*;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.CompoundNBT;
import net.minecraftforge.fml.network.*;
import static jurassic.field.VeinRules.*;
import static jurassic.field.Veins.*;

/** 客户端只请求当前显示的一页。实际修改通过需权限的原有指令完成。 */
final class VeinSync {
    static final class Query {
        final int list,page;
        final String match;
        Query(int list,int page,String match){
            this.list=list;this.page=page;this.match=match;
        }
    }
    static final class View {
        final CompoundNBT n;
        View(CompoundNBT n){this.n=n;}
    }
    static final Map<Integer,List<String>> cache=new java.util.concurrent.ConcurrentHashMap<>();
    static CompoundNBT snapshot(ServerPlayerEntity who,Query q){
        CompoundNBT n=new CompoundNBT();
        n.func_74757_a("admin",who==null||who.func_211513_k(2));
        n.func_74778_a("mode",who==null?cfg.getProperty("preferredMode","pressed"):choice(who));
        for(int i=0;i<LIMITS.length;i++)n.func_74768_a(LIMITS[i],number(i));
        for(String k:SWITCHES)n.func_74757_a(k,toggle(k));
        n.func_74768_a("list",q.list);
        if(q.list>=0&&q.list<TOOLS.length*2){
            List<String> all=cache.computeIfAbsent(q.list,i->members(TOOLS[i/2],i%2==0));
            String normalized=q.match.toLowerCase(Locale.ROOT).trim();
            int count=0;
            for(String id:all)if(id.contains(normalized))count++;
            int max=Math.max(1,(count+4)/5),page=Math.max(1,Math.min(max,q.page));
            n.func_74768_a("total",count);n.func_74768_a("max",max);n.func_74768_a("page",page);
            int from=5*(page-1),i=0;
            for(String id:all)if(id.contains(normalized)){
                if(i>=from)n.func_74778_a("row"+(i-from),id);
                if(++i==from+5)break;
            }
        }
        return n;
    }
    static void init(){
        WIRE.registerMessage(1,Query.class,(m,b)->{b.writeInt(m.list);b.writeInt(m.page);b.func_211400_a(m.match,128);},
            b->new Query(b.readInt(),b.readInt(),b.func_150789_c(128)),(m,s)->{
                NetworkEvent.Context c=s.get();ServerPlayerEntity player=c.getSender();
                if(player!=null)c.enqueueWork(()->{
                    if(m.list>=-1&&m.list<TOOLS.length*2)
                        WIRE.send(PacketDistributor.PLAYER.with(()->player),new View(snapshot(player,m)));
                });
                c.setPacketHandled(true);
            },Optional.of(NetworkDirection.PLAY_TO_SERVER));
        WIRE.registerMessage(2,View.class,(m,b)->b.func_150786_a(m.n),b->new View(b.func_150793_b()),(m,s)->{
            NetworkEvent.Context c=s.get();
            c.enqueueWork(()->{if(m.n!=null)VeinScreen.receive(m.n);});c.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
}
