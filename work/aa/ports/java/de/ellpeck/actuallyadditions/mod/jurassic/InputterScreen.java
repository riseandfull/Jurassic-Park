package de.ellpeck.actuallyadditions.mod.jurassic;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import de.ellpeck.actuallyadditions.mod.network.PacketClientToServer;
import de.ellpeck.actuallyadditions.mod.network.PacketHandler;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;
import org.lwjgl.glfw.GLFW;

/** 复用作者的两张 ESD 纹理。上排数字显示服务器值，下排可编辑，回车提交。 */
public final class InputterScreen extends ContainerScreen<Inputter.Menu>{
    private static final ResourceLocation INVENTORY=texture("inventory");
    private static final String[] SIDE={"关闭","上","下","北","东","南","西"};
    private static final int[] FIELD={4,48,89,133};
    private static final int[] ARROW={5,70,90,155};
    private final ResourceLocation panel;
    private final int dy;
    private int focus=-1;
    private String value="";
    private static ResourceLocation texture(String name){return new ResourceLocation("actuallyadditions","textures/gui/gui_"+name+".png");}
    public InputterScreen(Inputter.Menu menu,PlayerInventory player,ITextComponent title){
        super(menu,player,title);
        dy=menu.advanced?48:0;
        imageWidth=176;imageHeight=182+dy;
        panel=texture(menu.advanced?"inputter_advanced":"inputter");
    }
    private static boolean over(double x,double y,int l,int t,int w,int h){
        return x>=l&&x<l+w&&y>=t&&y<t+h;
    }
    private void button(int id){minecraft.gameMode.handleInventoryButtonClick(menu.containerId,id);}
    private void commit(){
        if(focus<0)return;
        CompoundNBT n=new CompoundNBT();
        n.putInt("Window",menu.containerId);n.putInt("Field",focus);
        n.putInt("Value",value.isEmpty()?0:Integer.parseInt(value));
        PacketHandler.THE_NETWORK.sendToServer(new PacketClientToServer(n,Inputter.RANGE));
        focus=-1;value="";
    }
    @Override public boolean mouseClicked(double px,double py,int button){
        double x=px-leftPos,y=py-topPos;
        if(focus>=0)commit();
        for(int i=0;i<4;i++){
            if(over(x,y,FIELD[i],78+dy,38,12)){focus=i;value="";return true;}
            if(over(x,y,ARROW[i],43+dy,16,16)){button(i);return true;}
            if(menu.advanced)for(int k=0;k<2;k++)if(over(x,y,3+154*k,6+18*i,16,16)){
                button(4+k*4+i);return true;
            }
        }
        return super.mouseClicked(px,py,button);
    }
    @Override public boolean charTyped(char c,int modifiers){
        if(focus<0)return super.charTyped(c,modifiers);
        if(c>='0'&&c<='9'&&value.length()<5&&Integer.parseInt(value+c)<=32767)value+=c;
        return true;
    }
    @Override public boolean keyPressed(int code,int scan,int mods){
        if(focus<0)return super.keyPressed(code,scan,mods);
        if(code==GLFW.GLFW_KEY_ESCAPE){focus=-1;value="";}
        else if(code==GLFW.GLFW_KEY_ENTER||code==GLFW.GLFW_KEY_KP_ENTER)commit();
        else if(code==GLFW.GLFW_KEY_BACKSPACE&&!value.isEmpty())value=value.substring(0,value.length()-1);
        else if(code==GLFW.GLFW_KEY_TAB){int next=(focus+1)%4;commit();focus=next;}
        return true;
    }
    private void centered(MatrixStack m,String s,int center,int top,int color){
        font.draw(m,s,center-font.width(s)/2F,top,color);
    }
    private void tiny(MatrixStack m,int x,int y,String s,boolean on,boolean hover){
        fill(m,x,y,x+16,y+16,0xff373b40);
        fill(m,x+1,y+1,x+15,y+15,hover?0xffd8edff:on?0xffa6d7af:0xffc5c5c5);
        fill(m,x+1,y+1,x+15,y+2,0xfff8fafc);
        centered(m,s,x+8,y+4,0x243039);
    }
    @Override protected void renderLabels(MatrixStack m,int px,int py){
        int x=px-leftPos,y=py-topPos;
        if(topPos>=12)drawCenteredString(m,font,title,88,-11,0xffffff);
        for(int side=0;side<2;side++){
            int center=45+85*side;
            centered(m,side==0?"抽取":"送出",center,dy==0?29:80,0x203b3d);
            centered(m,SIDE[menu.field(side*4)],center,47+dy,0x242522);
            if(menu.advanced){
                int flags=menu.field(side*4+3);
                String[] labels={(flags&1)!=0?"白":"黑","损","N",new String[]{"×","∩","="}[(flags>>3)%3]};
                for(int i=0;i<4;i++){
                    int l=3+154*side,t=6+18*i;
                    tiny(m,l,t,labels[i],i==3?flags>=8:(flags&(1<<i))!=0,over(x,y,l,t,16,16));
                }
            }
        }
        for(int i=0;i<4;i++){
            int l=FIELD[i],field=menu.field(i/2*4+1+i%2);
            tiny(m,ARROW[i],43+dy,i%2==0?"<":">",false,over(x,y,ARROW[i],43+dy,16,16));
            centered(m,field==0&&i%2==1?"末尾":String.valueOf(field),l+19,67+dy,0xffffff);
            if(focus==i)fill(m,l+1,79+dy,l+37,89+dy,0xff34566e);
            centered(m,focus==i?value+"_":i%2==0?"起点":"终点",l+19,80+dy,0xffffff);
        }
    }
    @Override protected void renderBg(MatrixStack m,float f,int x,int y){
        RenderSystem.color4f(1,1,1,1);
        minecraft.getTextureManager().bind(INVENTORY);blit(m,leftPos,topPos+97+dy,0,0,176,85);
        minecraft.getTextureManager().bind(panel);blit(m,leftPos,topPos,0,0,176,97+dy);
    }
    @Override public void render(MatrixStack m,int px,int py,float f){
        renderBackground(m);super.render(m,px,py,f);renderTooltip(m,px,py);
        int x=px-leftPos,y=py-topPos;
        String tip=null;
        for(int i=0;i<4;i++){
            if(over(x,y,FIELD[i],65+dy,38,25)&&focus<0)
                tip=i%2==0?"从 0 开始计数，含起点。点击下排输入，回车确认。":"不含终点，0 表示末尾。例，0 至 1 只操作第一格。";
            if(menu.advanced)for(int side=0;side<2;side++)if(over(x,y,3+154*side,6+18*i,16,16)){
                int flags=menu.field(side*4+3);
                tip=i==0?((flags&1)==0?"黑名单，拒绝样品":"白名单，仅允许样品"):
                    i==1?"匹配耐久损耗":i==2?"匹配物品数据 NBT":
                    new String[]{"仅匹配相同物品","允许共用标签","允许标签完全相同"}[(flags>>3)%3];
            }
        }
        if(menu.advanced&&((over(x,y,19,5,54,72)||over(x,y,103,5,54,72))&&(hoveredSlot==null||!hoveredSlot.hasItem())))
            tip="用物品点击留下样品，空手点击可清除。";
        if(tip!=null)renderTooltip(m,new StringTextComponent(tip),px,py);
    }
}
