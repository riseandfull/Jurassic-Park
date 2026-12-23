package local.tinker;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.*;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.text.*;

/** 用旧模具台与部件台底图，顶部列出全部实装模具，箱内已有的模具显示绿色标记。 */
public final class WorkshopScreen extends ContainerScreen<WorkshopMenu> {
    private static final ResourceLocation BG=texture("blank"),CUT=texture("stenciltable"),PART=texture("partbuilder");
    private static ResourceLocation texture(String name){return LegacyTools.id("textures/gui/"+name+".png");}
    private final ItemStack[] icons=new ItemStack[20];
    public WorkshopScreen(WorkshopMenu menu,PlayerInventory inventory,ITextComponent title){
        super(menu,inventory,title);
        field_146999_f=196;field_147000_g=218;
        for(int i=0;i<20;i++)icons[i]=OldPatterns.stencil(i);
    }
    private int button(int x,int y){
        if(field_147002_h.kind==LegacyWorkshop.CHEST){
            if(y<4||y>=17)return -1;
            int page=field_147002_h.selection();
            if(x>=125&&x<143&&page>0)return page-1;
            if(x>=165&&x<183&&page<4)return page+1;
        }else{
            if(x>=8&&x<188&&y>=20&&y<56)return (x-8)/18+10*((y-20)/18);
            if(x>=110&&x<136&&y>=71&&y<97)return 20;
        }
        return -1;
    }
    private void frame(MatrixStack m,int x,int y){
        RenderSystem.color4f(1,1,1,1);
        field_230706_i_.func_110434_K().func_110577_a(BG);
        // 原图上半部为空白，下半部是完整背包格。只重复空白边框，不拉伸格子。
        func_238467_a_(m,x+2,y+2,x+194,y+216,0xffc6c6c6);
        for(int d=0;d<2;d++){
            int dx=d*98,u=d*78;
            func_238474_b_(m,x+dx,y,u,0,98,80);
            func_238474_b_(m,x+dx,y+80,u,10,98,50);
            func_238474_b_(m,x+dx,y+212,u,160,98,6);
        }
        func_238474_b_(m,x,y+130,0,78,7,82);
        func_238474_b_(m,x+189,y+130,169,78,7,82);
        func_238474_b_(m,x+17,y+134,7,83,162,76);
    }
    private void line(MatrixStack m,String text,int x,int y,int color){
        field_230712_o_.func_238421_b_(m,text,x,y,color);
    }
    @Override protected void func_230450_a_(MatrixStack m,float delta,int mx,int my){
        int x=field_147003_i,y=field_147009_r;
        int hover=button(mx-x,my-y),selection=field_147002_h.selection();
        frame(m,x,y);
        boolean chest=field_147002_h.kind==LegacyWorkshop.CHEST;
        if(chest){
            for(int i=0;i<54;i++){
                int xx=x+17+18*(i%9),yy=y+19+18*(i/9);
                if(i+selection*54<256)func_238474_b_(m,xx,yy,7,83,18,18);
                else func_238467_a_(m,xx,yy,xx+18,yy+18,0xffb2b2b2);
            }
            line(m,"<",x+130,y+7,selection==0?0x969696:hover==selection-1?0x216138:0x3a3936);
            line(m,(selection+1)+"/5",x+145,y+7,0x3a3936);
            line(m,">",x+171,y+7,selection==4?0x969696:hover==selection+1?0x216138:0x3a3936);
        }else{
            boolean cutting=field_147002_h.kind==LegacyWorkshop.STENCIL;
            field_230706_i_.func_110434_K().func_110577_a(cutting?CUT:PART);
            func_238474_b_(m,x+32,y+64,22,23,131,40);
            if(!cutting){
                field_230706_i_.func_110434_K().func_110577_a(CUT);
                func_238474_b_(m,x+111,y+71,101,30,26,26);
            }
            int chosen=hover>=0&&hover<20?hover:selection;
            String hint=cutting?"放入空白模具或旧模具，点击成品":"左格放模具，中间两格放同种材料";
            if(!cutting&&selection>=0&&field_147002_h.preview().func_190926_b())
                hint="检查原料、数量和右侧碎片格";
            if(!field_147002_h.preview().func_190926_b())
                hint=cutting?"点击取走，按住 Shift 点击存入邻箱":"点击成品制件，模具可重复使用";
            String detail=cutting?"绿色标记表示邻箱已有该模具":"点绿色标记可从相邻模具箱换模";
            if(chosen>=0&&chosen<20)detail=icons[chosen].func_200301_q().getString()+"   用料 "+OldPatterns.cost(chosen);
            line(m,detail,x+13,y+107,0x50391e);
            line(m,hint,x+13,y+120,0x373737);
            if(hover==20&&!field_147002_h.preview().func_190926_b())
                func_238467_a_(m,x+112,y+72,x+136,y+96,0x5366be69);
            for(int i=0;i<icons.length;i++){
                int xx=x+8+18*(i%10),yy=y+20+18*(i/10);
                func_238467_a_(m,xx,yy,xx+18,yy+18,i==selection?0xff552e11:0xffa59c8d);
                func_238467_a_(m,xx+1,yy+1,xx+17,yy+17,i==hover?0xffffedbd:i==selection?0xffe3ba71:0xffd7c8ac);
                field_230707_j_.func_180450_b(icons[i],xx+1,yy+1);
                if(field_147002_h.available(i))func_238467_a_(m,xx+13,yy,xx+18,yy+5,0xff207a3a);
            }
        }
        line(m,field_230704_d_.getString(),x+12,y+7,0x383332);
    }
    @Override protected void func_230451_b_(MatrixStack m,int x,int y){}
    @Override public void func_230430_a_(MatrixStack m,int mx,int my,float dt){
        func_230446_a_(m);
        super.func_230430_a_(m,mx,my,dt);
        int id=button(mx-field_147003_i,my-field_147009_r);
        if(field_147002_h.kind!=LegacyWorkshop.CHEST&&id>=0&&id<20)func_230457_a_(m,icons[id],mx,my);
        else func_230459_a_(m,mx,my);
    }
    @Override public boolean func_231044_a_(double x,double y,int mouse){
        int i=button((int)x-field_147003_i,(int)y-field_147009_r);
        if(mouse==0&&i>=0){
            if(i==20&&func_231173_s_())i=21;
            if(field_230706_i_.field_71442_b!=null)
                field_230706_i_.field_71442_b.func_78756_a(field_147002_h.field_75152_c,i);
            return true;
        }
        return super.func_231044_a_(x,y,mouse);
    }
    public static final class View extends TileEntityRenderer<LegacyWorkshop.Bench> {
        public View(TileEntityRendererDispatcher dispatcher){super(dispatcher);}
        @Override public void func_225616_a_(LegacyWorkshop.Bench bench,float dt,MatrixStack m,IRenderTypeBuffer buffer,int light,int overlay){
            if(bench.kind()==LegacyWorkshop.CHEST)return;
            boolean single=bench.kind()==LegacyWorkshop.STENCIL;
            for(int i=0;i<(single?1:4);i++){
                ItemStack stack=bench.get(i);
                if(stack.func_190926_b())continue;
                m.func_227860_a_();
                m.func_227861_a_(single?.5:i%2==0?.28:.72,stack.func_77973_b() instanceof BlockItem?1.105:1.025,single?.5:i<2?.28:.72);
                m.func_227863_a_(Vector3f.field_229179_b_.func_229187_a_(90));
                float scale=single?.64f:.4f;
                m.func_227862_a_(scale,scale,scale);
                Minecraft.func_71410_x().func_175599_af().func_229110_a_(stack,ItemCameraTransforms.TransformType.FIXED,light,overlay,m,buffer);
                m.func_227865_b_();
            }
        }
    }
}
