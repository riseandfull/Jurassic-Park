package jurassic.forest;

import forestry.api.climate.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.LazyOptional;

/** 叠加室内气候，只拦截温室内部的三维坐标。室外、普通环境改造仪和存档仍由 Forestry 维护。 */
final class GreenClimate implements IClimateRoot {
    static IClimateRoot original;
    static void install(){
        if(ClimateManager.climateRoot instanceof GreenClimate)return;
        original=ClimateManager.climateRoot;
        if(original!=null)ClimateManager.climateRoot=new GreenClimate();
    }
    @Override public LazyOptional<IClimateListener> getListener(World w,BlockPos p){return original.getListener(w,p);}
    @Override public IClimateState getBiomeState(World w,BlockPos p){return original.getBiomeState(w,p);}
    @Override public IClimateProvider getDefaultClimate(World w,BlockPos p){return original.getDefaultClimate(w,p);}
    @Override public IClimateState getState(World w,BlockPos p){return getWorldClimate(w).getState(p);}
    @Override public IWorldClimateHolder getWorldClimate(World w){
        IWorldClimateHolder base=original.getWorldClimate(w);
        return new Holder(w,base);
    }
    static final class Holder implements IWorldClimateHolder {
        final World world;
        final IWorldClimateHolder base;
        Holder(World w,IWorldClimateHolder base){this.world=w;this.base=base;}
        GreenNetwork.Room inside(BlockPos p){
            GreenNetwork.Grid grid=GreenNetwork.grid(world);
            grid.assemble(world);
            return grid.containing(p);
        }
        @Override public IClimateState getState(BlockPos p){
            IClimateState state=base.getState(p);
            GreenNetwork.Room room=inside(p);
            if(room==null)return state;
            GreenTile source=Greenhouse.tile(world,room.low);
            if(source==null)return state;
            // 同一座温室只读取一次参考坐标的生物群系。跨区块或跨群系时，
            // 官方蜂箱与控制面板应读到同一组数值。已有环境改造仪的区域仍叠加其基础值。
            if(!state.isPresent())return ClimateManager.stateHelper.create(
                room.baseTemp+source.temperature,room.baseHum+source.humidity).toImmutable();
            return ClimateManager.stateHelper.create(
                Math.min(2.5f,Math.max(0f,state.getTemperature()+source.temperature)),
                Math.min(2.5f,Math.max(0f,state.getHumidity()+source.humidity))).toImmutable();
        }
        @Override public long getLastUpdate(BlockPos p){
            GreenNetwork.Room r=inside(p);
            long baseTime=base.getLastUpdate(p);
            return r==null?baseTime:baseTime^Long.MIN_VALUE^r.lastChange;
        }
        @Override public boolean hasTransformers(BlockPos p){return inside(p)!=null||base.hasTransformers(p);}
        @Override public long getLastUpdate(long p){return base.getLastUpdate(p);}
        @Override public IClimateState getClimate(long p){return base.getClimate(p);}
        @Override public int getRange(long p){return base.getRange(p);}
        @Override public boolean isCircular(long p){return base.isCircular(p);}
        @Override public void addTransformer(long key,long pos){base.addTransformer(key,pos);}
        @Override public void removeTransformer(long key,long pos){base.removeTransformer(key,pos);}
        @Override public void updateTransformer(IClimateTransformer t){base.updateTransformer(t);}
        @Override public void removeTransformer(IClimateTransformer t){base.removeTransformer(t);}
        @Override public boolean isPositionInTransformerRange(long key,Position2D p){return base.isPositionInTransformerRange(key,p);}
    }
}
