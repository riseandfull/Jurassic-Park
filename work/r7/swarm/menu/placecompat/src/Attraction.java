package jurassic.display;

import java.util.*;
import me.ferdz.placeableitems.block.PlaceableItemsBlock;
import me.ferdz.placeableitems.init.PlaceableItemsMap;
import net.minecraft.block.*;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.merchant.villager.VillagerEntity;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.passive.horse.HorseEntity;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.*;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/** 与旧版一样，摆件在六格内吸引对应动物或村民，不消耗食物。 */
@Mod.EventBusSubscriber(modid=ClassicDisplay.ID)
public final class Attraction {
    static Set<Block> seeds,carrots,emerald,bone,horse,wheat,fish;
    static Set<Block> placed(String names){
        Set<Block> result=new HashSet<>();
        for(String name:names.split(" ")){
            Item item=ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft",name));
            Block b=PlaceableItemsMap.instance().get(item);
            if(b!=null)result.add(b);
        }
        return result;
    }
    static void setup(){
        seeds=placed("beetroot_seeds");carrots=placed("carrot golden_carrot");
        emerald=placed("emerald");bone=placed("bone");wheat=placed("wheat");
        horse=placed("apple golden_apple enchanted_golden_apple carrot golden_carrot wheat");
        fish=placed("cod cooked_cod salmon cooked_salmon pufferfish tropical_fish");
    }
    static Set<Block> targets(MobEntity mob){
        if(mob instanceof ChickenEntity)return seeds;
        if(mob instanceof PigEntity||mob instanceof RabbitEntity)return carrots;
        if(mob instanceof VillagerEntity)return emerald;
        if(mob instanceof WolfEntity)return bone;
        if(mob instanceof HorseEntity)return horse;
        if(mob instanceof CowEntity||mob instanceof SheepEntity)return wheat;
        if(mob instanceof OcelotEntity)return fish;
        return null;
    }
    static BlockPos nearest(MobEntity mob){
        Set<Block> wanted=targets(mob);
        if(wanted==null||wanted.isEmpty())return null;
        World w=mob.field_70170_p;
        BlockPos home=mob.func_233580_cy_(),best=null;
        int x=home.func_177958_n(),y=home.func_177956_o(),z=home.func_177952_p(),limit=109;
        // 分摊各生物的检查时间。先过已加载区块的方块调色板，空白区不逐格搜索。
        for(int cx=(x-6)>>4;cx<=(x+6)>>4;cx++)for(int cz=(z-6)>>4;cz<=(z+6)>>4;cz++){
            IChunk chunk=w.func_217353_a(cx,cz,ChunkStatus.field_222617_m,false);
            if(chunk==null)continue;
            ChunkSection[] sections=chunk.func_76587_i();
            for(int cy=Math.max(0,(y-6)>>4);cy<=Math.min(sections.length-1,(y+6)>>4);cy++){
                ChunkSection section=sections[cy];
                if(ChunkSection.func_222628_a(section)||!section.func_235962_a_(s->wanted.contains(s.func_177230_c())))continue;
                for(int i=Math.max(x-6,cx*16);i<=Math.min(x+6,cx*16+15);i++)
                    for(int j=Math.max(y-6,cy*16);j<=Math.min(y+6,cy*16+15);j++)
                        for(int k=Math.max(z-6,cz*16);k<=Math.min(z+6,cz*16+15);k++){
                            int d=(x-i)*(x-i)+(y-j)*(y-j)+(z-k)*(z-k);
                            if(d<limit&&wanted.contains(section.func_177485_a(i&15,j&15,k&15).func_177230_c())){
                                best=new BlockPos(i,j,k);limit=d;
                            }
                        }
            }
        }
        return best;
    }
    @SubscribeEvent public static void update(LivingEvent.LivingUpdateEvent e){
        if(!(e.getEntityLiving() instanceof MobEntity)||e.getEntityLiving().field_70170_p.field_72995_K)return;
        MobEntity mob=(MobEntity)e.getEntityLiving();
        if((mob.field_70173_aa+mob.func_145782_y())%20!=0||mob.func_175446_cd()||mob.func_70638_az()!=null)return;
        BlockPos target=nearest(mob);
        if(target==null)return;
        double x=target.func_177958_n()+.5,y=target.func_177956_o(),z=target.func_177952_p()+.5;
        if(mob.func_70092_e(x,y,z)>2)mob.func_70661_as().func_75492_a(x,y,z,1);
        mob.func_70671_ap().func_75650_a(x,y+.2,z,30,30);
    }
}
