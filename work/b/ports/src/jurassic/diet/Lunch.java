package jurassic.diet;

import java.util.*;
import net.minecraft.block.*;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.container.SimpleNamedContainerProvider;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.state.properties.ChestType;
import net.minecraft.tileentity.*;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.items.*;
import net.minecraftforge.items.wrapper.InvWrapper;
import squeek.applecore.api.food.*;

final class Lunch extends Item implements IEdible {
    final int capacity;
    Lunch(int size){super(new Properties().func_200917_a(1).func_200916_a(ItemGroup.field_78026_f));capacity=size;}
    static boolean isOpen(ItemStack bag){return bag.func_77942_o()&&bag.func_77978_p().func_74767_n("Open");}
    static void toggle(ItemStack bag,boolean open){bag.func_196082_o().func_74757_a("Open",open);}
    ItemStack load(ItemStack bag,int i){
        CompoundNBT n=bag.func_179543_a("slot"+i);
        if(n!=null)return ItemStack.func_199557_a(n);
        CompoundNBT old=bag.func_179543_a("Inventory");
        if(old!=null)for(INBT value:old.func_150295_c("Items",10)){
            CompoundNBT row=(CompoundNBT)value;
            if(row.func_74771_c("Slot")==i)return MealHistory.oldItem(row);
        }
        return ItemStack.field_190927_a;
    }
    void save(ItemStack bag,int i,ItemStack s){
        if(i<0||i>=capacity)return;
        CompoundNBT old=bag.func_179543_a("Inventory");
        if(old!=null){
            ListNBT rows=old.func_150295_c("Items",10);
            for(int j=rows.size()-1;j>=0;j--)if(rows.func_150305_b(j).func_74771_c("Slot")==i)rows.remove(j);
            if(rows.isEmpty())bag.func_196083_e("Inventory");
        }
        if(s.func_190926_b())bag.func_196083_e("slot"+i);
        else bag.func_196082_o().func_218657_a("slot"+i,s.func_77955_b(new CompoundNBT()));
    }
    boolean empty(ItemStack bag){
        for(int i=0;i<capacity;i++)if(!load(bag,i).func_190926_b())return false;
        return true;
    }
    void spill(PlayerEntity p,ItemStack bag){
        if(p.field_71070_bA instanceof LunchMenu||p.func_184607_cu()==bag)return;
        List<Integer> options=new ArrayList<>();
        for(int i=0;i<capacity;i++)if(!load(bag,i).func_190926_b())options.add(i);
        if(options.isEmpty())return;
        int i=options.get(p.func_70681_au().nextInt(options.size()));
        ItemStack food=load(bag,i);
        p.func_71019_a(food.func_77979_a(1),true);
        save(bag,i,food);
    }
    // 按营养比例、缺少的饥饿值、是否溢出、饱和度排优先级。
    int select(PlayerEntity p,ItemStack bag){
        int chosen=-1,delta=Integer.MAX_VALUE,restore=Integer.MAX_VALUE;
        double high=Double.NEGATIVE_INFINITY,sat=Double.NEGATIVE_INFINITY;
        int missing=20-p.func_71024_bL().func_75116_a();
        for(int i=0;i<capacity;i++){
            ItemStack food=load(bag,i);
            if(!Diet.edible(food))continue;
            FoodValues v=FoodValues.get(food,p);if(v==null)continue;
            double f=Diet.factor(p,food),s=v.hunger*v.saturationModifier;
            int d=Math.abs(missing-v.hunger);
            if(f>high||f==high&&(d<delta||d==delta&&(v.hunger<restore||v.hunger==restore&&s>sat))){
                high=f;delta=d;restore=v.hunger;sat=s;chosen=i;
            }
        }
        return chosen;
    }
    ItemStack best(PlayerEntity p,ItemStack bag){
        int i=select(p,bag);return i<0?ItemStack.field_190927_a:load(bag,i);
    }
    // 通用查询没有玩家，仅能返回首份可食用食物。玩家查询由 Diet 按实际选择覆盖。
    @Override public FoodValues getFoodValues(ItemStack bag){
        if(!isOpen(bag))return null;
        for(int i=0;i<capacity;i++){
            ItemStack stack=load(bag,i);
            if(Diet.edible(stack))return FoodValues.get(stack);
        }
        return null;
    }
    @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand hand){
        ItemStack bag=p.func_184586_b(hand);
        if(p.func_225608_bj_()){
            if(!w.field_72995_K)toggle(bag,!isOpen(bag));
        }else if(!isOpen(bag)){
            if(p instanceof ServerPlayerEntity&&!p.func_175149_v()){
                int max=Diet.rules(p).perSlot;
                NetworkHooks.openGui((ServerPlayerEntity)p,new SimpleNamedContainerProvider((id,inv,user)->new LunchMenu(id,inv,bag,hand,capacity,max),bag.func_200301_q()),
                    buf->{buf.func_179249_a(hand);buf.writeByte(capacity);buf.writeByte(max);});
            }
        }else if(p.func_71043_e(false)&&select(p,bag)>=0){
            p.func_184598_c(hand);return ActionResult.func_226249_b_(bag);
        }else return ActionResult.func_226250_c_(bag);
        return ActionResult.func_226248_a_(bag);
    }
    @Override public int func_77626_a(ItemStack stack){return 32;}
    @Override public UseAction func_77661_b(ItemStack stack){return isOpen(stack)&&!empty(stack)?UseAction.EAT:UseAction.NONE;}
    @Override public ItemStack func_77654_b(ItemStack bag,World w,LivingEntity eater){
        if(!(eater instanceof ServerPlayerEntity)||!isOpen(bag))return bag;
        PlayerEntity p=(PlayerEntity)eater;
        int i=select(p,bag);if(i<0)return bag;
        ItemStack stored=load(bag,i),portion=stored.func_77979_a(1);
        // 让原物品完成自己的进食、效果、统计和容器返还。营养与历史由 AppleCore 统一处理。
        ItemStack result=portion.func_77950_b(w,p);
        if(!p.func_184812_l_()){
            save(bag,i,stored);
            if(!result.func_190926_b())p.field_71071_by.func_191975_a(w,result);
        }
        return bag;
    }
    @Override public void func_77624_a(ItemStack bag,World w,List<ITextComponent> tip,ITooltipFlag flag){
        tip.add(new TranslationTextComponent(isOpen(bag)?"jurassic_diet.open":"jurassic_diet.closed",capacity));
        tip.add(new TranslationTextComponent("jurassic_diet.help"));
        if(isOpen(bag)){
            tip.add(new TranslationTextComponent("jurassic_diet.repack"));
            if(Diet.client.spill>0)tip.add(new TranslationTextComponent("jurassic_diet.spill",Math.round(100*Diet.client.spill)));
        }
        for(int i=0;i<capacity;i++){
            ItemStack food=load(bag,i);
            if(Diet.edible(food))tip.add(new TranslationTextComponent("jurassic_diet.contains",food.func_200301_q(),food.func_190916_E()));
        }
    }
    @Override public boolean onDroppedByPlayer(ItemStack bag,PlayerEntity player){
        return !(player.field_71070_bA instanceof LunchMenu&&((LunchMenu)player.field_71070_bA).bag==bag);
    }
    private static boolean accessible(TileEntity tile,PlayerEntity p){
        if(tile instanceof LockableTileEntity&&!((LockableTileEntity)tile).func_213904_e(p))return false;
        return !(tile instanceof IInventory)||((IInventory)tile).func_70300_a(p);
    }
    @Override public ActionResultType onItemUseFirst(ItemStack bag,ItemUseContext context){
        World w=context.func_195991_k();PlayerEntity p=context.func_195999_j();BlockPos pos=context.func_195995_a();
        if(!isOpen(bag)||p==null||p.func_175149_v()||p.func_225608_bj_()||!w.func_175660_a(p,pos))return ActionResultType.PASS;
        TileEntity tile=w.func_175625_s(pos);
        if(tile==null)return ActionResultType.PASS;
        if(!accessible(tile,p))return ActionResultType.FAIL;
        IItemHandler target;
        BlockState state=w.func_180495_p(pos);
        if(state.func_177230_c() instanceof ChestBlock){
            if(state.func_177229_b(ChestBlock.field_196314_b)!=ChestType.SINGLE){
                BlockPos other=pos.func_177972_a(ChestBlock.func_196311_i(state));
                if(!w.func_175660_a(p,other)||!accessible(w.func_175625_s(other),p))return ActionResultType.FAIL;
            }
            IInventory chest=ChestBlock.func_226916_a_((ChestBlock)state.func_177230_c(),state,w,pos,false);
            if(chest==null||!chest.func_70300_a(p))return ActionResultType.FAIL;
            target=new InvWrapper(chest);
        }else{
            target=tile.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,context.func_196000_l()).orElse(null);
            if(target==null)return ActionResultType.PASS;
        }
        if(!w.field_72995_K){
            int n=repack(p,bag,target);
            p.func_146105_b(new TranslationTextComponent("jurassic_diet.repacked",n,capacity),true);
        }
        return ActionResultType.SUCCESS;
    }
    int repack(PlayerEntity p,ItemStack bag,IItemHandler source){
        // 先归还旧餐食，再从允许抽取的物品中选择不同种类。未能放回的部分原样留在袋里。
        for(int i=0;i<capacity;i++){
            ItemStack current=load(bag,i);
            if(!current.func_190926_b())save(bag,i,ItemHandlerHelper.insertItemStacked(source,current,false));
        }
        int max=Diet.rules(p).perSlot;
        List<Choice> options=new ArrayList<>();
        for(int i=0;i<source.getSlots();i++){
            ItemStack current=source.getStackInSlot(i);
            if(!Diet.edible(current))continue;
            ItemStack simulated=source.extractItem(i,Math.min(max,current.func_77976_d()),true);
            if(!Diet.edible(simulated))continue;
            options.add(new Choice(i,simulated,Diet.factor(p,simulated)));
        }
        options.sort((a,b)->Double.compare(b.factor,a.factor));
        Set<Item> used=new HashSet<>();
        for(int i=0;i<capacity;i++)if(!load(bag,i).func_190926_b())used.add(load(bag,i).func_77973_b());
        for(int pass=0;pass<2;pass++)for(Choice c:options){
            if(c.used||pass==0&&used.contains(c.food.func_77973_b()))continue;
            for(int i=0;i<capacity;i++){
                ItemStack current=load(bag,i);
                if(!current.func_190926_b()&&!ItemHandlerHelper.canItemStacksStack(current,c.food))continue;
                int need=Math.min(max,c.food.func_77976_d())-current.func_190916_E();if(need<=0)continue;
                ItemStack taken=source.extractItem(c.slot,need,false);
                if(taken.func_190926_b())break;
                if(!Diet.edible(taken)||taken.func_190916_E()>need||!current.func_190926_b()&&!ItemHandlerHelper.canItemStacksStack(current,taken)){
                    ItemStack overflow=source.insertItem(c.slot,taken,false);
                    if(!overflow.func_190926_b())p.field_71071_by.func_191975_a(p.field_70170_p,overflow);
                    break;
                }
                if(current.func_190926_b())current=taken;
                else current.func_190917_f(taken.func_190916_E());
                save(bag,i,current);used.add(current.func_77973_b());c.used=true;break;
            }
        }
        int filled=0;
        for(int i=0;i<capacity;i++)if(!load(bag,i).func_190926_b())filled++;
        return filled;
    }
    private static final class Choice {
        final int slot;final ItemStack food;final double factor;boolean used;
        Choice(int slot,ItemStack food,double factor){this.slot=slot;this.food=food;this.factor=factor;}
    }
}
