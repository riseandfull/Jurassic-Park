package jurassic.forest;

import java.util.*;
import forestry.api.climate.*;
import net.minecraft.block.*;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import static jurassic.forest.Greenhouse.*;

/** 按区块中的已加载部件组装温室。拓扑变化时才重算结构，常规更新只访问工作部件。 */
public final class GreenNetwork {
    private static final Map<World,Grid> WORLDS=new WeakHashMap<>();
    static Grid grid(World w){return WORLDS.computeIfAbsent(w,k->new Grid());}
    static void add(World w,BlockPos pos,Kind k){
        if(w==null||w.field_72995_K||k==null)return;
        Grid g=grid(w);
        if(g.parts.put(pos.func_185334_h(),k)!=k)g.dirty=true;
    }
    static void remove(World w,BlockPos pos){
        if(w==null||w.field_72995_K)return;
        Grid g=WORLDS.get(w);
        if(g!=null&&g.parts.remove(pos)!=null)g.dirty=true;
    }
    static Room room(World w,BlockPos pos){
        if(w==null||w.field_72995_K)return null;
        Grid g=WORLDS.get(w);if(g==null)return null;
        g.assemble(w);
        return g.rooms.get(pos);
    }
    static String reason(World w,BlockPos pos){
        Grid g=grid(w);g.assemble(w);
        return g.errors.getOrDefault(pos,"温室尚未连接，请检查外壳是否完整。");
    }
    @SubscribeEvent public void unload(WorldEvent.Unload event){
        if(event.getWorld() instanceof net.minecraft.world.server.ServerWorld)WORLDS.remove(event.getWorld());
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public void collect(EntityJoinWorldEvent e){
        World w=e.getWorld();
        if(w.field_72995_K||!(e.getEntity() instanceof ItemEntity))return;
        Grid g=WORLDS.get(w);if(g==null||g.active.isEmpty()&&!g.dirty)return;
        ItemEntity entity=(ItemEntity)e.getEntity();
        BlockPos pos=entity.func_233580_cy_();
        g.assemble(w);
        Room r=g.containing(pos);
        if(r==null||r.hatch==null||!w.func_175667_e(pos))return;
        if(!(w.func_175625_s(pos) instanceof forestry.api.lepidopterology.IButterflyCocoon))return;
        // 6.0.14 没有破茧事件。在茧格内只处理原版 onBlockTick 调用生成的物品，
        // 避免收走玩家丢弃或手工采收的物品。未装下的部分继续作为实体掉落。
        for(StackTraceElement frame:Thread.currentThread().getStackTrace()){
            if(!"onBlockTick".equals(frame.getMethodName())||
               !"forestry.lepidopterology.tiles.TileCocoon".equals(frame.getClassName()))continue;
            GreenTile hatch=tile(w,r.hatch);
            if(hatch==null||hatch.kind()!=Kind.BUTTERFLY_HATCH)return;
            ItemStack rest=entity.func_92059_d().func_77946_l();
            if(hatch.addLoot(rest))e.setCanceled(true);
            else entity.func_92058_a(rest);
            return;
        }
    }
    @SubscribeEvent public void update(TickEvent.WorldTickEvent e){
        if(e.phase!=TickEvent.Phase.END||e.world.field_72995_K)return;
        Grid g=WORLDS.get(e.world);
        if(g==null)return;
        g.assemble(e.world);
        for(Room room:g.active)room.tick(e.world);
    }

    static final class Grid {
        final Map<BlockPos,Kind> parts=new HashMap<>();
        final Map<BlockPos,Room> rooms=new HashMap<>();
        final Map<BlockPos,String> errors=new HashMap<>();
        final List<Room> active=new ArrayList<>();
        boolean dirty=true,assembling;
        void assemble(World w){
            if(!dirty||assembling)return;
            assembling=true;dirty=false;
            try{
                Set<BlockPos> remaining=new HashSet<>(parts.keySet());
                rooms.clear();errors.clear();active.clear();
                while(!remaining.isEmpty()){
                    List<BlockPos> touch=new ArrayList<>();
                    BlockPos seed=remaining.iterator().next();
                    remaining.remove(seed);touch.add(seed);
                    for(int i=0;i<touch.size();i++)for(Direction d:Direction.values()){
                        BlockPos next=touch.get(i).func_177972_a(d);
                        if(remaining.remove(next))touch.add(next);
                    }
                    Room r=new Room(touch);
                    String error=r.validate(parts);
                    if(error!=null){
                        for(BlockPos pos:touch){
                            errors.put(pos,error);
                            if(parts.get(pos)!=null&&parts.get(pos).regulates())setActive(w,pos,false);
                        }
                        continue;
                    }
                    active.add(r);
                    for(BlockPos pos:touch)rooms.put(pos,r);
                    r.attach(w);
                }
            }finally{assembling=false;}
        }
        Room containing(BlockPos p){
            for(Room r:active)if(r.inside(p))return r;
            return null;
        }
    }
    static void setActive(World w,BlockPos pos,boolean active){
        if(!w.func_175667_e(pos))return;
        BlockState s=w.func_180495_p(pos);
        if(s.func_177230_c() instanceof Panel&&s.func_177229_b(ACTIVE)!=active)w.func_180501_a(pos,s.func_206870_a(ACTIVE,active),2);
    }
    static final class Room {
        final List<BlockPos> parts,devices=new ArrayList<>(),controls=new ArrayList<>(),doors=new ArrayList<>();
        final BlockPos low,high;
        final int width,height,depth;
        BlockPos hatch;
        UUID owner;
        int access;
        long lastChange;
        float baseTemp,baseHum;
        final List<BlockPos> glass=new ArrayList<>();
        BitSet interior;
        float sun;
        long refreshSun;
        Room(List<BlockPos> parts){
            this.parts=parts;
            int a=Integer.MAX_VALUE,b=a,c=a,d=Integer.MIN_VALUE,e=d,f=d;
            for(BlockPos p:parts){
                a=Math.min(a,p.func_177958_n());b=Math.min(b,p.func_177956_o());c=Math.min(c,p.func_177952_p());
                d=Math.max(d,p.func_177958_n());e=Math.max(e,p.func_177956_o());f=Math.max(f,p.func_177952_p());
            }
            low=new BlockPos(a,b,c);high=new BlockPos(d,e,f);width=d-a+1;height=e-b+1;depth=f-c+1;
        }
        boolean innerBounds(BlockPos p){
            return p.func_177958_n()>low.func_177958_n()&&p.func_177958_n()<high.func_177958_n()
                &&p.func_177956_o()>low.func_177956_o()&&p.func_177956_o()<high.func_177956_o()
                &&p.func_177952_p()>low.func_177952_p()&&p.func_177952_p()<high.func_177952_p();
        }
        int index(BlockPos p){
            return p.func_177958_n()-low.func_177958_n()+width*(p.func_177952_p()-low.func_177952_p()+
                depth*(p.func_177956_o()-low.func_177956_o()));
        }
        boolean inside(BlockPos p){return innerBounds(p)&&(interior==null||interior.get(index(p)));}
        // 保留原组件按封闭空间认定阶梯屋顶的行为。矩形房间不需要分配室内体素表。
        boolean traceRoof(){
            int base=width*depth,total=base*height;
            BitSet seen=new BitSet(total);
            for(BlockPos pos:parts)seen.set(index(pos));
            int start=base+width+1;
            if(seen.get(start))return false;
            int[] todo=new int[total],steps={1,-1,width,-width,base,-base};
            int head=0,tail=1;todo[0]=start;
            seen.set(start);interior=new BitSet(total);interior.set(start);
            while(head<tail){
                int i=todo[head++];
                if(i%width==0||i%width==width-1||i%base<width||i%base>=base-width||i<base||i>=total-base)return false;
                for(int step:steps){
                    int j=i+step;
                    if(!seen.get(j)){seen.set(j);interior.set(j);todo[tail++]=j;}
                }
            }
            return true;
        }
        String validate(Map<BlockPos,Kind> types){
            if(width<5||depth<5||height<5||parts.size()<98)return "温室至少需要 5 × 5 × 5 的封闭外壳和 98 个部件。";
            if(width>64||depth>64||height>150)return "温室长宽最多 64 格，高度最多 150 格。";
            int outer=0,lower=0,raised=0;
            for(BlockPos p:parts){
                Kind k=types.get(p);
                if(k==null)return "温室的区块未完全载入。";
                int y=p.func_177956_o()-low.func_177956_o();
                if(!innerBounds(p)){
                    outer++;
                    if(y==0||y<=4&&(p.func_177958_n()==low.func_177958_n()||p.func_177958_n()==high.func_177958_n()||
                        p.func_177952_p()==low.func_177952_p()||p.func_177952_p()==high.func_177952_p()))lower++;
                }else if(k!=Kind.SPRINKLER){
                    if(y<4)return "温室内部只应悬挂喷头，请移除多余结构块。";
                    raised++;
                }
                if(k==Kind.BUTTERFLY_HATCH){
                    if(hatch!=null)return "温室只能安装一个蝴蝶收集口。";
                    hatch=p;
                }
                if(k==Kind.CONTROL)controls.add(p);
                if(k==Kind.GLASS)glass.add(p);
                if(k==Kind.DOOR)doors.add(p);
                if(k.regulates())devices.add(p);
            }
            int needed=width*height*depth-(width-2)*(height-2)*(depth-2);
            if(outer==needed)return raised==0?null:"温室内部只应悬挂喷头，请移除多余结构块。";
            if(height>5&&lower==width*depth+8*(width+depth-2)&&traceRoof())return null;
            return "温室未密封，请检查地板、屋顶和四壁。";
        }
        Direction through(BlockPos p,Kind k){
            Direction face=null;
            for(Direction d:Direction.values()){
                BlockPos a=p.func_177972_a(d);
                if(a.func_177958_n()<low.func_177958_n()||a.func_177958_n()>high.func_177958_n()||
                   a.func_177956_o()<low.func_177956_o()||a.func_177956_o()>high.func_177956_o()||
                   a.func_177952_p()<low.func_177952_p()||a.func_177952_p()>high.func_177952_p()){
                    if(face!=null)return null;
                    face=d;
                }
            }
            return k==Kind.HATCH_INPUT&&face!=null?face.func_176734_d():face;
        }
        void attach(World w){
            GreenTile source=tile(w,low);
            if(source==null)return;
            if(GreenClimate.original!=null){
                IClimateState initial=GreenClimate.original.getBiomeState(w,low);
                baseTemp=initial.getTemperature();baseHum=initial.getHumidity();
            }
            lastChange=w.func_82737_E()+1;
            Map<UUID,Integer> builders=new TreeMap<>();
            for(BlockPos p:parts){
                GreenTile t=tile(w,p);
                if(t==null)continue;
                if(t.builder!=null)builders.merge(t.builder,1,Integer::sum);
                t.refreshSkin(source);
            }
            int count=0;
            for(Map.Entry<UUID,Integer> pair:builders.entrySet())if(pair.getValue()>count){
                count=pair.getValue();owner=pair.getKey();
            }
            access=owner==null?0:source.access;
        }
        boolean owns(PlayerEntity player){return owner!=null&&player!=null&&owner.equals(player.func_110124_au());}
        boolean edit(PlayerEntity player){
            return access==0||owns(player)||player!=null&&player.func_211513_k(2);
        }
        boolean view(PlayerEntity player){return access==1||edit(player);}
        boolean toggle(World w,PlayerEntity p){
            GreenTile master=tile(w,low);if(master==null||!owns(p))return false;
            access=(access+1)%3;
            master.access=access;
            master.func_70296_d();
            for(BlockPos pos:parts){
                GreenTile t=tile(w,pos);if(t==null)continue;
                Kind k=t.kind();
                if(k==Kind.VALVE||k==Kind.GEARBOX||k==Kind.BUTTERFLY_HATCH||k!=null&&k.relay())
                    w.func_195593_d(pos,t.func_195044_w().func_177230_c());
            }
            return true;
        }
        boolean paused(World w){
            for(BlockPos p:controls)if(w.func_175640_z(p))return true;
            return false;
        }
        float transmission(World w,long tick){
            if(tick<refreshSun)return sun;
            int count=0;float total=0;
            for(BlockPos p:glass)if(w.func_175710_j(p)){
                GreenTile t=tile(w,p);
                if(t!=null){total+=t.transmission();count++;}
            }
            refreshSun=tick+220;
            sun=count==0?0:total/count;
            return sun;
        }
        static float change(float offset,float base,float step,float lower){
            return Math.max(lower-base,Math.min(2.5f-base,offset+step));
        }
        static float level(float v){
            v*=.95f;
            return Math.abs(v)<.001f?0:v;
        }
        void tick(World w){
            GreenTile source=tile(w,low);
            if(source==null)return;
            long now=w.func_82737_E();
            if(now%20==0)source.drainCan();
            boolean pause=paused(w);
            float t=source.temperature,h=source.humidity;
            if(now%22==0){
                if(!glass.isEmpty()&&w.func_72935_r()){
                    float sun=transmission(w,now);
                    if(sun>0)t=change(t,baseTemp,sun/100f,0);
                }
                for(BlockPos pos:doors){
                    BlockState state=w.func_180495_p(pos);
                    if(state.func_177230_c() instanceof Gate&&state.func_177229_b(DoorBlock.field_176519_b)){
                        t=change(t,baseTemp,-.0001f,.05f);h=change(h,baseHum,-.0001f,.05f);
                    }
                }
            }
            for(BlockPos pos:devices){
                if(pause){setActive(w,pos,false);continue;}
                GreenTile unit=tile(w,pos);
                if(unit==null)continue;
                Kind k=unit.kind();
                if(unit.work<20){
                    if(k==Kind.SPRINKLER){
                        if(source.consumeWater(2))unit.work+=4;
                    }else if(source.consumeEnergy(50))unit.work+=5;
                }
                if(unit.work>0){
                    --unit.work;
                    if(k==Kind.HEATER)t=change(t,baseTemp,.01f,0);
                    else if(k==Kind.FAN)t=change(t,baseTemp,-.01f,.05f);
                    else if(k==Kind.DRYER)h=change(h,baseHum,-.01f,.05f);
                    else if(k==Kind.SPRINKLER)h=change(h,baseHum,.02f,.05f);
                    unit.func_70296_d();
                }
                setActive(w,pos,unit.work>0);
            }
            if(!pause){t=level(t);h=level(h);}
            if(t!=source.temperature||h!=source.humidity){
                if(now%10==0)lastChange=now+1;
                source.temperature=t;source.humidity=h;source.func_70296_d();
            }
        }
    }
}
