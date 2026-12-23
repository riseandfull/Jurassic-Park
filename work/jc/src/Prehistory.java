package local.jurassic;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.state.StateContainer;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.*;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.*;
import net.minecraft.world.gen.feature.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.*;
import static local.jurassic.Jurassic.*;

// 仅在当前新区块内写入，避免世界生成线程请求相邻区块。
final class Prehistory extends Feature<NoFeatureConfig> {
    static final DeferredRegister<Feature<?>> WORLD=DeferredRegister.create(ForgeRegistries.FEATURES,ID);
    static final RegistryObject<Feature<NoFeatureConfig>> GEN=WORLD.register("prehistoric_sites",Prehistory::new);
    static ConfiguredFeature<?,?> sites;
    static final String[] TRACK={"fossilized_trackway","fossilized_trackway_biped_small","fossilized_trackway_biped_medium","fossilized_trackway_raptor"};
    static final String[] NEST={"nest_fossil","nest_fossil_2","nest_fossil_3"};
    static void init(IEventBus bus){
        WORLD.register(bus);
        for(String s:TRACK)block(s,Track::new);
        for(int i=1;i<3;i++){
            block(NEST[i],()->Excavation.deposit(false));block("encased_"+NEST[i],()->Excavation.deposit(true));
        }
    }
    Prehistory(){super(NoFeatureConfig.field_236558_a_);}
    static void setup(){
        sites=Registry.func_218322_a(WorldGenRegistries.field_243653_e,new ResourceLocation(ID,"prehistoric_sites"),GEN.get().func_225566_b_(NoFeatureConfig.field_236559_b_));
    }
    static final class Track extends HorizontalBlock{
        Track(){super(AbstractBlock.Properties.func_200950_a(Blocks.field_150348_b));}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(field_185512_D);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){return func_176223_P().func_206870_a(field_185512_D,c.func_195992_f().func_176734_d());}
    }
    static BlockState state(String name){return blocks.get(name).get().func_176223_P();}
    static boolean rock(ISeedReader w,BlockPos p){
        Block b=w.func_180495_p(p).func_177230_c();
        return b==Blocks.field_150348_b||b==Blocks.field_196650_c||b==Blocks.field_196654_e||b==Blocks.field_196656_g;
    }
    static void scatter(ISeedReader w,Random r,BlockPos root,String biome){
        BlockPos p=w.func_205770_a(Heightmap.Type.OCEAN_FLOOR_WG,root.func_177982_a(2+r.nextInt(12),0,2+r.nextInt(12)));
        if(p.func_177956_o()<1||p.func_177956_o()>=254)return;
        if(Behaviour.gracilariaGeneration.get()&&biome.equals("OCEAN")&&r.nextInt(8)==0&&Botany.underwater(w,p))w.func_180501_a(p,state("gracilaria_seaweed"),2);
        BlockPos soil=p.func_177977_b();
        if(Behaviour.peatGeneration.get()&&biome.equals("SWAMP")&&r.nextBoolean()){
            for(int i=0;i<5;i++){
                BlockPos q=soil.func_177982_a(r.nextInt(3)-1,-r.nextInt(2),r.nextInt(3)-1);
                if(Botany.ground(w.func_180495_p(q).func_177230_c()))w.func_180501_a(q,state("peat").func_206870_a(Botany.Peat.MOIST,7),2);
            }
        }
        if(!w.func_175623_d(p)||!Botany.ground(w.func_180495_p(soil).func_177230_c()))return;
        if(Behaviour.flowerGeneration.get()&&(biome.equals("SWAMP")||biome.equals("JUNGLE"))&&r.nextInt(8)==0&&w.func_175623_d(p.func_177984_a())){
            ((DoublePlantBlock)blocks.get("west_indian_lilac").get()).func_196390_a(w,p,2);
        }else if(Behaviour.mossGeneration.get()&&(biome.equals("SWAMP")||biome.equals("JUNGLE")||biome.equals("FOREST")||biome.equals("TAIGA"))&&r.nextInt(8)==0)w.func_180501_a(p,state("moss"),2);
    }
    static Kind period(int y,Random r){
        // 旧 TimePeriod 将 5.41 亿年映射至 Y=0..64。原包仅有下列两个时代的已注册物种。
        return y>41&&y<47?SpecimensEarly[r.nextInt(2)]:y>47&&y<57?SpecimensLate[r.nextInt(5)]:null;
    }
    static final Kind[] SpecimensEarly={Kind.DILOPHOSAURUS,Kind.BRACHIOSAURUS};
    static final Kind[] SpecimensLate={Kind.VELOCIRAPTOR,Kind.GALLIMIMUS,Kind.PARASAUROLOPHUS,Kind.TRICERATOPS,Kind.TYRANNOSAURUS};
    @Override public boolean func_241855_a(ISeedReader w,ChunkGenerator generator,Random r,BlockPos root,NoFeatureConfig cfg){
        String biome=w.func_226691_t_(root.func_177981_b(60)).func_201856_r().name();
        if(biome.equals("NETHER")||biome.equals("THEEND"))return false;
        if(Behaviour.fossilGeneration.get())for(int n=0;n<32;n++){
            int y=r.nextInt(64);Kind kind=period(y,r);if(kind==null)continue;
            BlockPos p=root.func_177982_a(2+r.nextInt(12),y+r.nextInt(8)-4,2+r.nextInt(12));
            BlockState deposit=state("deposit_"+kind.id);
            for(int i=0;i<5;i++){
                BlockPos q=i==0?p:p.func_177982_a(r.nextInt(3)-1,r.nextInt(3)-1,r.nextInt(3)-1);
                if(rock(w,q))w.func_180501_a(q,deposit,2);
            }
        }
        if(Behaviour.plantFossilGeneration.get())coal(w,r,root);
        if(Behaviour.petrifiedTreeGeneration.get())petrified(w,r,root);
        if(Behaviour.nestFossilGeneration.get()&&r.nextInt(biome.matches("EXTREME_HILLS|MESA|DESERT")?30:100)==0)nest(w,r,root);
        if(Behaviour.trackwayGeneration.get()&&r.nextInt(biome.equals("RIVER")?10:20)==0)tracks(w,r,root);
        if(Behaviour.BLOOM.get())scatter(w,r,root,biome);
        return true;
    }
    // 旧 WorldGenCoal 为每个煤矿位置单独抽一次。新版只处理本区块已经生成的煤层，跳过无煤的区段。
    static void coal(ISeedReader w,Random r,BlockPos root){
        net.minecraft.world.chunk.ChunkSection[] sections=w.func_217349_x(root).func_76587_i();
        BlockState fossil=state("plant_fossil_block");
        for(int i=0;i<sections.length;i++){
            net.minecraft.world.chunk.ChunkSection sec=sections[i];
            if(net.minecraft.world.chunk.ChunkSection.func_222628_a(sec)||!sec.func_235962_a_(s->s.func_177230_c()==Blocks.field_150365_q))continue;
            for(int y=0;y<16;y++)for(int z=0;z<16;z++)for(int x=0;x<16;x++){
                if(sec.func_177485_a(x,y,z).func_177230_c()!=Blocks.field_150365_q||r.nextInt(10)!=0)continue;
                BlockPos at=new BlockPos((root.func_177958_n()&~15)+x,i*16+y,(root.func_177952_p()&~15)+z);
                w.func_180501_a(at,fossil,2);
            }
        }
    }
    static void petrified(ISeedReader w,Random r,BlockPos root){
        double tilt=r.nextDouble()*Math.PI*2,turn=r.nextDouble()*Math.PI*2;
        double flat=Math.cos(tilt);
        double dx=-Math.sin(turn)*flat,dy=Math.sin(tilt),dz=Math.cos(turn)*flat;
        int length=3+r.nextInt(7);
        int x=(int)Math.round(dx*(length-1)),z=(int)Math.round(dz*(length-1));
        BlockPos at=root.func_177982_a(Math.max(0,-x)+r.nextInt(16-Math.abs(x)),0,Math.max(0,-z)+r.nextInt(16-Math.abs(z)));
        int top=w.func_205770_a(Heightmap.Type.OCEAN_FLOOR_WG,at).func_177956_o();
        if(top<12)return;
        at=at.func_177981_b(1+r.nextInt(top-10));
        BlockState trunk=state(r.nextBoolean()?"calamites_log_petrified":"ginkgo_log_petrified");
        for(int i=0;i<length;i++){
            BlockPos p=at.func_177982_a((int)Math.round(dx*i),(int)Math.round(dy*i),(int)Math.round(dz*i));
            if(p.func_177956_o()>0&&p.func_177956_o()<255&&rock(w,p))w.func_180501_a(p,trunk,2);
        }
    }
    // 按旧版 6 至 8 格巢穴地层配置砂砾、浅色陶瓦和足迹。只替换天然岩石，避免覆盖矿石和其他结构。
    static void nest(ISeedReader w,Random r,BlockPos root){
        int width=6+r.nextInt(3);
        BlockPos start=root.func_177982_a(r.nextInt(17-width),30+r.nextInt(20),r.nextInt(17-width));
        BlockState egg=state(NEST[r.nextInt(NEST.length)]);
        BlockState print=state(TRACK[r.nextInt(TRACK.length)]).func_206870_a(HorizontalBlock.field_185512_D,Direction.func_176731_b(r.nextInt(4)));
        List<BlockPos> floor=new ArrayList<>();
        for(int i=0;i<width;i++)for(int j=0;j<width;j++){
            BlockPos p=start.func_177982_a(i,0,j);
            if(!rock(w,p))continue;
            floor.add(p);
            if(r.nextFloat()>=.8f)continue;
            BlockState s=Behaviour.trackwayGeneration.get()&&r.nextFloat()<.1f?print:
                (r.nextFloat()<.6f?Blocks.field_150351_n:r.nextBoolean()?Blocks.field_196777_fo:Blocks.field_196791_fw).func_176223_P();
            w.func_180501_a(p,s,2);
        }
        int n=1+r.nextInt(2);
        for(int i=0;i<n&&!floor.isEmpty();i++)w.func_180501_a(floor.remove(r.nextInt(floor.size())),egg,2);
    }
    static void tracks(ISeedReader w,Random r,BlockPos root){
        int y=30+r.nextInt(20),lines=1+r.nextInt(2);
        BlockState type=state(TRACK[r.nextInt(TRACK.length)]);
        for(int i=0;i<lines;i++){
            BlockPos at=root.func_177982_a(3+r.nextInt(10),y,3+r.nextInt(10));
            double angle=r.nextDouble()*360;
            BlockState print=type.func_206870_a(HorizontalBlock.field_185512_D,Direction.func_176733_a(angle));
            double dx=-Math.sin(Math.toRadians(angle)),dz=Math.cos(Math.toRadians(angle));
            int length=3+r.nextInt(2);
            for(int j=0;j<length;j++){
                BlockPos p=at.func_177963_a(dx*j,0,dz*j);
                if(rock(w,p))w.func_180501_a(p,print,2);
            }
        }
    }
}

