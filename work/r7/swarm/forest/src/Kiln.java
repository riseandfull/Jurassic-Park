package jurassic.forest;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.block.material.*;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.item.crafting.IRecipeType;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.state.*;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.util.text.*;
import net.minecraft.world.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.RegistryObject;
import static jurassic.forest.Forest.*;
import static jurassic.forest.Greenhouse.BLOCKS;
import static jurassic.forest.Greenhouse.TILES;

/** 木堆与壤土只保留方块状态。点火后仅最小坐标角有计时实体。 */
final class Kiln {
    static final IntegerProperty EDGE=IntegerProperty.func_177719_a("edge",0,8);
    static final IntegerProperty GRADE=IntegerProperty.func_177719_a("grade",0,5);
    static final BooleanProperty LIT=BooleanProperty.func_177716_a("lit");
    static final RegistryObject<Loam> LOAM=BLOCKS.register("pile_loam",Loam::new);
    static final RegistryObject<Controller> ROOT=BLOCKS.register("pile_controller",Controller::new);
    static final RegistryObject<Ash> ASH=BLOCKS.register("pile_ash",Ash::new);
    static final RegistryObject<TileEntityType<KilnTile>> TILE=TILES.register("pile_controller",()->
        TileEntityType.Builder.<KilnTile>func_223042_a(KilnTile::new,ROOT.get()).func_206865_a(null));

    static void register(){
        for(int i=0;i<KilnData.NAMES.length;i++){
            String name="pile_"+KilnData.NAMES[i];
            int grade=KilnData.GRADES[i];
            RegistryObject<LogPile> wood=BLOCKS.register(name,()->new LogPile(grade));
            ITEMS.register(name,()->new PileItem(wood.get(),grade));
        }
        ITEMS.register("pile_loam",()->new PileItem(LOAM.get(),0));
        for(int n=1;n<=24;n++){
            int time=n*100;
            ITEMS.register("kiln_charcoal_"+n,()->new Fuel(time));
        }
        MinecraftForge.EVENT_BUS.register(new KilnGrid());
    }
    static class PileItem extends BlockItem {
        final int grade;
        PileItem(Block block,int grade){super(block,new Item.Properties().func_200916_a(GROUP));this.grade=grade;}
        @Override public void func_77624_a(ItemStack item,World w,List<ITextComponent> info,ITooltipFlag flag){
            if(grade!=0){
                info.add(new StringTextComponent("炭窑内层材料。四根同种原木散放，避开方形。"));
                info.add(new StringTextComponent("每堆出炭 "+KilnData.COUNT[grade]+" 件，每件燃烧 "+KilnData.HEAT[grade]*100+" 刻。"));
            }else{
                info.add(new StringTextComponent("炭窑外壳。底面最小 4×4，中间放原木堆。"));
                info.add(new StringTextComponent("逐层四边内收一格，顶层全用壤土且至少四格。"));
                info.add(new StringTextComponent("右键查看，使用火把、燧石或打火石点燃。"));
            }
        }
    }
    static final class Fuel extends Item {
        final int time;
        Fuel(int time){super(new Item.Properties().func_200916_a(GROUP));this.time=time;}
        @Override public int getBurnTime(ItemStack s,IRecipeType<?> type){return time;}
        @Override public int getBurnTime(ItemStack s){return time;}
        @Override public void func_77624_a(ItemStack item,World w,List<ITextComponent> info,ITooltipFlag flag){
            info.add(new StringTextComponent("可燃烧 "+time+" 刻。"));
        }
    }
    static abstract class Part extends Block {
        Part(AbstractBlock.Properties p){super(p);}
        @Override public PushReaction func_149656_h(BlockState s){return PushReaction.BLOCK;}
        @Override public void func_220082_b(BlockState s,World w,BlockPos pos,BlockState old,boolean move){
            super.func_220082_b(s,w,pos,old,move);
            if(s.func_177230_c()!=old.func_177230_c()&&!(this instanceof Loam&&old.func_177230_c() instanceof Loam))KilnGrid.changed(w,pos);
        }
        @Override public void func_196243_a(BlockState s,World w,BlockPos pos,BlockState next,boolean move){
            if(s.func_177230_c()!=next.func_177230_c()&&!(this instanceof Loam&&next.func_177230_c() instanceof Loam))KilnGrid.changed(w,pos);
            super.func_196243_a(s,w,pos,next,move);
        }
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            if(p.func_226563_dT_())return ActionResultType.PASS;
            ItemStack held=p.func_184586_b(hand);
            Item it=held.func_77973_b();
            boolean fire=it==Items.field_151033_d||it==Items.field_151145_ak||it==Items.field_221657_bQ;
            if(!held.func_190926_b()&&!fire)return ActionResultType.PASS;
            if(!w.field_72995_K)p.func_146105_b(new StringTextComponent(KilnGrid.use(w,pos,p,fire)),true);
            return ActionResultType.SUCCESS;
        }
    }
    static final class LogPile extends Part {
        final int grade;
        LogPile(int grade){
            super(AbstractBlock.Properties.func_200945_a(Material.field_151575_d).func_200948_a(1.5f,3f).func_200947_a(SoundType.field_185848_a));
            this.grade=grade;
        }
    }
    static final VoxelShape[] SHAPES=new VoxelShape[9];
    static {
        SHAPES[0]=Block.func_208617_a(0,0,0,16,16,16);
        int[] dx={0,-1,1,0,0,-1,1,-1,1},dz={0,0,0,-1,1,-1,-1,1,1};
        for(int i=1;i<9;i++){
            int x=dx[i],z=dz[i];
            SHAPES[i]=VoxelShapes.func_197872_a(Block.func_208617_a(0,0,0,16,8,16),
                Block.func_208617_a(x<0?8:0,8,z<0?8:0,x>0?8:16,16,z>0?8:16));
        }
    }
    static AbstractBlock.Properties soil(){
        return AbstractBlock.Properties.func_200945_a(Material.field_151578_c).func_200948_a(.6f,1f)
                .func_200947_a(SoundType.field_185849_b).func_226896_b_();
    }
    static class Loam extends Part {
        Loam(){
            super(soil());
            func_180632_j(func_176223_P().func_206870_a(EDGE,0).func_206870_a(LIT,false));
        }
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(EDGE,LIT);}
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos pos,ISelectionContext c){
            return SHAPES[s.func_177229_b(EDGE)];
        }
        @Override public void func_180655_c(BlockState s,World w,BlockPos pos,Random rand){
            if(s.func_177229_b(LIT)&&rand.nextInt(3)==0)w.func_195594_a(ParticleTypes.field_197601_L,
                pos.func_177958_n()+rand.nextDouble(),pos.func_177956_o()+.98,pos.func_177952_p()+rand.nextDouble(),0,.045,0);
        }
    }
    static final class Controller extends Loam {
        @Override public boolean hasTileEntity(BlockState s){return true;}
        @Override public TileEntity createTileEntity(BlockState s,IBlockReader w){return new KilnTile();}
        @Override public ItemStack getPickBlock(BlockState s,RayTraceResult hit,IBlockReader w,BlockPos pos,PlayerEntity p){
            return new ItemStack(LOAM.get());
        }
    }
    static final class Ash extends Block {
        Ash(){super(soil());func_180632_j(func_176223_P().func_206870_a(EDGE,0).func_206870_a(GRADE,0));}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(EDGE,GRADE);}
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos pos,ISelectionContext c){
            return SHAPES[s.func_177229_b(EDGE)];
        }
    }
}

