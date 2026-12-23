package local.jurassic;
import java.util.*;
import net.minecraft.block.Blocks;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import static local.jurassic.Jurassic.*;

final class Park {
    static final GameRules.RuleKey<GameRules.BooleanValue> METABOLISM=rule("dinoMetabolism"),GROWTH=rule("dinoGrowth"),SPREAD=rule("plantSpreading");
    @SuppressWarnings("unchecked")
    static GameRules.RuleKey<GameRules.BooleanValue> rule(String name){
        try{
            Object t=ObfuscationReflectionHelper.findMethod(GameRules.BooleanValue.class,"func_223568_b",boolean.class).invoke(null,true);
            return (GameRules.RuleKey<GameRules.BooleanValue>)ObfuscationReflectionHelper.findMethod(GameRules.class,"func_234903_a_",String.class,GameRules.Category.class,GameRules.RuleType.class).invoke(null,name,GameRules.Category.MOBS,t);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(name,e);}
    }
    static boolean active(World w){return !w.field_72995_K&&w.func_82736_K().func_223586_b(METABOLISM);}
    static String random(Random r){
        StringBuilder g=new StringBuilder();for(int i=0;i<10;i++)g.append("ACGT".charAt(r.nextInt(4)));return g.toString();
    }
    static String read(CompoundNBT n,Random r){
        String s=n==null?"":n.func_74779_i("Genetics");
        return s.matches("[ACGT]{10}")?s:random(r);
    }
    // 分批搜索已加载的岸边，避免每一只恐龙都在同一刻扫描整个水域。
    static final class Drink extends Goal {
        final Dino d;
        BlockPos shore,source;
        int retry,radius=1,time;
        Drink(Dino d){this.d=d;func_220684_a(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        boolean thirsty(){return active(d.field_70170_p)&&d.appetite.water<d.appetite.maximum/2;}
        boolean water(BlockPos p){return d.field_70170_p.func_175667_e(p)&&d.field_70170_p.func_180495_p(p).func_177230_c()==Blocks.field_150355_j;}
        @Override public boolean func_75250_a(){
            if(!thirsty()||d.field_70173_aa<retry)return false;
            World w=d.field_70170_p;BlockPos here=d.func_233580_cy_();
            retry=d.field_70173_aa+5;
            for(int i=0;i<2;i++){
                int r=radius++;if(radius>32){radius=1;retry+=40;}
                for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
                    if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
                    for(int y=-3;y<=1;y++){
                        BlockPos p=here.func_177982_a(dx,y,dz);
                        if(!water(p))continue;
                        for(net.minecraft.util.Direction dir:net.minecraft.util.Direction.Plane.HORIZONTAL){
                            BlockPos b=p.func_177972_a(dir);
                            if(w.func_175667_e(b)&&net.minecraft.block.Block.func_220064_c(w,b)&&w.func_175623_d(b.func_177984_a())){
                                shore=b.func_177984_a();source=p;time=500;radius=1;return true;
                            }
                        }
                    }
                }
            }
            return false;
        }
        @Override public boolean func_75253_b(){return time>0&&thirsty()&&water(source);}
        @Override public void func_75246_d(){
            if(d.func_70092_e(source.func_177958_n()+.5,source.func_177956_o()+1.,source.func_177952_p()+.5)<d.appetite.reachSq()){
                d.life.action(Life.DRINK);d.appetite.water=d.appetite.maximum;d.func_70661_as().func_75499_g();return;
            }
            if(time--%20==0)d.func_70661_as().func_75492_a(shore.func_177958_n()+.5,shore.func_177956_o(),shore.func_177952_p()+.5,1);
        }
        @Override public void func_75251_c(){d.func_70661_as().func_75499_g();retry=d.field_70173_aa+20;}
    }
}

