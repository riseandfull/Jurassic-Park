package local.heritage;

import com.electronwill.nightconfig.core.CommentedConfig;
import net.minecraftforge.fml.loading.FMLPaths;
import java.nio.file.Paths;

/** 独立 JVM 只加载配置与无状态配方条件，不创建客户端、服务器或世界。 */
public class ImmersiveSettingsCheck {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args) throws Exception {
        FMLPaths.loadAbsolutePaths(Paths.get(".").toAbsolutePath());
        CommentedConfig memory=CommentedConfig.inMemory();
        ImmersiveCraftSettings.SPEC.correct(memory);
        ImmersiveCraftSettings.SPEC.setConfig(memory);
        boolean custom=args[0].equals("custom"),broken=args[0].equals("broken");
        check(ImmersiveCraftSettings.PLACE.get()==!custom,"右击放置");
        check(ImmersiveCraftSettings.WORLDGEN.get()==!custom,"世界生成");
        ImmersiveCraftSettings.RockRecipe recipe=new ImmersiveCraftSettings.RockRecipe();
        check(recipe.test()==!custom,"石子配方条件");
        check(ImmersiveCraftSettings.DAMAGE.get()==(custom?7.25:broken?1e6:2),"投石伤害");
        check(ImmersiveCraftSettings.STICK_CHANCE.get()==(custom?0:broken?1:.1),"树叶掉率");
        check(ImmersiveCraftSettings.rangeSquared()==(custom?100:broken?1:256),"最大渲染距离");
        memory.set("general.rockRecipe",custom);
        memory.set("general.maxRenderDistance",123d);
        ImmersiveCraftSettings.SPEC.setConfig(memory);
        check(recipe.test()==custom&&ImmersiveCraftSettings.rangeSquared()==15129,"配置重载");
        System.out.println("IMM_SETTINGS "+args[0]+" OK");
    }
}
