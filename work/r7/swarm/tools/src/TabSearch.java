package jurassic.utilities;

import java.lang.reflect.Field;
import java.util.*;
import it.unimi.dsi.fastutil.chars.Char2ObjectMap;
import mezz.jei.Internal;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.config.JEIClientConfig;
import mezz.jei.ingredients.IIngredientListElementInfo;
import mezz.jei.ingredients.IngredientFilter;
import mezz.jei.search.*;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;

/** JEI 7.8.1.1018 仍保留搜索配置和创意栏名称读取，前缀解析器少了对应表项。 */
@JeiPlugin
public final class TabSearch implements IModPlugin {
    @Override public ResourceLocation getPluginUid(){return new ResourceLocation("jurassicutilities","creative_search");}
    private static Object field(Object owner,String name)throws ReflectiveOperationException{
        Field f=owner.getClass().getDeclaredField(name);
        f.setAccessible(true);
        return f.get(owner);
    }
    static Collection<String> names(IIngredientListElementInfo<?> info,IJeiRuntime runtime){
        try{return info.getCreativeTabsStrings(runtime.getIngredientManager());}
        catch(RuntimeException|LinkageError ignored){return Collections.emptyList();}
    }
    @Override @SuppressWarnings("unchecked")
    public void onRuntimeAvailable(IJeiRuntime runtime){
        try{
            IngredientFilter filter=Internal.getIngredientFilter();
            ElementPrefixParser parser=(ElementPrefixParser)field(filter,"elementPrefixParser");
            Char2ObjectMap<PrefixInfo<IIngredientListElementInfo<?>>> prefixes=
                (Char2ObjectMap<PrefixInfo<IIngredientListElementInfo<?>>>)field(parser,"map");
            if(prefixes.containsKey('%'))return;
            PrefixInfo<IIngredientListElementInfo<?>> prefix=new PrefixInfo<>('%',
                JEIClientConfig.filterConfig::getCreativeTabSearchMode,info->names(info,runtime),LimitedStringStorage::new);
            IElementSearch search=(IElementSearch)field(filter,"elementSearch");
            if(search instanceof ElementSearch){
                Map<PrefixInfo<IIngredientListElementInfo<?>>,PrefixedSearchable<IIngredientListElementInfo<?>>> active=
                    (Map<PrefixInfo<IIngredientListElementInfo<?>>,PrefixedSearchable<IIngredientListElementInfo<?>>>)field(search,"prefixedSearchables");
                CombinedSearchables<IIngredientListElementInfo<?>> combined=
                    (CombinedSearchables<IIngredientListElementInfo<?>>)field(search,"combinedSearchables");
                // 只增建创意栏索引，后续运行时添加的原料也自动加入。
                PrefixedSearchable<IIngredientListElementInfo<?>> tab=new PrefixedSearchable<>(prefix.createStorage(),prefix);
                for(IIngredientListElementInfo<?> info:search.getAllIngredients())
                    for(String name:tab.getStrings(info))if(name!=null&&!name.isEmpty())tab.getSearchStorage().put(name,info);
                active.put(prefix,tab);
                combined.addSearchable(tab);
            }else if(!(search instanceof ElementSearchLowMem))return;
            prefixes.put('%',prefix);
            filter.invalidateCache();
        }catch(ReflectiveOperationException|RuntimeException|LinkageError problem){
            LogManager.getLogger("jurassicutilities").warn("创意栏搜索接入失败，保留 JEI 已有搜索",problem);
        }
    }
}
