package local.heritage;
import static local.heritage.Totemic.*;
import net.minecraft.block.*;
import net.minecraft.block.material.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.state.*;
import net.minecraft.state.properties.BedPart;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.world.*;
import net.minecraftforge.fml.RegistryObject;

// 以床头为帐篷中心。保留旧移植双格床的状态与行为，旧世界可照常拆除重放。
final class TotemicTipi extends BedBlock {
    static final BooleanProperty CAMP=BooleanProperty.func_177716_a("camp");
    static final IntegerProperty PART=IntegerProperty.func_177719_a("piece",0,8);
    static final RegistryObject<Block> SIDE=B.register("dummy_tipi",Support::new);
    TotemicTipi(){
        super(DyeColor.WHITE,AbstractBlock.Properties.func_200945_a(Material.field_151580_n).func_226896_b_().func_200948_a(.2f,.2f));
        func_180632_j(func_176223_P().func_206870_a(CAMP,false));
    }
    @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){
        super.func_206840_a(b);b.func_206894_a(CAMP);
    }
    @Override public BlockRenderType func_149645_b(BlockState s){return BlockRenderType.MODEL;}
    @Override public boolean hasTileEntity(BlockState s){return false;}
    @Override public net.minecraft.tileentity.TileEntity func_196283_a_(IBlockReader r){return null;}
    static BlockPos offset(BlockPos center,Direction d,int k,int factor){
        if(k>=6)return center.func_177981_b((k-3)*factor);
        Direction side=k%3==0?d:k%3==1?d.func_176746_e():d.func_176735_f();
        return center.func_177967_a(side,factor).func_177981_b(k/3*factor);
    }
    @Override public BlockState func_196258_a(BlockItemUseContext c){
        BlockPos center=c.func_195995_a();World w=c.func_195991_k();
        BlockState soil=w.func_180495_p(center.func_177977_b());
        if(soil.func_185904_a()!=Material.field_151578_c&&soil.func_177230_c()!=Blocks.field_196658_i)return null;
        if(center.func_177956_o()+5>=256||!w.isAreaLoaded(center,2))return null;
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)for(int y=0;y<=5;y++){
            BlockPos p=center.func_177982_a(x,y,z);
            if(!w.func_175723_af().func_177746_a(p)||!w.func_180495_p(p).func_185904_a().func_76222_j()||!w.func_204610_c(p).func_206888_e()){
                if(!w.field_72995_K&&c.func_195999_j()!=null)tip(c.func_195999_j(),"帐篷需要 5×5 格空地和 6 格净高");
                return null;
            }
        }
        return func_176223_P().func_206870_a(field_185512_D,c.func_195992_f()).func_206870_a(field_176472_a,BedPart.HEAD).func_206870_a(CAMP,true);
    }
    @Override public void func_180633_a(World w,BlockPos p,BlockState s,LivingEntity who,ItemStack stack){
        if(!s.func_177229_b(CAMP)){super.func_180633_a(w,p,s,who,stack);return;}
        Direction d=s.func_177229_b(field_185512_D);
        for(int i=0;i<9;i++)
            w.func_180501_a(offset(p,d,i,1),SIDE.get().func_176223_P().func_206870_a(field_185512_D,d).func_206870_a(PART,i),3);
    }
    @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos p,ISelectionContext c){
        return s.func_177229_b(CAMP)?Block.func_208617_a(0,0,0,16,1,16):super.func_220053_a(s,w,p,c);
    }
    @Override public BlockState func_196271_a(BlockState s,Direction f,BlockState other,IWorld w,BlockPos p,BlockPos q){
        return s.func_177229_b(CAMP)?s:super.func_196271_a(s,f,other,w,p,q);
    }
    @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos p,PlayerEntity pl,Hand hand,BlockRayTraceResult hit){
        if(!w.func_230315_m_().func_241510_j_()){
            if(!w.field_72995_K)tip(pl,"无法在这个维度的帐篷中入睡");
            return ActionResultType.SUCCESS;
        }
        return super.func_225533_a_(s,w,p,pl,hand,hit);
    }
    @Override public void func_196243_a(BlockState s,World w,BlockPos p,BlockState next,boolean moving){
        if(!w.field_72995_K&&next.func_177230_c()!=this&&s.func_177229_b(CAMP)){
            Direction d=s.func_177229_b(field_185512_D);
            for(int i=0;i<9;i++){
                BlockPos q=offset(p,d,i,1);BlockState part=w.func_180495_p(q);
                if(part.func_177230_c()==SIDE.get()&&part.func_177229_b(PART)==i&&part.func_177229_b(field_185512_D)==d)w.func_217377_a(q,false);
            }
        }
        super.func_196243_a(s,w,p,next,moving);
    }
    static final class Support extends Block {
        Support(){super(AbstractBlock.Properties.func_200945_a(Material.field_151580_n).func_226896_b_().func_200948_a(.2f,.2f));}
        @Override public PushReaction func_149656_h(BlockState state){return PushReaction.BLOCK;}
        @Override public BlockRenderType func_149645_b(BlockState s){return BlockRenderType.INVISIBLE;}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(field_185512_D,PART);}
        @Override public ItemStack getPickBlock(BlockState s,RayTraceResult t,IBlockReader w,BlockPos pos,PlayerEntity player){return new ItemStack(TIPI.get());}
        BlockPos center(BlockState s,BlockPos p){return offset(p,s.func_177229_b(field_185512_D),s.func_177229_b(PART),-1);}
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos p,PlayerEntity pl,Hand h,BlockRayTraceResult hit){
            BlockPos q=center(s,p);BlockState main=w.func_180495_p(q);
            return main.func_177230_c()==TIPI.get()?TIPI.get().func_225533_a_(main,w,q,pl,h,hit):ActionResultType.PASS;
        }
        @Override public void func_176208_a(World w,BlockPos p,BlockState s,PlayerEntity pl){
            BlockPos q=center(s,p);
            if(!w.field_72995_K&&pl.field_71075_bZ.field_75098_d&&w.func_180495_p(q).func_177230_c()==TIPI.get())w.func_217377_a(q,false);
            super.func_176208_a(w,p,s,pl);
        }
        @Override public void func_196243_a(BlockState s,World w,BlockPos p,BlockState next,boolean moving){
            if(!w.field_72995_K&&next.func_177230_c()!=this){
                BlockPos q=center(s,p);BlockState main=w.func_180495_p(q);
                if(main.func_177230_c()==TIPI.get()&&main.func_177229_b(CAMP)&&main.func_177229_b(field_185512_D)==s.func_177229_b(field_185512_D))w.func_175655_b(q,true);
            }
            super.func_196243_a(s,w,p,next,moving);
        }
    }
}
