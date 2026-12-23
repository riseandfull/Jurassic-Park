package de.ellpeck.actuallyadditions.mod.jurassic;

import com.mojang.blaze3d.matrix.MatrixStack;
import de.ellpeck.actuallyadditions.mod.inventory.ContainerFireworkBox;
import de.ellpeck.actuallyadditions.mod.network.*;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.AbstractSlider;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.*;
import net.minecraftforge.api.distmarker.*;

/** 左栏为发射和颜色参数，右栏为五类图案权重及散布范围。 */
@OnlyIn(Dist.CLIENT)
public class FireworkScreen extends ContainerScreen<ContainerFireworkBox> {
    private static final String[] LABEL={"数值浮动","平均装药数","飞行时间","附加效果","闪烁比例","颜色数","小球","大球","星形","苦力怕形","爆裂","散布范围"};
    public FireworkScreen(ContainerFireworkBox menu,PlayerInventory p,ITextComponent title){super(menu,p,title);}
    @Override protected void init(){
        super.init();
        double[] values=Fireworks.values(menu.box);
        for(int i=0;i<12;i++)addButton(new Option(i,leftPos+5+146*(i/6),topPos+18+20*(i%6),values[i]));
    }
    @Override protected void renderBg(MatrixStack m,float ticks,int mx,int my){
        renderBackground(m);
        fill(m,leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xff243746);
        fill(m,leftPos+1,topPos+1,leftPos+imageWidth-1,topPos+imageHeight-1,0xff435365);
    }
    @Override protected void renderLabels(MatrixStack m,int mx,int my){
        drawCenteredString(m,font,title,150,5,0xffeac8);
        drawCenteredString(m,font,"每发 300 CF    储能 "+menu.box.storage.getEnergyStored()+" / 20000 CF",150,140,0xe8f2ff);
    }
    private final class Option extends AbstractSlider {
        private final int id;
        private int sent;
        Option(int key,int x,int y,double initial){
            super(x,y,144,19,StringTextComponent.EMPTY,(initial-Fireworks.LOW[key])/(Fireworks.HIGH[key]-Fireworks.LOW[key]));
            this.id=key;this.sent=quantize();updateMessage();
        }
        private int quantize(){
            int max=Fireworks.HIGH[id]==1?100:Fireworks.HIGH[id];
            return Fireworks.LOW[id]+(int)Math.round(value*(max-Fireworks.LOW[id]));
        }
        @Override protected void updateMessage(){
            setMessage(new StringTextComponent(LABEL[id]+"  "+quantize()+(Fireworks.HIGH[id]==1?"%":"")));
        }
        @Override protected void applyValue(){
            int n=quantize();
            if(n==sent)return;sent=n;
            CompoundNBT tag=new CompoundNBT();tag.putInt("Menu",menu.containerId);tag.putInt("Id",id);
            tag.putDouble("Value",Fireworks.HIGH[id]==1?n/100D:n);
            PacketHandler.sendToServer(new PacketClientToServer(tag,Fireworks.SLIDE));
        }
    }
}
