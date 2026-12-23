package local.survival;

import static local.survival.Survival.*;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.state.*;
import net.minecraft.state.properties.BlockStateProperties;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.RegistryObject;

final class Shelter {
    static final BooleanProperty BURN=BlockStateProperties.field_208190_q,POWER=BlockStateProperties.field_208194_u;
    static final IntegerProperty AGE=BlockStateProperties.field_208171_X;
    static void block(String id,java.util.function.Supplier<Block> factory){
        RegistryObject<Block> b=BLOCKS.register(id,factory);ITEMS.register(id,()->new BlockItem(b.get(),prop()));
    }
    static void setup(){
        block("campfire",Camp::new);block("heating_coil",()->new Coil(10));block("cooling_coil",()->new Coil(-10));
    }
    static final class Camp extends Block {
        Camp(){
            super(AbstractBlock.Properties.func_200945_a(Material.field_151576_e).func_200948_a(1,2).func_226896_b_().func_200944_c().func_235838_a_(s->s.func_177229_b(BURN)?15:0));
            func_180632_j(func_176223_P().func_206870_a(BURN,false).func_206870_a(AGE,0));
        }
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState>b){b.func_206894_a(BURN,AGE);}
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos p,ISelectionContext c){return Block.func_208617_a(0,0,0,16,8,16);}
        @Override public void func_225542_b_(BlockState s,ServerWorld w,BlockPos p,Random rand){
            if(!s.func_177229_b(BURN))return;
            int age=s.func_177229_b(AGE);
            if(w.func_175727_C(p))w.func_175656_a(p,s.func_206870_a(BURN,false).func_206870_a(AGE,15));
            else if(rand.nextInt(8)==0)w.func_175656_a(p,age==15?s.func_206870_a(BURN,false):s.func_206870_a(AGE,age+1));
        }
        @Override public void func_196262_a(BlockState s,World w,BlockPos p,Entity e){
            if(s.func_177229_b(BURN)&&e instanceof LivingEntity)e.func_70015_d(1);
        }
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos p,PlayerEntity pl,Hand h,BlockRayTraceResult hit){
            if(s.func_177229_b(BURN)||s.func_177229_b(AGE)!=0||w.func_175727_C(p))return ActionResultType.PASS;
            ItemStack held=pl.func_184586_b(h);boolean flint=held.func_77973_b()==Items.field_151033_d;
            if(!flint&&held.func_77973_b()!=Items.field_151055_y)return ActionResultType.PASS;
            if(!w.field_72995_K){
                if(flint||w.field_73012_v.nextInt(12)==0){
                    w.func_175656_a(p,s.func_206870_a(BURN,true));
                    TrailProgress.grant(pl,"campfire_song");
                    w.func_184133_a(null,p,SoundEvents.field_187649_bu,SoundCategory.BLOCKS,1,1);
                }
                if(!pl.field_71075_bZ.field_75098_d){
                    if(flint)held.func_222118_a(1,pl,a->a.func_213334_d(h));else held.func_190918_g(1);
                }
            }
            return ActionResultType.SUCCESS;
        }
        @Override public void func_180655_c(BlockState s,World w,BlockPos p,Random r){
            if(s.func_177229_b(BURN)){
                for(int i=0;i<6;i++)w.func_195594_a(i<3?ParticleTypes.field_197631_x:ParticleTypes.field_197601_L,
                    p.func_177958_n()+.25+r.nextDouble()/2,p.func_177956_o()+.38+r.nextDouble()*.25,p.func_177952_p()+.25+r.nextDouble()/2,0,.025,0);
            }
        }
    }
    static final class Coil extends Block {
        final int level;
        Coil(int level){
            super(AbstractBlock.Properties.func_200945_a(Material.field_151573_f).func_200948_a(1,3).func_226896_b_());
            this.level=level;func_180632_j(func_176223_P().func_206870_a(POWER,false));
        }
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState>b){b.func_206894_a(POWER);}
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos p,ISelectionContext c){return Block.func_208617_a(0,0,0,16,12,16);}
        @Override public void func_220069_a(BlockState s,World w,BlockPos p,Block b,BlockPos other,boolean moving){update(s,w,p);}
        @Override public void func_220082_b(BlockState s,World w,BlockPos p,BlockState old,boolean moving){if(old.func_177230_c()!=this)update(s,w,p);}
        void update(BlockState s,World w,BlockPos p){
            if(w.field_72995_K)return;
            boolean on=w.func_175640_z(p)||w.func_175640_z(p.func_177984_a());
            if(level>0&&w instanceof ServerWorld)WinterCrops.active((ServerWorld)w,p,on);
            if(on!=s.func_177229_b(POWER))w.func_175656_a(p,s.func_206870_a(POWER,on));
            if(on)w.func_205220_G_().func_205360_a(p,this,1);
        }
        // 仅在有玩家的房间内查找可到达的空气格。遇到实心墙、露天格或未载入区块就停止。
        // 高度图与方块同步更新。使用天空光缓存会让刚搭建的屋顶短暂失效。
        static boolean exposed(ServerWorld w,BlockPos p){
            return w.func_201676_a(net.minecraft.world.gen.Heightmap.Type.OCEAN_FLOOR,p.func_177958_n(),p.func_177952_p())<=p.func_177956_o()+1;
        }
        static boolean reachable(ServerWorld w,BlockPos p,BlockPos target){
            return path(w,p,target,false);
        }
        static boolean path(ServerWorld w,BlockPos p,BlockPos target,boolean farm){
            if(!farm&&exposed(w,target))return false;
            Queue<BlockPos> q=new ArrayDeque<>();Set<BlockPos> seen=new HashSet<>();q.add(p);seen.add(p);
            for(int depth=1;depth<=50&&!q.isEmpty();depth++){
                for(int i=q.size();i>0;i--){
                    BlockPos current=q.remove();
                    for(Direction d:Direction.values()){
                        BlockPos a=current.func_177972_a(d);
                        int distance=Math.abs(a.func_177958_n()-target.func_177958_n())+Math.abs(a.func_177956_o()-target.func_177956_o())+Math.abs(a.func_177952_p()-target.func_177952_p());
                        if(depth+distance>50||!seen.add(a)||!w.func_175667_e(a))continue;
                        if(exposed(w,a)&&!(farm&&w.func_180495_p(a).func_177230_c() instanceof CropsBlock))continue;
                        if(w.func_180495_p(a).func_200015_d(w,a))continue;
                        if(a.equals(target))return true;
                        q.add(a);
                    }
                }
            }
            return false;
        }
        @Override public void func_225534_a_(BlockState s,ServerWorld w,BlockPos p,Random rand){
            if(!s.func_177229_b(POWER))return;
            if(!w.func_175640_z(p)&&!w.func_175640_z(p.func_177984_a())){update(s,w,p);return;}
            if(level>0)WinterCrops.active(w,p,true);
            for(PlayerEntity player:w.func_175647_a(PlayerEntity.class,new AxisAlignedBB(p).func_186662_g(50),a->!a.func_175149_v())){
                if(!reachable(w,p,player.func_233580_cy_()))continue;
                CompoundNBT n=Climate.data(player);
                if(n.func_74763_f("coilEnd")<=w.func_82737_E())n.func_74768_a("coil",level);
                n.func_74772_a("coilEnd",w.func_82737_E()+100);
            }
            w.func_205220_G_().func_205360_a(p,this,20);
        }
    }
}
