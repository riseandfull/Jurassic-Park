package local.test;
import java.io.File;
import java.util.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import com.mojang.authlib.GameProfile;
import static local.test.Checks.*;

final class SkinChecks {
    static void inspect(Minecraft mc)throws Exception{
        ok(mc.field_71412_D.getCanonicalFile().getName().equals("rig7"),"皮肤测试限于隔离环境");
        Class<?> api=Class.forName("customskinloader.CustomSkinLoader");
        String version=String.valueOf(read(api,"CustomSkinLoader_VERSION"));
        Class<?> itf=Class.forName("customskinloader.fake.itf.IFakeIResourceManager$V1");
        ok(itf.isInstance(mc.func_195551_G()),"资源管理器接口未接入 "+version);
        Object config=read(api,"config");
        List<?> sites=(List<?>)read(config,"loadlist");
        Object local=null;
        for(Object entry:sites)if("LocalSkin".equals(read(entry,"name"))){local=entry;break;}
        ok(local!=null,"未注册本地皮肤");
        String user="JC_Test_Skin";
        File root=new File(mc.field_71412_D,"CustomSkinLoader/LocalSkin");
        for(String part:new String[]{"skins","capes","elytras"}){
            File f=new File(root,part+"/"+user+".png");f.getParentFile().mkdirs();
            BufferedImage pattern=new BufferedImage(64,part.equals("skins")?64:32,BufferedImage.TYPE_INT_ARGB);
            for(int j=0;j<pattern.getHeight();j++)for(int i=0;i<64;i++)pattern.setRGB(i,j,((i+j)&1)==0?0xff32845f:0xff926c19);
            ok(ImageIO.write(pattern,"png",f),"测试材质写入");
        }
        try{
            write(config,"loadlist",new ArrayList<>(Collections.singleton(local)));
            Object profile=call(api,"loadProfile0",new GameProfile(UUID.fromString("7849d9b5-b938-4a27-a13c-8a5871ed4cd2"),user),false);
            ok(profile!=null,"未得到测试皮肤");
            for(String field:new String[]{"skinUrl","capeUrl","elytraUrl"}){
                String path=String.valueOf(read(profile,field));
                ok(path.contains(user+".png"),"离线材质 "+field+" "+path);
            }
            System.out.println("JC_QA SKIN_VERSION "+version+" 皮肤、披风、鞘翅");
        }finally{write(config,"loadlist",sites);}
    }
}
