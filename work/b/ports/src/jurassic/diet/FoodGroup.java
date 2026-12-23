package jurassic.diet;

import java.util.*;
import com.google.gson.*;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TranslationTextComponent;

/** 支持旧式物品名、Pam 的常用矿辞名称及 1.16 的标签。排除项优先。 */
final class FoodGroup {
    final String id,name,color;
    final boolean hidden,blacklist;
    final Rule include,exclude;
    final Formula formula;
    private static final List<String> COLORS=Arrays.asList("black","dark_blue","dark_green","dark_aqua","dark_red",
        "dark_purple","gold","gray","dark_gray","blue","green","aqua","red","light_purple","yellow","white");
    private static String string(JsonObject o,String key,String value){return o.has(key)?o.get(key).getAsString():value;}
    private static boolean flag(JsonObject o,String key){return o.has(key)&&o.get(key).getAsBoolean();}
    FoodGroup(String identifier,JsonObject config,Formula fallback){
        id=identifier;
        name=string(config,"name","spiceoflife.foodgroup."+id);
        String style=string(config,"color","gray").toLowerCase(Locale.ROOT);
        int index=COLORS.indexOf(style);
        color=index>=0?"§"+Integer.toHexString(index):style.equals("bold")?"§l":style.equals("italic")?"§o":
            style.equals("obfuscated")?"§k":style.equals("strikethrough")?"§m":style.equals("underline")?"§n":"§7";
        blacklist=flag(config,"blacklist");hidden=blacklist||flag(config,"hidden");
        include=new Rule(config.getAsJsonObject("food"));
        exclude=new Rule(config.getAsJsonObject("exclude"));
        formula=config.has("formula")?new Formula(config.get("formula").getAsString()):fallback;
    }
    boolean matches(Item item){return include.contains(item)&&!exclude.contains(item);}
    String display(){return color+new TranslationTextComponent(name).getString()+"§r";}
    static String modern(String s){
        String[] x=s.toLowerCase(Locale.ROOT).split(":");
        if(x.length==1)return "minecraft:"+x[0];
        int meta=0;
        if(x.length>2&&!"*".equals(x[2]))try{meta=Integer.parseInt(x[2]);}catch(NumberFormatException ignored){}
        if("minecraft".equals(x[0])){
            if("golden_apple".equals(x[1])&&meta==1)return "minecraft:enchanted_golden_apple";
            if("fish".equals(x[1]))return "minecraft:"+new String[]{"cod","salmon","tropical_fish","pufferfish"}[Math.max(0,Math.min(3,meta))];
            if("cooked_fish".equals(x[1]))return meta==1?"minecraft:cooked_salmon":"minecraft:cooked_cod";
            if("melon".equals(x[1]))return "minecraft:melon_slice";
            if("speckled_melon".equals(x[1]))return "minecraft:glistering_melon_slice";
        }
        return x[0]+":"+x[1];
    }
    private static final class Rule {
        final Set<String> items=new HashSet<>();
        final Set<ResourceLocation> tags=new HashSet<>();
        Rule(JsonObject config){
            if(config==null)return;
            for(String type:new String[]{"items","oredict","tags"}){
                if(!config.has(type))continue;
                for(JsonElement el:config.getAsJsonArray(type)){
                    String s=el.getAsString().trim();
                    if(s.startsWith("#"))tag(s.substring(1));
                    else if(type.equals("items"))item(s);
                    else if(type.equals("oredict"))ore(s);
                    else tag(s);
                }
            }
        }
        private void item(String s){
            String id=modern(s);
            items.add(id);
            if(id.startsWith("harvestcraft:")){
                for(String mod:new String[]{"pamhc2crops","pamhc2trees","pamhc2foodcore","pamhc2foodextended"})items.add(mod+id.substring(12));
            }
            String shortName=s.toLowerCase(Locale.ROOT);
            if(shortName.equals("minecraft:golden_apple")||shortName.equals("minecraft:golden_apple:*")||shortName.equals("minecraft:golden_apple:32767"))items.add("minecraft:enchanted_golden_apple");
            if(shortName.matches("minecraft:fish(:(\\*|32767))?"))Collections.addAll(items,"minecraft:salmon","minecraft:tropical_fish","minecraft:pufferfish");
            if(shortName.matches("minecraft:cooked_fish(:(\\*|32767))?"))items.add("minecraft:cooked_salmon");
        }
        private void tag(String s){
            ResourceLocation t=ResourceLocation.func_208304_a(s.toLowerCase(Locale.ROOT));
            if(t!=null)tags.add(t);
        }
        private void ore(String s){
            String key=s.toLowerCase(Locale.ROOT);
            if(key.indexOf(':')>=0){tag(key);return;}
            if(key.startsWith("listall")){
                String group=key.substring(7);
                switch(group){
                    case "berry":group="berries";break;
                    case "veggie":case "veg":group="vegetables";break;
                    case "meatraw":group="rawmeats";break;
                    case "meatcooked":group="cookedmeats";break;
                    case "fishraw":group="rawfish";break;
                    case "fishcooked":group="cookedfish";break;
                    case "fruit":case "nut":case "grain":case "vegetable":case "seed":case "juice":case "smoothie":case "meat":case "egg":group+="s";break;
                }
                tag("forge:"+group);
            }else if(key.startsWith("crop"))tag("forge:crops/"+key.substring(4));
            else if(key.startsWith("food")){
                tag("forge:"+key.substring(4));
                item("harvestcraft:"+key.substring(4)+"item");
            }
            tag("forge:"+key);
        }
        boolean contains(Item item){
            if(item==null||item.getRegistryName()==null)return false;
            if(items.contains(item.getRegistryName().toString()))return true;
            return !tags.isEmpty()&&!Collections.disjoint(item.getTags(),tags);
        }
    }
}
