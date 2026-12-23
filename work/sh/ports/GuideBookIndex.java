package jurassic.ports;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;
import mezz.jei.api.constants.*;
import mezz.jei.api.ingredients.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;

/** 以当前世界的配方为准。酿造链从 JEI 的运行时分类读取，包含模组添加的药水。 */
final class GuideBookIndex{
    static final Map<String,String> INFO=new LinkedHashMap<>();
    static{
        INFO.put("dispenser","收到红石脉冲时，发射器随机选取一格。箭会射出，水桶能倒水或收水。");
        INFO.put("note_block","右键调整音高，敲击或送入红石信号可演奏。下方方块决定音色，上方需要留空。");
        INFO.put("powered_rail","充能后为矿车加速。断电时可让矿车减速停车。");
        INFO.put("detector_rail","矿车经过时输出红石信号。配合比较器还能读取运输矿车的装载程度。");
        INFO.put("activator_rail","通电后激活经过的特殊矿车，例如点燃 TNT 矿车，或让普通矿车上的乘客下车。");
        INFO.put("piston","通电伸出，可推动前方最多十二个可移动方块。断电时活塞头缩回。");
        INFO.put("sticky_piston","与活塞相似，收回时还能拉回粘住的方块。");
        INFO.put("tnt","用打火石、燃烧的箭或红石信号点燃。爆炸会破坏周围方块。");
        INFO.put("mossy_cobblestone","长有苔藓的圆石，可见于地牢和丛林神庙，也可以合成墙、台阶和楼梯。");
        INFO.put("stone_pressure_plate","玩家与生物踩上去时发出红石信号，掉落物不会触发它。");
        INFO.put("oak_pressure_plate","玩家、生物或掉落物都能触发木质压力板。");
        INFO.put("stone_button","按下后输出短暂的红石脉冲。木质按钮持续的时间更久。");
        INFO.put("oak_button","除右键外，还能用箭射中来触发。箭留在按钮上时信号会保持。");
        INFO.put("vine","可以攀爬的藤蔓。使用剪刀采集，可制作苔石。");
        INFO.put("lingering_potion","落地后生成一团定时消散的药水云。与箭一起合成药箭。");
        INFO.put("spectral_arrow","命中后令目标短暂发光，隔着方块也能看到轮廓。");
        INFO.put("glass_bottle","向水源使用可装水。也能收集龙息，或从满蜜的蜂巢取蜜。");
        INFO.put("dragon_breath","用玻璃瓶在末影龙留下的紫色云中收集。可将喷溅药水酿成滞留药水。");
    }
    static final class Listing{
        final ItemStack item;final String title,name,group;
        Listing(ItemStack s,Map<String,String> names){
            item=s;title=s.func_200301_q().getString();String id=String.valueOf(s.func_77973_b().getRegistryName());
            name=(title+" "+id).toLowerCase(Locale.ROOT);String namespace=id.split(":",2)[0];
            group=names.computeIfAbsent(namespace,k->(k+" "+ModList.get().getModContainerById(k).map(m->m.getModInfo().getDisplayName()).orElse("")).toLowerCase(Locale.ROOT));
        }
    }
    static final class Page{
        final int kind;final ItemStack output;final String note;final ResourceLocation key;
        final List<List<ItemStack>> inputs;
        Page(int type,ItemStack result,String detail,ResourceLocation id,List<List<ItemStack>> items){
            kind=type;output=result;note=detail;key=id;inputs=items;
        }
        ItemStack icon(int n,int cycle){
            if(n<0||n>=inputs.size())return ItemStack.field_190927_a;
            List<ItemStack> list=inputs.get(n);return list.isEmpty()?ItemStack.field_190927_a:list.get(cycle%list.size());
        }
        boolean has(ItemStack target,boolean uses){
            if(!uses)return matches(output,target);
            for(List<ItemStack> options:inputs)for(ItemStack s:options)if(matches(s,target))return true;
            return false;
        }
    }
    final List<Listing> all=new ArrayList<>();
    final List<Page> pages=new ArrayList<>();
    final Set<String> seen=new HashSet<>();
    final Map<String,String> names=new HashMap<>();
    static boolean matches(ItemStack s,ItemStack query){
        return !s.func_190926_b()&&s.func_77973_b()==query.func_77973_b()&&(!query.func_77942_o()||ItemStack.func_77970_a(s,query));
    }
    void index(ItemStack stack){
        if(stack==null||stack.func_190926_b())return;
        String signature=stack.func_77973_b().getRegistryName()+"#"+stack.func_77978_p();
        if(!seen.add(signature))return;
        all.add(new Listing(stack.func_77946_l(),names));
    }
    GuideBookIndex(IJeiRuntime jei){
        if(jei!=null)for(ItemStack stack:jei.getIngredientManager().getAllIngredients(VanillaTypes.ITEM))index(stack);
        else for(Item item:ForgeRegistries.ITEMS)index(new ItemStack(item));
        for(IRecipe<?> r:Minecraft.func_71410_x().field_71441_e.func_199532_z().func_199510_b()){
            if(!(r instanceof ICraftingRecipe||r instanceof AbstractCookingRecipe)||r.func_192399_d())continue;
            ItemStack result=r.func_77571_b();if(result.func_190926_b())continue;index(result);
            List<List<ItemStack>> in=new ArrayList<>();
            if(r instanceof ICraftingRecipe){
                if(!r.func_194133_a(3,3))continue;
                for(Ingredient x:GuideBookTransfer.pattern((ICraftingRecipe)r))in.add(Arrays.asList(x.func_193365_a()));
                pages.add(new Page(0,result,"",r.func_199560_c(),in));
            }else{
                for(Ingredient x:r.func_192400_c())in.add(Arrays.asList(x.func_193365_a()));
                String kind=r.func_222127_g()==IRecipeType.field_222151_c?"高炉":r.func_222127_g()==IRecipeType.field_222152_d?"烟熏炉":r.func_222127_g()==IRecipeType.field_222153_e?"营火":"熔炉";
                pages.add(new Page(1,result,kind+" · "+(((AbstractCookingRecipe)r).func_222137_e()/20F)+" 秒",r.func_199560_c(),in));
            }
        }
        if(jei!=null)brew(jei);
        INFO.forEach((key,text)->{
            Item item=ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft",key));
            if(item!=null)pages.add(new Page(3,new ItemStack(item),text,null,Collections.emptyList()));
        });
        all.sort(Comparator.comparing(x->x.name));
        pages.sort(Comparator.comparing(x->String.valueOf(x.key)));
    }
    List<ItemStack> find(String pattern){
        String q=pattern.toLowerCase(Locale.ROOT).trim(),group="";
        if(q.startsWith("@")){int space=q.indexOf(' ');group=q.substring(1,space<0?q.length():space);q=space<0?"":q.substring(space+1).trim();}
        List<ItemStack> out=new ArrayList<>();for(Listing it:all)if(it.group.contains(group)&&it.name.contains(q))out.add(it.item);return out;
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    void brew(IJeiRuntime jei){
        IRecipeCategory category=jei.getRecipeManager().getRecipeCategory(VanillaRecipeCategoryUid.BREWING);
        if(category==null)return;
        for(Object recipe:jei.getRecipeManager().getRecipes(category)){
            Collector rows=new Collector();category.setIngredients(recipe,rows);
            if(rows.out.isEmpty()||rows.out.get(0).isEmpty())continue;
            ItemStack result=rows.out.get(0).get(0);index(result);
            for(List<ItemStack> row:rows.in)for(ItemStack entry:row)index(entry);
            // JEI 7 的前三个输入是并排的三个药瓶，最后一个输入才是上方原料。
            if(rows.in.size()>=2)pages.add(new Page(2,result,"酿造台 · 烈焰粉供能",null,
                Arrays.asList(rows.in.get(rows.in.size()-1),rows.in.get(0))));
        }
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    static final class Collector implements IIngredients{
        List<List<ItemStack>> in=Collections.emptyList(),out=Collections.emptyList();
        static <T> List<List<T>> rows(List<T> list){List<List<T>> r=new ArrayList<>();for(T value:list)r.add(Collections.singletonList(value));return r;}
        public void setInputIngredients(List<Ingredient> list){in=new ArrayList<>();for(Ingredient x:list)in.add(Arrays.asList(x.func_193365_a()));}
        public <T> void setInput(IIngredientType<T> type,T item){setInputs(type,Collections.singletonList(item));}
        public <T> void setInputs(IIngredientType<T> type,List<T> items){setInputLists(type,rows(items));}
        public <T> void setInputLists(IIngredientType<T> type,List<List<T>> list){if(type==VanillaTypes.ITEM)in=(List)list;}
        public <T> void setOutput(IIngredientType<T> type,T item){setOutputs(type,Collections.singletonList(item));}
        public <T> void setOutputs(IIngredientType<T> type,List<T> items){setOutputLists(type,rows(items));}
        public <T> void setOutputLists(IIngredientType<T> type,List<List<T>> list){if(type==VanillaTypes.ITEM)out=(List)list;}
        public <T> List<List<T>> getInputs(IIngredientType<T> type){return type==VanillaTypes.ITEM?(List)in:Collections.emptyList();}
        public <T> List<List<T>> getOutputs(IIngredientType<T> type){return type==VanillaTypes.ITEM?(List)out:Collections.emptyList();}
    }
}

