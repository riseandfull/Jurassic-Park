package jurassic.local;
import net.minecraft.block.*;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.state.*;
import net.minecraft.state.properties.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.world.*;
import static jurassic.local.Cyberware.*;

final class CyberwareChamber extends Station{
    static final DirectionProperty FACING=BlockStateProperties.field_208157_J;
    static final EnumProperty<DoubleBlockHalf> HALF=BlockStateProperties.field_208163_P;
    static final BooleanProperty OPEN=BlockStateProperties.field_208193_t;
    CyberwareChamber(){
        super("surgery_chamber");
        func_180632_j(field_176227_L.func_177621_b().func_206870_a(FACING,Direction.NORTH).func_206870_a(HALF,DoubleBlockHalf.LOWER).func_206870_a(OPEN,true));
    }
    @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(FACING,HALF,OPEN);}
    static boolean top(BlockState s){return s.func_177229_b(HALF)==DoubleBlockHalf.UPPER;}
    @Override public BlockState func_196258_a(BlockItemUseContext c){
        World w=c.func_195991_k();BlockPos q=c.func_195995_a();
        if(q.func_177956_o()>=255||!w.func_175623_d(q.func_177984_a())||c.func_195999_j()!=null&&!w.func_175660_a(c.func_195999_j(),q.func_177984_a()))return null;
        return func_176223_P().func_206870_a(FACING,c.func_195992_f().func_176734_d());
    }
    @Override public void func_180633_a(World w,BlockPos q,BlockState s,LivingEntity who,ItemStack stack){
        if(!top(s)&&w.func_175623_d(q.func_177984_a()))w.func_175656_a(q.func_177984_a(),s.func_206870_a(HALF,DoubleBlockHalf.UPPER));
    }
    static BlockPos lower(World w,BlockPos q){
        BlockState s=w.func_180495_p(q);
        return s.func_177230_c()==CHAMBER.get()&&top(s)?q.func_177977_b():q;
    }
    static BlockPos pair(World w,BlockPos pos){
        Block b=w.func_180495_p(pos).func_177230_c();
        if(b==ROBOT.get()){
            for(Direction side:Direction.values()){
                BlockPos q=pos.func_177972_a(side);
                if(w.func_175667_e(q)&&w.func_180495_p(q).func_177230_c()==CHAMBER.get())return lower(w,q);
            }
        }else if(b==CHAMBER.get()){
            BlockPos lo=lower(w,pos);
            for(int i=0;i<2;i++){
                BlockPos here=lo.func_177981_b(i);
                if(w.func_180495_p(here).func_177230_c()!=CHAMBER.get())continue;
                for(Direction side:Direction.values()){
                    BlockPos q=here.func_177972_a(side);
                    if(w.func_175667_e(q)&&w.func_180495_p(q).func_177230_c()==ROBOT.get())return lo;
                }
            }
        }
        return null;
    }
    static void door(World w,BlockPos pos,boolean open){
        if(pos==null)return;
        for(int i=0;i<2;i++){
            BlockPos q=pos.func_177981_b(i);BlockState s=w.func_180495_p(q);
            if(s.func_177230_c()==CHAMBER.get()&&s.func_177229_b(OPEN)!=open)w.func_175656_a(q,s.func_206870_a(OPEN,open));
        }
    }
    @Override public void func_176208_a(World w,BlockPos q,BlockState s,PlayerEntity p){
        if(top(s)&&!w.field_72995_K&&p.func_184812_l_()&&w.func_180495_p(q.func_177977_b()).func_177230_c()==this)w.func_217377_a(q.func_177977_b(),false);
        super.func_176208_a(w,q,s,p);
    }
    @Override public void func_196243_a(BlockState s,World w,BlockPos q,BlockState next,boolean pushing){
        if(!w.field_72995_K&&next.func_177230_c()!=this){
            BlockPos other=top(s)?q.func_177977_b():q.func_177984_a();
            BlockState mate=w.func_180495_p(other);
            if(mate.func_177230_c()==this&&top(mate)!=top(s))w.func_217377_a(other,top(s));
        }
        super.func_196243_a(s,w,q,next,pushing);
    }
    @Override public VoxelShape func_220053_a(BlockState state,IBlockReader reader,BlockPos q,ISelectionContext ctx){
        VoxelShape shape=top(state)?Block.func_208617_a(0,15,0,16,16,16):Block.func_208617_a(0,0,0,16,1,16);
        for(Direction f:new Direction[]{Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST}){
            if(state.func_177229_b(OPEN)&&state.func_177229_b(FACING)==f)continue;
            VoxelShape wall=f==Direction.NORTH?Block.func_208617_a(0,0,0,16,16,1):f==Direction.SOUTH?Block.func_208617_a(0,0,15,16,16,16):
                f==Direction.WEST?Block.func_208617_a(0,0,0,1,16,16):Block.func_208617_a(15,0,0,16,16,16);
            shape=VoxelShapes.func_197872_a(shape,wall);
        }
        return shape;
    }
}
