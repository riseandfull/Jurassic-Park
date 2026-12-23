package jurassic.ports;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.particle.*;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.client.event.ParticleFactoryRegisterEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.*;

final class BullseyeClient extends Screen{
    final Screen parent;
    static void activate(){
        ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY,()->(mc,p)->new BullseyeClient(p));
    }
    static void particles(ParticleFactoryRegisterEvent e){
        Minecraft.func_71410_x().field_71452_i.func_215234_a(Bullseye.SNOW.get(),sheet->
            (type,w,x,y,z,dx,dy,dz)->new Snow(w,x,y,z,dx,dy,dz,sheet));
    }
    static final class Snow extends SpriteTexturedParticle{
        final IAnimatedSprite sprites;
        Snow(ClientWorld w,double x,double y,double z,double dx,double dy,double dz,IAnimatedSprite sheet){
            super(w,x,y,z,0,0,0);
            sprites=sheet;
            field_187129_i=field_187129_i*.1+dx;field_187130_j=field_187130_j*.1+dy;field_187131_k=field_187131_k*.1+dz;
            field_70544_f*=.75F;field_70547_e=(int)(64/(w.field_73012_v.nextDouble()*.8+.2));field_70546_d=w.field_73012_v.nextInt(2);field_70545_g=.02F;
            func_217566_b(sprites);
        }
        @Override public IParticleRenderType func_217558_b(){return IParticleRenderType.field_217603_c;}
        @Override public void func_189213_a(){super.func_189213_a();if(field_70546_d<field_70547_e)func_217566_b(sprites);}
    }
    BullseyeClient(Screen parent){super(new StringTextComponent("Bullseye  ·  箭矢设置"));this.parent=parent;}
    StringTextComponent caption(String name,ForgeConfigSpec.BooleanValue value){return new StringTextComponent(name+"    "+(value.get()?"§a开启":"§c关闭"));}
    void toggle(String name,ForgeConfigSpec.BooleanValue value,int row){
        func_230480_a_(new Button(field_230708_k_/2-100,field_230709_l_/2-45+row*24,200,20,caption(name,value),btn->{
            value.set(!value.get());btn.func_238482_a_(caption(name,value));BullseyeSettings.SPEC.save();
        }));
    }
    @Override protected void func_231160_c_(){
        toggle("爆炸箭破坏方块",BullseyeSettings.BOMB,0);toggle("火焰箭点燃方块",BullseyeSettings.FIRE,1);toggle("闪电箭引燃方块",BullseyeSettings.LIGHTNING,2);
        func_230480_a_(new Button(field_230708_k_/2-100,field_230709_l_/2+54,200,20,new StringTextComponent("完成"),btn->func_231175_as__()));
    }
    @Override public void func_231175_as__(){Minecraft.func_71410_x().func_147108_a(parent);}
    @Override public void func_230430_a_(MatrixStack m,int mx,int my,float dt){
        func_230446_a_(m);int x=field_230708_k_/2,y=field_230709_l_/2;
        func_238471_a_(m,field_230712_o_,"Bullseye  ·  箭矢设置",x,y-71,0xffefbd);
        func_238471_a_(m,field_230712_o_,"多人世界由服务器决定地形效果",x,y+32,0xb4bfcc);
        super.func_230430_a_(m,mx,my,dt);
    }
}
