import java.io.File;
import java.util.*;
import java.util.zip.*;
import net.optifine.shaders.ShaderPackZip;

// 直接调用 1.16.5 OptiFine G8 的目录判定，验证它能发现每个包声明的维度。
public class ShaderProof {
    public static void main(String[] args)throws Exception{
        File[] list=new File(args[0]).listFiles((d,n)->n.endsWith(".zip"));
        Arrays.sort(list,Comparator.comparing(File::getName));
        int seen=0,missing=0;
        for(File p:list){
            ShaderPackZip pack=new ShaderPackZip(p.getName(),p);
            try(ZipFile zip=new ZipFile(p)){
                ArrayList<String> bad=new ArrayList<>();
                for(int i=-128;i<=128;i++){
                    final String path="shaders/world"+i;
                    if(zip.stream().anyMatch(e->!e.isDirectory()&&e.getName().startsWith(path+"/"))){
                        seen++;
                        if(!pack.hasDirectory("/"+path)){bad.add(path);missing++;}
                    }
                }
                if(!bad.isEmpty())System.out.println(p.getName()+" 未识别 "+bad);
            }finally{pack.close();}
        }
        System.out.println("光影 "+list.length+" 维度目录 "+seen+" 缺失 "+missing);
        if(missing!=0||list.length!=75)System.exit(1);
    }
}
