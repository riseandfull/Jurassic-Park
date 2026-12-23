package jurassic.display;

import me.ferdz.placeableitems.block.component.AbstractBlockComponent;
import net.minecraft.block.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.ExperienceOrbEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.ListNBT;
import net.minecraft.state.*;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.shapes.*;
import net.minecraft.world.*;
import static jurassic.display.ClassicDisplay.*;

/** 旧版墙挂剑、书与笔、雪球、岩浆膏和经验瓶的互动。 */
final class Decor {
    static final BooleanProperty WRITTEN=BooleanProperty.func_177716_a("written");
    static final IntegerProperty STYLE=IntegerProperty.func_177719_a("style",0,163);
    static void register(){
        for(String name:new String[]{"wooden_sword","stone_sword","iron_sword","golden_sword","diamond_sword"})
            displays.add(BLOCKS.register(name,()->new Sword(name)));
        displays.add(BLOCKS.register("writable_book",Journal::new));
        displays.add(BLOCKS.register("snowball",Snow::new));
        displays.add(BLOCKS.register("magma_cream",Magma::new));
    }
    static void setup(){
        Servings.placed("experience_bottle").getComponents().add(new AbstractBlockComponent(){
            @Override public boolean use(BlockState state,World world,BlockPos pos,PlayerEntity p,Hand h,BlockRayTraceResult hit){
                if(!world.field_72995_K&&world.func_175660_a(p,pos)&&world.func_217377_a(pos,false)){
                    world.func_217378_a(null,2002,pos,0);
                    int value=3+world.field_73012_v.nextInt(5)+world.field_73012_v.nextInt(5);
                    while(value>0){
                        int part=ExperienceOrbEntity.func_70527_a(value);
                        world.func_217376_c(new ExperienceOrbEntity(world,pos.func_177958_n()+.5,pos.func_177956_o()+.5,pos.func_177952_p()+.5,part));
                        value-=part;
                    }
                }
                return true;
            }
        });
    }
    static final class Journal extends Display {
        Journal(){super("writable_book");setShape(box(0,0,0,16,5,16));}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(TURN,WRITTEN);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){
            boolean written=false;
            ItemStack book=c.func_195996_i();
            if(book.func_77942_o()){
                ListNBT pages=book.func_77978_p().func_150295_c("pages",8);
                for(int i=0;i<pages.size();i++){
                    String line=pages.func_150307_f(i).trim();
                    if(!line.isEmpty()&&!line.equals("\"\"")){written=true;break;}
                }
            }
            return func_176223_P().func_206870_a(TURN,turn(c)).func_206870_a(WRITTEN,written);
        }
    }
    static final class Magma extends Display {
        Magma(){super("magma_cream");}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(TURN,HANGING);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){
            return func_176223_P().func_206870_a(TURN,turn(c)).func_206870_a(HANGING,c.func_196000_l()==Direction.DOWN);
        }
        @Override public VoxelShape func_220053_a(BlockState s,IBlockReader w,BlockPos pos,ISelectionContext context){
            return s.func_177229_b(HANGING)?box(2,8,2,14,16,14):box(2,0,2,14,8,14);
        }
        @Override public boolean isBurning(BlockState s,IBlockReader w,BlockPos pos){return true;}
    }
    static final class Snow extends Display {
        Snow(){super("snowball");setShape(box(3,0,3,13,8,13));}
        @Override public void func_176199_a(World w,BlockPos pos,Entity who){flatten(w,pos,who);}
        @Override public void func_196262_a(BlockState s,World w,BlockPos pos,Entity who){
            if(who.func_226278_cu_()<=pos.func_177956_o()+.51)flatten(w,pos,who);
        }
        void flatten(World w,BlockPos pos,Entity who){
            if(w.field_72995_K||!who.func_233580_cy_().equals(pos)||who.func_225608_bj_()||
                !(who instanceof net.minecraft.entity.LivingEntity)||w.func_180495_p(pos).func_177230_c()!=this)return;
            if(who instanceof PlayerEntity&&!w.func_175660_a((PlayerEntity)who,pos))return;
            BlockState layer=java.util.Objects.requireNonNull(net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(new ResourceLocation("minecraft","snow"))).func_176223_P();
            if(layer.func_196955_c(w,pos))w.func_175656_a(pos,layer);
        }
    }
    static final class Sword extends Display {
        Sword(String id){super(id);}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){b.func_206894_a(STYLE);}
        @Override public BlockState func_196258_a(BlockItemUseContext c){
            Direction face=c.func_196000_l();
            int style;
            if(face==Direction.UP||face==Direction.DOWN)style=turn(c)*8;
            else style=64+25*((face.func_176736_b()+1)&3);
            return func_176223_P().func_206870_a(STYLE,style);
        }
        @Override public ActionResultType func_225533_a_(BlockState s,World w,BlockPos pos,PlayerEntity p,Hand hand,BlockRayTraceResult hit){
            if(!w.field_72995_K&&w.func_175660_a(p,pos)){
                int style=s.func_177229_b(STYLE);
                int offset=style<64?0:64,span=style<64?8:25;
                int start=offset+(style-offset)/span*span;
                int step=p.func_225608_bj_()?span-1:1;
                int slot=(style-start+step)%span;
                if(span==25&&slot==8&&w.func_175623_d(pos.func_177977_b()))slot=(slot+step)%span;
                w.func_175656_a(pos,s.func_206870_a(STYLE,start+slot));
            }
            return ActionResultType.SUCCESS;
        }
        @Override public BlockState func_185499_a(BlockState s,Rotation r){
            int i=s.func_177229_b(STYLE);
            return s.func_206870_a(STYLE,i<64?r.func_185833_a(i/8,8)*8+i%8:64+r.func_185833_a((i-64)/25,4)*25+(i-64)%25);
        }
        @Override public BlockState func_185471_a(BlockState s,Mirror m){
            int i=s.func_177229_b(STYLE);
            return s.func_206870_a(STYLE,i<64?m.func_185802_a(i/8,8)*8+i%8:64+((m.func_185802_a(((i-64)/25-1)&3,4)+1)&3)*25+(i-64)%25);
        }
        @Override public VoxelShape func_220053_a(BlockState state,IBlockReader w,BlockPos pos,ISelectionContext context){
            int i=state.func_177229_b(STYLE);
            if(i<64)return box(0,0,0,16,i%8==1?15:6,16);
            switch((i-64)/25){
                case 0:return box(0,0,0,6,16,16);
                case 1:return box(0,0,0,16,16,6);
                case 2:return box(10,0,0,16,16,16);
                default:return box(0,0,10,16,16,16);
            }
        }
    }
}
