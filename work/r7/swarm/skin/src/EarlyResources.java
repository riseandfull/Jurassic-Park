package local.jurassic.skin;

import cpw.mods.modlauncher.api.*;
import java.net.URL;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;

// 仅处理 OptiFine 在 Forge 完成模组扫描前请求的皮肤资源接口。
// 使用作者引导器当次为 SRG 生成的 Common 包，不携带游戏类，也不改变变换顺序。
public final class EarlyResources implements ITransformationService {
    private static final String PATH="customskinloader/fake/itf/";
    private Path common;

    public String name(){return "jurassic_csl_early_resources";}
    public void initialize(IEnvironment environment){
        Path base=environment.getProperty(IEnvironment.Keys.GAMEDIR.get()).orElse(Paths.get("."));
        common=base.toAbsolutePath().normalize().resolve("CustomSkinLoader/Core/CustomSkinLoader-Common.jar");
    }
    public void onLoad(IEnvironment environment,Set<String> otherServices){}
    public void beginScanning(IEnvironment environment){}
    public List<ITransformer> transformers(){return Collections.emptyList();}
    public Map.Entry<Set<String>,Supplier<Function<String,Optional<URL>>>> additionalClassesLocator(){
        return new AbstractMap.SimpleImmutableEntry<>(Collections.singleton("customskinloader.fake.itf."),()->this::locate);
    }
    private Optional<URL> locate(String path){
        if(common==null||!Files.isRegularFile(common)||!path.startsWith(PATH))return Optional.empty();
        if(!path.substring(PATH.length()).matches("IFake[A-Za-z0-9_$]+\\.class"))return Optional.empty();
        try{
            return Optional.of(new URL("jar:"+common.toUri().toURL().toExternalForm()+"!/"+path));
        }catch(MalformedURLException e){
            throw new IllegalStateException("无法加载本地皮肤资源接口 "+path,e);
        }
    }
}
