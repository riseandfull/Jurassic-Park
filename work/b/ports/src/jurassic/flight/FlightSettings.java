package jurassic.flight;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;
import com.mojang.blaze3d.matrix.MatrixStack;

final class FlightSettings extends Screen {
    final Screen parent;
    FlightSettings(Screen parent){
        super(new StringTextComponent("飞艇驾驶"));
        this.parent=parent;
    }
    
    StringTextComponent label(){
        return new StringTextComponent("螺旋桨动画    "+(Pilot.ANIMATION.get()?"§a开启":"§c关闭"));
    }
    @Override protected void func_231160_c_(){
        int x=field_230708_k_/2-100,y=field_230709_l_/2;
        func_230480_a_(new Button(x,y-32,200,20,label(),btn->{
            Pilot.ANIMATION.set(!Pilot.ANIMATION.get());
            Pilot.CONFIG.save();
            btn.func_238482_a_(label());
        }));
        func_230480_a_(new Button(x,y+42,200,20,new StringTextComponent("完成"),btn->func_231175_as__()));
    }
    @Override public void func_231175_as__(){Minecraft.func_71410_x().func_147108_a(parent);}
    @Override public void func_230430_a_(MatrixStack m,int mx,int my,float partial){
        func_230446_a_(m);
        int x=field_230708_k_/2,y=field_230709_l_/2;
        func_238471_a_(m,field_230712_o_,"飞艇驾驶",x,y-60,0xffefbd);
        func_238471_a_(m,field_230712_o_,"螺旋桨动画只影响本机显示",x,y+2,0xd4e1e8);
        func_238471_a_(m,field_230712_o_,"在「控制」里调整七个飞艇按键",x,y+17,0xb4bfcc);
        super.func_230430_a_(m,mx,my,partial);
    }
}
