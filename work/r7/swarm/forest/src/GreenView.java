package jurassic.forest;

import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScreenManager;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.model.*;
import net.minecraft.client.renderer.tileentity.*;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.text.*;
import net.minecraft.world.IBlockDisplayReader;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static jurassic.forest.Forest.ID;
import static jurassic.forest.Greenhouse.*;

@Mod.EventBusSubscriber(modid=ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class GreenView extends ContainerScreen<GreenMenu> {
    static final ResourceLocation ART=new ResourceLocation(ID,"textures/gui/greenhouse.png");
    static final ResourceLocation BUTTERFLY=new ResourceLocation(ID,"textures/gui/greenhouse_butterfly_hatch.png");
    static final ModelProperty<BlockState> MASK=new ModelProperty<>();
    static final ResourceLocation IRON=new ResourceLocation(ID,"block/greenhouse_sprinkler_iron");
    static final ResourceLocation[] ACCESS={
        new ResourceLocation(ID,"textures/gui/access_shared.png"),new ResourceLocation(ID,"textures/gui/access_viewable.png"),
        new ResourceLocation(ID,"textures/gui/access_private.png")};
    static final String[] RULE={"共享","只读","私有"};
    @SubscribeEvent public static void pieces(ModelRegistryEvent e){ModelLoader.addSpecialModel(IRON);}
    @SubscribeEvent public static void color(ColorHandlerEvent.Block e){
        e.getBlockColors().func_186722_a((state,w,pos,tint)->{
            if(w==null||pos==null||tint>=100)return -1;
            TileEntity t=w.func_175625_s(pos);
            int id=t instanceof GreenTile?GreenMenu.stateId(((GreenTile)t).visible):0;
            if(id==0)return -1;
            BlockState b=Block.func_196257_b(id);
            if(kind(b.func_177230_c())!=null)return -1;
            return e.getBlockColors().func_228054_a_(b,w,pos,tint);
        },PARTS.values().stream().map(x->x.get()).toArray(Block[]::new));
    }
    static void setup(){
        ScreenManager.func_216911_a(SCREEN.get(),GreenView::new);
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(SPRAY.get(),Rotor::new);
        PARTS.forEach((kind,block)->RenderTypeLookup.setRenderLayer(block.get(),
            kind.glass()?RenderType.func_228645_f_():RenderType.func_228643_e_()));
    }
    /** 旧喷头四秒一循环，每循环四圈。静止时使用烘焙好的整体模型。 */
    static final class Rotor extends TileEntityRenderer<GreenTile.Sprinkler> {
        Rotor(TileEntityRendererDispatcher manager){super(manager);}
        @Override public void func_225616_a_(GreenTile.Sprinkler tile,float partial,MatrixStack matrix,IRenderTypeBuffer buf,int light,int overlay){
            BlockState state=tile.func_195044_w();
            if(tile.func_145831_w()==null||kind(state.func_177230_c())!=Kind.SPRINKLER||!state.func_177229_b(ACTIVE))return;
            Minecraft mc=Minecraft.func_71410_x();
            IBakedModel arm=mc.func_209506_al().getModel(IRON);
            float angle=((tile.func_145831_w().func_82737_E()%20)+partial)*18f;
            matrix.func_227860_a_();
            matrix.func_227861_a_(.5,0,.5);
            matrix.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(angle));
            matrix.func_227861_a_(-.5,0,-.5);
            mc.func_175602_ab().func_175019_b().func_228804_a_(matrix.func_227866_c_(),buf.getBuffer(Atlases.func_228782_g_()),state,arm,1,1,1,light,overlay);
            matrix.func_227865_b_();
        }
    }
    @SubscribeEvent public static void wrap(ModelBakeEvent event){
        event.getModelRegistry().replaceAll((key,original)->{
            String name=key.func_110623_a();
            if(!ID.equals(key.func_110624_b())||!name.startsWith("greenhouse_")||
               name.equals("greenhouse_door")||name.equals("greenhouse_sprinkler")||!(key instanceof ModelResourceLocation))return original;
            return new BakedModelWrapper<IBakedModel>(original){
                @Override public IModelData getModelData(IBlockDisplayReader w,BlockPos pos,BlockState state,IModelData data){
                    TileEntity t=w.func_175625_s(pos);
                    int id=t instanceof GreenTile?GreenMenu.stateId(((GreenTile)t).visible):0;
                    if(id==0)return data;
                    BlockState b=Block.func_196257_b(id);
                    if(kind(b.func_177230_c())!=null)return data;
                    return new ModelDataMap.Builder().withInitial(MASK,b).build();
                }
                @Override public List<BakedQuad> getQuads(BlockState state,Direction side,Random random,IModelData data){
                    BlockState b=data.getData(MASK);
                    if(b==null)return original.getQuads(state,side,random,data);
                    IBakedModel model=Minecraft.func_71410_x().func_175602_ab().func_184389_a(b);
                    List<BakedQuad> result=new ArrayList<>(model.getQuads(b,side,random,EmptyModelData.INSTANCE));
                    // 伪装只替换砖或玻璃层。保留侧面的机器功能图案和运转动画。
                    for(BakedQuad q:original.getQuads(state,side,random,data))
                        if(ID.equals(q.func_187508_a().func_195668_m().func_110624_b()))result.add(q);
                    return result;
                }
            };
        });
    }
    final GreenMenu menu;
    GreenView(GreenMenu menu,PlayerInventory inv,ITextComponent title){
        super(menu,inv,title);this.menu=menu;
        field_146999_f=176;field_147000_g=menu.hatch?169:166;
    }
    int left(int i){return menu.hatch?8:GreenMenu.APPEARANCE[i][0];}
    int top(int i){return menu.hatch?20:GreenMenu.APPEARANCE[i][1];}
    int hit(double x,double y){
        if(x>=field_147003_i+8&&x<field_147003_i+24&&y>=field_147009_r+58&&y<field_147009_r+74)return 3;
        for(int i=menu.hatch?2:0;i<3;i++){
            double dx=x-field_147003_i-left(i),dy=y-field_147009_r-top(i);
            if(dx>=0&&dx<16&&dy>=0&&dy<16)return i;
        }
        return -1;
    }
    @Override public boolean func_231044_a_(double x,double y,int b){
        int code=hit(x,y);
        if(code>=0&&(code==3?menu.data[17]!=1:menu.data[18]!=1))return true;
        if(code>=0&&b==0&&field_230706_i_.field_71442_b!=null){
            field_230706_i_.field_71442_b.func_78756_a(menu.field_75152_c,code);
            return true;
        }
        return super.func_231044_a_(x,y,b);
    }
    @Override protected void func_230450_a_(MatrixStack m,float tick,int mx,int my){
        RenderSystem.color4f(1,1,1,1);
        field_230706_i_.func_110434_K().func_110577_a(menu.hatch?BUTTERFLY:ART);
        int x=field_147003_i,y=field_147009_r;
        func_238474_b_(m,x,y,0,0,176,field_147000_g);
        if(!menu.hatch){
            int h=(menu.data[0]*58+9999)/10000;
            if(h>0){
                func_238467_a_(m,x+152,y+74-h,x+168,y+74,0xff347fc0);
                func_238467_a_(m,x+152,y+74-h,x+168,y+75-h,0xff8ecbfa);
                for(int j=1;j<10;j++)func_238467_a_(m,x+152,y+15+j*6,x+159,y+16+j*6,0xff243c53);
            }
        }
        field_230706_i_.func_110434_K().func_110577_a(ACCESS[menu.data[16]]);
        func_238463_a_(m,x+8,y+58,0,0,16,16,16,16);
        for(int i=menu.hatch?2:0;i<3;i++){
            int id=menu.get(9+i*2);
            if(i==2&&id==0)id=menu.get(menu.data[15]==1?11:9);
            Block b=id==0?PARTS.get(i==1||i==2&&menu.data[15]==1?Kind.GLASS:Kind.PLAIN).get():Block.func_196257_b(id).func_177230_c();
            field_230706_i_.func_175599_af().func_180450_b(new ItemStack(b),x+left(i),y+top(i));
        }
    }
    void label(MatrixStack m,String text,int x,int y,int color){field_230712_o_.func_238421_b_(m,text,x,y,color);}
    @Override protected void func_230451_b_(MatrixStack m,int mx,int my){
        if(menu.hatch){
            label(m,"蝴蝶收集口",61,7,0x363a39);
            label(m,"伪装",7,41,0x444444);
            return;
        }
        int[] d=menu.data;
        label(m,d[8]==1?"红石暂停":"温室 "+d[5]+"×"+d[6]+"×"+d[7],29,7,d[8]==1?0x993333:0x313637);
        label(m,String.format(Locale.ROOT,"温度 %.2f",d[3]/100f),56,24,0x823e1c);
        label(m,String.format(Locale.ROOT,"湿度 %.2f",d[4]/100f),56,37,0x125678);
        label(m,menu.get(1)+" FE",56,50,0x36552f);
        label(m,"清水 "+d[0]+" mB",56,63,0x125678);
        label(m,RULE[d[16]],29,62,0x414141);
    }
    @Override public void func_230430_a_(MatrixStack m,int x,int y,float tick){
        func_230446_a_(m);super.func_230430_a_(m,x,y,tick);func_230459_a_(m,x,y);
        int i=hit(x,y);
        if(i==3)func_238652_a_(m,new StringTextComponent("权限 · "+RULE[menu.data[16]]+
            (menu.data[17]==1?"，点击切换。仅共享时可接管道。":"，仅温室建造者可切换。")),x,y);
        else if(i>=0)func_238652_a_(m,new StringTextComponent((i==0?"外墙":i==1?"玻璃":"本部件")+
            (menu.data[18]==1?"伪装，持样本点击设置，空手还原":"伪装，当前仅能查看")),x,y);
        else if(!menu.hatch&&x>=field_147003_i+152&&x<field_147003_i+168&&y>=field_147009_r+16&&y<field_147009_r+74)
            func_238652_a_(m,new StringTextComponent("清水 "+menu.data[0]+" / 10000 mB"),x,y);
    }
}
