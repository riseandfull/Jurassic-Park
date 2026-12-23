package de.ellpeck.actuallyadditions.mod.jurassic;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import de.ellpeck.actuallyadditions.mod.ActuallyAdditions;
import de.ellpeck.actuallyadditions.mod.network.*;
import de.ellpeck.actuallyadditions.mod.util.AssetUtil;
import java.util.*;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.tileentity.TileEntityRenderer;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.item.*;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.lwjgl.glfw.GLFW;

/** 客户端的微笑云命名、名字彩蛋与讲台瞄准提示。 */
@Mod.EventBusSubscriber(modid=ActuallyAdditions.MODID,value=Dist.CLIENT)
public final class DecorationClient {
    static void open(CompoundNBT tag){
        if(tag.getBoolean("Cloud"))Minecraft.getInstance().setScreen(new CloudScreen(tag.getLong("Pos"),tag.getString("Text")));
        else Handbook.openStand(tag.getLong("Pos"),tag.getBoolean("Editable"),tag.getString("Text"),tag.getInt("Recipe"));
    }
    static void edit(long pos,boolean cloud,String text,int recipe){
        CompoundNBT tag=new CompoundNBT();tag.putLong("Pos",pos);tag.putBoolean("Cloud",cloud);
        tag.putString("Text",text);tag.putInt("Recipe",recipe);
        PacketHandler.THE_NETWORK.sendToServer(new PacketClientToServer(tag,Decoration.EDIT));
    }
    static String pageLabel(ItemStack item,int key){
        if(key>=Ribbons.CHAPTER){
            int chapter=(key-Ribbons.CHAPTER)/16;
            if(chapter<Archive.ENTRIES.size())return Archive.ENTRIES.get(chapter).title+"  第 "+(key%16+1)+" 页";
            return "原章节已不可用";
        }
        boolean uses=key>=Ribbons.USES;
        return item.getHoverName().getString()+(uses?"  用途 ":"  配方 ")+(key%Ribbons.USES+1);
    }
    @SubscribeEvent public static void hud(RenderGameOverlayEvent.Post e){
        if(e.getType()!=RenderGameOverlayEvent.ElementType.ALL)return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null||mc.screen!=null||mc.options.hideGui||!(mc.hitResult instanceof BlockRayTraceResult)
            ||mc.hitResult.getType()!=RayTraceResult.Type.BLOCK)return;
        BlockPos pos=((BlockRayTraceResult)mc.hitResult).getBlockPos();
        if(!mc.level.getBlockState(pos).is(Decoration.STAND.get()))return;
        TileEntity tile=mc.level.getBlockEntity(pos);if(!(tile instanceof Decoration.Mark))return;
        Decoration.Mark mark=(Decoration.Mark)tile;
        String label="尚未记录页面";
        int x=mc.getWindow().getGuiScaledWidth()/2+8,y=mc.getWindow().getGuiScaledHeight()/2+10;
        if(!mark.text.isEmpty()){
            Item item=ForgeRegistries.ITEMS.getValue(new ResourceLocation("actuallyadditions",mark.text));
            if(item!=null){
                ItemStack stack=new ItemStack(item);mc.getItemRenderer().renderAndDecorateItem(stack,x,y);
                x+=19;label=pageLabel(stack,mark.recipe);
            }
        }
        mc.font.drawShadow(e.getMatrixStack(),label,x,y+4,0xffff9a);
    }

    public static final class CloudScreen extends Screen {
        private static final ResourceLocation PANEL=new ResourceLocation("actuallyadditions","textures/gui/gui_smiley_cloud.png");
        private final long pos;
        private final String initial;
        private TextFieldWidget name;
        CloudScreen(long pos,String text){super(new StringTextComponent("为微笑云命名"));this.pos=pos;this.initial=text;}
        @Override public boolean isPauseScreen(){return false;}
        @Override protected void init(){
            String text=name==null?initial:name.getValue();
            int x=width/2,y=height/2;
            name=new TextFieldWidget(font,x-56,y-5,112,12,title);
            name.setMaxLength(32);name.setValue(text);name.setBordered(false);
            // setInitialFocus 已切换一次焦点，提前手动聚焦会导致输入框反而失焦。
            addButton(name);setInitialFocus(name);
            addButton(new Button(x-61,y+15,57,18,new StringTextComponent("保存"),b->save()));
            addButton(new Button(x+4,y+15,57,18,new StringTextComponent("取消"),b->onClose()));
        }
        private void save(){edit(pos,true,name.getValue(),0);onClose();}
        @Override public void tick(){name.tick();}
        @Override public boolean keyPressed(int key,int scan,int mods){
            if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){save();return true;}
            return super.keyPressed(key,scan,mods);
        }
        @Override public void render(MatrixStack m,int x,int y,float f){
            renderBackground(m);RenderSystem.color4f(1,1,1,1);
            minecraft.getTextureManager().bind(PANEL);
            blit(m,width/2-61,height/2-10,0,0,122,18);
            drawCenteredString(m,font,title,width/2,height/2-27,0xffffff);
            super.render(m,x,y,f);
        }
    }

    /** 旧版 26 组别名对应的头饰、左右手物品以及旋转角度。 */
    static final class Dress {
        final ItemStack hat,left,right;
        final int angle;
        Dress(String head,String l,String r,int angle){hat=stack(head);left=stack(l);right=stack(r);this.angle=angle;}
        static ItemStack stack(String id){
            if(id==null)return ItemStack.EMPTY;
            Item item=ForgeRegistries.ITEMS.getValue(new ResourceLocation(id.startsWith(".")?"minecraft:"+id.substring(1):"actuallyadditions:"+id));
            return item==null?ItemStack.EMPTY:new ItemStack(item);
        }
    }
    public static final class CloudRenderer extends TileEntityRenderer<Decoration.Mark> {
        final Map<String,Dress> names=new HashMap<>();
        void add(String names,String hat,String left,String right,int yaw){
            Dress d=new Dress(hat,left,right,yaw);
            for(String name:names.split(","))this.names.put(name,d);
        }
        public CloudRenderer(TileEntityRendererDispatcher dispatcher){
            super(dispatcher);
            add("glenthor,glenthorlp,twoofeight","heat_collector",".green_dye",null,5);
            add("ellpeck,ellopecko,peck","phantom_liquiface",null,"phantom_connector",25);
            add("tyrex,lord_tobinho,tobinho",null,".cod",".fishing_rod",0);
            add("dqmhose,xdqmhose,hose",".torch",null,".sugar_cane",15);
            add("jemx,jemxx,jemxxx,spielertobi200",".redstone_lamp",".milk_bucket",null,35);
            add("vazkii,vaski,waskie",".orange_tulip",".bone_meal",null,20);
            add("kitty,kiddy,kittyvancat,kittyvancatlp",".purple_wool",".cod",".milk_bucket",15);
            add("canitz,canitzp,kannnichts,kannnichtsp",".chest",null,".wooden_sword",70);
            add("lari,larixine,xine,laxi,lachsirine,lala,lalilu","black_lotus",null,".iron_helmet",28);
            add("rotesding,dotesring",".red_wool",".red_dye",".milk_bucket",18);
            add("bande,bandelenth",".yellow_wool",null,".diamond_pickaxe",18);
            add("wolle,wuitoi",".white_wool",null,".string",18);
            add("pakto,paktosan,paktosanlp","lamp_pink",null,".pink_dye",18);
            add("honka,honkalonka,lonka,lonki",".hay_block",null,"advanced_leaf_blower",74);
            add("acid,acid_blues,acidblues",".bookshelf",null,"pizza",27);
            add("jasin,jasindow",".cobweb",null,".written_book",56);
            add("shadowninjacat,ninja,tl",".diamond_block",null,".diamond_sword",26);
            add("nihon,nihontiger,tiger",".gravel",".poisonous_potato",".stone_pickaxe",47);
            add("fraubaerchen,baerchen,nina",".coal_block",".paper",".cookie",60);
            add("0xdd,didi,diddi,theultimatehose",".redstone_block","drill_light_blue",null,30);
            add("mineload,miney,loady,mineyloady",".crafting_table",null,"ring_of_magnetizing",35);
            add("kilobyte,kilo,byte",".redstone_ore",null,"drill_core",80);
            add("jackie,xdjackiexd,xdjackie,jackiexd","long_range_breaker",null,".enchanted_book",40);
            add("lampi,littlelampi,little lampi","lamp_yellow",null,".glowstone_dust",40);
            add("sponge,atomsponge,atom,explosions,explosion",".sponge",null,".gunpowder",20);
            add("mattzimann,mattziman,matziman,marzipan,mattzi","coffee_machine",null,"emerald_sword",35);
        }
        private void show(ItemStack stack,MatrixStack m,IRenderTypeBuffer b,int light,int overlay,double x,double y,double z,int angle,float scale){
            if(stack.isEmpty())return;
            m.pushPose();m.translate(x,y,z);m.mulPose(Vector3f.YP.rotationDegrees(angle));m.scale(scale,scale,scale);
            AssetUtil.renderItemInWorld(stack,light,overlay,m,b);m.popPose();
        }
        @Override public void render(Decoration.Mark tile,float dt,MatrixStack m,IRenderTypeBuffer b,int light,int overlay){
            if(tile.text.isEmpty()||!tile.getBlockState().is(Decoration.CLOUD.get()))return;
            Minecraft mc=Minecraft.getInstance();
            Dress d=names.get(tile.text.toLowerCase(Locale.ROOT));
            if(d!=null){
                m.pushPose();m.translate(.5,0,.5);
                m.mulPose(Vector3f.YP.rotationDegrees(-tile.getBlockState().getValue(HorizontalBlock.FACING).toYRot()));
                show(d.hat,m,b,light,overlay,0,.88,0,d.angle,.7F);
                show(d.left,m,b,light,overlay,-.53,.43,.12,8,.6F);
                show(d.right,m,b,light,overlay,.53,.43,.12,-8,.6F);
                m.popPose();
            }
            if(mc.options.hideGui||mc.player==null||mc.player.distanceToSqr(tile.getBlockPos().getX()+.5,tile.getBlockPos().getY()+.5,tile.getBlockPos().getZ()+.5)>144)return;
            m.pushPose();m.translate(.5,1.4,.5);m.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
            m.scale(-.025F,-.025F,.025F);
            mc.font.drawInBatch(tile.text,-mc.font.width(tile.text)/2F,0,0xffffffff,false,m.last().pose(),b,false,0x55000000,light);
            m.popPose();
        }
    }
}
