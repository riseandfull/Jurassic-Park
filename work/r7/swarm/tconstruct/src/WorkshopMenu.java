package local.tinker;

import net.minecraft.entity.player.*;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.IntReferenceHolder;
import net.minecraftforge.items.*;

/** 客户端只提交按键编号。服务端依据当前材料和箱内实物重新验证配方。 */
public final class WorkshopMenu extends Container {
    private final LegacyWorkshop.Bench table;
    public final int kind;
    private final int inputs;
    private final IntReferenceHolder selected=IntReferenceHolder.func_221492_a();
    private final IntReferenceHolder low=IntReferenceHolder.func_221492_a(),high=IntReferenceHolder.func_221492_a();
    private final Inventory result=new Inventory(1);
    private final ItemStackHandler slots;
    public WorkshopMenu(int id,PlayerInventory inventory,LegacyWorkshop.Bench bench,int type){
        super(LegacyWorkshop.MENU.get(),id);
        table=bench;
        kind=type;
        slots=table==null?new ItemStackHandler(54):kind==LegacyWorkshop.CHEST?new Page():table.contents;
        func_216958_a(selected);func_216958_a(low);func_216958_a(high);
        if(kind==LegacyWorkshop.CHEST){
            inputs=54;
            for(int i=0;i<54;i++)slot(i,18+i%9*18,20+i/9*18);
        }else{
            inputs=kind==LegacyWorkshop.STENCIL?1:4;
            if(inputs==1)slot(0,58,76);
            else{
                slot(0,36,76);
                slot(1,58,67);
                slot(2,58,85);
                slot(3,142,76);
            }
            func_75146_a(new Slot(result,0,116,76){
                @Override public boolean func_75214_a(ItemStack s){return false;}
                @Override public boolean func_82869_a(PlayerEntity p){return false;}
            });
        }
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)
            func_75146_a(new Slot(inventory,9+row*9+col,18+18*col,135+18*row));
        for(int col=0;col<9;col++)func_75146_a(new Slot(inventory,col,18+18*col,193));
        refresh();
    }
    private void slot(int id,int x,int y){
        func_75146_a(new SlotItemHandler(slots,id,x,y){
            @Override public boolean func_75214_a(ItemStack stack){
                if(kind==LegacyWorkshop.CHEST)
                    return selection()*54+id<256&&(OldPatterns.pattern(stack)||OldPatterns.cast(stack))&&slots.isItemValid(id,stack);
                if(id==0)return kind==LegacyWorkshop.STENCIL?OldPatterns.pattern(stack):OldPatterns.index(stack)>=0;
                return id<3&&!OldPatterns.pattern(stack);
            }
            @Override public int func_75219_a(){return kind==LegacyWorkshop.CHEST||kind==LegacyWorkshop.BUILDER&&id==0?1:64;}
            @Override public int func_178170_b(ItemStack stack){return Math.min(func_75219_a(),stack.func_77976_d());}
            @Override public void func_75218_e(){if(table!=null)table.changed();super.func_75218_e();}
        });
    }
    public int selection(){return selected.func_221495_b();}
    public boolean available(int index){
        return index>=0&&index<20&&(((low.func_221495_b()|(high.func_221495_b()<<10))>>>index)&1)!=0;
    }
    public ItemStack preview(){return result.func_70301_a(0);}
    private void refresh(){
        if(table==null||kind==LegacyWorkshop.CHEST)return;
        selected.func_221494_a(kind==LegacyWorkshop.STENCIL?table.selected():OldPatterns.index(table.get(0)));
        int mask=0;
        LegacyWorkshop.Bench nearby=table.nearby();
        if(nearby!=null)for(int i=0;i<256;i++){
            int pattern=OldPatterns.index(nearby.get(i));
            if(pattern>=0)mask|=1<<pattern;
        }
        low.func_221494_a(mask&1023);high.func_221494_a(mask>>>10);
        result.func_70299_a(0,table.preview());
    }
    @Override public void func_75142_b(){refresh();super.func_75142_b();}
    @Override public boolean func_75145_c(PlayerEntity player){
        if(table==null)return true;
        BlockPos pos=table.func_174877_v();
        return !table.func_145837_r()&&player.field_70170_p.func_175625_s(pos)==table&&
            player.func_70092_e(pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5)<=64;
    }
    @Override public boolean func_75140_a(PlayerEntity player,int button){
        if(table==null||player.func_175149_v()||!func_75145_c(player))return false;
        if(kind==LegacyWorkshop.CHEST){
            if(button<0||button>4)return false;
            selected.func_221494_a(button);
        }else if(button>=0&&button<20){
            if(kind==LegacyWorkshop.STENCIL)table.select(button);
            else if(!table.exchange(button))return false;
        }else if(button==20||button==21){
            if(table.preview().func_190926_b())return false;
            ItemStack made=table.take(button==21);
            if(!made.func_190926_b()){
                made.func_77980_a(player.field_70170_p,player,1);
                ItemHandlerHelper.giveItemToPlayer(player,made);
            }
        }else return false;
        func_75142_b();
        return true;
    }
    @Override public ItemStack func_82846_b(PlayerEntity player,int index){
        if(index<0||index>=field_75151_b.size())return ItemStack.field_190927_a;
        Slot slot=field_75151_b.get(index);
        if(!slot.func_75216_d()||!slot.func_82869_a(player))return ItemStack.field_190927_a;
        ItemStack current=slot.func_75211_c(),old=current.func_77946_l();
        int start=inputs+(kind==LegacyWorkshop.CHEST?0:1);
        if(index<inputs){
            if(!func_75135_a(current,start,start+36,true))return ItemStack.field_190927_a;
        }else if(kind==LegacyWorkshop.CHEST){
            // 模具箱每个种类只存一件，不允许常规快速移动把整组模具写入单格。
            int target=-1;
            for(int i=0;i<inputs;i++)if(!field_75151_b.get(i).func_75216_d()&&field_75151_b.get(i).func_75214_a(current)){target=i;break;}
            if(target<0)return ItemStack.field_190927_a;
            field_75151_b.get(target).func_75215_d(current.func_77979_a(1));
        }else if(OldPatterns.pattern(current)){
            if(!field_75151_b.get(0).func_75214_a(current)||!func_75135_a(current,0,1,false))return ItemStack.field_190927_a;
        }else if(kind!=LegacyWorkshop.BUILDER||!func_75135_a(current,1,3,false))return ItemStack.field_190927_a;
        if(current.func_190926_b())slot.func_75215_d(ItemStack.field_190927_a);else slot.func_75218_e();
        slot.func_190901_a(player,current);refresh();return old;
    }
    /** 展示 54 格滑动窗口。翻页时继续复用原来的 256 格，不复制实际库存。 */
    final class Page extends ItemStackHandler {
        Page(){super(54);}
        private int source(int id){return selection()*54+id;}
        @Override public int getSlotLimit(int id){return 1;}
        @Override public boolean isItemValid(int id,ItemStack s){return source(id)<256&&table.contents.isItemValid(source(id),s);}
        @Override public ItemStack getStackInSlot(int id){return source(id)<256?table.get(source(id)):ItemStack.field_190927_a;}
        @Override public void setStackInSlot(int id,ItemStack s){if(source(id)<256)table.put(source(id),s);}
        @Override public ItemStack extractItem(int id,int amount,boolean test){
            return source(id)<256?table.contents.extractItem(source(id),amount,test):ItemStack.field_190927_a;
        }
    }
}
