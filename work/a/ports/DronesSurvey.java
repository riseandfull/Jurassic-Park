package jurassic.local;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.Tags;
import static jurassic.local.Drones.*;

/** 扫描列表只随打开的服务端菜单同步。实体与矿物分开限频，切换半径或模块时清除旧结果。 */
final class DronesSurvey {
    static final int ROWS=7;
    final Map<Integer,Integer> types=new HashMap<>(),ores=new HashMap<>();
    final List<Integer> lines=new ArrayList<>();
    int signature=-1,page,kind;
    long nextTypes,nextOres;
    int hostiles,animals,players,total;
    BlockPos closest;
    void sample(Copter d){
        ServerWorld w=(ServerWorld)d.field_70170_p;
        int radius=d.frame.radius();
        boolean all=d.has("scan2"),mobs=d.has("scan")||all,blocks=d.has("ore");
        int current=radius*8+(mobs?1:0)+(all?2:0)+(blocks?4:0);
        long now=w.func_82737_E();
        if(signature!=current){
            signature=current;nextTypes=nextOres=now;page=0;
            if(!mobs&&!blocks)kind=0;
        }
        if(now>=nextTypes){
            hostiles=animals=players=0;types.clear();
            if(mobs)for(Entity e:w.func_217357_a(Entity.class,d.func_174813_aQ().func_186662_g(radius))){
                if(e==d||!e.func_70089_S()||e.func_175149_v()||(!all&&!(e instanceof AnimalEntity)))continue;
                if(e instanceof PlayerEntity)players++;else if(e instanceof IMob)hostiles++;else if(e instanceof AnimalEntity)animals++;
                int id=Registry.field_212629_r.func_148757_b(e.func_200600_R());
                if(id>=0)types.merge(1+id,1,Integer::sum);
            }
            nextTypes=now+20;
        }
        if(now>=nextOres){
            total=0;closest=null;ores.clear();
            if(blocks){
                BlockPos origin=d.func_233580_cy_();
                int best=Integer.MAX_VALUE;
                for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
                    BlockPos column=origin.func_177982_a(x,0,z);
                    if(!w.func_175667_e(column))continue;
                    for(int y=-radius;y<=radius;y++){
                        BlockPos q=column.func_177982_a(0,y,0);
                        BlockState state=w.func_180495_p(q);
                        if(!(state.func_177230_c() instanceof OreBlock)&&!state.func_235714_a_(Tags.Blocks.ORES))continue;
                        int id=Registry.field_212618_g.func_148757_b(state.func_177230_c());
                        if(id<0)continue;
                        ores.merge(-1-id,1,Integer::sum);total++;
                        int dist=x*x+y*y+z*z;
                        if(dist<best){best=dist;closest=q;}
                    }
                }
            }
            nextOres=now+100;
        }
    }
    int pages(){return Math.max(1,(lines.size()+ROWS-1)/ROWS);}
    void write(DronesMenu m){
        sample(m.drone);
        int[] a=m.view;
        m.loc(62,closest);a[72]=hostiles;a[73]=animals;a[74]=players;a[75]=total;
        lines.clear();lines.addAll(ores.keySet());lines.addAll(types.keySet());
        lines.sort(Comparator.comparingInt((Integer id)->id>0?1:0).thenComparingInt(id->-count(id)).thenComparingInt(id->id));
        page=Math.min(page,pages()-1);
        a[89]=kind;a[90]=page;a[91]=pages();
        for(int i=0;i<ROWS;i++){
            int ix=page*ROWS+i,id=ix<lines.size()?lines.get(ix):0;
            m.pair(92+i*4,id);m.pair(94+i*4,count(id));
        }
    }
    int count(int id){return id==0?0:(id<0?ores:types).getOrDefault(id,0);}
    boolean button(int code){
        if(code==106)kind^=1;
        else if(code==107&&kind==1&&page>0)page--;
        else if(code==108&&kind==1&&page+1<pages())page++;
        else return false;
        return true;
    }
    static String name(int id){
        if(id<0){Block b=Registry.field_212618_g.func_148745_a(-1-id);if(b!=null)return b.func_235333_g_().getString();}
        if(id>0){EntityType<?> t=Registry.field_212629_r.func_148745_a(id-1);if(t!=null)return t.func_212546_e().getString();}
        return "";
    }
}
