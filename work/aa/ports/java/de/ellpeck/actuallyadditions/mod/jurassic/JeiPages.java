package de.ellpeck.actuallyadditions.mod.jurassic;

import com.mojang.blaze3d.matrix.MatrixStack;
import de.ellpeck.actuallyadditions.api.ActuallyAdditionsAPI;
import de.ellpeck.actuallyadditions.api.recipe.CoffeeIngredient;
import de.ellpeck.actuallyadditions.mod.crafting.*;
import de.ellpeck.actuallyadditions.mod.inventory.gui.*;
import de.ellpeck.actuallyadditions.mod.jei.*;
import mezz.jei.api.constants.*;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.*;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.potion.EffectInstance;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.*;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;

/** 只由 JEI 的客户端插件调用。重进世界时重新读取当前配方和标签。 */
@OnlyIn(Dist.CLIENT)
public final class JeiPages {
    private JeiPages(){}
    private static final ResourceLocation CRUSH=key("crushing"),COFFEE=key("coffee"),BOOK=key("booklet"),PRESS=key("pressing");
    private static final int INK=0x353230;
    public static IJeiRuntime runtime;
    private static ResourceLocation key(String id){return new ResourceLocation("actuallyadditions",id);}
    private static ItemStack item(String id){
        return new ItemStack(ForgeRegistries.ITEMS.getValue(key(id)));
    }

    public static void categories(IRecipeCategoryRegistration registry){
        IGuiHelper gui=registry.getJeiHelpers().getGuiHelper();
        registry.addRecipeCategories(new Crusher(gui),new Coffee(gui),new Contents(gui),new Press(gui),
            new Machine<>(gui,new LaserRecipeCategory(gui),LaserRecipe.class,"atomic_reconstructor"),
            new Machine<>(gui,new EmpowererRecipeCategory(gui),EmpowererRecipe.class,"empowerer"),
            new Machine<>(gui,new FermentingCategory(gui),FermentingRecipe.class,"fermenting_barrel"));
    }
    public static void machines(IRecipeCatalystRegistration registry){
        registry.addRecipeCatalyst(item("crusher"),CRUSH);
        registry.addRecipeCatalyst(item("crusher_double"),CRUSH);
        registry.addRecipeCatalyst(item("powered_furnace"),VanillaRecipeCategoryUid.FURNACE);
        registry.addRecipeCatalyst(item("canola_press"),PRESS);
        registry.addRecipeCatalyst(item("coffee_machine"),COFFEE);
        registry.addRecipeCatalyst(item("booklet"),BOOK);
    }
    public static void screens(IGuiHandlerRegistration handlers){
        handlers.addRecipeClickArea(GuiCoffeeMachine.class,53,42,22,16,COFFEE);
        handlers.addRecipeClickArea(GuiCoffeeMachine.class,99,44,25,12,COFFEE);
        for(int x:new int[]{51,101})handlers.addRecipeClickArea(GuiFurnaceDouble.class,x,40,24,22,VanillaRecipeCategoryUid.FURNACE);
        handlers.addRecipeClickArea(GuiCanolaPress.class,83,32,12,29,PRESS);
        handlers.addRecipeClickArea(GuiFermentingBarrel.class,82,34,12,29,FermentingCategory.ID);
        handlers.addGuiContainerHandler(CrusherScreen.class,new IGuiContainerHandler<CrusherScreen>(){
            @Override public Collection<IGuiClickableArea> getGuiClickableAreas(CrusherScreen screen,double x,double y){
                if(screen.getMenu().isDouble)return Arrays.asList(IGuiClickableArea.createBasic(51,40,24,22,CRUSH),
                    IGuiClickableArea.createBasic(101,40,24,22,CRUSH));
                return Collections.singletonList(IGuiClickableArea.createBasic(80,40,24,22,CRUSH));
            }
        });
    }
    public static void recipes(IRecipeRegistration registry,World world){
        registry.addRecipes(world.getRecipeManager().getAllRecipesFor(ActuallyRecipes.Types.CRUSHING),CRUSH);
        registry.addRecipes(world.getRecipeManager().getAllRecipesFor(ActuallyRecipes.Types.PRESSING),PRESS);
        registry.addRecipes(new ArrayList<>(ActuallyAdditionsAPI.COFFEE_MACHINE_INGREDIENTS),COFFEE);
        // r59 为每种合格原料分别登记无序配方。这里仅增加 JEI 显示，实际判定仍由同一个 Mash 处理。
        IRecipe<?> mash=world.getRecipeManager().byKey(key("mashed_food")).orElse(null);
        if(mash instanceof Workshop.Mash){
            List<ICraftingRecipe> pages=new ArrayList<>();
            for(Item item:Workshop.Mash.ingredients()){
                ResourceLocation id=item.getRegistryName();
                pages.add(new ShapelessRecipe(key("mashed_food/"+id.getNamespace()+"/"+id.getPath()),"actuallyadditions:mashed_food",
                    mash.getResultItem().copy(),Workshop.Mash.slots(Ingredient.of(item))));
            }
            registry.addRecipes(pages,VanillaRecipeCategoryUid.CRAFTING);
        }
        List<Chapter> chapters=new ArrayList<>();
        for(int i=0;i<Archive.ENTRIES.size();i++)chapters.add(new Chapter(i));
        registry.addRecipes(chapters,BOOK);
    }
    /** 查询 JEI 已接收的配方和机器数，供客户端诊断。 */
    public static int[] status(String path){
        if(runtime==null)return new int[]{-1,-1};
        IRecipeManager manager=runtime.getRecipeManager();
        IRecipeCategory<?> cat=manager.getRecipeCategory(key(path),true);
        if(cat==null)return new int[]{0,0};
        return new int[]{manager.getRecipes(cat,null,true).size(),manager.getRecipeCatalysts(cat,true).size()};
    }
    public static int[] lookup(ItemStack stack){
        if(runtime==null||stack.isEmpty())return new int[]{-1,-1};
        IRecipeManager m=runtime.getRecipeManager();
        IRecipeCategory<?> book=m.getRecipeCategory(BOOK,true);
        if(book==null)return new int[]{0,0};
        return new int[]{m.getRecipes(book,m.createFocus(IFocus.Mode.INPUT,stack),true).size(),
            m.getRecipes(book,m.createFocus(IFocus.Mode.OUTPUT,stack),true).size()};
    }
    public static int mashPages(ItemStack ingredient){
        if(runtime==null)return -1;
        IRecipeManager manager=runtime.getRecipeManager();
        IRecipeCategory<?> category=manager.getRecipeCategory(VanillaRecipeCategoryUid.CRAFTING,true);
        if(category==null)return -1;
        int count=0;
        for(Object object:manager.getRecipes(category,manager.createFocus(IFocus.Mode.INPUT,ingredient),true)){
            if(!(object instanceof IRecipe))continue;
            IRecipe<?> recipe=(IRecipe<?>)object;
            if(recipe.getResultItem().getItem()==Workshop.MASH.get()&&recipe.getIngredients().size()==5)count++;
        }
        return count;
    }
    private abstract static class Page<T> implements IRecipeCategory<T>{
        final ResourceLocation id;
        final Class<T> type;
        final String title,subject;
        final IDrawable bg,icon,frame;
        Page(IGuiHelper gui,ResourceLocation id,Class<T> type,String title,String subject,int height){
            this(gui,id,type,title,subject,152,height);
        }
        Page(IGuiHelper gui,ResourceLocation id,Class<T> type,String title,String subject,int width,int height){
            this.id=id;this.type=type;this.title=title;this.subject=subject;
            bg=gui.createBlankDrawable(width,height);icon=gui.createDrawableIngredient(item(subject));frame=gui.getSlotDrawable();
        }
        @Override public ResourceLocation getUid(){return id;}
        @Override public Class<? extends T> getRecipeClass(){return type;}
        @Override public String getTitle(){return title;}
        @Override public IDrawable getBackground(){return bg;}
        @Override public IDrawable getIcon(){return icon;}
        FontRenderer font(){return Minecraft.getInstance().font;}
        void line(MatrixStack m,String text,int x,int y,int width){font().draw(m,font().plainSubstrByWidth(text,width),x,y,INK);}
        boolean inside(double x,double y){return x>=1&&x<bg.getWidth()-1&&y>=bg.getHeight()-15&&y<bg.getHeight()-1;}
        void more(MatrixStack m,double x,double y,String text){
            int south=bg.getHeight()-1;
            AbstractGui.fill(m,1,south-14,bg.getWidth()-1,south,inside(x,y)?0xff3d6d79:0xff375367);
            font().draw(m,text,(bg.getWidth()-font().width(text))/2F,south-11,0xfff7e5);
        }
        void slot(IRecipeLayout layout,int i,boolean input,int x,int y,ItemStack... stacks){
            layout.getItemStacks().init(i,input,x,y);
            layout.getItemStacks().set(i,Arrays.asList(stacks));
        }
        @Override public boolean handleClick(T entry,double x,double y,int button){
            if(button!=0||!inside(x,y))return false;
            Handbook.openFromRecipe(item(subject).getItem(),-1);return true;
        }
    }
    private static final class Machine<T> extends Page<T>{
        final IRecipeCategory<T> source;
        Machine(IGuiHelper gui,IRecipeCategory<T> source,Class<T> type,String subject){
            super(gui,source.getUid(),type,source.getTitle(),subject,source.getBackground().getWidth(),source.getBackground().getHeight()+29);
            this.source=source;
        }
        @Override public String getTitle(){return source.getTitle();}
        @Override public void setIngredients(T r,IIngredients data){source.setIngredients(r,data);}
        @Override public void setRecipe(IRecipeLayout l,T r,IIngredients data){source.setRecipe(l,r,data);}
        @Override public void draw(T r,MatrixStack m,double x,double y){
            source.getBackground().draw(m,0,0);
            source.draw(r,m,x,y);
            String note;
            if(r instanceof LaserRecipe)note="转换 "+((LaserRecipe)r).getEnergy()+" CF";
            else if(r instanceof EmpowererRecipe){
                EmpowererRecipe recipe=(EmpowererRecipe)r;
                note="每台 "+recipe.getEnergyPerStand()+" CF · "+recipe.getTime()+" 刻";
            }else note="发酵 "+((FermentingRecipe)r).getTime()+" 刻";
            line(m,note,2,bg.getHeight()-27,bg.getWidth()-4);
            more(m,x,y,"查看机器说明");
        }
    }
    private static final class Crusher extends Page<CrushingRecipe> {
        Crusher(IGuiHelper gui){super(gui,CRUSH,CrushingRecipe.class,"粉碎","crusher",70);}
        @Override public void setIngredients(CrushingRecipe r,IIngredients data){
            data.setInputIngredients(Collections.singletonList(r.getInput()));
            if(r.getOutputTwo().isEmpty())data.setOutput(VanillaTypes.ITEM,r.getOutputOne());
            else data.setOutputs(VanillaTypes.ITEM,Arrays.asList(r.getOutputOne(),r.getOutputTwo()));
        }
        @Override public void setRecipe(IRecipeLayout layout,CrushingRecipe r,IIngredients data){
            slot(layout,0,true,8,3,r.getInput().getItems());slot(layout,1,false,72,3,r.getOutputOne());
            if(!r.getOutputTwo().isEmpty())slot(layout,2,false,120,3,r.getOutputTwo());
        }
        @Override public void draw(CrushingRecipe r,MatrixStack m,double x,double y){
            frame.draw(m,8,3);frame.draw(m,72,3);line(m,"→",44,8,15);
            if(!r.getOutputTwo().isEmpty()){
                frame.draw(m,120,3);line(m,"+",101,8,10);
                line(m,Math.round(r.getSecondChance()*100)+"%",118,24,33);
            }
            line(m,Math.round(r.getFirstChance()*100)+"%",70,24,35);
            line(m,"单仓 100 刻 · 双仓 150 刻",4,39,146);
            more(m,x,y,"查看粉碎机说明");
        }
    }
    private static final class Press extends Page<PressingRecipe>{
        Press(IGuiHelper gui){super(gui,PRESS,PressingRecipe.class,"菜籽油压榨","canola_press",62);}
        @Override public void setIngredients(PressingRecipe r,IIngredients data){
            data.setInputIngredients(Collections.singletonList(r.getInput()));
            data.setOutput(VanillaTypes.FLUID,r.getOutput());
        }
        @Override public void setRecipe(IRecipeLayout l,PressingRecipe r,IIngredients data){
            slot(l,0,true,12,4,r.getInput().getItems());
            FluidStack fluid=r.getOutput();
            l.getFluidStacks().init(0,false,74,5,16,16,fluid.getAmount(),false,null);
            l.getFluidStacks().set(0,fluid);
        }
        @Override public void draw(PressingRecipe r,MatrixStack m,double x,double y){
            frame.draw(m,12,4);frame.draw(m,73,4);line(m,"→",48,9,20);
            line(m,r.getOutput().getAmount()+" mB",99,9,48);
            line(m,"每批 30 刻 · 消耗 1050 CF",3,30,146);
            more(m,x,y,"查看压榨机说明");
        }
    }
    private static final class Coffee extends Page<CoffeeIngredient>{
        Coffee(IGuiHelper gui){super(gui,COFFEE,CoffeeIngredient.class,"咖啡机","coffee_machine",93);}
        private ItemStack cup(CoffeeIngredient r){
            ItemStack out=item("coffee_cup");
            r.effect(out);
            return out;
        }
        @Override public void setIngredients(CoffeeIngredient r,IIngredients data){
            ItemStack beans=item("coffee_beans");beans.setCount(8);
            data.setInputLists(VanillaTypes.ITEM,Arrays.asList(Collections.singletonList(beans),
                Collections.singletonList(item("empty_cup")),Arrays.asList(r.getInput().getItems())));
            data.setOutput(VanillaTypes.ITEM,cup(r));
            data.setInput(VanillaTypes.FLUID,new FluidStack(net.minecraft.fluid.Fluids.WATER,500));
        }
        @Override public void setRecipe(IRecipeLayout l,CoffeeIngredient r,IIngredients data){
            l.getItemStacks().init(0,true,3,3);
            l.getItemStacks().init(1,true,26,3);
            l.getItemStacks().init(2,true,49,3);
            l.getItemStacks().init(3,false,129,3);
            l.getItemStacks().set(data);
            l.getFluidStacks().init(0,true,73,4,16,16,500,false,null);
            l.getFluidStacks().set(data);
        }
        @Override public void draw(CoffeeIngredient r,MatrixStack m,double x,double y){
            for(int i:new int[]{3,26,49,72,129})frame.draw(m,i,3);
            line(m,"→",105,8,18);
            line(m,"水 500 mB · 每杯用咖啡粉 15",3,26,146);
            line(m,"粉仓为空时先放 8 粒咖啡豆",3,38,146);
            EffectInstance[] effects=r.getEffects();
            if(effects!=null&&effects.length>0){
                EffectInstance e=effects[0];
                line(m,e.getEffect().getDisplayName().getString()+" "+e.getDuration()+" 秒 · 最高 "+r.getMaxAmplifier()+" 级",3,51,146);
                line(m,"配料可选 · 每杯可饮用 4 次",3,63,146);
            }else{
                List<net.minecraft.util.IReorderingProcessor> lines=font().split(new StringTextComponent(r.getExtraText()),146);
                for(int i=0;i<Math.min(lines.size(),2);i++)font().draw(m,lines.get(i),3,51+i*12,INK);
            }
            more(m,x,y,"查看咖啡机说明");
        }
    }
    public static final class Chapter{
        final int index;
        final Archive.Entry entry;
        final List<ItemStack> related=new ArrayList<>();
        Chapter(int i){
            index=i;entry=Archive.ENTRIES.get(i);
            related.add(icon());
            for(String path:entry.related){
                Item matched=ForgeRegistries.ITEMS.getValue(key(path));
                if(matched!=null&&matched!=Items.AIR)related.add(new ItemStack(matched));
            }
        }
        ItemStack icon(){return new ItemStack(entry.icon());}
    }
    private static final class Contents extends Page<Chapter>{
        Contents(IGuiHelper gui){super(gui,BOOK,Chapter.class,"实用拓展手册","booklet",88);}
        @Override public void setIngredients(Chapter c,IIngredients data){
            data.setInputLists(VanillaTypes.ITEM,Collections.singletonList(c.related));
            data.setOutputLists(VanillaTypes.ITEM,Collections.singletonList(c.related));
        }
        @Override public void setRecipe(IRecipeLayout l,Chapter c,IIngredients data){
            IFocus<ItemStack> focus=l.getFocus(VanillaTypes.ITEM);
            ItemStack shown=focus!=null&&c.entry.contains(focus.getValue().getItem())?focus.getValue():c.icon();
            slot(l,0,true,4,3,shown);
        }
        @Override public void draw(Chapter c,MatrixStack m,double x,double y){
            frame.draw(m,4,3);
            line(m,c.entry.title,27,8,121);
            List<net.minecraft.util.IReorderingProcessor> lines=font().split(new StringTextComponent(c.entry.text),146);
            for(int i=0;i<Math.min(lines.size(),4);i++)font().draw(m,lines.get(i),3,26+i*11,INK);
            more(m,x,y,"翻到手册原文");
        }
        @Override public boolean handleClick(Chapter c,double x,double y,int button){
            if(button!=0||!inside(x,y))return false;
            Handbook.openFromRecipe(null,c.index);return true;
        }
    }
}
