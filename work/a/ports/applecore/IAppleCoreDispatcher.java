package squeek.applecore.api;

import net.minecraft.block.*;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.eventbus.api.Event;
import java.util.Random;

public interface IAppleCoreDispatcher {
    Event.Result validatePlantGrowth(Block b,World w,BlockPos at,BlockState state,Random random);
    void announcePlantGrowth(Block b,World w,BlockPos at,BlockState now,BlockState old);
    void announcePlantGrowth(Block b,World w,BlockPos at,BlockState old);
}
