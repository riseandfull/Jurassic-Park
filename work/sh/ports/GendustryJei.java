package jurassic.ports;
import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import forestry.api.apiculture.genetics.*;
import forestry.api.arboriculture.genetics.*;
import forestry.api.lepidopterology.genetics.*;
import genetics.api.alleles.*;
import genetics.api.individual.*;
import genetics.api.mutation.*;
import genetics.api.root.*;
import genetics.api.root.components.ComponentKeys;
import genetics.api.organism.IOrganismType;
import mezz.jei.api.*;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.*;
import mezz.jei.api.gui.drawable.*;
import mezz.jei.api.gui.ingredient.*;
import mezz.jei.api.helpers.*;
import mezz.jei.api.ingredients.*;
import mezz.jei.api.recipe.category.*;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import static jurassic.ports.Gendustry.*;
import static jurassic.ports.GendustryGenes.*;
import static jurassic.ports.GendustryMedia.*;

@JeiPlugin
@SuppressWarnings({"unchecked","rawtypes"})
public final class GendustryJei implements IModPlugin{
    static final String[] MACHINES={"mutagen_producer","extractor","liquifier","sampler","transposer","imprinter","replicator","mutatron","mutatron_adv"};
    static final Map<String,ItemStack> examples=new LinkedHashMap<>();
    static final Map<String,Integer> counts=new LinkedHashMap<>();
    static ResourceLocation key(String s){return new ResourceLocation("gendustry",s);}
    @Override public ResourceLocation getPluginUid(){return key("machines");}
    @Override public void registerItemSubtypes(ISubtypeRegistration r){r.useNbtForSubtypes(SAMPLE.get(),TEMPLATE.get());}
    @Override public void registerCategories(IRecipeCategoryRegistration r){
        for(String id:MACHINES)r.addRecipeCategories(new Category(id,r.getJeiHelpers().getGuiHelper()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r){
        for(String id:MACHINES)r.addRecipeCatalyst(new ItemStack(STATIONS.get(id).get()),key(id));
    }
    @Override public void registerRecipes(IRecipeRegistration r){
        examples.clear();counts.clear();Map<String,List<Entry>> groups=new LinkedHashMap<>();for(String id:MACHINES)groups.put(id,new ArrayList<>());
        for(String id:new String[]{"mutagen_producer","extractor","liquifier"}){
            Liquid fluid=id.equals("mutagen_producer")?MUTAGEN:id.equals("extractor")?DNA:PROTEIN;
            for(Item item:ForgeRegistries.ITEMS){
                ItemStack s=new ItemStack(item);
                int n=yieldFor(id,s);if(n==0)continue;
                Entry e=new Entry("产出 "+n+" mB",id.equals("extractor")?"器皿消耗率 10%":"可用空桶收集",s);
                if(id.equals("extractor"))e.in.add(new ItemStack(LAB.get()));
                e.outFluid.add(new FluidStack(fluid.still.get(),n));groups.get(id).add(e);
            }
        }
        for(String k:new String[]{"bee","tree","butterfly"}){
            IIndividualRoot root=GendustryGenes.root(k);if(root==null)continue;
            IOrganismType type=k.equals("bee")?EnumBeeType.DRONE:k.equals("tree")?EnumGermlingType.SAPLING:EnumFlutterType.BUTTERFLY;
            for(Object value:root.getIndividualTemplates()){
                IIndividual member=(IIndividual)value;ItemStack original=root.createStack(member,type);
                ItemStack card=new ItemStack(TEMPLATE.get());
                List<ItemStack> possible=new ArrayList<>();
                for(IChromosomeType t:root.getKaryotype())if(!t.isEmpty()){
                    IAllele a=member.getGenome().getActiveAllele(t);
                    ItemStack sample=new ItemStack(SAMPLE.get());
                    write(sample,root,t,a);write(card,root,t,a);possible.add(sample);
                    String name=k+"/"+field(t)+"/"+a.getRegistryName();
                    if(examples.putIfAbsent(name,sample)==null){
                        groups.get("transposer").add(new Entry("复写到空白样本","原件保留，器皿消耗率 20%",sample,new ItemStack(BLANK.get()),new ItemStack(LAB.get())).result(sample));
                        groups.get("extractor").add(new Entry("回收 50 mB","90% 返还空白样本",sample,new ItemStack(LAB.get())).liquid(DNA,50).result(new ItemStack(BLANK.get())));
                    }
                }
                if(possible.isEmpty())continue;
                Entry sample=new Entry("随机抽取一项性状","消耗一个个体、样本和器皿",original,new ItemStack(BLANK.get()),new ItemStack(LAB.get()));
                sample.out.addAll(possible);groups.get("sampler").add(sample);
                groups.get("transposer").add(new Entry("完整或部分模板均可","左边保留，写入右侧模板",card,new ItemStack(TEMPLATE.get()),new ItemStack(LAB.get())).result(card));
                groups.get("imprinter").add(new Entry("刻印任意已记录性状","模板保留，人工母蜂有损失风险",root.createStack(root.getDefaultMember(),type),card,new ItemStack(LAB.get())).result(original));
                IIndividual copy=member.copy();copy.analyze();
                Entry rep=new Entry("完整模板 · "+possible.size()+" 项","返还模板，蜜蜂产出为人工蜂王",card).result(product(copy,false));
                rep.inFluid.add(new FluidStack(DNA.still.get(),1000));rep.inFluid.add(new FluidStack(PROTEIN.still.get(),5000));
                groups.get("replicator").add(rep);
            }
            if(k.equals("butterfly")||!root.hasComponent(ComponentKeys.MUTATIONS))continue;
            boolean bee=k.equals("bee");
            IMutationContainer all=(IMutationContainer)root.getComponent(ComponentKeys.MUTATIONS);
            for(Object row:all.getMutations(false)){
                IMutation mutation=(IMutation)row;
                if(mutation.getBaseChance()<=0||mutation.isSecret())continue;
                ItemStack a=root.createStack(mutation.getFirstParent(),bee?EnumBeeType.PRINCESS:EnumGermlingType.SAPLING);
                ItemStack b=root.createStack(mutation.getSecondParent(),bee?EnumBeeType.DRONE:EnumGermlingType.POLLEN);
                ItemStack result=mutate(a,mutation);
                for(String id:new String[]{"mutatron","mutatron_adv"}){
                    Entry route=new Entry(id.equals("mutatron")?"多结果时随机选择":"在面板中选择结果","人工母蜂有损失风险",a,b,new ItemStack(LAB.get())).result(result);
                    route.inFluid.add(new FluidStack(MUTAGEN.still.get(),1000));groups.get(id).add(route);
                }
            }
        }
        groups.forEach((machine,entries)->{counts.put(machine,entries.size());r.addRecipes(entries,key(machine));});
        r.addIngredientInfo(new ItemStack(TEMPLATE.get()),VanillaTypes.ITEM,new StringTextComponent("在工作台中放一个模板与同一类别的样本。相同性状会被替换。用熔炉可清空模板。"));
    }
    @Override public void onRuntimeAvailable(IJeiRuntime runtime){
        if(!examples.isEmpty())runtime.getIngredientManager().addIngredientsAtRuntime(VanillaTypes.ITEM,new ArrayList<>(examples.values()));
    }
    static final class Entry{
        final String label,note;
        final List<ItemStack> in=new ArrayList<>(),out=new ArrayList<>();
        final List<FluidStack> inFluid=new ArrayList<>(),outFluid=new ArrayList<>();
        Entry(String line,String hint,ItemStack... items){label=line;note=hint;Collections.addAll(in,items);}
        Entry result(ItemStack s){out.add(s);return this;}
        Entry liquid(Liquid l,int n){outFluid.add(new FluidStack(l.still.get(),n));return this;}
    }
    static final class Category implements IRecipeCategory<Entry>{
        final String machine;final IDrawable bg,icon,slot;
        Category(String id,IGuiHelper helper){
            machine=id;bg=helper.createBlankDrawable(155,66);icon=helper.createDrawableIngredient(new ItemStack(STATIONS.get(id).get()));slot=helper.getSlotDrawable();
        }
        public ResourceLocation getUid(){return key(machine);}
        public Class<Entry> getRecipeClass(){return Entry.class;}
        public String getTitle(){return new TranslationTextComponent("block.gendustry."+machine).getString();}
        public IDrawable getBackground(){return bg;}
        public IDrawable getIcon(){return icon;}
        public void setIngredients(Entry r,IIngredients i){
            i.setInputs(VanillaTypes.ITEM,r.in);
            if(!r.out.isEmpty())i.setOutputLists(VanillaTypes.ITEM,Collections.singletonList(r.out));
            i.setInputs(VanillaTypes.FLUID,r.inFluid);i.setOutputs(VanillaTypes.FLUID,r.outFluid);
        }
        public void setRecipe(IRecipeLayout layout,Entry r,IIngredients i){
            IGuiItemStackGroup items=layout.getItemStacks();IGuiFluidStackGroup fluids=layout.getFluidStacks();
            for(int n=0;n<r.in.size();n++){items.init(n,true,3+n*19,20);items.setBackground(n,slot);}
            if(!r.out.isEmpty()){items.init(3,false,113,20);items.setBackground(3,slot);}
            int idx=0;
            for(FluidStack input:r.inFluid)fluids.init(idx,true,61+idx++*18,21,14,16,input.getAmount(),false,null);
            for(FluidStack output:r.outFluid)fluids.init(idx++,false,137,21,14,16,output.getAmount(),false,null);
            items.set(i);fluids.set(i);
        }
        public void draw(Entry r,MatrixStack m,double mx,double my){
            FontRenderer f=Minecraft.func_71410_x().field_71466_p;
            f.func_238421_b_(m,r.label,3,5,0x264854);f.func_238421_b_(m,"→",98,25,0x305e6a);
            f.func_238421_b_(m,f.func_238412_a_(r.note,151),3,47,0x454545);
        }
    }
}

