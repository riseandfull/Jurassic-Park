package squeek.applecore;

import java.util.Random;
import net.minecraft.block.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.FoodStats;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import squeek.applecore.api.hunger.*;
import squeek.applecore.api.plants.FertilizationEvent;

/** 连接 1.16.5 中不调用 Forge 进食事件的几个原版入口。 */
public final class FoodHooks {
    // 保存所有 Forge 订阅者调整完成的进食时长。读取时不干预弓、盾等其它物品。
    public static int starting(int ticks,LivingEntity living){
        if(living instanceof PlayerEntity){
            FoodStats stats=((PlayerEntity)living).func_71024_bL();
            if(stats instanceof PlayerFoodStats)((PlayerFoodStats)stats).useDuration=ticks;
        }
        return ticks;
    }
    public static int duration(ItemStack stack,LivingEntity living){
        if(living instanceof PlayerEntity&&(stack.func_77975_n()==UseAction.EAT||stack.func_77975_n()==UseAction.DRINK)){
            FoodStats stats=((PlayerEntity)living).func_71024_bL();
            if(stats instanceof PlayerFoodStats){
                int ticks=((PlayerFoodStats)stats).useDuration;
                if(ticks>0)return ticks;
            }
        }
        return stack.func_77988_m();
    }
    public static void cake(FoodStats stats,int amount,float modifier){
        if(stats instanceof PlayerFoodStats)stats.func_221410_a(Items.field_222070_lD,new ItemStack(Items.field_222070_lD));
        else stats.func_75122_a(amount,modifier);
    }
    public static void peacefulHealth(PlayerEntity player,float amount){
        HealthRegenEvent.PeacefulRegen e=new HealthRegenEvent.PeacefulRegen(player);
        e.deltaHealth=amount;
        if(!MinecraftForge.EVENT_BUS.post(e))player.func_70691_i(e.deltaHealth);
    }
    public static void peacefulHunger(FoodStats stats,int level){
        if(!(stats instanceof PlayerFoodStats)){stats.func_75114_a(level);return;}
        PlayerEntity player=((PlayerFoodStats)stats).owner;
        HungerRegenEvent.PeacefulRegen e=new HungerRegenEvent.PeacefulRegen(player);
        e.deltaHunger=level-stats.func_75116_a();
        if(!MinecraftForge.EVENT_BUS.post(e))stats.func_75114_a(Math.min(20,Math.max(0,stats.func_75116_a()+e.deltaHunger)));
    }
    public static void fertilize(IGrowable growable,ServerWorld world,Random random,BlockPos pos,BlockState before){
        Block block=before.func_177230_c();
        FertilizationEvent.Fertilize e=new FertilizationEvent.Fertilize(block,world,pos,before,random);
        MinecraftForge.EVENT_BUS.post(e);
        if(e.getResult()==Event.Result.DENY)return;
        if(e.getResult()==Event.Result.DEFAULT)growable.func_225535_a_(world,random,pos,before);
        MinecraftForge.EVENT_BUS.post(new FertilizationEvent.Fertilized(block,world,pos,before));
    }
}
