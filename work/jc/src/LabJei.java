package local.jurassic;

import com.mojang.blaze3d.matrix.MatrixStack;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;
import mezz.jei.api.*;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IGuiItemStackGroup;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.IJeiRuntime;
import static local.jurassic.Jurassic.*;

// 配方直接从设备可接受的物品、耗材和实际掉落表建立。仅客户端的 JEI 插件引用其 API。
@JeiPlugin
public final class LabJei implements IModPlugin {
    public static volatile IJeiRuntime runtime;
    public static ResourceLocation panel(int step){return new ResourceLocation(ID,"lab/"+MACHINES[step]);}
    @Override public ResourceLocation getPluginUid(){return new ResourceLocation(ID,"lab_recipes");}
    @Override public void registerCategories(IRecipeCategoryRegistration reg){
        for(int k=0;k<MACHINES.length;k++)reg.addRecipeCategories(new Page(k,reg.getJeiHelpers().getGuiHelper()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration reg){
        for(int k=0;k<MACHINES.length;k++)reg.addRecipeCatalyst(new ItemStack(item(MACHINES[k])),panel(k));
    }
    @Override public void registerRecipes(IRecipeRegistration reg){
        for(int k=0;k<MACHINES.length;k++)reg.addRecipes(rows(k),panel(k));
    }
    @Override public void onRuntimeAvailable(IJeiRuntime rt){
        runtime=rt;
        LabView.browse=k->rt.getRecipesGui().showCategories(Collections.singletonList(panel(k)));
    }
    static List<ItemStack> one(Item it){return Collections.singletonList(new ItemStack(it));}
    static void bones(List<ItemStack> out,Kind species){
        for(String part:Specimens.BONES[species.ordinal()])out.add(new ItemStack(item(species.id+"_"+part)));
    }
    // 同一个槽中的物品轮播显示，只有不同槽才表示可以同时获得。
    static List<ItemStack> products(int k,String n,Item canonical){
        List<ItemStack> out=new ArrayList<>();
        if(k==8&&n.equals("encased_fossil")){
            for(Kind d:Kind.values())out.add(new ItemStack(item(d.id+"_skull"),2));
        }else if(k==8&&n.equals("plant_fossil_block")){
            out.add(new ItemStack(item("plant_fossil")));out.add(new ItemStack(item("twig_fossil")));
        }else if(k==8&&n.startsWith("encased_fossil_")){
            int group=n.charAt(n.length()-1)-'0';
            for(Kind d:Kind.values())if(Specimens.ORIGINAL[d.ordinal()]/16==group)bones(out,d);
            if(out.isEmpty())for(Kind d:Kind.values())bones(out,d);
        }else if(k==8&&n.startsWith("encased_")&&!n.contains("nest_fossil")){
            for(Kind d:Kind.values())if(n.equals("encased_"+d.id))bones(out,d);
        }else if(k==0&&n.startsWith("fossilized_egg_")||k==1&&n.equals("amber")){
            for(Kind d:Kind.values())out.add(new ItemStack(item(d.id+(k==0?"_tissue":"_genome"))));
        }else if(k==0&&n.equals("plant_fossil")||k==1&&n.equals("amber_aphid")){
            for(String plant:Specimens.PLANTS)out.add(new ItemStack(item(plant+Specimens.PARTS[k])));
        }else if(k==0&&n.equals("twig_fossil")){
            for(String plant:new String[]{"ginkgo","calamites"})out.add(new ItemStack(item(plant+"_sapling"+Specimens.PARTS[0])));
        }else out.add(new ItemStack(canonical));
        if(k==0&&!n.endsWith("_fresh")&&Behaviour.YIELD.get()||k==8&&n.contains("nest_fossil")){
            out.add(new ItemStack(Items.field_196106_bc));out.add(new ItemStack(Items.field_151145_ak));
        }
        if(out.isEmpty())throw new IllegalStateException(n);
        return out;
    }
    public static final class Row {
        public final List<List<ItemStack>> inputs=new ArrayList<>(),outputs=new ArrayList<>();
        public final int step;
        final String raw;
        Row(int k,Item input,Item product){
            step=k;raw=Specimens.id(input);
            inputs.add(one(input));
            for(Item it:Specimens.cost(k,input))inputs.add(one(it));
            if(k==8)inputs.add(one(Items.field_151131_as));
            outputs.add(products(k,raw,product));
            if(k==3)outputs.add(one(input));
            if(k==8)outputs.add(one(Items.field_151133_ar));
        }
        String note(){
            switch(step){
                case 0:
                    if(raw.endsWith("_fresh")||!Behaviour.YIELD.get())return "必定获得软组织";
                    return "组织概率 1/"+(raw.startsWith("fossilized_egg_")?3:raw.equals("twig_fossil")||raw.equals("plant_fossil")?4:6)+"，其余为骨粉或燧石";
                case 1:return raw.endsWith("_meat")?"生肉沿用个体遗传信息":raw.endsWith("_tissue")?"软组织可改用测序仪":"随机物种与 DNA 品质";
                case 2:return "需空白光盘，可三路同时测序";
                case 3:return "需 100% DNA，返还原光盘";
                case 4:return Specimens.DNA.containsKey(raw)?"植物需含细胞的培养皿":"恐龙需普通培养皿和空针筒";
                case 5:return "用鸡蛋为胚胎提供蛋壳";
                case 6:return "温度高于 50 孵出雄性";
                case 7:return "同种光盘品质相加，最高 100%";
                case 8:
                    if(raw.contains("nest_fossil"))return "半数洗出 1 至 7 枚蛋化石";
                    if(raw.equals("plant_fossil_block"))return "植物化石 70%，树枝化石 30%";
                    return "每桶洗 8 次，注水后返还空桶";
                default:return "";
            }
        }
    }
    static List<Row> rows(int k){
        List<Row> rows=new ArrayList<>();
        Random r=new Random(42);
        for(String key:new TreeSet<>(items.keySet())){
            Item input=item(key),output=Specimens.process(input,k,r);
            if(output!=null)rows.add(new Row(k,input,output));
        }
        return rows;
    }
    static final class Page implements IRecipeCategory<Row> {
        final int k;
        final IDrawable bg,icon,slot;
        Page(int k,IGuiHelper gui){
            this.k=k;bg=gui.createBlankDrawable(156,69);
            icon=gui.createDrawableIngredient(new ItemStack(item(MACHINES[k])));
            slot=gui.getSlotDrawable();
        }
        @Override public Class<? extends Row> getRecipeClass(){return Row.class;}
        @Override public ResourceLocation getUid(){return panel(k);}
        @Override public String getTitle(){return getTitleAsTextComponent().getString();}
        @Override public ITextComponent getTitleAsTextComponent(){return new TranslationTextComponent("block."+ID+"."+MACHINES[k]);}
        @Override public IDrawable getBackground(){return bg;}
        @Override public IDrawable getIcon(){return icon;}
        @Override public void setIngredients(Row row,IIngredients ing){
            ing.setInputLists(VanillaTypes.ITEM,row.inputs);ing.setOutputLists(VanillaTypes.ITEM,row.outputs);
        }
        @Override public void setRecipe(IRecipeLayout layout,Row row,IIngredients ing){
            IGuiItemStackGroup slots=layout.getItemStacks();
            int n=row.inputs.size(),m=row.outputs.size();
            for(int i=0;i<n+m;i++){
                boolean in=i<n;
                int x=in?7+22*i:105+22*(i-n);
                slots.init(i,in,x,20);slots.setBackground(i,slot);
            }
            slots.set(ing);
            slots.addTooltipCallback((i,isInput,stack,lines)->{
                if(isInput&&i==0&&k==3)lines.add(new StringTextComponent("需要品质达到 100% 的光盘"));
                if(isInput&&i==1&&k==8)lines.add(new StringTextComponent("每桶供水 8 次，仅注水时消耗"));
                if(!isInput&&i==n&&row.outputs.get(0).size()>1)lines.add(new StringTextComponent("随机获得其中一种"));
                if(!isInput&&i==n+1)lines.add(new StringTextComponent(k==3?"合成后原盘可继续使用":"注水后返还空桶"));
            });
        }
        @Override public void draw(Row row,MatrixStack mat,double mx,double my){
            FontRenderer f=Minecraft.func_71410_x().field_71466_p;
            AbstractGui.func_238467_a_(mat,1,1,155,45,0xffd6dddb);
            AbstractGui.func_238467_a_(mat,1,1,155,15,0xff314947);
            f.func_238421_b_(mat,"原料与耗材",6,4,0xffedfff9);
            f.func_238421_b_(mat,"产物",110,4,0xffedfff9);
            int seconds=Lab.TICKS[k]/20;
            String time=seconds>=60?seconds/60+"分"+(seconds%60==0?"":seconds%60+"秒"):seconds+"秒";
            f.func_238421_b_(mat,time,84-f.func_78256_a(time)/2f,20,0xff344741);
            AbstractGui.func_238467_a_(mat,73,34,94,36,0xff407166);
            for(int i=0;i<4;i++)AbstractGui.func_238467_a_(mat,91+i,31+i,92+i,39-i,0xff407166);
            f.func_238421_b_(mat,row.note(),4,49,0xff283a35);
            String extra=row.outputs.get(0).size()>1?"轮播表示可能的产物":k==6?"每台有五个独立通道":"";
            f.func_238421_b_(mat,extra,4,59,0xff52645e);
        }
    }
}
