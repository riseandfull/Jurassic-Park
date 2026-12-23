package jurassic.field;

import net.minecraft.block.*;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.ToolType;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;
import static jurassic.field.Veins.*;

/** 把旧包的五类名单映射到新注册名。红石矿明暗状态已合并为同一个方块。 */
final class VeinRules {
    static final String[] TOOLS={"pickaxe","axe","shovel","hoe","shears"};
    static final String[] LIMITS={"blocklimit","radius","per_tick","hungermodifier","expmodifier"};
    static final int[] DEFAULTS={101,20,10,0,0};
    static final int[] MAX={Integer.MAX_VALUE,1000,1000,Integer.MAX_VALUE,Integer.MAX_VALUE};
    static final String[] SWITCHES={"allTools","allBlocks","autodetect.tools","autodetect.blocks.pickaxe","autodetect.blocks.axe","autodetect.blocks.shears"};
    static boolean toggle(String key){return Boolean.parseBoolean(cfg.getProperty(key,""+key.startsWith("autodetect.")));}
    static int number(int index){
        int def=DEFAULTS[index],n;
        try{n=Integer.parseInt(cfg.getProperty(LIMITS[index],Integer.toString(def)));}
        catch(NumberFormatException e){return def;}
        if(index<2&&n==-1)return n;
        return Math.min(MAX[index],Math.max(index<3?1:0,n));
    }
    static boolean tool(String category,ItemStack stack){
        if(stack.func_190926_b())return false;
        Item item=stack.func_77973_b();
        String id=item.getRegistryName().toString();
        String chosen=cfg.getProperty("toollist."+category+"."+id);
        if(chosen!=null)return "add".equals(chosen);
        if(!toggle("autodetect.tools")&&!id.startsWith("minecraft:"))return false;
        Set<ToolType> types=stack.getToolTypes();
        switch(category){
            case "pickaxe":return item instanceof PickaxeItem||types.contains(ToolType.PICKAXE);
            case "axe":return item instanceof AxeItem||types.contains(ToolType.AXE);
            case "shovel":return item instanceof ShovelItem||types.contains(ToolType.SHOVEL);
            case "hoe":return item instanceof HoeItem||types.contains(ToolType.HOE);
            case "shears":return item instanceof ShearsItem;
            default:return false;
        }
    }
    static boolean listed(String category,Block b){
        ResourceLocation key=b.getRegistryName();
        if(key==null||b==Blocks.field_150350_a)return false;
        String id=key.toString(),ns=key.func_110624_b(),name=key.func_110623_a();
        String chosen=cfg.getProperty("blocklist."+category+"."+id);
        if(chosen!=null)return "add".equals(chosen);
        boolean detect=toggle("autodetect.blocks."+category);
        boolean known=ns.equals("minecraft")||ns.equals("forestry")||ns.equals("jurassicraft")||ns.equals("totemic");
        switch(category){
            case "pickaxe":
                return (detect&&Tags.Blocks.ORES.func_230235_a_(b))||b==Blocks.field_150348_b||b==Blocks.field_150343_Z||
                    b==Blocks.field_150426_aN||b==Blocks.field_150341_Y||b==Blocks.field_150463_bK||b==Blocks.field_196723_eg||
                    b==Blocks.field_150386_bk||ns.equals("minecraft")&&name.endsWith("_ore")||
                    ns.equals("forestry")&&name.endsWith("_ore")||id.equals("actuallyadditions:black_quartz_ore");
            case "axe":
                if(BlockTags.field_219756_j.func_230235_a_(b))return true;
                if(ns.equals("pamhc2trees")&&(name.equals("pamcinnamon")||name.equals("pammaple")||name.equals("pampaperbark")))return true;
                if(ns.equals("jurassicraft")&&name.endsWith("_log_petrified"))return true;
                if(known&&name.endsWith("_log"))return true;
                if(detect&&BlockTags.field_200031_h.func_230235_a_(b))return true;
                return leaves(b,name,known,detect);
            case "shears":
                return leaves(b,name,known,detect)||BlockTags.field_199897_a.func_230235_a_(b)||b==Blocks.field_196555_aI||
                    b==Blocks.field_196804_gh||b==Blocks.field_150349_c||b==Blocks.field_196554_aH||b==Blocks.field_196805_gi||
                    b==Blocks.field_150395_bd||b==Blocks.field_196553_aF;
            case "hoe":return b instanceof CropsBlock||b==Blocks.field_150440_ba||b==Blocks.field_150423_aK||b==Blocks.field_196625_cS;
            case "shovel":return b==Blocks.field_150435_aG||b==Blocks.field_150351_n;
            default:return false;
        }
    }
    private static boolean leaves(Block b,String name,boolean known,boolean detect){
        return known&&(name.endsWith("_leaves")||name.equals("leaves"))||detect&&BlockTags.field_206952_E.func_230235_a_(b);
    }
    static boolean allowed(ItemStack stack,Block b){
        if(b==Blocks.field_150350_a)return false;
        boolean anyTool=toggle("allTools"),anyBlock=toggle("allBlocks");
        for(String category:TOOLS)if((anyTool||tool(category,stack))&&(anyBlock||listed(category,b)))return true;
        return false;
    }
    static boolean same(Block first,Block now){
        if(first==now)return true;
        if(now==Blocks.field_150350_a)return false;
        String a=first.getRegistryName().toString(),b=now.getRegistryName().toString();
        for(String pair:cfg.getProperty("equalBlocks","").split(",")){
            String[] q=pair.trim().split("=");
            if(q.length==2&&((q[0].equals(a)&&q[1].equals(b))||(q[0].equals(b)&&q[1].equals(a))))return true;
        }
        return false;
    }
    static int experience(ServerPlayerEntity p){
        // 按 1.16.5 每级的实际经验阈值计算，避免旧版近似公式把额外消耗算错。
        double level=p.field_71068_ca;
        double base=level<=16?level*level+6*level:level<=31?2.5*level*level-40.5*level+360:4.5*level*level-162.5*level+2220;
        return (int)Math.min(Integer.MAX_VALUE,base+Math.round(p.field_71106_cc*p.func_71050_bK()));
    }
    static List<String> members(String category,boolean blocks){
        ArrayList<String> result=new ArrayList<>();
        if(blocks){
            for(Block b:ForgeRegistries.BLOCKS.getValues())if(listed(category,b))result.add(b.getRegistryName().toString());
        }else{
            for(Item it:ForgeRegistries.ITEMS.getValues())if(tool(category,new ItemStack(it)))result.add(it.getRegistryName().toString());
        }
        Collections.sort(result);
        return result;
    }
}
