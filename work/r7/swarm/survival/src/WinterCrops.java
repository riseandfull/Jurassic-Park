package local.survival;

import static local.survival.Survival.*;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.*;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.RegistryObject;
import sereneseasons.api.season.*;
import sereneseasons.config.*;
import sereneseasons.init.*;

final class WinterCrops {
    static final RegistryObject<Block> DEAD=BLOCKS.register("dead_crops",Dead::new);
    // 每个世界只记录通电的加热线圈，避免每次生长事件扫描整片农田。
    static final Map<ServerWorld,Map<BlockPos,Long>> HEAT=new WeakHashMap<>();
    static void setup(IEventBus game){game.addListener(EventPriority.LOWEST,WinterCrops::grow);}
    static void active(ServerWorld w,BlockPos p,boolean on){
        if(on)HEAT.computeIfAbsent(w,unused->new HashMap<>()).put(p.func_185334_h(),w.func_82737_E()+100);
        else if(HEAT.containsKey(w))HEAT.get(w).remove(p);
    }
    static boolean warmed(ServerWorld w,BlockPos crop){
        Map<BlockPos,Long> active=HEAT.get(w);
        if(active==null)return false;
        Iterator<Map.Entry<BlockPos,Long>> it=active.entrySet().iterator();
        while(it.hasNext()){
            Map.Entry<BlockPos,Long> e=it.next();BlockPos coil=e.getKey();
            if(e.getValue()<w.func_82737_E()||!w.func_175667_e(coil)){it.remove();continue;}
            if(Math.abs(crop.func_177958_n()-coil.func_177958_n())+Math.abs(crop.func_177956_o()-coil.func_177956_o())+Math.abs(crop.func_177952_p()-coil.func_177952_p())>50)continue;
            BlockState s=w.func_180495_p(coil);
            if(!(s.func_177230_c() instanceof Shelter.Coil)||((Shelter.Coil)s.func_177230_c()).level<1||!s.func_177229_b(Shelter.POWER)){it.remove();continue;}
            if(Shelter.Coil.path(w,coil,crop,true))return true;
        }
        return false;
    }
    // 原包只向原版 BlockCrops 的更新方法注入了枯萎逻辑。丰收工艺重写该方法且没有调用父类。
    static boolean ordinary(Block b){
        return b==Blocks.field_150464_aj||b==Blocks.field_150459_bM||b==Blocks.field_150469_bN||b==Blocks.field_185773_cZ;
    }
    static boolean sheltered(ServerWorld w,BlockPos pos){
        if(FertilityConfig.undergroundFertilityLevel.get()>pos.func_177956_o()&&!w.func_226660_f_(pos))return true;
        for(int y=1;y<=16;y++)if(w.func_180495_p(pos.func_177981_b(y)).func_235714_a_(ModTags.Blocks.greenhouse_glass))return true;
        return warmed(w,pos);
    }
    static boolean exposed(ServerWorld w,BlockPos pos,BlockState state){
        if(!ordinary(state.func_177230_c())||w.func_180495_p(pos)!=state||w.func_180495_p(pos.func_177977_b()).func_177230_c()!=Blocks.field_150458_ak)return false;
        if(((CropsBlock)state.func_177230_c()).func_185525_y(state))return false;
        if(state.func_235714_a_(ModTags.Blocks.winter_crops)||state.func_235714_a_(ModTags.Blocks.unbreakable_infertile_crops))return false;
        return !sheltered(w,pos);
    }
    static void grow(BlockEvent.CropGrowEvent.Pre e){
        if(!(e.getWorld() instanceof ServerWorld)||e.getResult()!=Event.Result.DEFAULT||!ordinary(e.getState().func_177230_c()))return;
        ServerWorld w=(ServerWorld)e.getWorld();
        if(w.func_234923_W_()!=World.field_234918_g_||!FertilityConfig.seasonalCrops.get()||!SeasonsConfig.isDimensionWhitelisted(w.func_234923_W_()))return;
        if(SeasonHelper.getSeasonState(w).getSeason()!=Season.WINTER)return;
        BlockPos pos=e.getPos();
        RegistryKey<Biome> biome=w.func_242406_i(pos).orElse(null);
        if(biome==null||!BiomeConfig.enablesSeasonalEffects(biome)||BiomeConfig.usesTropicalSeasons(biome))return;
        BlockState state=e.getState();
        if(ModFertility.isCropFertile(state.func_177230_c().getRegistryName().toString(),w,pos)||!exposed(w,pos,state))return;
        e.setResult(Event.Result.DENY);
        w.func_175656_a(pos,DEAD.get().func_176223_P());
    }
    static final class Dead extends BushBlock {
        Dead(){super(AbstractBlock.Properties.func_200950_a(Blocks.field_196555_aI));}
        @Override protected boolean func_200014_a_(BlockState state,IBlockReader reader,BlockPos pos){return state.func_177230_c()==Blocks.field_150458_ak;}
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos p,ISelectionContext c){return Block.func_208617_a(0,0,0,16,2,16);}
    }
}
