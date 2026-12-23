package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.api.laser.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.BlockPos;
import java.util.*;

/** 只读取已交给本模组的世界数据，不搜索或修改外部旧存档。 */
public final class LegacyStorage {
    private LegacyStorage(){}

    public static UUID playerId(CompoundNBT player){
        UUID current=readId(player,"UUID");
        if(current!=null)return current;
        if(player.contains("MostSignificant",4)&&player.contains("LeastSignificant",4))
            return new UUID(player.getLong("MostSignificant"),player.getLong("LeastSignificant"));
        return null;
    }
    /** 1.10 的实体和方块实体把 UUID 拆成两个 long。字段不全时保留未绑定状态。 */
    public static UUID readId(CompoundNBT tag,String name){
        if(tag==null)return null;
        if(tag.hasUUID(name))return tag.getUUID(name);
        if(tag.contains(name+"Most",4)&&tag.contains(name+"Least",4))
            return new UUID(tag.getLong(name+"Most"),tag.getLong(name+"Least"));
        return null;
    }

    // r59 的端点只有坐标和 SuppressRender。不能把缺失坐标补成世界原点。
    public static boolean validLink(CompoundNBT tag){
        for(int i=0;i<2;i++)
            if(!tag.contains("x"+i,3)||!tag.contains("y"+i,3)||!tag.contains("z"+i,3))return false;
        if(tag.getInt("x0")==tag.getInt("x1")&&tag.getInt("y0")==tag.getInt("y1")&&tag.getInt("z0")==tag.getInt("z1"))return false;
        if(!tag.contains("Type"))return true;
        if(!tag.contains("Type",8))return false;
        String name=tag.getString("Type");
        if(name.isEmpty())return true;
        for(LaserType type:LaserType.values())if(type.name().equals(name))return true;
        return false;
    }

    // 一条损坏的连接不能使其余端点丢失，也不能让断开的两组设备继续互通。
    public static void addNetworks(Network source,Set<Network> networks){
        if(source.connections.isEmpty())return;
        Map<BlockPos,List<IConnectionPair>> byPosition=new HashMap<>();
        for(IConnectionPair link:source.connections)
            for(BlockPos pos:link.getPositions())byPosition.computeIfAbsent(pos,key->new ArrayList<>()).add(link);
        Deque<BlockPos> queue=new ArrayDeque<>();
        for(IConnectionPair link:source.connections){
            BlockPos start=link.getPositions()[0];
            if(!byPosition.containsKey(start))continue;
            Network component=new Network();
            queue.addLast(start);
            while(!queue.isEmpty()){
                List<IConnectionPair> adjacent=byPosition.remove(queue.removeFirst());
                if(adjacent==null)continue;
                for(IConnectionPair edge:adjacent)
                    if(component.connections.add(edge))for(BlockPos pos:edge.getPositions())queue.addLast(pos);
            }
            networks.add(component);
        }
    }
}
