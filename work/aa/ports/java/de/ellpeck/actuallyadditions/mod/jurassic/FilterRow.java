package de.ellpeck.actuallyadditions.mod.jurassic;

import com.mojang.blaze3d.matrix.MatrixStack;
import de.ellpeck.actuallyadditions.mod.tile.FilterSettings;
import java.util.*;
import java.util.function.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.*;
import net.minecraftforge.api.distmarker.*;
import net.minecraftforge.fml.client.gui.GuiUtils;

/** 真实注册到 Screen 的三个过滤选项。由服务端校验打开的菜单和参数。 */
@OnlyIn(Dist.CLIENT)
public final class FilterRow {
    private final FilterSettings state;
    private final Button[] buttons=new Button[3];
    public FilterRow(FilterSettings state,int x,int y,Consumer<Button> register,IntConsumer click){
        this.state=state;
        for(int i=0;i<3;i++){
            final int id=i;
            buttons[i]=new Button(x,y+17*i,15,16,StringTextComponent.EMPTY,b->click.accept(id));register.accept(buttons[i]);
        }
        tick();
    }
    public void tick(){
        buttons[0].setMessage(text(state.isWhitelist?"白":"黑",state.isWhitelist));
        buttons[1].setMessage(text("签",state.respectNBT));
        buttons[2].setMessage(text("模",state.respectMod));
    }
    private ITextComponent text(String label,boolean on){return new StringTextComponent(label).withStyle(on?TextFormatting.GREEN:TextFormatting.WHITE);}
    public void drawHover(MatrixStack m,int x,int y){
        Minecraft mc=Minecraft.getInstance();
        for(int i=0;i<3;i++)if(buttons[i].isMouseOver(x,y)){
            String message=i==0?(state.isWhitelist?"白名单，仅匹配样品":"黑名单，排除样品"):i==1?(state.respectNBT?"匹配物品标签":"忽略物品标签"):(state.respectMod?"匹配整个模组":"匹配具体物品");
            GuiUtils.drawHoveringText(m,Collections.singletonList(new StringTextComponent(message)),x,y,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),185,mc.font);
        }
    }
}
