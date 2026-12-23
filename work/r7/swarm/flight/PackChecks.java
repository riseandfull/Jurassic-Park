import java.util.*;
import java.util.zip.*;
import minecrafttransportsimulator.jsondefs.*;
import minecrafttransportsimulator.packloading.JSONParser;

/** 仅调用 MTS 的独立 JSON 解析器。不启动游戏。 */
final class PackChecks {
    public static void main(String[] args)throws Exception {
        try(ZipFile file=new ZipFile(args[0])){
            int definitions=0,parts=0;
            Set<String> found=new HashSet<>();
            for(ZipEntry e:Collections.list(file.entries())){
                String path=e.getName();
                if(path.endsWith("/packdefinition.json")){
                    JSONPack pack=JSONParser.parseStream(file.getInputStream(e),JSONPack.class,null,null);
                    JSONParser.validateFields(pack,path,1);
                    if(!"jurassicmfs".equals(pack.packID))throw new AssertionError(path);
                }
                if(!path.contains("/jsondefs/parts/"))continue;
                String id=path.substring(path.lastIndexOf('/')+1,path.length()-5);
                JSONPart def=JSONParser.parseStream(file.getInputStream(e),JSONPart.class,null,null);
                JSONParser.validateFields(def,path,1);
                if(file.getEntry("assets/jurassicmfs/objmodels/parts/"+id+".obj")==null)throw new AssertionError(id);
                for(JSONSubDefinition variant:def.definitions){
                    String key=id+variant.subName;
                    if(!found.add(key)||file.getEntry("assets/jurassicmfs/textures/parts/"+key+".png")==null||
                       file.getEntry("assets/mts/models/item/jurassicmfs."+key+".json")==null)throw new AssertionError(key);
                    definitions++;
                }
                parts++;
            }
            if(parts!=21||definitions!=116)throw new AssertionError(parts+" / "+definitions);
            System.out.println("MTS 装配校验通过，共 "+parts+" 组模型和 "+definitions+" 种配件");
        }
    }
}
