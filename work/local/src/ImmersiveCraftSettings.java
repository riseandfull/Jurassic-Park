package local.heritage;

import java.io.IOException;
import java.io.BufferedReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import com.google.gson.JsonObject;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.crafting.conditions.ICondition;
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLPaths;

/** 通用配置沿用 1.10 的键和取值范围。已有 TOML 优先，旧 cfg 只提供初次建档的默认值。 */
final class ImmersiveCraftSettings {
    static final ForgeConfigSpec.BooleanValue PLACE, ROCK_RECIPE, WORLDGEN;
    static final ForgeConfigSpec.DoubleValue STICK_CHANCE, DISTANCE, DAMAGE;
    static final ForgeConfigSpec SPEC;
    static {
        Map<String,String> old=new HashMap<>();
        Path file=FMLPaths.CONFIGDIR.get().resolve("immcraft.cfg");
        if(Files.isRegularFile(file))try(BufferedReader in=Files.newBufferedReader(file,StandardCharsets.UTF_8)){
            boolean general=false;
            String line;
            while((line=in.readLine())!=null){
                line=line.trim();
                if(line.startsWith("#"))continue;
                if(line.endsWith("{"))general=line.substring(0,line.length()-1).trim().equals("general");
                else if(line.equals("}"))general=false;
                else if(general){
                    String[] pair=line.split("=",2);
                    if(pair.length==2)old.put(pair[0].trim(),pair[1].trim());
                }
            }
        }catch(IOException ex){
            org.apache.logging.log4j.LogManager.getLogger("immcraft").warn("读取旧版 immcraft.cfg 失败，将保留默认值",ex);
            old.clear();
        }
        ForgeConfigSpec.Builder b=new ForgeConfigSpec.Builder();
        b.push("general");
        PLACE=b.comment("允许工具右击方块进行展示。关闭后仍可用放置键，默认 P。")
                .define("allowRightClickPlacement",flag(old,"allowRightClickPlacement"));
        STICK_CHANCE=b.comment("原版树叶非精准采集时额外掉落一根木棍的概率。改动后重新加载数据包。")
                .defineInRange("leavesDropSticksChance",number(old,"leavesDropSticksChance",.1,0,1),0d,1d);
        DISTANCE=b.comment("展示物品的最大渲染距离，单位为方块。")
                .defineInRange("maxRenderDistance",number(old,"maxRenderDistance",16,1,1e9),1d,1e9);
        DAMAGE=b.comment("投掷石子的基础伤害。")
                .defineInRange("rockDamage",number(old,"rockDamage",2,0,1e6),0d,1e6);
        ROCK_RECIPE=b.comment("允许将一块圆石拆成九颗石子。改动后重新加载数据包。")
                .define("rockRecipe",flag(old,"rockRecipe"));
        WORLDGEN=b.comment("在新生成的区块中放置地表石子、洞穴石子和树下落枝。")
                .define("worldgen",flag(old,"worldgen"));
        b.pop();
        SPEC=b.build();
    }
    static boolean flag(Map<String,String> old,String key){
        return !"false".equalsIgnoreCase(old.get("B:"+key));
    }
    static double number(Map<String,String> old,String key,double fallback,double min,double max){
        String raw=old.get("S:"+key);
        if(raw==null)raw=old.get("D:"+key);
        if(raw!=null)try{
            double n=Double.parseDouble(raw);
            if(Double.isFinite(n))return Math.max(min,Math.min(n,max));
        }catch(NumberFormatException ignored){}
        return fallback;
    }
    static void init(){
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON,SPEC);
    }
    static double rangeSquared(){
        double radius=DISTANCE.get();
        return radius*radius;
    }
    static final class RockRecipe implements ICondition,IConditionSerializer<RockRecipe> {
        static final ResourceLocation ID=new ResourceLocation("immcraft","rock_recipe");
        public ResourceLocation getID(){return ID;}
        public boolean test(){return ROCK_RECIPE.get();}
        public void write(JsonObject json,RockRecipe condition){}
        public RockRecipe read(JsonObject json){return this;}
    }
}
