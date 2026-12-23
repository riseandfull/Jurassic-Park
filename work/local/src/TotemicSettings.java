package local.heritage;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.loading.FMLPaths;
import java.nio.file.Files;
import java.nio.file.Path;

/** 仪式栏的两项偏移沿用旧配置名。拖动只改预览，完成时才写入。 */
final class TotemicSettings extends Screen {
    static final ForgeConfigSpec.IntValue X,Y;
    static final ForgeConfigSpec config;
    static {
        ForgeConfigSpec.Builder b=new ForgeConfigSpec.Builder();
        b.push("client");
        X=b.comment("仪式栏相对画面中心的水平偏移，向右为正。").defineInRange("ceremonyHudPositionX",legacy("ceremonyHudPositionX",0),-8192,8192);
        Y=b.comment("仪式栏相对画面中心的垂直偏移，向下为正。").defineInRange("ceremonyHudPositionY",legacy("ceremonyHudPositionY",-70),-8192,8192);
        b.pop();
        config=b.build();
    }
    static int legacy(String key,int fallback){
        Path file=FMLPaths.CONFIGDIR.get().resolve("totemic.cfg");
        if(Files.isRegularFile(file))try{
            for(String line:Files.readAllLines(file,java.nio.charset.StandardCharsets.UTF_8)){
                String[] pair=line.trim().split("=",2);
                if(pair.length==2&&pair[0].trim().equals("I:"+key))
                    return Math.max(-8192,Math.min(8192,Integer.parseInt(pair[1].trim())));
            }
        }catch(java.io.IOException|NumberFormatException bad){
            org.apache.logging.log4j.LogManager.getLogger("totemic").warn("旧版仪式进度条设置无法读取，使用默认位置。");
        }
        return fallback;
    }
    static void activate(){
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT,config);
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY,()->(mc,parent)->new TotemicSettings(parent));
    }
    final Screen parent;
    int dx,dy,grabX,grabY;
    boolean dragging;
    TotemicSettings(Screen parent){
        super(new StringTextComponent("仪式进度条"));
        this.parent=parent;dx=X.get();dy=Y.get();
    }
    static int coordinate(int extent,int size,int delta){
        return Math.max(0,Math.min(extent-size,(extent-size)/2+delta));
    }
    int left(){return coordinate(field_230708_k_,117,dx);}
    int top(){return coordinate(field_230709_l_,30,dy);}
    void move(int x,int y){
        dx=coordinate(field_230708_k_,117,x)-(field_230708_k_-117)/2;
        dy=coordinate(field_230709_l_,30,y)-(field_230709_l_-30)/2;
    }
    @Override protected void func_231160_c_(){
        int center=field_230708_k_/2,bottom=field_230709_l_-26;
        func_230480_a_(new Button(center-146,bottom,92,20,new StringTextComponent("默认位置"),b->{dx=0;dy=-70;}));
        func_230480_a_(new Button(center-46,bottom,92,20,new StringTextComponent("取消"),b->func_231175_as__()));
        func_230480_a_(new Button(center+54,bottom,92,20,new StringTextComponent("完成"),b->{
            X.set(dx);Y.set(dy);config.save();func_231175_as__();
        }));
    }
    @Override public void func_231175_as__(){field_230706_i_.func_147108_a(parent);}
    @Override public boolean func_231046_a_(int key,int scan,int mods){
        int step=func_231173_s_()?10:1;
        switch(key){
            case 263:move(dx-step,dy);return true;
            case 262:move(dx+step,dy);return true;
            case 265:move(dx,dy-step);return true;
            case 264:move(dx,dy+step);return true;
            default:return super.func_231046_a_(key,scan,mods);
        }
    }
    @Override public boolean func_231044_a_(double x,double y,int button){
        if(super.func_231044_a_(x,y,button))return true;
        if(button==0&&TotemicBook.inside(left(),top(),117,30,x,y)){
            dragging=true;grabX=(int)x-left();grabY=(int)y-top();return true;
        }
        return false;
    }
    @Override public boolean func_231045_a_(double x,double y,int button,double mx,double my){
        if(dragging&&button==0){
            move((int)x-grabX-(field_230708_k_-117)/2,(int)y-grabY-(field_230709_l_-30)/2);return true;
        }
        return super.func_231045_a_(x,y,button,mx,my);
    }
    @Override public boolean func_231048_c_(double x,double y,int button){
        dragging=false;return super.func_231048_c_(x,y,button);
    }
    @Override public void func_230430_a_(MatrixStack m,int x,int y,float delta){
        func_230446_a_(m);
        int c=field_230708_k_/2;
        int row=top()<field_230709_l_/2?field_230709_l_-73:8;
        func_238471_a_(m,field_230712_o_,"仪式进度条    X "+dx+"    Y "+dy,c,row,0xffe5a7);
        func_238471_a_(m,field_230712_o_,"拖动预览或用方向键调整，按住 Shift 每次移动十格",c,row+15,0xe9eef1);
        TotemicScreen.bar(m,left(),top(),58,35,"生长圆舞曲  123/220");
        super.func_230430_a_(m,x,y,delta);
    }
}
