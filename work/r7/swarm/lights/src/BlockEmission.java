package jurassic.lights;

import net.minecraft.util.math.*;
import net.minecraft.world.lighting.*;
import net.minecraft.world.LightType;

final class BlockEmission {
    static boolean submit(WorldLightManager engine,IWorldLightListener block,BlockPos pos,int value){
        if(block.func_215611_b(pos)>=value)return false;
        // 1.16.5 的方块光能读取待同步的网络快照，实际写入则要求当前区段已分配。
        // getDebugData 读取正在更新的 SectionLightStorage 层级，0 为有方块，1 为其邻区，2 为无数据。
        // 只在本次客户端刻跳过无数据的光源。下个客户端刻仍会按当前位置重新计算。
        SectionPos section=SectionPos.func_218167_a(pos);
        if(block.func_215612_a(section)==null)return false;
        String level=engine.func_215572_a(LightType.BLOCK,section);
        if(!"0".equals(level)&&!"1".equals(level))return false;
        engine.func_215573_a(pos,value);
        return true;
    }
}
