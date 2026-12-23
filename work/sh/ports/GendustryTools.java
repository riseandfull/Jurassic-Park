package jurassic.ports;

import java.util.*;
import forestry.api.arboriculture.*;
import forestry.api.arboriculture.genetics.*;
import forestry.api.core.IToolScoop;
import forestry.api.genetics.ICheckPollinatable;
import forestry.apiculture.items.ItemScoop;
import forestry.arboriculture.items.ItemGrafter;
import genetics.api.individual.IIndividual;
import net.minecraft.block.*;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.*;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.*;
import static jurassic.ports.Gendustry.*;

final class GendustryTools {
    static final DeferredRegister<IRecipeSerializer<?>> RECIPES=DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,"gendustry");
    static final RegistryObject<SpecialRecipeSerializer<Combine>> COMBINE=RECIPES.register("gene_and_charge",()->new SpecialRecipeSerializer<>(Combine::new));
    static void init(IEventBus bus){
        ITEMS.register("industrial_grafter",Grafter::new);ITEMS.register("industrial_scoop",Scoop::new);ITEMS.register("pollen_kit",Kit::new);
        RECIPES.register(bus);
    }
    static final class Combine extends SpecialRecipe{
        Combine(ResourceLocation id){super(id);}
        @Override public boolean func_194133_a(int w,int h){return w*h>=2;}
        @Override public boolean func_77569_a(CraftingInventory inv,World w){return !func_77572_b(inv).func_190926_b();}
        @Override public IRecipeSerializer<?> func_199559_b(){return COMBINE.get();}
        @Override public ItemStack func_77572_b(CraftingInventory inv){
            ItemStack base=ItemStack.field_190927_a;List<ItemStack> samples=new ArrayList<>();int charge=0;
            for(int i=0;i<inv.func_70302_i_();i++){
                ItemStack s=inv.func_70301_a(i);if(s.func_190926_b())continue;
                Item it=s.func_77973_b();
                if(it==SAMPLE.get())samples.add(s);
                else if(it==Items.field_151137_ax)charge+=25000;
                else if(it==Items.field_221858_em)charge+=225000;
                else if((it==TEMPLATE.get()||it instanceof Powered)&&base.func_190926_b())base=GendustryGenes.copyOne(s);
                else return ItemStack.field_190927_a;
            }
            if(base.func_77973_b() instanceof Powered&&charge>0&&samples.isEmpty()){
                Powered tool=(Powered)base.func_77973_b();
                if(tool.read(base)+charge>tool.limit)return ItemStack.field_190927_a;
                tool.write(base,tool.read(base)+charge);return base;
            }
            if(base.func_77973_b()!=TEMPLATE.get()||samples.isEmpty()||charge!=0)return ItemStack.field_190927_a;
            try{for(ItemStack s:samples)base=GendustryGenes.merge(base,s);return base;}
            catch(RuntimeException bad){return ItemStack.field_190927_a;}
        }
    }
    static abstract class Powered extends Item{
        final int limit,fee;
        Powered(ToolType type,int uses,int cost){
            super(new Properties().func_200917_a(1).func_200916_a(ItemGroup.field_78040_i).addToolType(type,3));
            limit=uses*cost;fee=cost;
        }
        int read(ItemStack s){return s.func_77942_o()?Math.max(0,Math.min(limit,s.func_77978_p().func_74762_e("FE"))):0;}
        void write(ItemStack s,int n){s.func_196082_o().func_74768_a("FE",Math.max(0,Math.min(limit,n)));}
        @Override public boolean showDurabilityBar(ItemStack s){return read(s)<limit;}
        @Override public double getDurabilityForDisplay(ItemStack s){return 1.-read(s)/(double)limit;}
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> tip,ITooltipFlag f){
            tip.add(new StringTextComponent(read(s)+" / "+limit+" FE · "+read(s)/fee+" 次"));
            tip.add(new StringTextComponent(this instanceof Scoop?"潜行右键完整采集蜂巢，消耗 20 次电量":"范围 5×5×5，潜行只处理单块树叶"));
            tip.add(new StringTextComponent("工作台加入红石粉充电，或连接 FE 充电设备"));
        }
        @Override public void func_150895_a(ItemGroup group,NonNullList<ItemStack> list){
            if(!func_194125_a(group))return;
            ItemStack s=new ItemStack(this);write(s,limit);list.add(s);
        }
        @Override public ICapabilityProvider initCapabilities(ItemStack s,CompoundNBT n){
            return new ICapabilityProvider(){
                final LazyOptional<IEnergyStorage> charge=LazyOptional.of(()->new IEnergyStorage(){
                    public int getEnergyStored(){return read(s);}
                    public int getMaxEnergyStored(){return limit;}
                    public int receiveEnergy(int n,boolean sim){int got=Math.max(0,Math.min(n,limit-read(s)));if(!sim&&got>0)write(s,read(s)+got);return got;}
                    public int extractEnergy(int n,boolean sim){return 0;}
                    public boolean canExtract(){return false;}
                    public boolean canReceive(){return true;}
                });
                public <T> LazyOptional<T> getCapability(Capability<T> c,Direction face){return c==CapabilityEnergy.ENERGY?charge.cast():LazyOptional.empty();}
            };
        }
        abstract boolean matches(BlockState state);
        @Override public boolean onBlockStartBreak(ItemStack stack,BlockPos loc,PlayerEntity p){
            return !p.func_184812_l_()&&read(stack)<fee&&matches(p.field_70170_p.func_180495_p(loc));
        }
        @Override public float func_150893_a(ItemStack s,BlockState state){return read(s)<fee?.1F:matches(state)?8F:1F;}
        @Override public boolean func_179218_a(ItemStack s,World w,BlockState state,BlockPos pos,LivingEntity user){
            if(!matches(state)||read(s)<fee)return false;
            if(!w.field_72995_K&&(!(user instanceof PlayerEntity)||!((PlayerEntity)user).func_184812_l_()))write(s,read(s)-fee);
            return true;
        }
    }
    static final class Grafter extends Powered implements IToolGrafter{
        static final ThreadLocal<Boolean> cutting=ThreadLocal.withInitial(()->false);
        Grafter(){super(ItemGrafter.GRAFTER,200,5000);}
        @Override boolean matches(BlockState state){return state.func_235714_a_(BlockTags.field_206952_E)||state.func_177230_c().isToolEffective(state,ItemGrafter.GRAFTER);}
        @Override public boolean func_150897_b(BlockState state){return matches(state);}
        @Override public float getSaplingModifier(ItemStack s,World w,PlayerEntity p,BlockPos pos){return 100F;}
        @Override public boolean func_179218_a(ItemStack s,World w,BlockState state,BlockPos pos,LivingEntity user){
            if(!super.func_179218_a(s,w,state,pos,user))return false;
            if(!(user instanceof ServerPlayerEntity)||user.func_225608_bj_()||cutting.get())return true;
            ServerPlayerEntity p=(ServerPlayerEntity)user;
            cutting.set(true);
            try{
                for(BlockPos target:BlockPos.func_218278_a(pos.func_177982_a(-2,-2,-2),pos.func_177982_a(2,2,2))){
                    if(read(s)<fee||p.func_184614_ca()!=s)break;
                    if(pos.equals(target)||!w.func_175667_e(target)||!w.func_175660_a(p,target)||!matches(w.func_180495_p(target)))continue;
                    p.field_71134_c.func_180237_b(target.func_185334_h());
                }
            }finally{cutting.remove();}
            return true;
        }
    }
    static final class Scoop extends Powered implements IToolScoop{
        Scoop(){super(ItemScoop.SCOOP,500,100);}
        @Override boolean matches(BlockState state){return state.func_177230_c().isToolEffective(state,ItemScoop.SCOOP)||state.getHarvestTool()==ItemScoop.SCOOP;}
        @Override public ActionResultType func_195939_a(ItemUseContext context){
            PlayerEntity p=context.func_195999_j();ItemStack s=context.func_195996_i();World w=context.func_195991_k();BlockPos at=context.func_195995_a();
            if(p==null||!p.func_225608_bj_()||!matches(w.func_180495_p(at)))return ActionResultType.PASS;
            if(read(s)<20*fee)return ActionResultType.FAIL;
            if(w.field_72995_K)return ActionResultType.SUCCESS;
            if(!(p instanceof ServerPlayerEntity)||!w.func_175660_a(p,at))return ActionResultType.FAIL;
            ServerPlayerEntity user=(ServerPlayerEntity)p;
            BlockState before=w.func_180495_p(at);ItemStack drop=new ItemStack(before.func_177230_c());
            if(drop.func_190926_b()||w.func_175625_s(at)!=null||ForgeHooks.onBlockBreakEvent(w,user.field_71134_c.func_73081_b(),user,at)<0||w.func_180495_p(at)!=before||!w.func_217377_a(at,false))return ActionResultType.FAIL;
            if(!p.func_184812_l_())write(s,read(s)-20*fee);
            if(!p.field_71071_by.func_70441_a(drop))p.func_199701_a_(drop);
            return ActionResultType.SUCCESS;
        }
    }
    static final class Kit extends Item{
        Kit(){super(new Properties().func_200916_a(ItemGroup.field_78040_i));}
        @Override public ActionResultType func_195939_a(ItemUseContext c){
            PlayerEntity p=c.func_195999_j();World w=c.func_195991_k();BlockPos at=c.func_195995_a();
            ITreeRoot root=TreeManager.treeRootDefinition.maybe().orElse(null);
            if(root==null||p==null||p.func_225608_bj_()||!w.func_175660_a(p,at))return ActionResultType.PASS;
            TileEntity te=w.func_175625_s(at);IIndividual i=te instanceof ICheckPollinatable?((ICheckPollinatable)te).getPollen():null;
            if(i==null)i=root.translateMember(w.func_180495_p(at)).orElse(null);
            if(!(i instanceof ITree))return ActionResultType.PASS;
            if(!w.field_72995_K){
                ItemStack pollen=root.createStack((ITree)i,EnumGermlingType.POLLEN);
                if(pollen.func_190926_b())return ActionResultType.FAIL;
                if(!p.func_184812_l_())c.func_195996_i().func_190918_g(1);
                if(!p.field_71071_by.func_70441_a(pollen))p.func_199701_a_(pollen);
            }
            return ActionResultType.SUCCESS;
        }
    }
}
