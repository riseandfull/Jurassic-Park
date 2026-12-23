package jurassic.ribbons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;
import com.mojang.blaze3d.matrix.MatrixStack;

final class RibbonSettings extends Screen {
    final Screen parent;
    RibbonSettings(Screen parent){
        super(new StringTextComponent("双马尾发圈"));
        this.parent=parent;
    }
    static void activate(){net.minecraftforge.fml.ModLoadingContext.get().registerExtensionPoint(net.minecraftforge.fml.ExtensionPoint.CONFIGGUIFACTORY,()->(mc,p)->new RibbonSettings(p));}
    StringTextComponent label(){
        return new StringTextComponent("发圈增益    "+(Ribbons.enabled.get()?"§a开启":"§c关闭"));
    }
    @Override protected void func_231160_c_(){
        int x=field_230708_k_/2-100,y=field_230709_l_/2;
        func_230480_a_(new Button(x,y-32,200,20,label(),btn->{
            Ribbons.enabled.set(!Ribbons.enabled.get());
            Ribbons.config.save();
            btn.func_238482_a_(label());
        }));
        func_230480_a_(new Button(x,y+42,200,20,new StringTextComponent("完成"),btn->func_231175_as__()));
    }
    @Override public void func_231175_as__(){Minecraft.func_71410_x().func_147108_a(parent);}
    @Override public void func_230430_a_(MatrixStack m,int mx,int my,float partial){
        func_230446_a_(m);
        int x=field_230708_k_/2,y=field_230709_l_/2;
        func_238471_a_(m,field_230712_o_,"双马尾发圈",x,y-60,0xffefbd);
        func_238471_a_(m,field_230712_o_,"红色提升速度和跳跃，蓝色提供水下呼吸和力量",x,y+2,0xd4e1e8);
        func_238471_a_(m,field_230712_o_,"黄色提供抗性和抗火，联机时以服务端配置为准",x,y+17,0xb4bfcc);
        super.func_230430_a_(m,mx,my,partial);
    }
}
