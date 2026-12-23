package jurassic.ports;

import java.util.*;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraftforge.fml.network.*;
import net.minecraftforge.fml.network.simple.SimpleChannel;

/** 客户端只指定配方 ID。服务端检查书、工作台、配方、材料和窗口，按实际堆栈摆放。 */
final class GuideBookTransfer{
    static final SimpleChannel NET=NetworkRegistry.newSimpleChannel(new ResourceLocation("guidebook","arrange"),()->"2","2"::equals,"2"::equals);
    static void init(){
        NET.registerMessage(0,ResourceLocation.class,(id,b)->b.func_192572_a(id),b->b.func_192575_l(),(id,get)->{
            NetworkEvent.Context c=get.get();ServerPlayerEntity p=c.getSender();
            if(p!=null)c.enqueueWork(()->apply(p,id));
            c.setPacketHandled(true);
        },Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }
    static boolean access(PlayerEntity p){
        if(p==null||p.func_175149_v())return false;
        if(p.func_184812_l_())return true;
        for(int i=0;i<p.field_71071_by.func_70302_i_();i++)if(p.field_71071_by.func_70301_a(i).func_77973_b()==GuideBook.BOOK.get())return true;
        return false;
    }
    static BlockPos nearest(PlayerEntity p){
        World w=p.field_70170_p;BlockPos c=p.func_233580_cy_(),best=null;double dist=64;
        for(BlockPos at:BlockPos.func_218278_a(c.func_177982_a(-4,-4,-4),c.func_177982_a(4,4,4))){
            if(!w.func_175667_e(at)||!w.func_180495_p(at).func_203425_a(Blocks.field_150462_ai))continue;
            double d=p.func_70092_e(at.func_177958_n()+.5,at.func_177956_o()+.5,at.func_177952_p()+.5);
            if(d<dist&&w.func_175660_a(p,at)){best=at.func_185334_h();dist=d;}
        }
        return best;
    }
    static Ingredient[] pattern(ICraftingRecipe recipe){
        Ingredient[] result=new Ingredient[9];Arrays.fill(result,Ingredient.field_193370_a);
        List<Ingredient> body=recipe.func_192400_c();int width=recipe instanceof IShapedRecipe?((IShapedRecipe<?>)recipe).getRecipeWidth():3;
        if(width<1||width>3||body.size()>width*3)return result;
        for(int i=0;i<body.size();i++)result[i/width*3+i%width]=body.get(i);
        return result;
    }
    // 每格材料只占用一件。允许重排已有分配，处理“任意木板”和特定木板同时出现的情况。
    static boolean assign(int n,Ingredient[] parts,List<Integer> units,PlayerInventory inv,int[] matches,boolean[] used){
        for(int i=0;i<units.size();i++){
            if(used[i]||!parts[n].test(inv.func_70301_a(units.get(i))))continue;
            used[i]=true;
            if(matches[i]<0||assign(matches[i],parts,units,inv,matches,used)){matches[i]=n;return true;}
        }
        return false;
    }
    static int[] plan(PlayerInventory inv,Ingredient[] parts){
        List<Integer> units=new ArrayList<>();
        for(int i=0;i<36;i++)for(int j=0;j<Math.min(9,inv.func_70301_a(i).func_190916_E());j++)units.add(i);
        int[] matches=new int[units.size()],slots=new int[9];Arrays.fill(matches,-1);Arrays.fill(slots,-1);
        boolean any=false;
        for(int i=0;i<9;i++)if(!parts[i].func_203189_d()){
            any=true;if(!assign(i,parts,units,inv,matches,new boolean[matches.length]))return null;
        }
        for(int k=0;k<matches.length;k++)if(matches[k]>=0)slots[matches[k]]=units.get(k);
        return any?slots:null;
    }
    static boolean fail(PlayerEntity p,String reason){p.func_146105_b(new StringTextComponent(reason),true);return false;}
    static boolean apply(ServerPlayerEntity p,ResourceLocation id){
        if(!access(p)||!p.func_70089_S()||!p.field_71071_by.func_70445_o().func_190926_b())return false;
        Container current=p.field_71070_bA;
        if(!(current instanceof PlayerContainer||current instanceof WorkbenchContainer)||!current.func_75145_c(p))return false;
        if(!current.func_75139_a(1).field_75224_c.func_191420_l())return fail(p,"请先清空合成格");
        World world=p.field_70170_p;BlockPos table=nearest(p);
        if(table==null)return fail(p,"四格范围内没有可用工作台");
        IRecipe<?> found=world.func_199532_z().func_215367_a(id).orElse(null);
        if(!(found instanceof ICraftingRecipe)||found.func_192399_d()||!found.func_194133_a(3,3))return false;
        ICraftingRecipe recipe=(ICraftingRecipe)found;
        int[] layout=plan(p.field_71071_by,pattern(recipe));if(layout==null)return fail(p,"材料不足，物品未移动");
        Container dummy=new Container(null,-1){public boolean func_75145_c(PlayerEntity owner){return false;}};
        CraftingInventory test=new CraftingInventory(dummy,3,3);
        for(int i=0;i<9;i++)if(layout[i]>=0){ItemStack s=p.field_71071_by.func_70301_a(layout[i]).func_77946_l();s.func_190920_e(1);test.func_70299_a(i,s);}
        if(!recipe.func_77569_a(test,world)||recipe.func_77572_b(test).func_190926_b()||!new CraftResultInventory().func_201561_a(world,p,recipe))return fail(p,"当前不能使用这份配方");
        if(!(current instanceof WorkbenchContainer)){
            p.func_213829_a(new SimpleNamedContainerProvider((window,inv,user)->new WorkbenchContainer(window,inv,IWorldPosCallable.func_221488_a(world,table)),new TranslationTextComponent("container.crafting")));
        }
        Container c=p.field_71070_bA;
        if(!(c instanceof WorkbenchContainer)||!c.func_75145_c(p)||!c.func_75139_a(1).field_75224_c.func_191420_l())return false;
        CraftingInventory grid=(CraftingInventory)c.func_75139_a(1).field_75224_c;
        // 打开工作台时可能触发其他模组的背包整理，重新匹配一次。
        layout=plan(p.field_71071_by,pattern(recipe));if(layout==null)return false;
        for(int i=0;i<9;i++)if(layout[i]>=0)grid.func_70299_a(i,p.field_71071_by.func_70298_a(layout[i],1));
        c.func_75130_a(grid);
        if(recipe.func_77569_a(grid,world)&&net.minecraftforge.fml.ModList.get().isLoaded("recipehandler")){
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new Request(p,id));
        }
        p.field_71071_by.func_70296_d();c.func_75142_b();p.func_71120_a(c);return true;
    }
    public static final class Request extends net.minecraftforge.eventbus.api.Event{
        public final ServerPlayerEntity player;public final ResourceLocation key;
        Request(ServerPlayerEntity user,ResourceLocation recipe){player=user;key=recipe;}
    }
}

