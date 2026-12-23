package local.survival;

import net.minecraft.entity.player.*;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.items.SlotItemHandler;

// 复用原版三行容器的客户端布局。首格投料，后八格显示进度，下两行出料。
final class FarmMenu extends Container {
    final FarmMachines.Machine machine;
    final Inventory panel=new Inventory(26);
    final boolean press;
    int displayed=-1;
    FarmMenu(int id,PlayerInventory player,FarmMachines.Machine machine){
        super(ContainerType.field_221509_c,id);
        this.machine=machine;press=machine.kind().equals("presser");
        func_75146_a(new SlotItemHandler(machine.slots,0,8,18));
        for(int i=1;i<=26;i++){
            int x=8+i%9*18,y=18+i/9*18;
            if(i<=8||press&&i>10){
                if(i>10)panel.func_70299_a(i-1,pane(Items.field_221877_fW,"压榨产物出现在左侧两格"));
                func_75146_a(new Slot(panel,i-1,x,y){
                    @Override public boolean func_75214_a(ItemStack s){return false;}
                    @Override public boolean func_82869_a(PlayerEntity p){return false;}
                });
            }else func_75146_a(new SlotItemHandler(machine.slots,i-8,x,y){
                @Override public boolean func_75214_a(ItemStack s){return false;}
            });
        }
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)
            func_75146_a(new Slot(player,9+row*9+col,8+18*col,85+18*row));
        for(int col=0;col<9;col++)func_75146_a(new Slot(player,col,8+18*col,143));
        refresh();
    }
    static ItemStack pane(Item item,String name){return new ItemStack(item).func_200302_a(new StringTextComponent(name));}
    void refresh(){
        ItemStack in=machine.slots.getStackInSlot(0);
        int percent=in.func_190926_b()?-2:machine.goal==0?-1:100*machine.progress/machine.goal;
        if(percent==displayed&&panel.func_70301_a(0).func_77973_b()!=Items.field_190931_a)return;
        displayed=percent;
        String label;
        if(percent>=0)label="进度 "+percent+"%";
        else if(percent==-2)label=press?"放入水果、蜂巢、种子等":machine.kind().equals("apiary")?"放入蜂后，附近花草可加速":machine.kind().equals("watertrap")?"放入鱼饵":"放入谷物、水果或蔬菜诱饵";
        else if(machine.kind().equals("apiary"))label="蜂后耗尽后可合成蜂王浆";
        else if(press)label="准备压榨";
        else label="同高十字两格内需五格"+(machine.kind().equals("watertrap")?"水":"草地或泥土");
        for(int i=0;i<8;i++)panel.func_70299_a(i,pane(i*100<percent*8?Items.field_221857_fM:Items.field_221861_fO,label));
    }
    @Override public void func_75142_b(){refresh();super.func_75142_b();}
    @Override public boolean func_75145_c(PlayerEntity player){
        BlockPos pos=machine.func_174877_v();
        return !machine.func_145837_r()&&player.field_70170_p.func_175625_s(pos)==machine&&player.func_70092_e(pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5)<=64;
    }
    @Override public ItemStack func_82846_b(PlayerEntity p,int index){
        if(index<0||index>=field_75151_b.size())return ItemStack.field_190927_a;
        Slot slot=field_75151_b.get(index);
        if(!slot.func_75216_d()||!slot.func_82869_a(p))return ItemStack.field_190927_a;
        ItemStack current=slot.func_75211_c(),old=current.func_77946_l();
        if(index<27){
            if(!func_75135_a(current,27,63,true))return ItemStack.field_190927_a;
        }else if(!machine.accepts(current)||!func_75135_a(current,0,1,false))return ItemStack.field_190927_a;
        if(current.func_190926_b())slot.func_75215_d(ItemStack.field_190927_a);else slot.func_75218_e();
        slot.func_190901_a(p,current);machine.func_70296_d();return old;
    }
}
