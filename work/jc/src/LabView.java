package local.jurassic;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;
import static local.jurassic.Jurassic.*;

final class LabView extends ContainerScreen<LabMenu> {
    static java.util.function.IntConsumer browse;
    final ResourceLocation sheet;
    boolean recipes(double x,double y){
        x-=field_147003_i;y-=field_147009_r;
        return browse!=null&&x>=254&&x<284&&y>=170&&y<183;
    }
    boolean repeat(double mx,double my){
        mx-=field_147003_i;my-=field_147009_r;
        return field_147002_h.step==3&&mx>=172&&mx<250&&my>=170&&my<183;
    }
    static final String[] HELP={
        "研磨骨骼、蛋化石、植物和硅化木 · 新鲜骨骼必出组织",
        "琥珀或恐龙生肉 ＋ 空白光盘 · 蚜虫琥珀含植物 DNA",
        "软组织 ＋ 空白光盘 · 最多可同时测序三份",
        "完整光盘 ＋ 空试管及 DNA 基础材料 · 返还光盘",
        "DNA ＋ 培养皿及空注射器 · 植物需含细胞培养皿",
        "胚胎 ＋ 鸡蛋 → 钙化蛋",
        "钙化蛋 ＋ 泥煤苔 · 拖动蛋槽下方温度条，超过 50 为雄性",
        "放入两张同物种光盘 · 品质相加，最高 100%",
        "包裹化石或植物化石矿 ＋ 水桶 · 一桶可洗八次"
    };
    static final String[] ROW={"原料","耗材","成品"};
    LabView(LabMenu menu,PlayerInventory inv,ITextComponent name){
        super(menu,inv,name);
        sheet=new ResourceLocation(ID,"textures/gui/"+(menu.step==7?"dna_combinator":MACHINES[menu.step])+".png");
        field_146999_f=286;field_147000_g=199;
    }
    int hover(double mx,double my){
        if(field_147002_h.step!=6)return -1;
        for(int i=0;i<5;i++){
            Slot s=field_147002_h.func_75139_a(i);
            int x=(int)mx-field_147003_i-s.field_75223_e+2,y=(int)my-field_147009_r-s.field_75221_f-18;
            if(x>=0&&x<=20&&y>=-1&&y<6)return i*21+x;
        }
        return -1;
    }
    int drag=-1;
    boolean adjust(double mx,double my){
        int n=hover(mx,my);if(n<0||field_230706_i_.field_71442_b==null)return false;
        if(drag!=n){
            drag=n;field_230706_i_.field_71442_b.func_78756_a(field_147002_h.field_75152_c,n);
        }
        return true;
    }
    @Override public boolean func_231044_a_(double x,double y,int button){
        drag=-1;
        if(button==0&&repeat(x,y)&&field_230706_i_.field_71442_b!=null){
            field_230706_i_.field_71442_b.func_78756_a(field_147002_h.field_75152_c,105);return true;
        }
        if(button==0&&recipes(x,y)){browse.accept(field_147002_h.step);return true;}
        return button==0&&adjust(x,y)||super.func_231044_a_(x,y,button);
    }
    @Override public boolean func_231045_a_(double x,double y,int button,double dx,double dy){
        if(button==0&&drag>=0){adjust(x,y);return true;}
        return super.func_231045_a_(x,y,button,dx,dy);
    }
    @Override public boolean func_231048_c_(double x,double y,int button){
        if(drag>=0){drag=-1;return true;}return super.func_231048_c_(x,y,button);
    }
    void box(MatrixStack m,int x,int y,int w,int h,int color){
        func_238467_a_(m,x,y,x+w,y+h,color);
    }
    int scale(int channel,int max){
        int left=field_147002_h.view[channel],ticks=Lab.TICKS[field_147002_h.step];
        return left<=0?0:Math.max(1,(ticks-Math.min(ticks,left))*max/ticks);
    }
    @Override protected void func_230450_a_(MatrixStack m,float tick,int mx,int my){
        int x=field_147003_i,y=field_147009_r,step=field_147002_h.step;
        RenderSystem.color4f(1,1,1,1);
        field_230706_i_.func_110434_K().func_110577_a(sheet);
        func_238474_b_(m,x,y,0,0,176,166);
        if(step==6){
            for(int i=0;i<5;i++){
                Slot s=field_147002_h.func_75139_a(i);
                int a=x+s.field_75223_e,b=y+s.field_75221_f;
                func_238474_b_(m,a+1,b+24,176,5,scale(i,14),5);
                func_238474_b_(m,a+field_147002_h.view[i+5]/5-3,b+18,176,0,3,5);
            }
        }else if(step==2){
            for(int i=0;i<3;i++)func_238474_b_(m,x+87,y+21+20*i,176,0,scale(i,22),6);
        }else if(step==7)func_238474_b_(m,x+93,y+30,176,0,8,scale(0,24));
        else if(step==1)func_238474_b_(m,x+77,y+36,176,0,scale(0,23),16);
        else{
            func_238474_b_(m,x+(step==5?67:79),y+(step==5?31:34),176,14,scale(0,23),16);
            if(step==8){
                int h=51*field_147002_h.view[10]/8;
                if(h>0)func_238474_b_(m,x+46,y+69-h,176,81-h,14,h);
            }
        }
        box(m,x+179,y,107,166,0xff121919);box(m,x+180,y+1,105,164,0xffc4c9c9);
        box(m,x+182,y+3,101,160,0xff354446);
        for(int i=0;i<27;i++){
            Slot slot=field_147002_h.func_75139_a(i);
            if(slot.field_75223_e<176)continue;
            int a=x+slot.field_75223_e,b=y+slot.field_75221_f;
            box(m,a-1,b-1,18,18,0xff92a6a4);box(m,a-1,b-1,17,17,0xff1d282b);box(m,a,b,16,16,0xff526163);
        }
        box(m,x,y+169,286,30,0xff182226);
        box(m,x+1,y+170,284,28,0xff26383b);
    }
    @Override protected void func_230451_b_(MatrixStack m,int x,int y){
        int step=field_147002_h.step;
        String title=field_230704_d_.getString();
        if(field_230712_o_.func_78256_a(title)>160)title=field_230712_o_.func_238412_a_(title,144)+"…";
        field_230712_o_.func_238421_b_(m,title,8,5,0x30393a);
        field_230712_o_.func_238421_b_(m,"物品栏",8,73,0x30393a);
        for(int i=0;i<3;i++)field_230712_o_.func_238421_b_(m,ROW[i]+"队列",189,5+52*i,0xd0ebdd);
        StringBuilder status=new StringBuilder();
        int lanes=step==6?5:step==2?3:1;
        for(int i=0;i<lanes;i++){
            int t=field_147002_h.view[i];
            if(i>0)status.append("  ");
            if(lanes>1)status.append(i+1).append("·");
            if(step==6)status.append(field_147002_h.view[i+5]).append("° ");
            if((field_147002_h.view[12]&(1<<i))!=0)status.append(lanes>1?"待取":"等待空位");
            else if(i==0&&field_147002_h.view[13]==1)status.append("等待第二张光盘");
            else if(i==0&&field_147002_h.view[13]==2&&t==1)status.append("空手右键取回");
            else status.append(t==0?"空闲":t==1?"完成":((t+19)/20)+"s");
        }
        if(step==8)status.append("   余水 ").append(field_147002_h.view[10]).append("/8");
        String label=status.toString();
        if(field_230712_o_.func_78256_a(label)>244)label=label.replace("° ","°").replace("  "," ");
        field_230712_o_.func_238421_b_(m,label,6,173,0xdff5b7);
        if(step==3){
            boolean cycle=field_147002_h.view[11]!=0;
            box(m,172,170,78,13,cycle?0xff42635c:0xff415565);
            field_230712_o_.func_238421_b_(m,cycle?"母盘返回原料槽":"母盘返回成品槽",177,173,0xffedfff9);
        }
        if(browse!=null){
            box(m,254,170,30,13,0xff42635c);
            field_230712_o_.func_238421_b_(m,"配方",260,173,0xffedfff9);
        }
        field_230712_o_.func_238421_b_(m,HELP[step],6,186,0xccdfdf);
    }
    @Override public void func_230430_a_(MatrixStack m,int x,int y,float tick){
        func_230446_a_(m);super.func_230430_a_(m,x,y,tick);func_230459_a_(m,x,y);
        if(repeat(x,y))func_238652_a_(m,new StringTextComponent("切换自动合成的母盘去向。返回原料槽可连续合成，目标槽满时等待。"),x,y);
        if(recipes(x,y))func_238652_a_(m,new StringTextComponent("在 JEI 中查看本机配方"),x,y);
        int n=hover(x,y);
        if(n>=0)func_238652_a_(m,new StringTextComponent("温度 "+(n%21*5)+" · "+(n%21>10?"雄性":"雌性")),x,y);
    }
}

