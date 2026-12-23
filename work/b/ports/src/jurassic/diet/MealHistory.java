package jurassic.diet;

import java.util.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;
import squeek.applecore.api.food.FoodValues;

/** 最新一餐在前。按玩家保存进食时的营养、世界时间及在线时间，切换时区或重登不丢失。 */
final class MealHistory {
    static ListNBT rows(CompoundNBT h){
        if(!h.func_150297_b("Meals",9))h.func_218657_a("Meals",new ListNBT());
        return h.func_150295_c("Meals",10);
    }
    static String id(ItemStack stack){return stack.func_77973_b().getRegistryName().toString();}
    private static Item lookup(String s){
        ResourceLocation name=ResourceLocation.func_208304_a(s);
        return name==null?null:ForgeRegistries.ITEMS.getValue(name);
    }
    static ItemStack oldItem(CompoundNBT n){
        String name=n.func_74779_i("id");
        if(name.isEmpty())return ItemStack.field_190927_a;
        String modern=FoodGroup.modern(name+":"+n.func_74762_e("Damage"));
        CompoundNBT copy=n.func_74737_b();
        copy.func_74778_a("id",modern);
        if(!copy.func_74764_b("Count"))copy.func_74774_a("Count",(byte)1);
        if(modern.startsWith("harvestcraft:")){
            for(String mod:new String[]{"pamhc2foodextended","pamhc2foodcore","pamhc2crops","pamhc2trees"}){
                String mapped=mod+modern.substring(12);
                Item it=lookup(mapped);
                if(it!=null&&it!=Items.field_190931_a){copy.func_74778_a("id",mapped);break;}
            }
        }
        return ItemStack.func_199557_a(copy);
    }
    static void migrate(PlayerEntity p,CompoundNBT h){
        if(h.func_74762_e("format")>=2)return;
        CompoundNBT legacy=p.getPersistentData().func_74775_l("PlayerPersisted").func_74775_l("SpiceOfLifeHistory");
        if(!h.func_74764_b("total")&&!legacy.func_150296_c().isEmpty()){
            h.func_74768_a("total",legacy.func_74762_e("Total"));
            h.func_74772_a("ticks",legacy.func_74763_f("Ticks"));
            h.func_74757_a("journal",legacy.func_74767_n("FoodJournal"));
            ListNBT previous=legacy.func_74775_l("History").func_150295_c("Foods",10);
            for(int i=previous.size()-1;i>=0&&rows(h).size()<DietRules.MAX_ROWS;i--){
                CompoundNBT n=previous.func_150305_b(i);ItemStack food=oldItem(n);
                if(!Diet.valid(food))continue;
                CompoundNBT row=entry(food,new FoodValues(n.func_74762_e("Hunger"),n.func_74760_g("Saturation")),n.func_74763_f("WorldTime"),n.func_74763_f("PlayerTime"));
                rows(h).add(row);
            }
        }
        for(int i=0;i<12;i++){
            String field="food"+i,item=h.func_74779_i(field);
            if(!item.isEmpty()){
                Item found=lookup(item);
                if(found!=null){
                    ItemStack food=new ItemStack(found);FoodValues base=FoodValues.get(food);
                    if(base!=null)rows(h).add(entry(food,base,p.field_70170_p.func_82737_E(),h.func_74763_f("ticks")));
                }
            }
            h.func_82580_o(field);
        }
        h.func_74768_a("format",2);
    }
    static CompoundNBT entry(ItemStack food,FoodValues values,long absolute,long relative){
        CompoundNBT row=food.func_77955_b(new CompoundNBT());
        // 避免异常超大的自定义标签挤满历史同步包，普通改名及配方食物仍保留标记。
        if(row.toString().length()>1024)row=new ItemStack(food.func_77973_b()).func_77955_b(new CompoundNBT());
        row.func_74774_a("Count",(byte)1);
        row.func_74768_a("Hunger",values.hunger);
        row.func_74776_a("Saturation",values.saturationModifier);
        row.func_74772_a("WorldTime",absolute);
        row.func_74772_a("PlayerTime",relative);
        return row;
    }
    static long age(CompoundNBT row,CompoundNBT history,DietRules r,long now){
        return Math.max(0,r.offline?now-row.func_74763_f("WorldTime"):history.func_74763_f("ticks")-row.func_74763_f("PlayerTime"));
    }
    static int hunger(ListNBT rows,int before){
        int value=0;
        for(int i=0;i<Math.min(before,rows.size());i++)value+=Math.max(0,rows.func_150305_b(i).func_74762_e("Hunger"));
        return value;
    }
    static boolean trim(CompoundNBT h,DietRules r,long now){
        ListNBT list=rows(h);int length=list.size(),keep=0,units=0;
        for(;keep<Math.min(length,DietRules.MAX_ROWS);keep++){
            CompoundNBT row=list.func_150305_b(keep);
            if(r.byHunger){
                if(units>=r.length)break;
                units+=Math.max(0,row.func_74762_e("Hunger"));
            }else if(r.byTime){
                if(age(row,h,r,now)>=24000L*r.length)break;
            }else if(keep>=r.length)break;
        }
        while(list.size()>keep)list.remove(list.size()-1);
        return list.size()!=length;
    }
    static int count(CompoundNBT h,ItemStack food){
        String key=id(food);int count=0;
        for(INBT tag:rows(h))if(key.equals(((CompoundNBT)tag).func_74779_i("id")))count++;
        return count;
    }
    static double factor(PlayerEntity p,ItemStack food,FoodValues raw,CompoundNBT h,DietRules r){
        if(!r.enabled||h.func_74762_e("total")<r.grace||raw==null)return 1;
        List<FoodGroup> groups=r.groups(food.func_77973_b());
        if(r.immune(groups))return 1;
        ListNBT rows=rows(h);
        Set<FoodGroup> distinct=new HashSet<>();
        if(!r.groups.isEmpty())for(INBT t:rows){
            Item other=lookup(((CompoundNBT)t).func_74779_i("id"));
            if(other!=null)distinct.addAll(r.groups(other));
        }
        int length=r.byHunger?Math.min(r.length,hunger(rows,rows.size())):rows.size();
        double[] v={0,0,0,r.length,length,raw.hunger,raw.saturationModifier,p.func_71024_bL().func_75116_a(),
            p.func_71024_bL().func_75115_e(),h.func_74762_e("total"),groups.size(),distinct.size(),r.groups.size()};
        String key=id(food);
        double total=0;int size=Math.max(1,groups.size());
        for(int i=0;i<size;i++){
            FoodGroup g=groups.isEmpty()?null:groups.get(i);
            v[0]=v[1]=v[2]=0;
            for(INBT n:rows){
                CompoundNBT row=(CompoundNBT)n;
                String other=row.func_74779_i("id");
                if(!key.equals(other)&&(g==null||!g.matches(lookup(other))))continue;
                int amount=row.func_74762_e("Hunger");
                v[0]++;v[1]+=amount;v[2]+=Math.min(20,amount*row.func_74760_g("Saturation")*2f);
            }
            total+=(g==null?r.formula:g.formula).value(v);
        }
        return Math.max(0,Math.min(1024,total/size));
    }
}
