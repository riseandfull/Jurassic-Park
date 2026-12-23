package jurassic.local;

import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.*;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.text.StringTextComponent;
import static jurassic.local.BinocularsData.*;

final class BinocularsBook extends Screen {
    static final List<Way> points=new ArrayList<>();
    static int revision;
    static String dimension="";
    static void clear(){points.clear();revision=0;dimension="";}
    static void update(CompoundNBT state){
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g==null||!Binoculars.dimension(mc.field_71439_g).equals(state.func_74779_i("Dimension")))return;
        clear();dimension=state.func_74779_i("Dimension");revision=state.func_74762_e("Revision");
        ListNBT entries=state.func_150295_c("Points",10);
        for(int i=0;i<Math.min(MAX,entries.size());i++){
            Way w=Way.load(entries.func_150305_b(i));if(w.valid())points.add(w);
        }
        if(state.func_74767_n("Travel")){
            Binoculars.Control.lock=false;Binoculars.Control.night=false;
            if(mc.field_71462_r instanceof BinocularsBook)mc.func_147108_a(null);
            return;
        }
        if(state.func_74767_n("Open")&&mc.field_71462_r==null)mc.func_147108_a(new BinocularsBook());
        if(mc.field_71462_r instanceof BinocularsBook){
            BinocularsBook book=(BinocularsBook)mc.field_71462_r;
            book.status=state.func_74779_i("Status");
            book.select(state.func_74762_e("Selected"));
        }
    }
    static void send(int op,int index,String name,String location){
        PlayerEntity p=Minecraft.func_71410_x().field_71439_g;
        if(p!=null)Binoculars.WIRE.sendToServer(new Edit(op,index,revision,Binoculars.dimension(p),name,location));
    }
    int x,y,scroll,selected=-1;
    static final int ROWS=5;
    String status="";
    TextFieldWidget name,coords;
    Button change,remove;
    BinocularsBook(){super(new StringTextComponent("望远镜标记"));}
    Button button(int dx,int dy,int width,String label,Runnable run){
        return func_230480_a_(new Button(x+dx,y+dy,width,18,new StringTextComponent(label),b->run.run()));
    }
    TextFieldWidget input(int dx,int dy,int width,String label,int limit){
        TextFieldWidget field=new TextFieldWidget(field_230712_o_,x+dx,y+dy,width,14,new StringTextComponent(label));
        field.func_146203_f(limit);func_230481_d_(field);return field;
    }
    @Override protected void func_231160_c_(){
        x=field_230708_k_/2-148;y=field_230709_l_/2-105;
        String oldName=name==null?"":name.func_146179_b(),oldPos=coords==null?null:coords.func_146179_b();
        name=input(40,114,245,"名称",40);coords=input(40,134,245,"坐标",96);
        name.func_146180_a(oldName);
        if(oldPos==null)locate(false);else coords.func_146180_a(oldPos);
        button(9,153,53,"当前位置",()->locate(false));
        button(66,153,53,"镜中目标",()->locate(true));
        button(123,153,51,"新增",()->submit(ADD));
        change=button(178,153,51,"修改",()->submit(CHANGE));
        remove=button(233,153,54,"移除",()->submit(REMOVE));
        button(181,178,51,"前往",()->submit(VISIT));
        button(236,178,51,"返回",this::func_231175_as__);
        button(265,24,22,"▲",()->move(-1));
        button(265,88,22,"▼",()->move(1));
        refresh();
    }
    void locate(boolean target){
        PlayerEntity p=field_230706_i_.field_71439_g;
        Way value=new Way("",p.func_226277_ct_(),p.func_226278_cu_(),p.func_226281_cx_());
        if(target){
            RayTraceResult hit=BinocularsSight.hit(p);
            if(hit==null||hit.func_216346_c()==RayTraceResult.Type.MISS){status="没有瞄准目标";return;}
            if(hit instanceof EntityRayTraceResult){
                Vector3d at=((EntityRayTraceResult)hit).func_216348_a().func_213303_ch();
                value=new Way("",at.field_72450_a,at.field_72448_b,at.field_72449_c);
            }else value=Way.on("",((BlockRayTraceResult)hit).func_216350_a());
        }
        coords.func_146180_a(value.coords());status="";
    }
    void submit(int op){
        String text=coords.func_146179_b(),label=name.func_146179_b();
        if(op!=REMOVE&&Way.parse(label,text)==null){status="请输入有效的 X Y Z 坐标";return;}
        send(op,selected,label,text);
    }
    void move(int steps){scroll=Math.min(Math.max(0,points.size()-ROWS),Math.max(0,scroll+steps));}
    void refresh(){change.field_230693_o_=remove.field_230693_o_=selected>=0&&selected<points.size();move(0);}
    void select(int index){
        selected=index>=0&&index<points.size()?index:-1;
        if(selected>=0){
            Way chosen=points.get(selected);name.func_146180_a(chosen.name);coords.func_146180_a(chosen.coords());
            if(selected<scroll)scroll=selected;
            if(selected>=scroll+ROWS)scroll=selected-ROWS+1;
        }else if(status.equals("已移除标记"))name.func_146180_a("");
        refresh();
    }
    @Override public void func_231023_e_(){
        name.func_146178_a();coords.func_146178_a();
        PlayerEntity p=field_230706_i_.field_71439_g;
        if(p==null||!(Binoculars.lens(p).func_77973_b() instanceof Binoculars.Lens)||!dimension.equals(Binoculars.dimension(p)))func_231175_as__();
    }
    @Override public boolean func_231177_au__(){return false;}
    @Override public boolean func_231043_a_(double mx,double my,double delta){move(delta>0?-1:1);return true;}
    @Override public boolean func_231044_a_(double mx,double my,int key){
        if(key==0&&mx>=x+9&&mx<x+261&&my>=y+24&&my<y+24+ROWS*16){
            select(scroll+(int)((my-y-24)/16));status="";return true;
        }
        return super.func_231044_a_(mx,my,key);
    }
    void text(MatrixStack pose,String s,int dx,int dy,int color){func_238476_c_(pose,field_230712_o_,s,x+dx,y+dy,color);}
    @Override public void func_230430_a_(MatrixStack m,int mx,int my,float tick){
        func_230446_a_(m);
        func_238467_a_(m,x,y,x+296,y+206,0xf4172028);
        func_238467_a_(m,x,y,x+296,y+2,0xff7ccfb2);
        text(m,"望远镜  /  "+field_230712_o_.func_238412_a_(dimension,173),10,9,0xffbfe7dc);
        text(m,points.size()+" 个标记",234,9,0xffa8b7c7);
        func_238467_a_(m,x+8,y+22,x+262,y+107,0xff0d151c);
        if(points.isEmpty())text(m,"选择当前位置或镜中目标，再点新增",24,60,0xff91a4b3);
        for(int n=0;n<ROWS&&scroll+n<points.size();n++){
            int row=scroll+n,dy=24+n*16;
            Way w=points.get(row);
            if(row==selected)func_238467_a_(m,x+9,y+dy,x+261,y+dy+16,0xff245b56);
            else if(mx>=x+9&&mx<x+261&&my>=y+dy&&my<y+dy+16)func_238467_a_(m,x+9,y+dy,x+261,y+dy+16,0xff213340);
            text(m,field_230712_o_.func_238412_a_(w.name,112),14,dy+4,0xfff4e6b2);
            text(m,Binoculars.Control.position(w.feet()),132,dy+4,0xffd3dfe9);
        }
        text(m,"名称",10,118,0xffccd9e3);text(m,"坐标",10,138,0xffccd9e3);
        text(m,status.isEmpty()?"滚轮翻阅，前往需有安全落脚点":field_230712_o_.func_238412_a_(status,167),10,183,0xff96d8be);
        super.func_230430_a_(m,mx,my,tick);
        name.func_230430_a_(m,mx,my,tick);coords.func_230430_a_(m,mx,my,tick);
    }
}
