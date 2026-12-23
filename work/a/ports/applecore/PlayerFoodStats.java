package squeek.applecore;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.*;
import net.minecraft.world.GameRules;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import squeek.applecore.api.AppleCoreAPI;
import squeek.applecore.api.food.*;
import squeek.applecore.api.hunger.*;

/**
 * 在玩家的原版统计实例上完成结算。只在修改数值的入口派发一次事件，
 * 汤、蜂蜜、蛋糕、自定义午餐盒和直接调用 FoodStats 的食物都走同一路径。
 */
public final class PlayerFoodStats extends FoodStats implements FoodState {
    PlayerEntity owner;
    private float exhaustion;
    private int regen,starvation;
    int useDuration;
    public PlayerFoodStats(PlayerEntity p){owner=p;}
    private static <E extends Event>E post(E event){MinecraftForge.EVENT_BUS.post(event);return event;}
    private static boolean allow(Event event,boolean fallback){
        Event.Result r=post(event).getResult();
        return r==Event.Result.ALLOW||r==Event.Result.DEFAULT&&fallback;
    }
    public float exhaustion(){return exhaustion;}
    public void exhaustion(float value){exhaustion=Float.isFinite(value)?Math.min(40,Math.max(0,value)):0;}
    public void regenTimer(int ticks){regen=Math.max(0,ticks);}
    public void starveTimer(int ticks){starvation=Math.max(0,ticks);}
    @Override public void func_75113_a(float value){exhaustion(exhaustion+value);}
    @Override public void func_75117_b(CompoundNBT nbt){
        super.func_75117_b(nbt);
        nbt.func_74776_a("foodExhaustionLevel",exhaustion);
        nbt.func_74768_a("foodTickTimer",regen);
        nbt.func_74768_a("AppleCoreStarveTimer",starvation);
    }
    @Override public void func_75112_a(CompoundNBT nbt){
        super.func_75112_a(nbt);
        if(!nbt.func_150297_b("foodLevel",99))return;
        exhaustion(nbt.func_74760_g("foodExhaustionLevel"));
        int old=nbt.func_74762_e("foodTickTimer");
        regenTimer(func_75116_a()>0||nbt.func_74764_b("AppleCoreStarveTimer")?old:0);
        starveTimer(nbt.func_74764_b("AppleCoreStarveTimer")?nbt.func_74762_e("AppleCoreStarveTimer"):func_75116_a()<=0?old:0);
    }

    private boolean add(FoodValues values){
        if(values==null||post(new FoodEvent.FoodStatsAddition(owner,values)).isCanceled())return false;
        super.func_75122_a(values.hunger,values.saturationModifier);
        if(func_75116_a()<0)func_75114_a(0);
        if(func_75115_e()<0)func_75119_b(0);
        return true;
    }
    @Override public void func_75122_a(int amount,float modifier){add(new FoodValues(amount,modifier));}
    @Override public void func_221410_a(Item item,ItemStack stack){
        if(stack.func_190926_b())return;
        FoodValues values;
        if(item instanceof ItemFoodProxy){
            FoodValues raw=((ItemFoodProxy)item).getFoodValues(stack);
            if(raw==null)return;
            FoodValues base=post(new FoodEvent.GetFoodValues(stack,raw)).foodValues;
            values=base==null?null:post(new FoodEvent.GetPlayerFoodValues(owner,stack,base)).foodValues;
        }else values=FoodValues.get(stack,owner);
        int hunger=func_75116_a();float sat=func_75115_e();
        if(add(values)){
            ItemStack eaten=stack.func_77946_l();eaten.func_190920_e(1);
            post(new FoodEvent.FoodEaten(owner,eaten,values,func_75116_a()-hunger,func_75115_e()-sat));
        }
    }

    @Override public void func_75118_a(PlayerEntity player){
        owner=player;
        boolean permitted=allowExhaustion();
        if(permitted){
            float limit=AppleCoreAPI.accessor.getMaxExhaustion(player);
            if(Float.isFinite(limit)&&limit>0&&(forceExhaustion||exhaustion>=limit)){
                ExhaustionEvent.Exhausted e=post(new ExhaustionEvent.Exhausted(player,limit,exhaustion));
                // 旧协议中，取消 Exhausted 阻止扣饱食度，但仍结算本次消耗。
                exhaustion(exhaustion+e.deltaExhaustion);
                if(!e.isCanceled()){
                    AppleCoreAPI.mutator.setSaturation(player,func_75115_e()+e.deltaSaturation);
                    AppleCoreAPI.mutator.setHunger(player,func_75116_a()+e.deltaHunger);
                }
            }
        }
        boolean natural=player.field_70170_p.func_82736_K().func_223586_b(GameRules.field_223606_i)&&player.func_70996_bM();
        boolean fast=allow(new HealthRegenEvent.AllowSaturatedRegen(player),natural&&func_75115_e()>0&&func_75116_a()>=20);
        boolean slow=!fast&&allow(new HealthRegenEvent.AllowRegen(player),natural&&func_75116_a()>=18);
        if(fast||slow){
            int period=fast?AppleCoreAPI.accessor.getSaturatedHealthRegenTickPeriod(player):AppleCoreAPI.accessor.getHealthRegenTickPeriod(player);
            if(++regen>=Math.max(1,period)){
                if(fast){
                    HealthRegenEvent.SaturatedRegen e=post(new HealthRegenEvent.SaturatedRegen(player));
                    if(!e.isCanceled()){player.func_70691_i(e.deltaHealth);func_75113_a(e.deltaExhaustion);}
                }else{
                    HealthRegenEvent.Regen e=post(new HealthRegenEvent.Regen(player));
                    if(!e.isCanceled()){player.func_70691_i(e.deltaHealth);func_75113_a(e.deltaExhaustion);}
                }
                regen=0;
            }
        }else regen=0;
        if(allow(new StarvationEvent.AllowStarvation(player),func_75116_a()<=0)){
            if(++starvation>=Math.max(1,AppleCoreAPI.accessor.getStarveDamageTickPeriod(player))){
                StarvationEvent.Starve e=post(new StarvationEvent.Starve(player));
                if(!e.isCanceled()&&e.starveDamage>0)player.func_70097_a(DamageSource.field_76366_f,e.starveDamage);
                starvation=0;
            }
        }else starvation=0;
    }
    private boolean forceExhaustion;
    private boolean allowExhaustion(){
        Event.Result r=post(new ExhaustionEvent.AllowExhaustion(owner)).getResult();
        forceExhaustion=r==Event.Result.ALLOW;
        return r!=Event.Result.DENY;
    }
}
