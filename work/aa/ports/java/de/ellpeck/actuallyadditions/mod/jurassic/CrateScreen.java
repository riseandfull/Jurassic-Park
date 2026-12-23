package de.ellpeck.actuallyadditions.mod.jurassic;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;

public final class CrateScreen extends ContainerScreen<Crates.Menu>{
    private static final ResourceLocation TEX=new ResourceLocation("actuallyadditions","textures/gui/gui_giant_chest.png");
    public CrateScreen(Crates.Menu menu,PlayerInventory player,ITextComponent title){
        super(menu,player,title);imageWidth=242;imageHeight=240;
    }
    @Override protected void init(){
        super.init();
        if(menu.page>0)addButton(new Button(leftPos+8,topPos+189,22,20,new StringTextComponent("<"),b->turn(-1)));
        if(menu.page+1<menu.pages)addButton(new Button(leftPos+211,topPos+189,22,20,new StringTextComponent(">"),b->turn(1)));
    }
    private void turn(int step){
        int next=menu.page+step;
        if(next>=0&&next<menu.pages)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,next);
    }
    @Override public boolean mouseScrolled(double x,double y,double delta){turn(delta>0?-1:1);return true;}
    @Override protected void renderLabels(MatrixStack m,int x,int y){font.draw(m,(menu.page+1)+"/"+menu.pages,10,173,0x30363F);}
    @Override protected void renderBg(MatrixStack m,float f,int x,int y){
        fill(m,leftPos,topPos+158,leftPos+241,topPos+240,0xFFCBCBCB);
        RenderSystem.color4f(1,1,1,1);minecraft.getTextureManager().bind(TEX);
        blit(m,leftPos,topPos-2,0,0,241,168);
        blit(m,leftPos+40,topPos+165,4,4,162,54);
        blit(m,leftPos+40,topPos+221,4,4,162,18);
    }
    @Override public void render(MatrixStack m,int x,int y,float f){
        renderBackground(m);super.render(m,x,y,f);renderTooltip(m,x,y);
    }
}
