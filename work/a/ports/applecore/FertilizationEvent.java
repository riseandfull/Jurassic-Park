package squeek.applecore.api.plants;

import java.util.Random;
import net.minecraft.block.*;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.eventbus.api.Event;

public class FertilizationEvent extends Event {
    @Event.HasResult public static class Fertilize extends FertilizationEvent {
        public final Block block;
        public final World world;
        public final BlockPos pos;
        public final BlockState state;
        public final Random random;
        public Fertilize(Block b,World w,BlockPos at,BlockState s,Random rng){block=b;world=w;pos=at;state=s;random=rng;}
    }
    public static class Fertilized extends FertilizationEvent {
        public final Block block;
        public final World world;
        public final BlockPos pos;
        public final BlockState currentState,previousState;
        public Fertilized(Block b,World w,BlockPos at,BlockState now,BlockState old){block=b;world=w;pos=at;currentState=now;previousState=old;}
        public Fertilized(Block b,World w,BlockPos at,BlockState old){this(b,w,at,w.func_180495_p(at),old);}
    }
}
