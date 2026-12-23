package jurassic.local;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.*;
import net.minecraft.util.text.*;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import java.util.*;

final class DrillView extends ContainerScreen<DrillMenu> {
    static void setup(FMLClientSetupEvent e){e.enqueueWork(()->net.minecraft.client.gui.ScreenManager.func_216911_a(DrillMenu.TYPE.get(),DrillView::new));}
    static final String[] TABS={"运行","加固","装饰","焚烧","教程"};
    static final String[][] HELP={
        {"装配钻机","面向掘进方向放置机头。","在背面沿直线接上各段，","最多可接十六段。","留出前方三乘三的空间。"},
        {"点火与停止","左边燃料格接受熔炉燃料。","每五十刻前进一步，","每节组件增加消耗。","打开面板即暂停工作。","点击启动或潜行右键启停。"},
        {"储物仓","每加一段储物可多用一页。","上区放建材，下区收成品。","点击左右箭头更换仓页。","卸掉仓仍可取回原有物品。"},
        {"收集器","移动后收集机头周围掉落。","各页成品格依次装满后，","剩下的物品保留在地面。","不会拿走已指定主人的物品。"},
        {"加固隧道","加固段沿隧道外沿铺设。","每面可选空气、水、熔岩、","砂砾或全部可替换方块。","箱子等设备受保护。","在供料格放入所选材料。"},
        {"布置装饰","装饰段每十格重复一次。","数字代表每个断面的序号。","把火把放在靠墙的一侧，","把铁轨放在下方正中。","先装加固段可提供支撑。"},
        {"焚烧杂物","焚烧段销毁名单内成品。","默认泥土、沙子和砂砾。","含自定义数据的物品保留。","供料格里的物品不受影响。"},
        {"编辑图案","拿起物品后左击样品格。","右击样品可清空该格。","只记录种类，不消耗样品。","实际铺设时从供料区扣料。","各功能需对应组件才能工作。"},
        {"保存方案","运行页有五个个人预设。","选好编号后存入或读取。","旧式模式沿用固定材料槽。","编辑样品会切回图案模式。","重新设定不影响库存。"}
    };
    static final int LIGHT=0xe1efec,MUTED=0xa9bfbd,INK=0x243436,GOLD=0xffd481;
    final List<int[]> targets=new ArrayList<>();
    DrillView(DrillMenu m,PlayerInventory i,ITextComponent title){
        super(m,i,title);field_146999_f=314;field_147000_g=214;
    }
    void rect(MatrixStack m,int x,int y,int w,int h,int color){
        func_238467_a_(m,x,y,x+w,y+h,0xff000000|color);
    }
    void label(MatrixStack m,String s,int x,int y,int col){field_230712_o_.func_238421_b_(m,s,x,y,col);}
    void button(MatrixStack m,int x,int y,int w,String name,int code,boolean selected){
        if(code>=0)targets.add(new int[]{x,y,w,14,code});
        int bg=selected?0x82ccba:code<0?0x344447:0x486065;
        rect(m,x,y,w,14,0x162629);rect(m,x,y,w-1,13,bg);
        label(m,name,x+(w-field_230712_o_.func_78256_a(name))/2,y+3,selected?INK:code<0?0x849597:LIGHT);
    }
    int hit(double x,double y){
        x-=field_147003_i;y-=field_147009_r;
        for(int[] t:targets)if(x>=t[0]&&y>=t[1]&&x<t[0]+t[2]&&y<t[1]+t[3])return t[4];
        return -1;
    }
    @Override public boolean func_231044_a_(double mx,double my,int button){
        int n=hit(mx,my);
        if(n>=0&&field_230706_i_.field_71442_b!=null){
            if(button==0||button==1&&n<16)field_230706_i_.field_71442_b.func_78756_a(field_147002_h.field_75152_c,n+(button==1?56:0));
            return true;
        }
        return super.func_231044_a_(mx,my,button);
    }
    @Override protected void func_230450_a_(MatrixStack m,float t,int mx,int my){
        int x=field_147003_i,y=field_147009_r;
        rect(m,x,y,314,214,0x121d20);rect(m,x+1,y+1,312,212,0x879493);
        rect(m,x+2,y+2,310,210,0xc7cecb);rect(m,x+175,y+3,136,208,0x243438);
        for(Slot slot:field_147002_h.field_75151_b){
            int a=x+slot.field_75223_e,b=y+slot.field_75221_f;
            rect(m,a-1,b-1,18,18,0xe6ebe8);rect(m,a-1,b-1,17,17,0x344243);rect(m,a,b,16,16,b-y<110?0x657879:0x828e8e);
        }
    }
    ItemStack sample(int i){
        int id=field_147002_h.number(20+i*2);
        return id<=0?ItemStack.field_190927_a:new ItemStack(Item.func_150899_d(id));
    }
    void ghost(MatrixStack m,int x,int y,int i){
        targets.add(new int[]{x,y,18,18,i});
        rect(m,x,y,18,18,0x10191c);rect(m,x+1,y+1,16,16,0x5e7174);
        ItemStack s=sample(i);
        if(!s.func_190926_b()){
            RenderSystem.color4f(1,1,1,1);
            field_230706_i_.func_175599_af().func_180450_b(s,x+1,y+1);
        }
    }
    @Override protected void func_230451_b_(MatrixStack m,int mx,int my){
        targets.clear();
        int[] a=field_147002_h.view;
        int tab=a[0],page=a[1],count=a[3];
        label(m,"自动掘进机",8,8,INK);label(m,"燃料",12,23,INK);
        label(m,page>=a[2]?"拆除仓 · 仅可取回":"供料",55,13,INK);label(m,"成品",55,63,INK);
        label(m,"物品栏",8,118,INK);label(m,"仓 "+(page+1)+"/"+count,83,115,INK);
        button(m,55,112,22,"<",page>0?76+page:-1,false);
        button(m,139,112,22,">",page+1<count?78+page:-1,false);
        label(m,"余量",12,60,INK);label(m,""+field_147002_h.number(12),9,72,0x894521);
        label(m,"消耗",12,88,INK);label(m,a[5]+"/格",8,100,INK);
        for(int t=0;t<5;t++)button(m,178+26*t,7,26,TABS[t],72+t,tab==t);
        if(tab==0){
            label(m,"已掘进 "+field_147002_h.number(14)+" 格",183,30,GOLD);
            label(m,"组件 "+a[4]+" / 16   仓页 "+a[2],183,44,LIGHT);
            for(int k=0;k<4;k++)label(m,new String[]{"加固","装饰","焚烧","收集"}[k],184+k*31,59,(a[6]&(1<<k))!=0?0x94edc4:0x829294);
            button(m,183,76,120,a[10]==0?"模式 · 图案":"模式 · 旧式槽位",110,false);
            label(m,"个人预设",183,98,MUTED);
            for(int i=0;i<5;i++)button(m,183+24*i,111,24,""+(i+1),111+i,a[11]==i);
            button(m,183,128,39,"存入",108,false);button(m,224,128,39,"读取",109,false);button(m,265,128,38,"重置",95,false);
            label(m,"开启面板时暂停掘进",183,155,MUTED);
            label(m,"潜行右键也可启停",183,168,MUTED);
            button(m,183,186,120,"启动钻机",94,true);
        }else if(tab==4){
            int pageNo=Math.min(8,Math.max(0,a[9]));String[] lines=HELP[pageNo];
            label(m,(pageNo+1)+" / 9    "+lines[0],183,34,GOLD);
            for(int i=1;i<lines.length;i++)label(m,lines[i],181,46+i*15,LIGHT);
            button(m,183,158,58,"上一页",96+(pageNo+8)%9,false);
            button(m,245,158,58,"下一页",96+(pageNo+1)%9,false);
            button(m,183,181,120,"返回运行",72,true);
        }else{
            int bit=1<<(tab-1);
            button(m,182,26,54,(a[7]&bit)!=0?"已开启":"已关闭",104+tab,(a[7]&bit)!=0);
            label(m,(a[6]&bit)!=0?"已装组件":"缺少组件",248,29,(a[6]&bit)!=0?LIGHT:GOLD);
            if(tab==1){
                for(int i=0;i<16;i++)ghost(m,234+DrillPlan.X[i]*18,81-DrillPlan.Y[i]*18,i);
                label(m,"空 水 岩 砂 全",226,135,MUTED);
                for(int d=0;d<4;d++){
                    label(m,new String[]{"顶","左","右","底"}[d],195,149+d*14,LIGHT);
                    for(int i=0;i<5;i++)button(m,224+i*14,146+d*14,14,(a[16+d]&(1<<i))==0?"·":"+",16+5*d+i,(a[16+d]&(1<<i))!=0);
                }
            }else{
                if(tab==2){
                    for(int i=0;i<10;i++)button(m,183+24*(i%5),47+15*(i/5),24,""+(i+1),36+i,a[8]==i);
                    for(int i=0;i<8;i++)ghost(m,234+DrillPlan.DX[i]*18,103-DrillPlan.DY[i]*18,i);
                    button(m,183,146,120,"复制到全部断面",116,false);
                }else{
                    for(int i=0;i<12;i++)ghost(m,205+(i%4)*19,57+i/4*19,i);
                    label(m,"只焚烧成品区的匹配项",183,129,GOLD);
                    label(m,"保留带特殊数据的物品",183,144,LIGHT);
                }
                label(m,"拿起物品后左击设置",183,176,MUTED);
                label(m,"右击清空 · 不消耗样品",183,190,MUTED);
            }
        }
    }
    @Override public void func_230430_a_(MatrixStack m,int x,int y,float tick){
        func_230446_a_(m);super.func_230430_a_(m,x,y,tick);func_230459_a_(m,x,y);
        int code=hit(x,y);
        if(code>=0&&code<16){
            ItemStack s=sample(code);
            if(!s.func_190926_b())func_230457_a_(m,s,x,y);
            else func_238652_a_(m,new StringTextComponent("拿起物品后左击设置，右击清空"),x,y);
        }else if(code>=16&&code<36)func_238652_a_(m,new StringTextComponent("替换"+new String[]{"空气","水","熔岩","砂砾和沙子","所有可替换方块"}[(code-16)%5]),x,y);
    }
}
