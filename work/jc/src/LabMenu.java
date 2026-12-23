package local.jurassic;

import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.registries.*;
import static local.jurassic.Jurassic.*;

final class LabMenu extends Container {
    static final DeferredRegister<ContainerType<?>> MENUS=DeferredRegister.create(ForgeRegistries.CONTAINERS,ID);
    static final RegistryObject<ContainerType<LabMenu>> TYPE=MENUS.register("laboratory",()->IForgeContainerType.create((window,inv,buf)->new LabMenu(window,inv,new Inventory(27),buf.readUnsignedByte())));
    static void init(IEventBus bus){MENUS.register(bus);}
    static void show(PlayerEntity owner,Bench tile){
        if(!(owner instanceof ServerPlayerEntity))return;
        int step=tile.step();
        NetworkHooks.openGui((ServerPlayerEntity)owner,new SimpleNamedContainerProvider((id,inv,p)->new LabMenu(id,inv,tile,step),tile.title()),buf->buf.writeByte(step));
    }
    // 旧版纹理上可直接操作的槽。其余槽在侧栏，保持原有 27 格自动化存档与输送方向。
    static final int[][][] POS={
        {{23,26,41,26,59,26,23,44,41,44,59,44},{},{108,26,126,26,144,26,108,44,126,44,144,44}},
        {{55,26},{55,47},{108,28,126,28,108,46,126,46}},
        {{44,16,44,36,44,56},{66,16,66,36,66,56},{113,16,113,36,113,56}},
        {{38,22},{24,49,50,49},{119,26,137,26,119,44,137,44}},
        {{24,49},{50,49,50,13},{119,26,137,26,119,44,137,44}},
        {{34,14},{34,50},{97,32}},
        {{33,28,56,21,79,14,102,21,125,28},{79,49},{}},
        {{55,13},{105,13},{81,60}},
        {{56,17},{56,53},{108,26,126,26,144,26,108,44,126,44,144,44}}
    };
    final int step;
    final IInventory buffer;
    final int[] view=new int[14]; // 五路剩余刻、五路温度、余水、循环光盘、等待出料与手动状态
    LabMenu(int id,PlayerInventory inv,IInventory tile,int mode){
        super(TYPE.get(),id);step=Math.max(0,Math.min(8,mode));buffer=tile;
        for(int i=0;i<27;i++){
            int row=i/9,col=i%9;
            int[] at=POS[step][row];
            int extra=col-at.length/2;
            int x=extra<0?at[col*2]:190+extra%5*18;
            int y=extra<0?at[col*2+1]:16+row*52+extra/5*18;
            final int index=i;
            func_75146_a(new Slot(tile,i,x,y){
                @Override public boolean func_75214_a(ItemStack s){return Bench.valid(step,index,s);}
            });
        }
        for(int i=0;i<27;i++)func_75146_a(new Slot(inv,9+i,8+i%9*18,84+i/9*18));
        for(int i=0;i<9;i++)func_75146_a(new Slot(inv,i,8+i*18,142));
        for(int i=0;i<view.length;i++)func_216958_a(IntReferenceHolder.func_221497_a(view,i));
        refresh();
    }
    void refresh(){
        if(!(buffer instanceof Lab.Device))return;
        Lab.Device d=(Lab.Device)buffer;
        for(int i=0;i<5;i++){
            view[i]=d.active(i).func_190926_b()?0:(int)Math.max(1,Math.min(30000,d.end(i)-d.func_145831_w().func_82737_E()));
            view[i+5]=d.heat[i];
        }
        view[10]=d.water;view[11]=d.cycleDisc?1:0;
        view[12]=0;view[13]=0;
        for(int i=0;i<d.lanes();i++)if(!d.products.get(i).func_190926_b())view[12]|=1<<i;
        if(!d.auto&&!d.sample.func_190926_b())view[13]=(step==7&&d.finish==0)?1:2;
    }
    @Override public void func_75142_b(){refresh();super.func_75142_b();}
    @Override public boolean func_75145_c(PlayerEntity p){return buffer.func_70300_a(p);}
    @Override public boolean func_75140_a(PlayerEntity p,int code){
        if(p.func_175149_v()||!func_75145_c(p)||!(buffer instanceof Bench))return false;
        Bench d=(Bench)buffer;
        if(step==3&&code==105){
            d.cycleDisc=!d.cycleDisc;
            d.func_70296_d();refresh();return true;
        }
        if(step!=6||code<0||code>=105)return false;
        d.heat[code/21]=code%21*5;d.func_70296_d();refresh();return true;
    }
    @Override public ItemStack func_82846_b(PlayerEntity p,int index){
        if(index<0||index>=field_75151_b.size())return ItemStack.field_190927_a;
        Slot slot=field_75151_b.get(index);
        if(!slot.func_75216_d()||!slot.func_82869_a(p))return ItemStack.field_190927_a;
        ItemStack raw=slot.func_75211_c(),copy=raw.func_77946_l();boolean moved;
        if(index<27)moved=func_75135_a(raw,27,63,true);
        else{
            boolean second=step==7&&sameInFirst(raw);
            if(!second&&Bench.valid(step,0,raw))moved=func_75135_a(raw,0,9,false);
            else if(Bench.valid(step,9,raw))moved=func_75135_a(raw,9,18,false);
            else moved=index<54?func_75135_a(raw,54,63,false):func_75135_a(raw,27,54,false);
        }
        if(!moved||copy.func_190916_E()==raw.func_190916_E())return ItemStack.field_190927_a;
        if(raw.func_190926_b())slot.func_75215_d(ItemStack.field_190927_a);else slot.func_75218_e();
        slot.func_190901_a(p,raw);return copy;
    }
    boolean sameInFirst(ItemStack s){
        for(int i=0;i<9;i++)if(buffer.func_70301_a(i).func_77973_b()==s.func_77973_b())return true;
        return false;
    }
}

