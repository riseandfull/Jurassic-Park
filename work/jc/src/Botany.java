package local.jurassic;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.state.*;
import net.minecraft.state.properties.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.shapes.*;
import net.minecraft.world.*;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.RegistryObject;
import static local.jurassic.Jurassic.*;

final class Botany {
    static final Set<String> DOUBLE=new HashSet<>(Arrays.asList("cycad_zamites dicksonia dicroidium_zuberi encephalartos liriodendrites scaly_tree_fern serenna_veriformans umaltolepis west_indian_lilac".split(" ")));
    static void plant(String s){
        if(DOUBLE.contains(s)){
            RegistryObject<Block> b=BLOCKS.register(s,Tall::new);blocks.put(s,b);add(s,()->new TallBlockItem(b.get(),props(Catalog.PLANTS)));
        }else if(s.equals("wild_onion")||s.equals("ajuginucula_smithii"))block(s,()->s.equals("wild_onion")?new Onion():new Crop());
        else block(s,()->new Lab.Paleo(s));
    }
    static boolean ground(Block b){return b==Blocks.field_150346_d||b==Blocks.field_196658_i||b==blocks.get("peat").get();}
    static boolean wet(IWorldReader w,BlockPos pos,int r){
        for(int a=-r;a<=r;a++)for(int b=-r;b<=r;b++)for(int c=0;c<2;c++)
            if(w.func_180495_p(pos.func_177982_a(a,c,b)).func_177230_c()==Blocks.field_150355_j)return true;
        return false;
    }
    static void spread(Block b,ServerWorld w,BlockPos p,Random r){
        if(!w.func_82736_K().func_223586_b(Park.SPREAD)||!w.isAreaLoaded(p,6))return;
        int brightness=w.func_201696_r(p);
        if(brightness<5||r.nextInt(10+(15-brightness)/2)!=0||!wet(w,p.func_177977_b(),2))return;
        int limit=5;
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)
            if(w.func_180495_p(p.func_177982_a(x,0,z)).func_177230_c() instanceof BushBlock&&--limit<=0)return;
        for(int n=0;n<8;n++){
            BlockPos q=p.func_177982_a(r.nextInt(7)-3,r.nextInt(3)-1,r.nextInt(7)-3);
            if(q.func_177956_o()>=255||!w.func_175623_d(q)||!ground(w.func_180495_p(q.func_177977_b()).func_177230_c()))continue;
            if(b instanceof DoublePlantBlock){
                if(!w.func_175623_d(q.func_177984_a()))continue;
                ((DoublePlantBlock)b).func_196390_a(w,q,2);
            }else w.func_175656_a(q,b.func_176223_P());
            return;
        }
    }
    static final class Tall extends DoublePlantBlock {
        Tall(){super(AbstractBlock.Properties.func_200950_a(Blocks.field_196804_gh).func_200944_c());}
        @Override protected boolean func_200014_a_(BlockState s,IBlockReader w,BlockPos p){return super.func_200014_a_(s,w,p)||s.func_177230_c()==blocks.get("peat").get();}
        @Override public void func_225542_b_(BlockState s,ServerWorld w,BlockPos p,Random r){
            if(s.func_177229_b(field_176492_b)==DoubleBlockHalf.LOWER)spread(this,w,p,r);
        }
    }
    static class Crop extends CropsBlock{
        Crop(){super(AbstractBlock.Properties.func_200950_a(Blocks.field_150464_aj).func_200944_c());}
        @Override protected IItemProvider func_199772_f(){return item("ajuginucula_smithii_seeds");}
    }
    static final class Onion extends Crop{
        static final IntegerProperty AGE=IntegerProperty.func_177719_a("age",0,6);
        @Override public IntegerProperty func_185524_e(){return AGE;}
        @Override public int func_185526_g(){return 6;}
        @Override protected IItemProvider func_199772_f(){return item("onion");}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> builder){builder.func_206894_a(AGE);}
    }
    static final class Seed extends Item{
        final String plant;
        Seed(String n,boolean food){super(food?props(Catalog.PLANTS).func_221540_a(new Food.Builder().func_221456_a(2).func_221454_a(.3f).func_221453_d()):props(Catalog.PLANTS));plant=n;}
        @Override public ActionResultType func_195939_a(ItemUseContext context){
            if(plant.equals("gracilaria_seaweed")&&(context.func_196000_l()!=Direction.UP
                    ||!underwater(context.func_195991_k(),context.func_195995_a().func_177984_a())))return ActionResultType.PASS;
            return item(plant).func_195939_a(context);
        }
    }
    static final class Peat extends Block{
        static final IntegerProperty MOIST=BlockStateProperties.field_208133_ah;
        Peat(){super(AbstractBlock.Properties.func_200950_a(Blocks.field_150346_d).func_200944_c());func_180632_j(func_176223_P().func_206870_a(MOIST,0));}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(MOIST);}
        @Override public void func_225542_b_(BlockState s,ServerWorld w,BlockPos p,Random r){
            if(!w.isAreaLoaded(p,4))return;
            int m=s.func_177229_b(MOIST);
            boolean moist=w.func_226691_t_(p).func_201856_r()==Biome.Category.SWAMP||w.func_175727_C(p.func_177984_a())||wet(w,p,4);
            if(!moist&&m==0)w.func_175656_a(p,Blocks.field_150346_d.func_176223_P());
            else if(!moist||m<7)w.func_180501_a(p,s.func_206870_a(MOIST,moist?7:m-1),2);
        }
    }
    static final class Moss extends BushBlock{
        Moss(){super(AbstractBlock.Properties.func_200950_a(Blocks.field_196554_aH).func_200944_c());}
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos p,ISelectionContext c){return Block.func_208617_a(0,0,0,16,1,16);}
        @Override protected boolean func_200014_a_(BlockState s,IBlockReader w,BlockPos p){return s.func_224755_d(w,p,Direction.UP);}
        @Override public void func_225542_b_(BlockState s,ServerWorld w,BlockPos p,Random r){
            if(!w.func_82736_K().func_223586_b(Park.SPREAD)||r.nextInt(8)!=0||!w.isAreaLoaded(p,4))return;
            int budget=9;
            for(int dx=-3;dx<=3;dx++)for(int dz=-3;dz<=3;dz++)if(w.func_180495_p(p.func_177982_a(dx,0,dz)).func_177230_c()==this&&--budget<=0)return;
            BlockPos q=p.func_177982_a(r.nextInt(5)-2,0,r.nextInt(5)-2);
            if(w.func_175623_d(q)&&func_196260_a(s,w,q))w.func_175656_a(q,s);
        }
    }
    static final class Alga extends SeaGrassBlock {
        Alga(){super(AbstractBlock.Properties.func_200950_a(Blocks.field_203198_aQ).func_200944_c());}
        @Override public void func_225542_b_(BlockState s,ServerWorld w,BlockPos p,Random r){
            if(!w.func_82736_K().func_223586_b(Park.SPREAD)||r.nextInt(12)!=0||!w.isAreaLoaded(p,4))return;
            BlockPos q=p.func_177982_a(r.nextInt(7)-3,r.nextInt(3)-1,r.nextInt(7)-3);
            if(underwater(w,q))w.func_175656_a(q,s);
        }
        @Override public boolean func_176473_a(IBlockReader w,BlockPos p,BlockState s,boolean client){return false;}
    }
    static boolean underwater(IBlockReader w,BlockPos p){
        Block b=w.func_180495_p(p.func_177977_b()).func_177230_c();
        return (b==Blocks.field_150354_m||b==Blocks.field_150346_d||b==Blocks.field_150351_n||b==Blocks.field_150435_aG)&&w.func_180495_p(p).func_177230_c()==Blocks.field_150355_j&&w.func_180495_p(p.func_177984_a()).func_177230_c()==Blocks.field_150355_j;
    }
    static void effect(Dino d,String name){
        if(d.k.carnivore||name==null)return;
        EffectInstance e;int chance=100;
        switch(name){
            case "ajuginucula_smithii":case "ajuginucula_smithii_leaves":e=new EffectInstance(Effects.field_76424_c,100);break;
            case "west_indian_lilac":case "serenna_veriformans":e=new EffectInstance(Effects.field_76436_u,432,1);break;
            case "orontium_mackii":e=new EffectInstance(Effects.field_76437_t,1800);chance=50;break;
            case "calamites_leaves":case "calamites_sapling":chance=5;e=new EffectInstance(Effects.field_76436_u,900);break;
            case "dictyophyllum":case "ladinia_simplex":chance=15;e=new EffectInstance(Effects.field_76436_u,900);break;
            case "encephalartos":chance=35;e=new EffectInstance(Effects.field_76436_u,900);break;
            case "scaly_tree_fern":case "small_cycad":e=new EffectInstance(Effects.field_76436_u,900);break;
            default:return;
        }
        if(d.func_70681_au().nextInt(100)<chance)d.func_195064_c(e);
    }
}

