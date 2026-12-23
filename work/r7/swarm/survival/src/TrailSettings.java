package local.survival;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLPaths;

/** 口渴与季节交给安装的原作者模组。这里只接管兼容层补回的两项，使用 Forge 的按世界服务器同步。 */
final class TrailSettings {
    static final ForgeConfigSpec.BooleanValue TEMPERATURE, HEALTH;
    static final ForgeConfigSpec SPEC;
    static {
        List<String> old=Collections.emptyList();
        Path path=FMLPaths.CONFIGDIR.get().resolve("toughasnails").resolve("gameplay.cfg");
        if(Files.isRegularFile(path))try{old=Files.readAllLines(path,StandardCharsets.UTF_8);}
        catch(IOException error){
            org.apache.logging.log4j.LogManager.getLogger("jurassic_survival").warn("旧版 gameplay.cfg 读取失败，使用原包默认值",error);
        }
        ForgeConfigSpec.Builder builder=new ForgeConfigSpec.Builder();
        builder.push("survival");
        TEMPERATURE=builder.comment("启用体温、过冷、过热和冷热提示。口渴由 Tough As Nails 的 serverconfig 管理。")
            .define("enable_body_temperature",legacy(old,"Enable Body Temperature"));
        HEALTH=builder.comment("按难度降低初始生命。关闭后恢复正常上限并保留已经使用的生命水晶进度。")
            .define("enable_lowered_starting_health",legacy(old,"Enable Lowered Starting Health"));
        builder.pop();
        SPEC=builder.build();
    }
    static boolean legacy(List<String> lines,String key){
        boolean general=false;
        for(String raw:lines){
            String s=raw.trim();
            if(s.startsWith("#"))continue;
            if(s.endsWith("{"))general=s.substring(0,s.length()-1).trim().equalsIgnoreCase("\"survival settings\"");
            else if(s.equals("}"))general=false;
            else if(general){
                String[] pair=s.split("=",2);
                if(pair.length==2&&pair[0].trim().equals("B:\""+key+"\""))return !"false".equalsIgnoreCase(pair[1].trim());
            }
        }
        return true;
    }
    static void register(){ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER,SPEC);}
}
