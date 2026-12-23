package local.jurassic;

import java.util.Arrays;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;

import static local.jurassic.Jurassic.*;

// 原包七个分类。化石、遗传、食物、装饰图标每秒切换一个已注册的物种。
final class Catalog extends ItemGroup {
    static final Catalog ITEMS=new Catalog("items","amber");
    static final Catalog BLOCKS=new Catalog("blocks","gypsum_bricks");
    static final Catalog PLANTS=new Catalog("plants","small_royal_fern");
    static final Catalog FOSSILS=new Catalog("fossils","%_skull");
    static final Catalog DNA=new Catalog("dna","%_dna","%_tissue","%_sample");
    static final Catalog FOODS=new Catalog("foods","%_meat");
    static final Catalog DECORATIONS=new Catalog("decorations","action_figure_%");
    static final Catalog[] ALL={ITEMS,BLOCKS,PLANTS,FOSSILS,DNA,FOODS,DECORATIONS};
    private final String[] pattern;
    private int shown=-1;
    private ItemStack icon=ItemStack.field_190927_a;
    private Catalog(String id,String... entries){super("jurassicraft."+id);pattern=entries;}
    static Catalog blockGroup(String key){
        if(key.startsWith("paddock_sign_")||key.startsWith("attraction_sign_"))return DECORATIONS;
        if(key.startsWith("fossil_block_")||key.startsWith("fossilized_trackway")||key.startsWith("nest_fossil")
                ||key.startsWith("encased_")||key.startsWith("deposit_")||key.equals("plant_fossil_block"))return FOSSILS;
        if(key.startsWith("paleo_bale_")||key.startsWith("calamites_")||key.startsWith("ginkgo_")
                ||key.equals("peat")||key.equals("peat_moss")||key.equals("moss")||key.equals("liriodendrites")||key.equals("gracilaria_seaweed")
                ||Arrays.asList(Lab.FLORA).contains(key))return PLANTS;
        return BLOCKS;
    }
    static Catalog supply(String key){
        if(key.endsWith("_keychain")||key.equals("amber_cane"))return DECORATIONS;
        if(key.startsWith("ajuginucula_smithii_")||key.equals("liquid_agar")||key.equals("twig_fossil")||key.equals("plant_fossil"))return PLANTS;
        return ITEMS;
    }
    String nameAt(long seconds){
        if(!pattern[0].contains("%"))return pattern[0];
        Kind[] kinds=Kind.values();
        int frame=(int)Math.floorMod(seconds,(long)kinds.length*pattern.length);
        return pattern[frame/kinds.length].replace("%",kinds[frame%kinds.length].id);
    }
    @Override public ItemStack func_78016_d(){
        return new ItemStack(item(nameAt(System.nanoTime()/1000000000L)));
    }
    @Override public ItemStack func_151244_d(){
        int second=(int)(System.nanoTime()/1000000000L);
        if(icon.func_190926_b()||(pattern[0].contains("%")&&second!=shown)){
            icon=func_78016_d();shown=second;
        }
        return icon;
    }
}
