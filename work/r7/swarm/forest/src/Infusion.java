package jurassic.forest;

import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.*;
import static jurassic.forest.Forest.*;

/** 四个花粉槽、一个酒瓶槽和一个成品槽随手持浸泡器保存。服务端只对当前这一件物品结算。 */
public final class Infusion extends Container {
    final Inventory contents=new Inventory(6);
    final PlayerEntity user;
    final ItemStack tool;
    final Hand hand;
    final int locked;
    Infusion(int id,PlayerInventory inv,Hand hand){
        super(MENU.get(),id);
        this.user=inv.field_70458_d;this.hand=hand;
        tool=user.func_184586_b(hand);
        locked=hand==Hand.MAIN_HAND?inv.field_70461_c:40;
        if(tool.func_77973_b()==INFUSER.get()&&tool.func_77942_o()){
            NonNullList<ItemStack> data=NonNullList.func_191197_a(6,ItemStack.field_190927_a);
            ItemStackHelper.func_191283_b(tool.func_77978_p(),data);
            for(int i=0;i<6;i++)contents.func_70299_a(i,data.get(i));
        }
        for(int i=0;i<6;i++){
            final int slot=i;
            func_75146_a(new Slot(contents,i,i<2?152:12,i<2?12+i*60:12+(i-2)*20){
                @Override public boolean func_75214_a(ItemStack s){
                    return slot==0?s.func_77973_b() instanceof Mead:slot>=2&&pollen(s)!=0;
                }
                @Override public int func_75219_a(){return slot<2?1:64;}
            });
        }
        for(int row=0;row<4;row++)for(int column=0;column<9;column++){
            final int index=row==3?column:(row+1)*9+column;
            func_75146_a(new Slot(inv,index,8+column*18,row==3?161:103+row*18){
                @Override public boolean func_82869_a(PlayerEntity p){return index!=locked;}
                @Override public boolean func_75214_a(ItemStack stack){return index!=locked;}
            });
        }
    }
    static int pollen(ItemStack s){
        if(s.func_190926_b())return 0;
        String id=String.valueOf(s.func_77973_b().getRegistryName());
        return id.equals("forestry:pollen_cluster_normal")?21:id.equals("forestry:pollen_cluster_crystalline")?20:0;
    }
    @Override public boolean func_75145_c(PlayerEntity p){
        return p==user&&p.func_70089_S()&&!p.func_175149_v()&&tool.func_77973_b()==INFUSER.get()&&p.func_184586_b(hand)==tool;
    }
    void brew(){
        ItemStack base=contents.func_70301_a(0);
        if(base.func_190926_b()||!(base.func_77973_b() instanceof Mead)||!contents.func_70301_a(1).func_190926_b())return;
        int normal=-1,crystal=-1;
        for(int i=2;i<6;i++){
            int level=pollen(contents.func_70301_a(i));
            if(level==21&&normal<0)normal=i;
            if(level==20&&crystal<0)crystal=i;
        }
        if(normal<0&&crystal<0)return;
        ItemStack result=new ItemStack(CURATIVE.get());
        if(base.func_77942_o())result.func_77982_d(base.func_77978_p().func_74737_b());
        result.func_196082_o().func_74768_a("Antidote",normal>=0||Mead.strength(base)==21?21:20);
        if(normal>=0)contents.func_70298_a(normal,1);
        if(crystal>=0)contents.func_70298_a(crystal,1);
        contents.func_70298_a(0,1);
        contents.func_70299_a(1,result);
    }
    void save(){
        if(user.field_70170_p.field_72995_K||tool.func_77973_b()!=INFUSER.get())return;
        NonNullList<ItemStack> data=NonNullList.func_191197_a(6,ItemStack.field_190927_a);
        for(int i=0;i<6;i++)data.set(i,contents.func_70301_a(i));
        CompoundNBT snapshot=ItemStackHelper.func_191282_a(new CompoundNBT(),data);
        if(tool.func_77942_o()&&tool.func_77978_p().func_150295_c("Items",10).equals(snapshot.func_150295_c("Items",10)))return;
        tool.func_196082_o().func_218657_a("Items",snapshot.func_150295_c("Items",10));
        user.field_71071_by.func_70296_d();
    }
    @Override public void func_75142_b(){
        if(!user.field_70170_p.field_72995_K&&func_75145_c(user)){brew();save();}
        super.func_75142_b();
    }
    @Override public void func_75134_a(PlayerEntity p){
        if(func_75145_c(p))save();
        super.func_75134_a(p);
    }
    @Override public ItemStack func_184996_a(int i,int button,ClickType type,PlayerEntity p){
        if(type==ClickType.SWAP&&button==locked)return ItemStack.field_190927_a;
        if(!p.field_70170_p.field_72995_K&&!func_75145_c(p))return ItemStack.field_190927_a;
        ItemStack result=super.func_184996_a(i,button,type,p);
        if(!p.field_70170_p.field_72995_K){brew();save();}
        return result;
    }
    @Override public ItemStack func_82846_b(PlayerEntity p,int index){
        if(index<0||index>=field_75151_b.size())return ItemStack.field_190927_a;
        Slot slot=field_75151_b.get(index);
        if(!slot.func_75216_d()||!slot.func_82869_a(p))return ItemStack.field_190927_a;
        ItemStack s=slot.func_75211_c(),before=s.func_77946_l();
        boolean moved=index<6?func_75135_a(s,6,42,true):
            s.func_77973_b() instanceof Mead?func_75135_a(s,0,1,false):
            pollen(s)>0&&func_75135_a(s,2,6,false);
        if(!moved||s.func_190916_E()==before.func_190916_E())return ItemStack.field_190927_a;
        if(s.func_190926_b())slot.func_75215_d(ItemStack.field_190927_a);else slot.func_75218_e();
        slot.func_190901_a(p,s);
        return before;
    }
}
