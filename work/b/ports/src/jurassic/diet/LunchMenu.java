package jurassic.diet;

import net.minecraft.entity.player.*;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.Hand;

/** 同一份容器布局用于客户端和服务端。当前手上的午餐容器不能被交换、拾取或投入自身。 */
final class LunchMenu extends Container {
    final ItemStack bag;
    final Hand hand;
    final int capacity,limit,locked;
    final Inventory slots;
    private final Lunch lunch;
    private final boolean remote;
    static LunchMenu client(int id,PlayerInventory inv,PacketBuffer buf){
        Hand hand=buf.func_179257_a(Hand.class);
        return new LunchMenu(id,inv,inv.field_70458_d.func_184586_b(hand),hand,buf.readUnsignedByte(),buf.readUnsignedByte());
    }
    LunchMenu(int id,PlayerInventory inv,ItemStack bag,Hand hand,int count,int max){
        super(Diet.MENU.get(),id);
        this.bag=bag;this.hand=hand;this.capacity=count==6?6:3;this.limit=Math.max(1,Math.min(64,max));
        lunch=(Lunch)(capacity==6?Diet.BOX.get():Diet.BAG.get());remote=inv.field_70458_d.field_70170_p.field_72995_K;
        locked=hand==Hand.MAIN_HAND?capacity+27+inv.field_70461_c:-1;
        slots=new Inventory(capacity);
        for(int i=0;i<capacity;i++){
            if(!remote)slots.func_70299_a(i,lunch.load(bag,i));
            func_75146_a(new Slot(slots,i,88-capacity*9+i*18,19){
                @Override public boolean func_75214_a(ItemStack stack){return Diet.edible(stack);}
                @Override public int func_75219_a(){return limit;}
                @Override public int func_178170_b(ItemStack stack){return Math.min(limit,stack.func_77976_d());}
            });
        }
        slots.func_110134_a(ignored->flush());
        for(int i=9;i<36;i++)func_75146_a(new Slot(inv,i,8+i%9*18,51+(i/9-1)*18));
        for(int i=0;i<9;i++){
            final boolean held=hand==Hand.MAIN_HAND&&i==inv.field_70461_c;
            func_75146_a(new Slot(inv,i,8+i*18,109){
                @Override public boolean func_82869_a(PlayerEntity player){return !held;}
                @Override public boolean func_75214_a(ItemStack stack){return !held;}
            });
        }
    }
    void flush(){
        if(!remote)for(int i=0;i<capacity;i++)lunch.save(bag,i,slots.func_70301_a(i));
    }
    @Override public boolean func_75145_c(PlayerEntity p){
        return remote||p.func_184586_b(hand)==bag&&!bag.func_190926_b()&&!Lunch.isOpen(bag)&&p.func_70089_S();
    }
    @Override public ItemStack func_184996_a(int index,int button,ClickType mode,PlayerEntity p){
        if(!func_75145_c(p)||index==locked&&locked>=0||index>=capacity+36||mode==ClickType.SWAP||
           mode==ClickType.PICKUP_ALL||mode==ClickType.QUICK_CRAFT||mode==ClickType.CLONE)return ItemStack.field_190927_a;
        ItemStack ret=super.func_184996_a(index,button,mode,p);flush();return ret;
    }
    @Override public ItemStack func_82846_b(PlayerEntity p,int index){
        if(index<0||index>=capacity+36||index==locked||!func_75145_c(p))return ItemStack.field_190927_a;
        Slot src=func_75139_a(index);ItemStack stack=src.func_75211_c();
        if(stack.func_190926_b()||index>=capacity&&!Diet.edible(stack))return ItemStack.field_190927_a;
        ItemStack old=stack.func_77946_l();
        if(index<capacity){
            if(!func_75135_a(stack,capacity,capacity+36,true))return ItemStack.field_190927_a;
        }else{
            for(int pass=0;pass<2;pass++)for(int i=0;i<capacity&&!stack.func_190926_b();i++){
                ItemStack current=slots.func_70301_a(i);
                if(pass==1&&current.func_190926_b())slots.func_70299_a(i,stack.func_77979_a(Math.min(limit,stack.func_77976_d())));
                else if(pass==0&&current.func_77969_a(stack)&&ItemStack.func_77970_a(current,stack)){
                    int n=Math.min(stack.func_190916_E(),Math.min(limit,current.func_77976_d())-current.func_190916_E());
                    if(n>0){current.func_190917_f(n);stack.func_190918_g(n);}
                }
            }
        }
        if(stack.func_190916_E()==old.func_190916_E())return ItemStack.field_190927_a;
        if(stack.func_190926_b())src.func_75215_d(ItemStack.field_190927_a);
        else src.func_75218_e();
        flush();return old;
    }
    @Override public void func_75134_a(PlayerEntity p){flush();super.func_75134_a(p);}
}
