package local.survival;

import static local.survival.Survival.*;
import static local.survival.Shelter.AGE;
import static local.survival.Shelter.BURN;
import java.util.*;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.state.StateContainer;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.RegistryObject;

// 旧包的限时火把与萤石火把是独立注册项，不改变原版火把。
final class FieldLights {
    static final List<RegistryObject<Block>> BLOCK_LIST=new ArrayList<>();
    static void setup(){
        for(boolean permanent:new boolean[]{false,true}){
            String id=permanent?"glowstone_torch":"torch_new";
            RegistryObject<Block> standing=BLOCKS.register(id,()->permanent?new Glow():new Standing());
            RegistryObject<Block> wall=BLOCKS.register(id+"_wall",()->permanent?new GlowWall():new Mounted());
            BLOCK_LIST.add(standing);BLOCK_LIST.add(wall);
            ITEMS.register(id,()->new WallOrFloorItem(standing.get(),wall.get(),prop()));
        }
    }
    static AbstractBlock.Properties material(boolean wall,boolean permanent){
        AbstractBlock.Properties p=AbstractBlock.Properties.func_200950_a(wall?Blocks.field_196591_bQ:Blocks.field_150478_aa);
        return permanent?p.func_235838_a_(s->15):p.func_200944_c().func_235838_a_(s->s.func_177229_b(BURN)?14:0);
    }
    static void burn(BlockState s,ServerWorld w,BlockPos p,Random random){
        if(!s.func_177229_b(BURN))return;
        int age=s.func_177229_b(AGE);
        if(w.func_175727_C(p)){
            w.func_175656_a(p,s.func_206870_a(AGE,15).func_206870_a(BURN,false));
            w.func_184133_a(null,p,SoundEvents.field_187659_cY,SoundCategory.BLOCKS,.5f,2.6f);
        }else if(random.nextInt(8)==0){
            w.func_175656_a(p,age==15?s.func_206870_a(BURN,false):s.func_206870_a(AGE,age+1));
        }
    }
    static final class Standing extends TorchBlock{
        Standing(){super(material(false,false),ParticleTypes.field_197631_x);func_180632_j(func_176223_P().func_206870_a(BURN,true).func_206870_a(AGE,0));}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){super.func_206840_a(b);b.func_206894_a(AGE,BURN);}
        @Override public void func_225542_b_(BlockState s,ServerWorld w,BlockPos p,Random r){burn(s,w,p,r);}
        @Override public void func_180655_c(BlockState s,World w,BlockPos p,Random r){if(s.func_177229_b(BURN))super.func_180655_c(s,w,p,r);}
    }
    static final class Mounted extends WallTorchBlock{
        Mounted(){super(material(true,false),ParticleTypes.field_197631_x);func_180632_j(func_176223_P().func_206870_a(BURN,true).func_206870_a(AGE,0));}
        @Override protected void func_206840_a(StateContainer.Builder<Block,BlockState> b){super.func_206840_a(b);b.func_206894_a(AGE,BURN);}
        @Override public void func_225542_b_(BlockState s,ServerWorld w,BlockPos p,Random r){burn(s,w,p,r);}
        @Override public void func_180655_c(BlockState s,World w,BlockPos p,Random r){if(s.func_177229_b(BURN))super.func_180655_c(s,w,p,r);}
    }
    static final class Glow extends TorchBlock{
        Glow(){super(material(false,true),ParticleTypes.field_197631_x);}
        @Override public void func_180655_c(BlockState s,World w,BlockPos p,Random r){}
    }
    static final class GlowWall extends WallTorchBlock{
        GlowWall(){super(material(true,true),ParticleTypes.field_197631_x);}
        @Override public void func_180655_c(BlockState s,World w,BlockPos p,Random r){}
    }
}
