package squeek.applecore.api;

import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import squeek.applecore.api.food.*;
import squeek.applecore.api.hunger.*;
import squeek.applecore.api.plants.PlantGrowthEvent;
import java.util.Random;

enum Engine implements IAppleCoreAccessor,IAppleCoreMutator,IAppleCoreDispatcher {
    INSTANCE;

    static <T extends Event>T post(T event){MinecraftForge.EVENT_BUS.post(event);return event;}
    @Override public boolean isFood(ItemStack food){return getUnmodifiedFoodValues(food)!=null;}
    @Override public FoodValues getUnmodifiedFoodValues(ItemStack stack){
        if(stack==null || stack.func_190926_b())return null;
        Item item=stack.func_77973_b();
        if(item instanceof IEdible)return ((IEdible)item).getFoodValues(stack);
        if(item==Items.field_222070_lD)return new FoodValues(2,.1F);
        Food food=item.func_219967_s();
        return food==null ? null : new FoodValues(food.func_221466_a(),food.func_221469_b());
    }
    @Override public FoodValues getFoodValues(ItemStack stack){
        FoodValues raw=getUnmodifiedFoodValues(stack);
        return raw==null?null:post(new FoodEvent.GetFoodValues(stack,raw)).foodValues;
    }
    @Override public FoodValues getFoodValuesForPlayer(ItemStack stack,PlayerEntity player){
        FoodValues generic=getFoodValues(stack);
        return generic==null||player==null?generic:post(new FoodEvent.GetPlayerFoodValues(player,stack,generic)).foodValues;
    }
    // 其它模组的 FoodStats 子类仍能通过原版存档字段读写。
    static CompoundNBT snapshot(PlayerEntity p){
        CompoundNBT nbt=new CompoundNBT();p.func_71024_bL().func_75117_b(nbt);return nbt;
    }
    @Override public float getExhaustion(PlayerEntity p){return p.func_71024_bL() instanceof FoodState?((FoodState)p.func_71024_bL()).exhaustion():snapshot(p).func_74760_g("foodExhaustionLevel");}
    @Override public float getMaxExhaustion(PlayerEntity p){return post(new ExhaustionEvent.GetMaxExhaustion(p)).maxExhaustionLevel;}
    @Override public int getHealthRegenTickPeriod(PlayerEntity p){return post(new HealthRegenEvent.GetRegenTickPeriod(p)).regenTickPeriod;}
    @Override public int getSaturatedHealthRegenTickPeriod(PlayerEntity p){return post(new HealthRegenEvent.GetSaturatedRegenTickPeriod(p)).regenTickPeriod;}
    @Override public int getStarveDamageTickPeriod(PlayerEntity p){return post(new StarvationEvent.GetStarveTickPeriod(p)).starveTickPeriod;}
    @Override public void setHunger(PlayerEntity p,int level){p.func_71024_bL().func_75114_a(Math.max(0,Math.min(20,level)));}
    @Override public void setSaturation(PlayerEntity p,float sat){p.func_71024_bL().func_75119_b(Math.max(0,Math.min(20,sat)));}
    @Override public void setExhaustion(PlayerEntity p,float value){
        if(p.func_71024_bL() instanceof FoodState){((FoodState)p.func_71024_bL()).exhaustion(value);return;}
        CompoundNBT nbt=snapshot(p);nbt.func_74776_a("foodExhaustionLevel",Math.max(0,Math.min(40,value)));p.func_71024_bL().func_75112_a(nbt);
    }
    @Override public void setHealthRegenTickCounter(PlayerEntity p,int value){
        if(p.func_71024_bL() instanceof FoodState){((FoodState)p.func_71024_bL()).regenTimer(value);return;}
        CompoundNBT nbt=snapshot(p);nbt.func_74768_a("foodTickTimer",Math.max(0,value));p.func_71024_bL().func_75112_a(nbt);
    }
    @Override public void setStarveDamageTickCounter(PlayerEntity p,int value){
        if(p.func_71024_bL() instanceof FoodState){((FoodState)p.func_71024_bL()).starveTimer(value);return;}
        setHealthRegenTickCounter(p,value);
    }
    @Override public Event.Result validatePlantGrowth(Block b,World w,BlockPos at,BlockState s,Random r){
        return post(new PlantGrowthEvent.AllowGrowthTick(b,w,at,s,r)).getResult();
    }
    @Override public void announcePlantGrowth(Block b,World w,BlockPos at,BlockState now,BlockState old){
        post(new PlantGrowthEvent.GrowthTick(b,w,at,now,old));
    }
    @Override public void announcePlantGrowth(Block b,World w,BlockPos at,BlockState old){announcePlantGrowth(b,w,at,w.func_180495_p(at),old);}
}
