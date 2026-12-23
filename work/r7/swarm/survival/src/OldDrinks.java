package local.survival;

import java.util.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.registries.ForgeRegistries;
import toughasnails.api.thirst.*;
import toughasnails.config.ThirstConfig;

/** 用原整合包的饮水量和水壶容量接入本版 TAN 的同一口渴栏。 */
final class OldDrinks {
    static final Set<String> CANTEENS=new HashSet<>(Arrays.asList("dirty_water_canteen","water_canteen","purified_water_canteen"));
    static void setup(IEventBus game){
        game.addListener(OldDrinks::start);
        // 在官方处理完各档饮料后检查储水上限。普通药水的两种情况没有配置项，由这里区分。
        game.addListener(EventPriority.LOWEST,OldDrinks::finish);
    }
    static boolean canteen(ItemStack stack){
        if(stack.func_190926_b())return false;
        ResourceLocation k=stack.func_77973_b().getRegistryName();
        return k!=null&&"toughasnails".equals(k.func_110624_b())&&CANTEENS.contains(k.func_110623_a());
    }
    static void start(LivingEntityUseItemEvent.Start e){
        if(!canteen(e.getItem())||!(e.getEntityLiving() instanceof PlayerEntity)||!ThirstHelper.isThirstEnabled())return;
        PlayerEntity p=(PlayerEntity)e.getEntityLiving();
        if(!ThirstHelper.canDrink(p,false))e.setCanceled(true);
    }
    static void finish(LivingEntityUseItemEvent.Finish e){
        if(!(e.getEntityLiving() instanceof PlayerEntity)||e.getEntityLiving().field_70170_p.field_72995_K||!ThirstHelper.isThirstEnabled())return;
        PlayerEntity p=(PlayerEntity)e.getEntityLiving();
        ItemStack original=e.getItem();
        Item item=original.func_77973_b();
        boolean flask=canteen(original);
        if(!flask&&item!=Items.field_151117_aB&&item!=Items.field_151068_bn&&item!=ForgeRegistries.ITEMS.getValue(new ResourceLocation("toughasnails:dirty_water_bottle"))
                    &&item!=ForgeRegistries.ITEMS.getValue(new ResourceLocation("toughasnails:purified_water_bottle")))return;
        IThirst thirst=ThirstHelper.getThirst(p);
        if(thirst==null)return;
        // 若另一个整合配置主动把药水加入 TAN 饮品表，交给其原生监听器处理一次。
        if(item==Items.field_151068_bn&&ThirstConfig.getDrinkEntry(item.getRegistryName())==null&&thirst.isThirsty()){
            boolean water=PotionUtils.func_185189_a(original).isEmpty();
            thirst.addThirst(water?7:4);
            thirst.addHydration(water?7:2.4f);
        }
        if(thirst.getHydration()>thirst.getThirst())thirst.setHydration(thirst.getThirst());
        ItemStack result=e.getResultStack();
        if(flask&&!p.field_71075_bZ.field_75098_d&&canteen(result)&&result.func_77952_i()>=3){
            Item empty=ForgeRegistries.ITEMS.getValue(new ResourceLocation("toughasnails:empty_canteen"));
            if(empty!=null&&empty!=Items.field_190931_a)e.setResultStack(new ItemStack(empty));
        }
    }
}
