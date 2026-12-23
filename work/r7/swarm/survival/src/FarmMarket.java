package local.survival;

import java.util.*;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.merchant.villager.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.registries.ForgeRegistries;

// 原版交易菜单在快速交易时从实体取得音效坐标。按玩家建立临时商人，绝不加入世界或存档。
final class FarmMarket extends VillagerEntity {
    final MerchantOffers offers=new MerchantOffers();
    final BlockPos market;
    FarmMarket(World w,BlockPos pos){
        super(EntityType.field_200756_av,w);
        market=pos;func_70012_b(pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5,0,0);
        for(String key:new String[]{"wheat_seeds","pumpkin_seeds","melon_seeds","beetroot_seeds"})offer("minecraft:"+key,1);
        for(String key:new String[]{"bambooshootseeditem","curryleafseeditem","seaweedseeditem"})offer(key,1);
        catalog("pamhc2crops","seeditem",1);
        for(String wood:"oak birch spruce jungle acacia dark_oak".split(" "))offer("minecraft:"+wood+"_sapling",3);
        catalog("pamhc2trees","_sapling",3);
        offer("minecraft:bone_meal",3);
        offer("minecraft:chicken_spawn_egg",3);
        offer("minecraft:pig_spawn_egg",6);
        offer("minecraft:sheep_spawn_egg",6);
        offer("minecraft:cow_spawn_egg",9);
        offer("minecraft:horse_spawn_egg",12);
    }
    void catalog(String mod,String ending,int cost){
        List<String> keys=new ArrayList<>();
        for(ResourceLocation key:ForgeRegistries.ITEMS.getKeys())if(key.func_110624_b().equals(mod)&&key.func_110623_a().endsWith(ending))keys.add(key.toString());
        Collections.sort(keys);
        for(String name:keys)offer(name,cost);
    }
    void offer(String name,int cost){
        ItemStack s=Farmstead.stack(name);
        if(!s.func_190926_b())offers.add(new MerchantOffer(new ItemStack(Items.field_151166_bC,cost),s,1000000,0,0));
    }
    void open(PlayerEntity player){
        func_70932_a_(player);
        func_213707_a(player,new StringTextComponent("市场"),1);
    }
    @Override public MerchantOffers func_213706_dY(){return offers;}
    @Override public PlayerEntity func_70931_l_(){
        PlayerEntity p=super.func_70931_l_();
        if(p==null||market==null)return null;
        if(p.field_70170_p!=field_70170_p||p.func_70068_e(this)>64)return null;
        return field_70170_p.func_180495_p(market).func_177230_c()==net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new ResourceLocation(Survival.ID,"market"))?p:null;
    }
    @Override public void func_213704_a(MerchantOffer offer){offer.func_222219_j();}
    @Override public void func_110297_a_(ItemStack result){}
    @Override public boolean func_213705_dZ(){return false;}
    @Override public boolean func_223340_ej(){return false;}
}
