package jurassic.ports;

import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.regex.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.datafix.fixes.*;
import net.minecraftforge.fml.loading.FMLPaths;

/** 从 1.10.2 的规则树读取类别与先后顺序。数字编号优先采用原整合包的实际注册表。 */
final class InventoryTweaksRules{
    static final java.util.logging.Logger LOG=java.util.logging.Logger.getLogger("inventorytweaks");
    static final Path DIR=FMLPaths.CONFIGDIR.get(),CFG=DIR.resolve("InvTweaks.cfg"),TREE=DIR.resolve("InvTweaksTree.txt"),RULES=DIR.resolve("InvTweaksRules.txt");
    static final String RES="/assets/inventorytweaks/defaults/";
    static final Properties IDS=new Properties();
    static final Pattern NUM=Pattern.compile("^(\\d+)(?:[-:](\\d+))?$");
    static final Pattern AREA=Pattern.compile("^(?:[a-d]|[1-9]|[a-d][1-9](?:-[a-d][1-9])?)[rv]{0,2}$");
    static volatile InventoryTweaksRules current;
    static long stamp;
    static volatile int selection;
    static final class ItemRule{
        final int order,damage;
        final Set<String> keys;final CompoundNBT nbt;
        ItemRule(int rank,int d,Set<String> names,CompoundNBT n){order=rank;damage=d;keys=names;nbt=n;}
        boolean matches(ItemStack s){return (damage<0||damage==s.func_77952_i())&&(nbt==null||NBTUtil.func_181123_a(nbt,s.func_77978_p(),true));}
    }
    static final class Kind{
        int rank=Integer.MAX_VALUE;
        final Set<String> keys=new HashSet<>();
        void add(ItemRule e,ItemStack s){if(e.matches(s)){rank=Math.min(rank,e.order);keys.addAll(e.keys);}}
    }
    final Properties options=new Properties();
    final List<Profile> profiles=new ArrayList<>();
    final Map<String,List<ItemRule>> entries=new HashMap<>(),tags=new HashMap<>();
    int total=0;
    static InputStream resource(String name)throws IOException{
        InputStream in=InventoryTweaksRules.class.getResourceAsStream(RES+name);
        if(in==null)throw new FileNotFoundException(name);return in;
    }
    static void ensure(Path path)throws IOException{
        if(!Files.exists(path))try(InputStream in=resource(path.getFileName().toString())){Files.copy(in,path);}
    }
    static long modified(Path p)throws IOException{return Files.exists(p)?Files.getLastModifiedTime(p).toMillis()*31+Files.size(p):0;}
    static synchronized InventoryTweaksRules load(){
        try{
            Files.createDirectories(DIR);ensure(CFG);ensure(TREE);ensure(RULES);
            long next=(modified(TREE)*31+modified(RULES))*31+modified(CFG);
            if(current!=null&&stamp==next)return current;
            if(IDS.isEmpty())try(InputStream in=resource("names.txt")){IDS.load(in);}
            InventoryTweaksRules fresh=new InventoryTweaksRules();
            try(Reader r=Files.newBufferedReader(CFG,StandardCharsets.UTF_8)){fresh.options.load(r);}
            try(InputStream in=Files.newInputStream(TREE)){fresh.tree(in);}
            fresh.parse(Files.readAllLines(RULES,StandardCharsets.UTF_8));
            current=fresh;stamp=next;
        }catch(Exception err){
            LOG.warning("无法读取背包规则，保留最近一次有效设置。"+err);
            if(current==null){InventoryTweaksRules fallback=new InventoryTweaksRules();fallback.parse(Arrays.asList("D LOCKED"));current=fallback;}
        }
        return current;
    }
    boolean flag(String name,boolean def){return Boolean.parseBoolean(options.getProperty(name,String.valueOf(def)).trim());}
    int threshold(){try{return Math.max(1,Math.min(500,Integer.parseInt(options.getProperty("autoRefillDamageThreshhold","5"))));}catch(Exception bad){return 5;}}
    static synchronized void option(String name,String setting){
        InventoryTweaksRules cfg=load();Properties prop=new Properties();prop.putAll(cfg.options);prop.setProperty(name,setting);
        try{
            Path tmp=Files.createTempFile(DIR,"InvTweaks-",".tmp");
            try(Writer w=Files.newBufferedWriter(tmp,StandardCharsets.UTF_8)){prop.store(w,"背包整理配置");}
            Files.move(tmp,CFG,StandardCopyOption.REPLACE_EXISTING);stamp=0;load();
        }catch(IOException ex){LOG.warning("写入设置失败。"+ex);}
    }
    static String rename(String raw,int damage){
        String key=raw.toLowerCase(Locale.ROOT);
        if(!key.contains(":"))key="minecraft:"+key;
        if(key.startsWith("minecraft:")){
            String newName=ItemStackDataFlattening.func_199175_a(key,Math.max(0,damage));
            if(newName!=null)key=newName;
            if(key.equals("minecraft:totem"))return "minecraft:totem_of_undying";
            if(key.equals("minecraft:silver_dye"))return "minecraft:light_gray_dye";
            if(key.equals("minecraft:melon_block"))return "minecraft:melon";
            if(key.equals("minecraft:cactus_green"))return "minecraft:green_dye";
            if(key.equals("minecraft:rose_red"))return "minecraft:red_dye";
            if(key.equals("minecraft:dandelion_yellow"))return "minecraft:yellow_dye";
            if(key.equals("minecraft:sign"))return "minecraft:oak_sign";
            if(key.equals("minecraft:wooden_door"))return "minecraft:oak_door";
            if(key.equals("minecraft:reeds"))return "minecraft:sugar_cane";
            if(key.equals("minecraft:fish"))return "minecraft:cod";
            if(key.equals("minecraft:speckled_melon"))return "minecraft:glistering_melon_slice";
        }
        return key;
    }
    static String number(String number){
        String id=IDS.getProperty(number);
        if(id==null)try{id=ItemIntIDToString.func_199173_a(Integer.parseInt(number));}catch(Exception ignored){}
        return id==null?"":id;
    }
    static String ore(String key){
        switch(key){
            case "logWood":return "minecraft:logs";case "plankWood":return "minecraft:planks";
            case "stairWood":return "minecraft:wooden_stairs";case "slabWood":return "minecraft:wooden_slabs";
            case "stickWood":return "forge:rods/wooden";case "treeSapling":return "minecraft:saplings";case "treeLeaves":return "minecraft:leaves";
        }
        for(String pre:new String[]{"ingot","ore","dust","dye","nugget","gem","block"})if(key.startsWith(pre)&&key.length()>pre.length()){
            String rest=key.substring(pre.length()).replaceAll("([a-z])([A-Z])","$1_$2").toLowerCase(Locale.ROOT);
            return "forge:"+(pre.equals("block")?"storage_blocks":pre+"s")+"/"+rest;
        }
        return key.toLowerCase(Locale.ROOT);
    }
    void tree(InputStream in)throws Exception{
        DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        f.setExpandEntityReferences(false);f.setXIncludeAware(false);
        Element root=f.newDocumentBuilder().parse(in).getDocumentElement();
        visit(root,Collections.emptySet());
    }
    void visit(Element e,Set<String> parent)throws Exception{
        Set<String> keys=new LinkedHashSet<>(parent);keys.add(e.getTagName().toLowerCase(Locale.ROOT));
        String raw=e.getAttribute("id"),ore=e.getAttribute("oreDictName"),tag=e.getAttribute("tag");
        if(!ore.isEmpty())tag=ore(ore);
        if(!tag.isEmpty())tags.computeIfAbsent(tag,k->new ArrayList<>()).add(new ItemRule(total++,-1,keys,null));
        if(!raw.isEmpty()){
            if(raw.matches("\\d+"))raw=number(raw);
            CompoundNBT nbt=e.hasAttribute("data")?JsonToNBT.func_180713_a(e.getAttribute("data")):null;
            int first=e.hasAttribute("damage")?Integer.parseInt(e.getAttribute("damage")):-1;
            int last=first;
            if(e.hasAttribute("dmin")){first=Integer.parseInt(e.getAttribute("dmin"));last=Math.min(first+1024,Integer.parseInt(e.getAttribute("dmax")));}
            for(int d=first;d<=last;d++){
                String id=rename(raw,d);
                String old=raw.contains(":")?raw:"minecraft:"+raw;
                boolean split=old.startsWith("minecraft:")&&ItemStackDataFlattening.func_199175_a(old,0)!=null;
                ItemRule def=new ItemRule(total++,split?-1:d,keys,nbt);
                entries.computeIfAbsent(id,k->new ArrayList<>()).add(def);
                if(d<0&&split)for(int k=1;k<16;k++){
                    String alt=rename(raw,k);List<ItemRule> group=entries.computeIfAbsent(alt,a->new ArrayList<>());
                    if(!group.contains(def))group.add(def);
                }
            }
        }
        for(Node n=e.getFirstChild();n!=null;n=n.getNextSibling())if(n instanceof Element)visit((Element)n,keys);
    }
    Kind classify(ItemStack s){
        Kind found=new Kind();Item item=s.func_77973_b();String id=String.valueOf(item.getRegistryName());
        Collections.addAll(found.keys,"stuff",id,id.substring(id.indexOf(':')+1));
        for(ItemRule e:entries.getOrDefault(id,Collections.emptyList()))found.add(e,s);
        for(ResourceLocation t:item.getTags()){
            String tag=t.toString();found.keys.add("#"+tag);
            for(ItemRule e:tags.getOrDefault(tag,Collections.emptyList()))found.add(e,s);
        }
        if(item instanceof SwordItem)Collections.addAll(found.keys,"equipment","weapon","sword");
        if(item instanceof BowItem||item instanceof CrossbowItem)Collections.addAll(found.keys,"equipment","weapon","bow");
        if(item instanceof ToolItem||item instanceof ShearsItem)Collections.addAll(found.keys,"equipment","tool");
        if(item instanceof PickaxeItem)found.keys.add("pickaxe");
        if(item instanceof AxeItem)found.keys.add("axe");
        if(item instanceof HoeItem)found.keys.add("hoe");
        if(item instanceof ShovelItem)found.keys.add("shovel");
        if(item instanceof ArmorItem)Collections.addAll(found.keys,"equipment","armor");
        if(item instanceof BlockItem)Collections.addAll(found.keys,"block","blocks");
        if(item.func_219971_r())Collections.addAll(found.keys,"ediblefood","food");
        if(found.rank==Integer.MAX_VALUE)found.rank=total+(found.keys.contains("weapon")?0:found.keys.contains("tool")?1:found.keys.contains("armor")?2:found.keys.contains("block")?3:found.keys.contains("food")?4:5);
        return found;
    }
    boolean matches(ItemStack s,String key){
        return !s.func_190926_b()&&matches(s,classify(s),key.toLowerCase(Locale.ROOT));
    }
    boolean matches(ItemStack s,Kind kind,String key){
        if(kind.keys.contains(key))return true;
        Matcher num=NUM.matcher(key);
        if(num.matches()){
            String raw=number(num.group(1));if(raw.isEmpty())return false;
            int damage=-1;try{if(num.group(2)!=null)damage=Integer.parseInt(num.group(2));}catch(NumberFormatException err){return false;}
            String name=String.valueOf(s.func_77973_b().getRegistryName());
            if(!name.equals(rename(raw,damage))){
                if(damage<0&&raw.startsWith("minecraft:"))for(int i=1;i<16;i++)if(name.equals(rename(raw,i)))return true;
                return false;
            }
            return damage<0||!s.func_77984_f()||s.func_77952_i()==damage;
        }
        if(key.startsWith("#")&&key.indexOf(':')<0)return kind.keys.contains("#minecraft:"+key.substring(1));
        return false;
    }
    static int[] area(String spec){
        String name=spec.toLowerCase(Locale.ROOT);
        if(!AREA.matcher(name).matches())return new int[0];
        boolean reverse=name.contains("r"),vertical=name.contains("v");
        name=name.replace("r","").replace("v","");
        int row=0,col=0,r2=3,c2=8;
        if(name.length()==1){
            char k=name.charAt(0);
            if(k>='a')row=r2=k-'a';
            else{col=c2=k-'1';row=3;r2=0;}
        }else{
            row=r2=name.charAt(0)-'a';col=c2=name.charAt(1)-'1';
            if(name.length()>2){r2=name.charAt(3)-'a';c2=name.charAt(4)-'1';}
        }
        int rows=Math.abs(r2-row)+1,cols=Math.abs(c2-col)+1;
        int[] result=new int[rows*cols];
        for(int i=0;i<result.length;i++){
            int x=col+(vertical?i/rows:i%cols)*Integer.signum(c2-col),y=row+(vertical?i%rows:i/cols)*Integer.signum(r2-row);
            result[reverse?result.length-i-1:i]=y*9+x;
        }
        return result;
    }
    static final class Rule{
        final String keyword;final int[] targets;final int priority;
        Rule(String key,int[] slots){keyword=key;targets=slots;priority=slots.length==1?4:slots.length<=4?3:slots.length<=9?2:1;}
    }
    static final class Profile{
        final String name;
        final int[] locked=new int[36];
        final List<Rule> rules=new ArrayList<>();
        final Set<String> refill=new HashSet<>();
        Profile(String title){name=title;}
        boolean empty(){return rules.isEmpty()&&refill.isEmpty()&&Arrays.stream(locked).sum()==0;}
        void add(String spec,String keyword){
            if(spec.equals("autorefill")||spec.equals("autoreplace")){refill.add(keyword);return;}
            int[] cells=area(spec);if(cells.length==0)return;
            Rule r=new Rule(keyword,cells);
            if(keyword.equals("locked")||keyword.equals("frozen")){
                int level=keyword.equals("frozen")?99:r.priority;
                for(int k:cells)locked[k]=Math.max(locked[k],level);return;
            }
            rules.add(r);
        }
        boolean permits(InventoryTweaksRules cfg,ItemStack s){
            if(refill.isEmpty())return true;
            for(String k:refill)if(cfg.matches(s,k))return true;
            return false;
        }
    }
    void parse(List<String> lines){
        Profile p=new Profile("默认");profiles.clear();
        for(String text:lines){
            String raw=text.replace("\uFEFF","").trim();
            if(raw.isEmpty()||raw.startsWith("#")||raw.startsWith("|")||raw.startsWith("="))continue;
            if(raw.endsWith(":")){
                if(!p.empty())profiles.add(p);p=new Profile(raw.substring(0,raw.length()-1));continue;
            }
            String[] words=raw.toLowerCase(Locale.ROOT).split("\\s+");
            if(words.length>=2)p.add(words[0],words[1]);
        }
        profiles.add(p);
        for(Profile x:profiles)x.rules.sort(Comparator.comparingInt((Rule r)->r.priority).reversed().thenComparingInt(r->r.targets.length));
    }
    Profile profile(int index){return profiles.get(Math.floorMod(index,profiles.size()));}
}

