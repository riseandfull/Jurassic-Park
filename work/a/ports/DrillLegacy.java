package jurassic.local;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;

/** 兼容旧 DrillHeads.dat 内单台钻机记录。必须由存档迁移方将选中的记录附到新机头上。 */
final class DrillLegacy {
    static ItemStack oldStack(CompoundNBT old){
        if(old.func_74762_e("Count")<=0)return ItemStack.field_190927_a;
        String id=old.func_74779_i("id");
        if(id.startsWith("minecraft:")){
            try{
                com.mojang.serialization.Dynamic<net.minecraft.nbt.INBT> value=new com.mojang.serialization.Dynamic<>(net.minecraft.nbt.NBTDynamicOps.field_210820_a,old.func_74737_b());
                CompoundNBT upgraded=(CompoundNBT)net.minecraft.util.datafix.DataFixesManager.func_210901_a().update(net.minecraft.util.datafix.TypeReferences.field_211295_k,value,512,2586).getValue();
                ItemStack n=ItemStack.func_199557_a(upgraded);
                if(!n.func_190926_b())return n;
            }catch(RuntimeException ignored){}
        }
        return ItemStack.func_199557_a(old);
    }
    static void pattern(DrillPlan plan,CompoundNBT list,int start,int length){
        if(!list.func_74764_b("Count"))return;
        for(int i=0;i<length;i++)plan.edit(start+i,oldStack(list.func_74775_l(i+"Item")),false);
    }
    static void load(Drill.Engine e,CompoundNBT old){
        e.active=false;e.plan.legacy=false;e.fuel=Math.max(0,old.func_74762_e("burntime"));
        int count=Math.max(25,Math.min(Drill.Engine.SIZE,old.func_74762_e("Count")));
        int middle=(count-1)/2;e.pages=Math.max(1,(count-1)/24);
        for(int i=0;i<count;i++){
            int n=i>middle?i-middle-1:i-1;
            int dst=i==0?0:n/12*24+n%12+(i>middle?13:1);
            e.box.func_70299_a(dst,oldStack(old.func_74775_l(i+"Item")));
        }
        CompoundNBT re=old.func_74775_l("reinforcement"),decor=old.func_74775_l("decoration");
        pattern(e.plan,re,0,16);
        for(int i=0;i<4;i++){
            int[] cond=re.func_74759_k("replacers"+i);
            if(cond.length!=5)continue;
            e.plan.mask[i]=0;for(int j=0;j<5;j++)if(cond[j]>0)e.plan.mask[i]|=1<<j;
        }
        for(int i=0;i<10;i++)pattern(e.plan,decor.func_74775_l("decoration"+i),16+8*i,8);
        pattern(e.plan,old.func_74775_l("incinerator").func_74775_l("toburn"),96,12);
        e.plan.phase=Math.floorMod(decor.func_74762_e("countindex"),10);
    }
}
