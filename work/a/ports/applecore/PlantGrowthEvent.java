package squeek.applecore.api.plants;

import java.util.Random;
import net.minecraft.block.*;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.eventbus.api.Event;

public abstract class PlantGrowthEvent extends Event {
    public final Block block;
    public final World world;
    public final BlockPos pos;
    PlantGrowthEvent(Block b,World w,BlockPos at){block=b;world=w;pos=at;}
    @Event.HasResult
    public static final class AllowGrowthTick extends PlantGrowthEvent {
        public final BlockState state;
        public final Random random;
        public AllowGrowthTick(Block b,World w,BlockPos at,BlockState s,Random rng){super(b,w,at);state=s;random=rng;}
    }
    public static final class GrowthTick extends PlantGrowthEvent {
        public final BlockState currentState,previousState;
        public GrowthTick(Block b,World w,BlockPos at,BlockState now,BlockState old){
            super(b,w,at);currentState=now;previousState=old;
        }
        public GrowthTick(Block b,World w,BlockPos at,BlockState old){this(b,w,at,w.func_180495_p(at),old);}
    }
}
