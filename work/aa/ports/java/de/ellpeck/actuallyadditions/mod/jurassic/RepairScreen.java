package de.ellpeck.actuallyadditions.mod.jurassic;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;

/** 保留手册中旧修复机界面的槽位布局，进度和电量直接来自容器。 */
public final class RepairScreen extends ContainerScreen<Workshop.RepairMenu> {
    private static final ResourceLocation PANEL=new ResourceLocation("actuallyadditions","textures/gui/gui_repairer.png");
    private static final ResourceLocation INVENTORY=new ResourceLocation("actuallyadditions","textures/gui/gui_inventory.png");
    public RepairScreen(Workshop.RepairMenu menu,PlayerInventory inventory,ITextComponent title){
        super(menu,inventory,title);imageWidth=176;imageHeight=179;
    }
    @Override protected void renderLabels(MatrixStack m,int x,int y){
        drawCenteredString(m,font,title,88,-11,0xFFFFFF);
        String amount=menu.energy()+" CF";
        font.draw(m,amount,88-font.width(amount)/2F,10,0x242F34);
        ItemStack input=menu.getSlot(0).getItem();
        if(input.isDamageableItem()){
            String left="剩余损耗 "+input.getDamageValue();
            font.draw(m,left,88-font.width(left)/2F,74,0x283C37);
        }
    }
    @Override protected void renderBg(MatrixStack m,float f,int x,int y){
        RenderSystem.color4f(1,1,1,1);
        minecraft.getTextureManager().bind(INVENTORY);blit(m,leftPos,topPos+93,0,0,176,86);
        minecraft.getTextureManager().bind(PANEL);blit(m,leftPos,topPos,0,0,176,93);
        ItemStack input=menu.getSlot(0).getItem();
        if(input.isDamageableItem()){
            int progress=22*(input.getMaxDamage()-input.getDamageValue())/Math.max(1,input.getMaxDamage());
            blit(m,leftPos+73,topPos+52,176,28,progress,16);
        }
        fill(m,leftPos+40,topPos+25,leftPos+136,topPos+31,0xFF505050);
        fill(m,leftPos+41,topPos+26,leftPos+41+(94*menu.energy()/300000),topPos+30,0xFF4AB95E);
    }
    @Override public void render(MatrixStack m,int x,int y,float f){
        renderBackground(m);super.render(m,x,y,f);renderTooltip(m,x,y);
    }
}
