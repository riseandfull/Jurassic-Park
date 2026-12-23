package jurassic.forest;

import com.google.gson.JsonObject;
import forestry.Forestry;
import forestry.core.config.Config;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Locale;
import java.util.regex.*;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** 读取 Forestry 原有难度配置的产量，成品仍是官方容器和普通有序配方。 */
final class VesselRecipe extends ShapedRecipe.Serializer {
    private static final DeferredRegister<IRecipeSerializer<?>> SERIALIZERS=
        DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,Forest.ID);
    static void register(IEventBus bus){
        SERIALIZERS.register("vessel",VesselRecipe::new);
        KilnRecipe.register(SERIALIZERS);
        ButterflyMating.register(SERIALIZERS);
        SERIALIZERS.register(bus);
    }
    static int output(String key,int fallback){
        String mode=String.valueOf(Config.gameMode).toUpperCase(Locale.ROOT);
        if(!mode.matches("EASY|NORMAL|HARD|OP"))mode="EASY";
        Path file=Forestry.instance.getConfigFolder().toPath().resolve("gamemodes").resolve(mode+".cfg");
        // 同一文件的 bogearth 节另有 I:can，不能误读为锡罐的产量。
        Pattern value=Pattern.compile("I:"+Pattern.quote(key)+"\\s*=\\s*([0-9]+)");
        try(BufferedReader in=Files.newBufferedReader(file,StandardCharsets.UTF_8)){
            boolean output=false;
            for(String raw;(raw=in.readLine())!=null;){
                String s=raw.trim();
                if(s.startsWith("#")||s.isEmpty())continue;
                if(!output){if(s.matches("output\\s*\\{"))output=true;continue;}
                if(s.indexOf('{')>=0||s.indexOf('}')>=0)break;
                Matcher m=value.matcher(s);
                if(m.matches())return Integer.parseInt(m.group(1));
            }
        }catch(IOException|NumberFormatException ignored){}
        return fallback;
    }
    @Override public ShapedRecipe func_199425_a_(ResourceLocation id,JsonObject json){
        ShapedRecipe r=super.func_199425_a_(id,json);
        ItemStack made=r.func_77571_b();
        int count=output(made.func_77973_b().getRegistryName().func_110623_a(),made.func_190916_E());
        if(count<=0)return null;
        made.func_190920_e(Math.min(count,made.func_77976_d()));
        return r;
    }
}
