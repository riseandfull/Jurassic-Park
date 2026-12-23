package jurassic.lights;
import net.minecraft.world.lighting.*;
import net.minecraft.world.LightType;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.chunk.IChunkLightProvider;
import net.minecraft.util.math.*;

// 使用本机 1.16.5 原始光照引擎。区块已在客户端，Y=246 处尚无方块光数据。
public final class LightProof {
    static final IChunkLightProvider source=new IChunkLightProvider(){
        public IBlockReader func_217202_b(int x,int z){return null;}
        public IBlockReader func_212864_k_(){return null;}
    };
    public static void main(String[] args){
        WorldLightManager engine=new WorldLightManager(source,true,false);
        BlockPos p=new BlockPos(-126,246,-191);
        IWorldLightListener block=engine.func_215569_a(LightType.BLOCK);
        System.out.println("光源高度="+p.func_177956_o()+" 读取方块亮度="+block.func_215611_b(p));
        SectionPos section=SectionPos.func_218167_a(p);
        boolean live=args.length>0&&args[0].equals("loaded"),queued=args.length>0&&args[0].equals("queued");
        boolean unloaded=args.length>0&&args[0].equals("unloaded"),adjacent=args.length>0&&args[0].equals("adjacent");
        if(live||unloaded||adjacent){
            engine.func_215566_a(adjacent?SectionPos.func_218167_a(p.func_177982_a(0,-16,0)):section,false);
            engine.func_215575_a(99999,true,true);
        }
        if(unloaded){
            engine.func_215566_a(section,true);
            engine.func_215575_a(99999,true,true);
        }
        if(queued)engine.func_215574_a(LightType.BLOCK,section,new net.minecraft.world.chunk.NibbleArray(),true);
        System.out.println("快照="+(block.func_215612_a(section)!=null)+" 当前层="+engine.func_215572_a(LightType.BLOCK,section));
        boolean result=BlockEmission.submit(engine,block,p,15);
        if(result!=(live||adjacent))throw new AssertionError("点亮条件不符 "+live+" "+result);
        if((live||adjacent)&&!engine.func_215570_a())throw new AssertionError("有数据时应当提交更新");
        if(!live&&!adjacent){
            engine.func_215566_a(section,false);
            engine.func_215575_a(99999,true,true);
            if(!BlockEmission.submit(engine,block,p,15))throw new AssertionError("同步完成后应恢复光源");
        }
        System.out.println("通过 "+(args.length==0?"空段":args[0]));
    }
}
