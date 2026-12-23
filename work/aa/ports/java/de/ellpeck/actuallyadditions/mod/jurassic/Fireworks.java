package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.inventory.ContainerFireworkBox;
import de.ellpeck.actuallyadditions.mod.network.IDataHandler;
import de.ellpeck.actuallyadditions.mod.tile.TileEntityFireworkBox;
import net.minecraft.entity.player.ServerPlayerEntity;

/** 烟花盒共十二个选项，按旧版界面的可选范围校验。 */
public final class Fireworks {
    static final int[] LOW={0,1,1,0,0,1,0,0,0,0,0,0};
    static final int[] HIGH={5,4,3,1,1,6,1,1,1,1,1,4};
    public static final IDataHandler SLIDE=(tag,ctx)->{
        ServerPlayerEntity p=ctx.getSender();
        if(p==null||!(p.containerMenu instanceof ContainerFireworkBox))return;
        ContainerFireworkBox opened=(ContainerFireworkBox)p.containerMenu;
        if(opened.containerId==tag.getInt("Menu")&&opened.stillValid(p))
            opened.box.onNumberReceived(tag.getDouble("Value"),tag.getInt("Id"),p);
    };
    public static boolean valid(int id,double v){
        return id>=0&&id<LOW.length&&Double.isFinite(v)&&v>=LOW[id]&&v<=HIGH[id]&&(HIGH[id]==1||v==Math.rint(v));
    }
    public static double[] values(TileEntityFireworkBox box){
        return new double[]{box.intValuePlay,box.chargeAmount,box.flightTime,box.trailOrFlickerChance,box.flickerChance,box.colorAmount,
            box.typeChance0,box.typeChance1,box.typeChance2,box.typeChance3,box.typeChance4,box.areaOfEffect};
    }
}
