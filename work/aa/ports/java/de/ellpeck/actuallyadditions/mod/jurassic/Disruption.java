package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.api.internal.IAtomicReconstructor;
import de.ellpeck.actuallyadditions.api.lens.Lens;
import net.minecraft.block.BlockState;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.world.World;

/** r59 的唱片彩蛋。没有额外透镜物品，装入其他透镜时以实际装入的为准。 */
public final class Disruption extends Lens {
    private static final int COST=150000;
    private static final String DONE="actuallyadditionsDisruptedAlready";

    @Override public int getColor(){return 0xf6ffb7;}
    @Override public int getDistance(){return 3;}
    @Override public boolean canInvoke(IAtomicReconstructor tile,Direction face,int baseCost){
        return tile.getEnergy()-baseCost>=COST;
    }
    @Override public boolean invoke(BlockState state,BlockPos pos,IAtomicReconstructor tile){
        World world=tile.getWorldObject();
        if(pos==null||world.isClientSide||tile.getEnergy()<COST||state.isAir(world,pos))return false;
        int x=pos.getX(),y=pos.getY(),z=pos.getZ();
        AxisAlignedBB area=new AxisAlignedBB(x-2,y-2,z-2,x+2,y+2,z+2);
        for(ItemEntity entity:world.getEntitiesOfClass(ItemEntity.class,area)){
            if(tile.getEnergy()<COST)break;
            ItemStack input=entity.getItem();
            if(!entity.isAlive()||input.isEmpty()||input.hasTag()&&input.getTag().getBoolean(DONE))continue;
            // 旧注册表有无物品方块，1.16 仍然如此。限制重试次数并跳过空结果。
            for(int attempt=0;attempt<32;attempt++){
                Item item=world.random.nextBoolean()?Registry.ITEM.getRandom(world.random):Registry.BLOCK.getRandom(world.random).asItem();
                if(item==null||item==Items.AIR)continue;
                ItemStack out=new ItemStack(item,input.getCount());
                if(out.isEmpty())continue;
                out.getOrCreateTag().putBoolean(DONE,true);
                entity.setItem(out);
                tile.extractEnergy(COST);
                break;
            }
        }
        return true;
    }
}
