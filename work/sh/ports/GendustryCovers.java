package jurassic.ports;
import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.items.*;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.*;
import static jurassic.ports.Gendustry.*;

final class GendustryCovers {
    final Unit unit;
    final int[] sides=new int[6];
    boolean error;
    int tick;
    GendustryCovers(Unit tile){unit=tile;}
    int signal(Direction side){int mode=sides[side.func_176745_a()];return mode==3&&error||mode==4&&!error?15:0;}
    ItemStack stack(int code){return new ItemStack(code==1?IMPORT.get():code==2?EXPORT.get():SENSOR.get());}
    void drop(){for(int code:sides)if(code!=0)Block.func_180635_a(unit.func_145831_w(),unit.func_174877_v(),stack(code));}
    void save(CompoundNBT n){for(int i=0;i<6;i++)n.func_74768_a("side"+i,sides[i]);}
    void read(CompoundNBT n){for(int i=0;i<6;i++){int v=n.func_74762_e("side"+i);sides[i]=v<0||v>4?0:v;}}
    void notifySide(){
        unit.func_70296_d();
        unit.func_145831_w().func_195593_d(unit.func_174877_v(),unit.func_195044_w().func_177230_c());
    }
    boolean click(PlayerEntity p,ItemStack held,Direction side){
        int at=side.func_176745_a(),code=sides[at];
        Item it=held.func_77973_b();
        int type=it==IMPORT.get()?1:it==EXPORT.get()?2:it==SENSOR.get()?3:0;
        if(type>0&&code==0){
            sides[at]=type;if(!p.func_184812_l_())held.func_190918_g(1);
        }else if(held.func_190926_b()&&code>0&&p.func_225608_bj_()){
            sides[at]=0;
            ItemStack s=stack(code);if(!p.func_184812_l_()&&!p.field_71071_by.func_70441_a(s))p.func_199701_a_(s);
        }else if(type==3&&code>=3)sides[at]=code==3?4:3;
        else if(type==0)return false;
        p.func_146105_b(new StringTextComponent(new String[]{"已取下盖板","自动输入","自动输出","出错时发出红石信号","正常时发出红石信号"}[sides[at]]),true);
        notifySide();return true;
    }
    void tick(boolean stop){
        if(++tick%8!=0)return;
        World w=unit.func_145831_w();BlockPos origin=unit.func_174877_v();
        boolean bad=unit.work!=null?unit.work.status!=0&&unit.work.status!=10:
            stop||unit.hive==null||unit.hive.getQueen().func_190926_b()||unit.power.getEnergyStored()<unit.hive.energy()||unit.hive.errors.hasErrors();
        if(error!=bad){error=bad;for(int code:sides)if(code>=3){notifySide();break;}}
        if(stop||unit.work!=null&&unit.work.paused)return;
        for(Direction side:Direction.values()){
            int code=sides[side.func_176745_a()];if(code!=1&&code!=2)continue;
            BlockPos pos=origin.func_177972_a(side);if(!w.func_175667_e(pos))continue;
            TileEntity neighbor=w.func_175625_s(pos);if(neighbor==null||neighbor==unit)continue;
            IItemHandler target=neighbor.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,side.func_176734_d()).orElse(null);
            IItemHandler own=unit.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,null).orElse(null);
            if(target!=null&&own!=null){if(code==1)move(target,own);else move(own,target);}
            if(unit.work==null||unit.work.media.getTanks()==0)continue;
            IFluidHandler fluid=neighbor.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY,side.func_176734_d()).orElse(null);
            if(fluid==null)continue;
            if(code==1)FluidUtil.tryFluidTransfer(unit.work.media,fluid,1000,true);
            else FluidUtil.tryFluidTransfer(fluid,unit.work.media,1000,true);
        }
    }
    void move(IItemHandler source,IItemHandler target){
        for(int i=0;i<source.getSlots();i++){
            ItemStack sample=source.extractItem(i,8,true);if(sample.func_190926_b())continue;
            int n=sample.func_190916_E()-ItemHandlerHelper.insertItemStacked(target,sample.func_77946_l(),true).func_190916_E();
            if(n<=0)continue;
            ItemStack moving=source.extractItem(i,n,false);
            ItemStack rest=ItemHandlerHelper.insertItemStacked(target,moving,false);
            if(!rest.func_190926_b())rest=source.insertItem(i,rest,false);
            if(!rest.func_190926_b())Block.func_180635_a(unit.func_145831_w(),unit.func_174877_v(),rest);
            return;
        }
    }
}

