package jurassic.forest;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import static jurassic.forest.Kiln.*;

/** 同一游戏刻的放置和拆除合并查验。只看已经载入的区块，跨区块的燃烧进度暂停。 */
public final class KilnGrid {
    private static final Map<World,Set<BlockPos>> CHANGES=new WeakHashMap<>();
    private static final Direction[] DIRS=Direction.values();
    static void changed(World w,BlockPos pos){
        if(!w.field_72995_K)CHANGES.computeIfAbsent(w,k->new LinkedHashSet<>()).add(pos.func_185334_h());
    }
    @SubscribeEvent public void update(TickEvent.WorldTickEvent e){
        if(e.phase==TickEvent.Phase.END&&!e.world.field_72995_K)flush(e.world);
    }
    @SubscribeEvent public void unload(WorldEvent.Unload e){
        if(e.getWorld() instanceof net.minecraft.world.server.ServerWorld)CHANGES.remove(e.getWorld());
    }
    static void flush(World w){
        Set<BlockPos> changed=CHANGES.remove(w);
        if(changed==null)return;
        Set<BlockPos> pending=new LinkedHashSet<>(changed);
        for(BlockPos p:changed)for(Direction d:DIRS)pending.add(p.func_177972_a(d));
        while(!pending.isEmpty()){
            BlockPos p=pending.iterator().next();
            pending.remove(p);
            if(!w.func_175667_e(p)||!(w.func_180495_p(p).func_177230_c() instanceof Part))continue;
            Layout structure=new Layout(w,p);
            pending.removeAll(structure.parts.keySet());
            if(!structure.paused)structure.reconcile(w,!Collections.disjoint(changed,structure.parts.keySet()));
        }
    }
    static String use(World w,BlockPos pos,PlayerEntity player,boolean ignite){
        flush(w);
        Layout grid=new Layout(w,pos);
        if(grid.paused)return "等待相邻区块载入。";
        KilnTile active=grid.reconcile(w,false);
        if(grid.error!=null)return grid.error;
        if(active!=null)return "炭窑正在烧制，完成 "+active.elapsed*100/grid.duration+"%。";
        if(!ignite)return "炭窑已成形。用火把、打火石或燧石点火，耗时约 "+grid.duration/20+" 秒。";
        if(player.func_175149_v()||!player.field_71075_bZ.field_75099_e)return "当前无法点燃炭窑。";
        for(BlockPos p:grid.parts.keySet())if(!w.func_175660_a(player,p))return "你无权点燃此处的炭窑。";
        grid.shape(w,true);
        KilnTile kiln=grid.controller(w);
        if(kiln==null){
            grid.shape(w,false);
            return "未能点燃，请检查壤土与原木堆。";
        }
        kiln.start(grid);
        return "点燃炭窑。预计 "+grid.duration/20+" 秒后烧成。";
    }
    static final class Layout {
        final Map<BlockPos,Block> parts=new LinkedHashMap<>();
        final Map<BlockPos,Integer> edges=new HashMap<>();
        BlockPos anchor;
        byte[] codes;
        boolean paused;
        String error;
        int duration;
        Layout(World w,BlockPos start){
            List<BlockPos> queue=new ArrayList<>();
            Set<BlockPos> seen=new HashSet<>();
            queue.add(start);
            seen.add(start);
            int x0=start.func_177958_n(),y0=start.func_177956_o(),z0=start.func_177952_p(),x1=x0,y1=y0,z1=z0;
            for(int i=0;i<queue.size();i++){
                BlockPos p=queue.get(i);
                if(!w.func_175667_e(p)){paused=true;continue;}
                Block b=w.func_180495_p(p).func_177230_c();
                if(!(b instanceof Part))continue;
                parts.put(p,b);
                int x=p.func_177958_n(),y=p.func_177956_o(),z=p.func_177952_p();
                x0=Math.min(x0,x);x1=Math.max(x1,x);
                y0=Math.min(y0,y);y1=Math.max(y1,y);
                z0=Math.min(z0,z);z1=Math.max(z1,z);
                // 最多检查原上界容积。玩家大量平铺原木堆时阻止无界扩张。
                if(parts.size()>9*9*6){error="炭窑过大，请将相邻窑堆分开。";return;}
                for(Direction d:DIRS){
                    BlockPos adj=p.func_177972_a(d);
                    if(seen.add(adj))queue.add(adj);
                }
            }
            if(paused)return;
            int dx=x1-x0+1,dy=y1-y0+1,dz=z1-z0+1;
            if(dx>9||dz>9||dy>6){error="炭窑底面至多 9×9，高度至多 6 层。";return;}
            if(parts.size()<20||dx<4||dz<4||dy<2){error="炭窑至少 4×2×4，外层用壤土包住原木堆。";return;}
            anchor=new BlockPos(x0,y0,z0);
            codes=new byte[3+parts.size()];
            codes[0]=(byte)dx;codes[1]=(byte)dy;codes[2]=(byte)dz;
            int count=0,logs=0,heat=0;
            for(int y=0;y<dy;y++){
                int width=dx-2*y,depth=dz-2*y;
                if(width<1||depth<1||width*depth<4){error="炭窑顶部至少需要四格壤土。";return;}
                for(int z=y;z<dz-y;z++)for(int x=y;x<dx-y;x++){
                    BlockPos p=anchor.func_177982_a(x,y,z);
                    int edge=edge(x-y,z-y,width,depth);
                    Block block=parts.get(p);
                    boolean outside=y==dy-1||edge!=0;
                    if(outside&&!(block instanceof Loam)){error="炭窑外壳缺少壤土 "+coordinate(p);return;}
                    if(!outside&&!(block instanceof LogPile)){error="炭窑内层缺少原木堆 "+coordinate(p);return;}
                    edges.put(p,edge);
                    int grade=outside?0:((LogPile)block).grade;
                    codes[3+count++]=(byte)grade;
                    if(!outside){logs++;heat+=KilnData.HEAT[grade];}
                }
            }
            if(count!=parts.size()||logs==0){error="炭窑每层四边向内缩一格，请移除多余堆料。";return;}
            duration=heat*1000/logs;
        }
        static int edge(int x,int z,int dx,int dz){
            if(z==0)return x==0?5:x==dx-1?6:3;
            if(z==dz-1)return x==0?7:x==dx-1?8:4;
            return x==0?1:x==dx-1?2:0;
        }
        static String coordinate(BlockPos p){return "("+p.func_177958_n()+", "+p.func_177956_o()+", "+p.func_177952_p()+")";}
        KilnTile controller(World w){
            if(anchor==null||!w.func_175667_e(anchor))return null;
            TileEntity t=w.func_175625_s(anchor);
            return t instanceof KilnTile?(KilnTile)t:null;
        }
        KilnTile reconcile(World w,boolean changed){
            KilnTile active=controller(w);
            boolean keep=error==null&&!changed&&active!=null&&active.matches(this);
            shape(w,keep);
            return keep?active:null;
        }
        void shape(World w,boolean active){
            for(Map.Entry<BlockPos,Block> e:parts.entrySet()){
                if(!(e.getValue() instanceof Loam))continue;
                BlockPos p=e.getKey();
                BlockState old=w.func_180495_p(p);
                if(!(old.func_177230_c() instanceof Loam))continue;
                Block b=active&&p.equals(anchor)?ROOT.get():LOAM.get();
                BlockState s=b.func_176223_P().func_206870_a(EDGE,error==null?edges.get(p):0).func_206870_a(LIT,active);
                if(old!=s)w.func_180501_a(p,s,2|16);
            }
        }
        void finish(World w){
            for(Map.Entry<BlockPos,Block> e:parts.entrySet()){
                Block b=e.getValue();
                BlockPos p=e.getKey();
                int grade=b instanceof LogPile?((LogPile)b).grade:0;
                BlockState ash=ASH.get().func_176223_P().func_206870_a(EDGE,edges.get(p)).func_206870_a(GRADE,grade);
                w.func_180501_a(p,ash,2|16);
            }
        }
    }
}

