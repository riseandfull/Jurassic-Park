package jurassic.local;
import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.util.text.*;
import static jurassic.local.Drones.*;
import static jurassic.local.DronesFrame.*;

final class DronesScreen extends ContainerScreen<DronesMenu>{
    static void setup(){
        net.minecraft.client.gui.ScreenManager.func_216911_a(DronesMenu.TYPE.get(),DronesScreen::new);
        for(net.minecraft.client.settings.KeyBinding k:DronesPilot.keys)net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(k);
    }
    static final int PAPER=0xe2ece8,INK=0x233439,FOG=0xb2c7c9,GOLD=0xffce77,GREEN=0x87dec7;
    final List<int[]> hitboxes=new ArrayList<>();
    final List<ItemStack> icons=new ArrayList<>();
    final DronesMenu menu;
    final int[] a;
    boolean editing;
    String text="";
    DronesScreen(DronesMenu m,PlayerInventory inv,ITextComponent title){
        super(m,inv,title);menu=m;a=m.view;field_146999_f=314;field_147000_g=230;
    }
    void rect(MatrixStack m,int x,int y,int w,int h,int color){func_238467_a_(m,x,y,x+w,y+h,0xff000000|color);}
    void line(MatrixStack m,String s,int x,int y,int col){field_230712_o_.func_238421_b_(m,s,x,y,col);}
    String fit(String s,int width){return field_230712_o_.func_238412_a_(s,width);}
    void btn(MatrixStack m,int x,int y,int w,String name,int code,boolean selected){
        if(code>=0)hitboxes.add(new int[]{x,y,w,14,code});
        int bg=selected?GREEN:code<0?0x38464a:0x456069;
        rect(m,x,y,w,14,0x111f22);rect(m,x,y,w-1,13,bg);
        name=fit(name,w-2);line(m,name,x+(w-field_230712_o_.func_78256_a(name))/2,y+3,selected?INK:code<0?0x889898:PAPER);
    }
    void icon(MatrixStack m,ItemStack s,int x,int y,int code,boolean highlight){
        if(s.func_190926_b())return;
        rect(m,x,y,18,18,highlight?GOLD:0x25363a);rect(m,x+1,y+1,16,16,highlight?0xad9967:0x5a7076);
        RenderSystem.color4f(1,1,1,1);field_230706_i_.func_175599_af().func_180450_b(s,x+1,y+1);
        hitboxes.add(new int[]{x,y,18,18,code,icons.size()});icons.add(s);
    }
    int[] hit(double x,double y){
        x-=field_147003_i;y-=field_147009_r;
        for(int[] z:hitboxes)if(x>=z[0]&&x<z[0]+z[2]&&y>=z[1]&&y<z[1]+z[3])return z;return null;
    }
    boolean flag(int n){return (a[11]&(1<<n))!=0;}
    String coord(int i){return a[i+2]==-999?"未设置":menu.number(i)+" "+a[i+2]+" "+menu.number(i+3);}
    void send(int n){if(field_230706_i_.field_71442_b!=null&&n>=0&&n<=127)field_230706_i_.field_71442_b.func_78756_a(menu.field_75152_c,n);}
    void rename(){
        if(!text.trim().isEmpty())DronesSystems.WIRE.sendToServer(new DronesSystems.Change(menu.field_75152_c,text));
        editing=false;text="";
    }
    @Override public boolean func_231044_a_(double x,double y,int button){
        int[] z=hit(x,y);
        if(z!=null&&button==0){
            if(z[4]==128){if(editing)rename();else{editing=true;text="";}return true;}
            editing=false;send(z[4]);return true;
        }
        editing=false;return super.func_231044_a_(x,y,button);
    }
    @Override public boolean func_231042_a_(char c,int mods){
        if(!editing)return super.func_231042_a_(c,mods);
        if(text.length()<32&&c>=32&&c!=127&&c!='§')text+=c;return true;
    }
    @Override public boolean func_231046_a_(int key,int scan,int mods){
        if(!editing)return super.func_231046_a_(key,scan,mods);
        if(key==257||key==335)rename();else if(key==256)editing=false;
        else if(key==259&&text.length()>0)text=text.substring(0,text.length()-1);
        else if(key==86&&(mods&2)!=0){
            String paste=field_230706_i_.field_195559_v.func_197965_a().replaceAll("[\\p{Cntrl}§]","");
            text=(text+paste).substring(0,Math.min(32,text.length()+paste.length()));
        }
        return true;
    }
    @Override protected void func_230450_a_(MatrixStack m,float partial,int mx,int my){
        int x=field_147003_i,y=field_147009_r;
        rect(m,x,y,314,230,0x10181d);rect(m,x+1,y+1,312,228,0x859496);rect(m,x+2,y+2,310,226,0xc7d0cf);
        rect(m,x+175,y+3,136,224,0x243438);
        if(menu.kind!=1)rect(m,x+4,y+4,168,139,0x223539);
        for(int i=0;i<menu.field_75151_b.size();i++){
            Slot s=menu.func_75139_a(i);
            int q=x+s.field_75223_e,r=y+s.field_75221_f;
            boolean muted=i<menu.start&&(i<8&&i>=SLOTS[limit(a[1],0,4)]||i>=9&&(!flag(0)||i>=9+9*a[3]));
            rect(m,q-1,r-1,18,18,0xe5ebe8);rect(m,q-1,r-1,17,17,0x374549);
            rect(m,q,r,16,16,muted?0x38444a:i<8?0x5a7274:i==8&&menu.start>0?0x8b7342:0x828e8e);
        }
    }
    void table(MatrixStack m){
        btn(m,8,8,80,"混合装配",18,a[0]==0);btn(m,89,8,79,"零件配方",19,a[0]!=0);
        if(a[0]==0){
            for(int row=0;row<4;row++){
                int y=28+row*24;
                line(m,new String[]{"芯片","核心","外壳","引擎"}[row]+" ×"+DronesMenu.NUM[row],11,y+5,PAPER);
                for(int i=1;i<=4;i++)icon(m,new ItemStack(part(DronesMenu.PART[row]+i)),44+i*24,y,row*4+i-1,a[row+1]==i);
            }
            line(m,"每行选一级，可混用不同等级",12,128,FOG);
            line(m,"装配预览",183,13,GOLD);
            line(m,"模块槽 "+SLOTS[a[1]]+"   上限 "+a[1]+" 级",183,35,PAPER);
            line(m,"电量 "+CAPACITY[a[2]],183,51,PAPER);
            line(m,"耐久 "+HP[a[3]]+"   货舱 "+9*a[3],183,67,PAPER);
            line(m,"速度 "+new int[]{0,5,10,20,30}[a[4]]+" 格/秒",183,83,PAPER);
            line(m,"零件从背包中扣除",183,125,FOG);line(m,"组装后直接放入背包",183,140,FOG);
            btn(m,183,190,120,"装配无人机",16,true);
        }else{
            int n=menu.recipes.size(),index=a[5];
            if(index<0||index>=n){line(m,"正在同步配方",181,16,FOG);return;}
            int first=index/54*54;
            for(int i=first;i<Math.min(n,first+54);i++)icon(m,menu.recipes.get(i).func_77571_b(),7+(i-first)%9*18,28+(i-first)/9*18,20+i,i==index);
            IRecipe<?> r=menu.recipes.get(index);ItemStack out=r.func_77571_b();
            line(m,fit(out.func_200301_q().getString(),120),182,14,GOLD);
            line(m,"每次产出 ×"+out.func_190916_E(),182,31,PAPER);line(m,"所需材料",182,50,FOG);
            int i=0;for(Ingredient ing:r.func_192400_c()){
                if(!ing.func_203189_d()&&ing.func_193365_a().length>0){
                    icon(m,ing.func_193365_a()[0],183+i%5*21,64+i/5*21,-1,false);i++;
                }
            }
            line(m,"配方 "+(index+1)+" / "+n,182,122,FOG);
            btn(m,182,142,59,"上一页",first>0?20+first-54:-1,false);
            btn(m,244,142,59,"下一页",first+54<n?20+first+54:-1,false);
            btn(m,182,190,121,"制作",17,true);
        }
    }
    void paint(MatrixStack m){
        String[] title={"机翼","发动机","机臂","核心","顶盖","机身","底盖","起落架"};
        int i=a[24],color=menu.number(26+i*2);
        line(m,"分区喷漆",10,11,GOLD);
        for(int k=0;k<8;k++){
            int x=11+(k%2)*80,y=28+k/2*20;
            rect(m,x,y,15,14,menu.number(26+k*2));btn(m,x+16,y,59,title[k],k,k==i);
        }
        btn(m,10,116,75,"全部同色",81,false);btn(m,90,116,75,a[10]==0?"四旋翼":"单旋翼",13,true);
        rect(m,183,10,25,13,color);line(m,String.format("#%06X",color&0xffffff),217,13,PAPER);
        for(int row=0;row<3;row++){
            int y=31+row*29,v=(color>>((2-row)*8))&255;
            line(m,new String[]{"红","绿","蓝"}[row]+" "+v,183,y+2,FOG);
            for(int j=0;j<4;j++)btn(m,219+22*j,y,22,new String[]{"-16","-1","+1","+16"}[j],21+4*row+j,false);
            for(int j=0;j<16;j++){
                int x=182+8*j;
                rect(m,x,y+16,8,8,17*j<<((2-row)*8));hitboxes.add(new int[]{x,y+16,8,8,33+16*row+j});
            }
            rect(m,182+Math.round(v*125/255f),y+15,2,10,0xffffff);
        }
        line(m,"色板",182,123,FOG);
        for(int n=0;n<5;n++)btn(m,182+n%3*42,136+n/3*15,42,new String[]{"原色","落日","海浪","草木","黑白"}[n],8+n,false);
        for(int n=0;n<5;n++)btn(m,182+n*25,175,25,""+(n+1),14+n,n==a[25]);
        btn(m,182,193,61,"存色板",19,false);btn(m,246,193,60,"读色板",20,false);
    }
    void console(MatrixStack m){
        boolean local=menu.kind==1;
        if(local){
            line(m,"模块槽  "+SLOTS[a[1]]+" / 8",8,6,INK);line(m,"电源",147,6,INK);
            for(int i=0;i<8;i++){
                boolean used=menu.func_75139_a(i).func_75216_d()&&i<SLOTS[a[1]],enabled=(a[9]&(1<<i))==0;
                btn(m,7+i*18,35,18,used?(enabled?"开":"关"):"·",used?i:-1,used&&enabled);
            }
            line(m,flag(0)?"货舱 "+(a[3]*9)+" 格 · 灰色格仅可取出":"安装物品仓模块后可存货",8,140,INK);
        }else{
            line(m,"遥控器  /  连接中",11,12,GREEN);line(m,"位置  "+coord(67),11,34,PAPER);
            line(m,"返航  "+coord(42),11,49,PAPER);line(m,"目标  "+coord(47),11,64,PAPER);
            line(m,"小键盘 8 / 2 / 4 / 6 平移",11,92,FOG);
            line(m,"9 / 3 升降 · 5 慢速",11,107,FOG);line(m,"小键盘 . 切换机载镜头",11,122,FOG);
        }
        String[] tabs={"机体","飞行","作业","扫描"};
        for(int i=0;i<4;i++)btn(m,179+32*i,8,32,tabs[i],8+i,a[0]==i);
        line(m,"电量 "+a[5]+"/"+CAPACITY[a[2]],182,29,GOLD);line(m,"耐久 "+a[6]+"/"+HP[a[3]],182,42,PAPER);
        if(a[0]==0){
            line(m,"芯片 "+a[1]+"    核心 "+a[2],182,60,FOG);line(m,"外壳 "+a[3]+"    引擎 "+a[4],182,74,FOG);
            line(m,"预估续航 "+menu.number(80)+" 秒",182,90,PAPER);line(m,"经验 "+menu.number(12),182,105,GREEN);
            if(local){
                String name="无人机";
                net.minecraft.entity.Entity entity=field_230706_i_.field_71441_e.func_73045_a(menu.id);
                if(entity!=null&&entity.func_145818_k_())name=entity.func_200201_e().getString();
                btn(m,182,120,123,editing?fit(text+"_",112):"改名 "+name,128,editing);
                btn(m,182,138,60,"全开",101,false);btn(m,244,138,61,"全关",102,false);
                btn(m,182,155,60,"提取经验",menu.number(12)>0?38:-1,false);btn(m,244,155,61,"回收机体",100,false);
                btn(m,182,172,60,"乘坐",flag(11)?103:-1,false);btn(m,244,172,61,a[85]>0?"放下":"载动物",a[85]>0?39:flag(12)?105:-1,false);
                line(m,"模块下方可单独启停",182,197,FOG);
            }else{line(m,"遥控时只可调整飞行",182,132,FOG);line(m,"靠近机体后管理物品",182,147,FOG);}
        }else if(a[0]==1){
            String[] mode={"悬停","跟随","手动","目标","返航"};
            for(int n=0;n<5;n++)btn(m,181+n*25,59,25,mode[n],n==1&&!flag(3)||n==2&&!flag(1)||n==3&&a[49]==-999?-1:12+n,a[7]==n);
            line(m,"油门 "+a[8]+"%  "+a[84]/10.0+" 格/秒",182,81,PAPER);
            for(int n=0;n<=20;n++){rect(m,181+n*6,96,5,9,n<=a[8]/5?GREEN:0x46636b);hitboxes.add(new int[]{181+n*6,96,6,10,17+n});}
            btn(m,182,113,61,"设返航点",40,false);btn(m,245,113,60,"放下载荷",39,false);
            line(m,"航点 "+Math.max(0,a[23]+1)+" / "+a[22],182,137,GOLD);
            btn(m,182,153,40,"记录",flag(2)?43:-1,false);btn(m,224,153,40,"撤销",a[22]>0?44:-1,false);btn(m,266,153,40,"清空",a[22]>0?104:-1,false);
            btn(m,182,172,61,"巡航",flag(2)&&a[22]>0?42:-1,false);btn(m,245,172,60,"循环",flag(2)?41:-1,a[18]>0);
            line(m,"副手拿纸可标记航点",182,198,FOG);
        }else if(a[0]==2){
            line(m,"采掘等级 "+a[19],182,60,GOLD);line(m,"起 "+coord(52),182,75,PAPER);line(m,"止 "+coord(57),182,89,PAPER);
            btn(m,182,105,60,"第一角",a[19]>0?45:-1,false);btn(m,245,105,60,"第二角",a[19]>0?46:-1,false);
            btn(m,182,122,123,a[20]>0?"停止 · 余 "+menu.number(82):"开始矿区采掘",a[19]>0&&a[59]!=-999?47:-1,a[20]>0);
            line(m,"副手红石，右键选起点",182,144,FOG);line(m,"潜行右键设另一角",182,157,FOG);
            line(m,"装甲 "+a[76]+"   武器 "+a[77],182,177,PAPER);
            btn(m,182,194,123,a[21]!=0?"主动防御":"被动防御",48,a[21]!=0);
        }else{
            line(m,"扫描半径 "+a[16],182,59,FOG);
            for(int n=0;n<a[17];n++){rect(m,182+10*n,72,9,9,n<a[16]?GREEN:0x46636b);hitboxes.add(new int[]{182+10*n,72,10,10,50+n});}
            boolean scan=flag(6)||flag(7)||flag(8);
            if(a[89]==1&&scan){
                if(menu.number(92)==0)line(m,"范围内暂无目标",182,92,FOG);
                for(int i=0;i<DronesSurvey.ROWS;i++){
                    int id=menu.number(92+i*4);if(id==0)break;
                    String count="×"+menu.number(94+i*4);
                    int width=field_230712_o_.func_78256_a(count);
                    line(m,fit(DronesSurvey.name(id),118-width),182,86+i*14,id<0?GOLD:PAPER);
                    line(m,count,304-width,86+i*14,GREEN);
                }
                btn(m,182,184,28,"<",a[90]>0?107:-1,false);
                btn(m,277,184,28,">",a[90]+1<a[91]?108:-1,false);
                line(m,(a[90]+1)+" / "+a[91],221,187,FOG);
            }else{
                line(m,flag(7)?"敌对 "+a[72]+"  动物 "+a[73]:flag(6)?"动物 "+a[73]:"未装生物扫描",182,88,PAPER);
                line(m,(flag(7)?"玩家 "+a[74]+"  ":"")+(flag(8)?"矿石 "+a[75]:""),182,102,PAPER);
                if(flag(8))line(m,fit("矿 "+coord(62),122),182,116,GOLD);
                line(m,flag(4)?"镜头俯仰 "+a[14]+"°":"未装相机模块",182,132,FOG);
                if(flag(4)){
                    for(int n=0;n<35;n++){
                        rect(m,185+n*3,147,3,9,n==17+a[14]/5?GOLD:0x507379);hitboxes.add(new int[]{185+n*3,147,3,9,62+n});
                    }
                    for(int n=0;n<3;n++)btn(m,182+n*41,161,41,new String[]{"前视","俯瞰","后视"}[n],97+n,a[15]==n);
                }
                line(m,"热能 "+(a[88]>0?"开":"关")+"   太阳能 "+(a[87]>0?"开":"关"),182,184,FOG);
            }
            btn(m,182,202,123,!scan?"未装扫描模块":a[89]==1?"返回总览":"按种类查看数量",scan?106:-1,a[89]==1);
        }
    }
    @Override protected void func_230451_b_(MatrixStack m,int x,int y){
        hitboxes.clear();icons.clear();
        if(menu.kind==0)table(m);else if(menu.kind==2)paint(m);else console(m);
    }
    @Override public void func_230430_a_(MatrixStack m,int x,int y,float partial){
        func_230446_a_(m);super.func_230430_a_(m,x,y,partial);func_230459_a_(m,x,y);
        int[] n=hit(x,y);if(n!=null&&n.length==6)func_230457_a_(m,icons.get(n[5]),x,y);
    }
}
