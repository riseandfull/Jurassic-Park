"""直接在独立 JVM 对成品模组做存读往返测试。没有游戏世界的场景不构造假玩家。"""
from pathlib import Path
import os,subprocess,tempfile
base=Path(__file__).resolve().parent
work=base.parents[2]
jdk=Path(os.environ.get("JAVAC8",r"E:\All_Java\jdk1.8.0_261\bin\javac.exe")).parent
java=(work/"qa/ActuallyChecks.java").read_text("utf8")
checks=java.split('test("AA_LEGACY_DATA",()->{',1)[1].split('\n        });',1)[0].splitlines()
body="\n".join(line for line in checks if 'FieldPlayer ' not in line and 'WrenchDisplay.restore(' not in line)
assert "world.func_76184_a(root)" in body and "world.func_189551_b(" in body
with tempfile.TemporaryDirectory(prefix="readback_",dir=base) as tmp:
    source=Path(tmp)/"Readback.java"
    source.write_text("""import de.ellpeck.actuallyadditions.mod.data.WorldData;
import de.ellpeck.actuallyadditions.mod.data.PlayerData.PlayerSave;
import net.minecraft.nbt.*;
import de.ellpeck.actuallyadditions.mod.jurassic.LegacySettings;
import net.minecraftforge.common.ForgeConfigSpec;
import com.electronwill.nightconfig.core.CommentedConfig;
public class Readback {
    static void ok(boolean yes,String text){if(!yes)throw new AssertionError(text);}
    public static void main(String[] args){
"""+body+"""
        System.out.println("AA_LEGACY_DATA 测试通过，未构造玩家");
        ForgeConfigSpec.Builder builder=new ForgeConfigSpec.Builder();
        LegacySettings.build(builder);
        ForgeConfigSpec spec=builder.build();
        CommentedConfig cfg=CommentedConfig.inMemory();
        spec.correct(cfg);spec.setConfig(cfg);
        ok(spec.isCorrect(cfg)&&LegacySettings.quartz.get()&&LegacySettings.groves.get()&&LegacySettings.caveChance.get()==20,"补齐缺省生成参数");
        int[] expected={10,6,8,15,14};
        for(int i=0;i<expected.length;i++)ok(LegacySettings.attempts(i)==expected[i],"野生作物默认值 "+i);
        ok(LegacySettings.updateInterval.get()==5&&LegacySettings.diggerExtra.get().isEmpty()&&LegacySettings.diggerBlocked.get().isEmpty(),"空名单和机器间隔");
        cfg.set("worldGen.coffee",false);
        cfg.set("worldGen.riceAmount",33);
        cfg.set("worldGen.lushCaveChance",0);
        cfg.set("worldGen.plantDimensionBlacklist",java.util.Arrays.asList("minecraft:overworld"));
        cfg.set("legacyMachines.verticalDiggerBlacklist",java.util.Arrays.asList("minecraft:diamond_ore"));
        cfg.set("mobDrops.spiderCobweb",false);
        spec.correct(cfg);spec.setConfig(cfg);
        ok(spec.isCorrect(cfg)&&LegacySettings.attempts(1)==0&&LegacySettings.attempts(3)==33&&LegacySettings.caveChance.get()>=1,"独立开关与范围保护");
        ok(!LegacySettings.spiderWeb.get()&&LegacySettings.noPlants.get().contains("minecraft:overworld")&&LegacySettings.diggerBlocked.get().contains("minecraft:diamond_ore"),"注册名名单");
        System.out.println("AA_LEGACY_SETTINGS 空配置及自定义名单通过");
    }
}""","utf8")
    cp=os.pathsep.join([tmp,str(next((base/'mods').glob('*.jar'))),(work/'compilecp.txt').read_text('utf8').strip()])
    subprocess.run([jdk/"javac.exe","-proc:none","-encoding","UTF-8","-cp",cp,source],cwd=tmp,check=True)
    # 只启动标准 JVM，Forge 启动器专用的终端转换器在此环境不可用。
    log=Path(tmp)/"log4j2.xml"
    log.write_text('<Configuration><Appenders><Console name="Console"><PatternLayout pattern="%p %m%n"/></Console></Appenders><Loggers><Root level="warn"><AppenderRef ref="Console"/></Root></Loggers></Configuration>',"utf8")
    subprocess.run([jdk/"java.exe","-Dfile.encoding=UTF-8","-Dlog4j.configurationFile="+log.as_uri(),"-cp",cp,"Readback"],cwd=tmp,check=True)
