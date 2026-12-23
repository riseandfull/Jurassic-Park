package jurassic.local;
import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screen.inventory.*;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;
import static jurassic.local.Cyberware.*;
import static jurassic.local.CyberwareAnatomy.*;

final class CyberwareClinicView extends ContainerScreen<CyberwareClinic>{
    static final int PAPER=0xe2ece8,MUTED=0xabc5cc,INK=0x1b3136,GOLD=0xffd585,RED=0xff8e77,AQUA=0x81e7d3;
    static final ResourceLocation SHEET=new ResourceLocation(ID,"textures/gui/surgery.png");
    final CyberwareClinic menu;final int[] v;
    final List<int[]> boxes=new ArrayList<>();
    final List<ItemStack> tips=new ArrayList<>();
    CyberwareClinicView(CyberwareClinic m,PlayerInventory inv,ITextComponent title){
        super(m,inv,title);menu=m;v=m.view;field_146999_f=314;field_147000_g=232;
    }
    void rect(MatrixStack m,int x,int y,int w,int h,int c){func_238467_a_(m,x,y,x+w,y+h,0xff000000|c);}
    void line(MatrixStack m,String s,int x,int y,int c){field_230712_o_.func_238421_b_(m,s,x,y,c);}
    void target(int x,int y,int w,int h,int id,ItemStack tip){
        boxes.add(new int[]{x,y,w,h,id,tips.size()});tips.add(tip);
    }
    void btn(MatrixStack m,int x,int y,int w,String name,int id,boolean on){
        rect(m,x,y,w,14,0x112025);rect(m,x,y,w-1,13,on?AQUA:id<0?0x344246:0x425a64);
        line(m,name,x+(w-field_230712_o_.func_78256_a(name))/2,y+3,on?INK:id<0?0x879799:PAPER);
        if(id>=0)target(x,y,w,14,id,ItemStack.field_190927_a);
    }
    int[] hit(double x,double y){
        x-=field_147003_i;y-=field_147009_r;
        for(int[] t:boxes)if(x>=t[0]&&x<t[0]+t[2]&&y>=t[1]&&y<t[1]+t[3])return t;
        return null;
    }
    @Override public boolean func_231044_a_(double x,double y,int b){
        int[] z=hit(x,y);
        if(z!=null&&z[4]>=0&&b==0&&field_230706_i_.field_71442_b!=null)
            field_230706_i_.field_71442_b.func_78756_a(menu.field_75152_c,z[4]);
        return true;
    }
    boolean planned(String k){int i=menu.keys.indexOf(k);return i>=0&&v[56+i]>0;}
    int previewMask(){
        int mask=v[7];
        if(!planned("synth_skin")){
            for(int i:new int[]{0,2,8,9,10,11})if(planned(EQUIV[i]))mask|=1<<(12+i);
            if(planned("muscles"))mask|=1<<24;
        }
        return mask;
    }
    @Override protected void func_230450_a_(MatrixStack m,float tick,int mx,int my){
        int x=field_147003_i,y=field_147009_r;
        rect(m,x,y,314,232,0x101b1f);rect(m,x+1,y+1,312,230,0x90a0a4);
        rect(m,x+3,y+3,308,226,0x1e2f35);
        RenderSystem.color4f(1,1,1,1);field_230706_i_.func_110434_K().func_110577_a(SHEET);
        func_238474_b_(m,x,y+10,0,0,176,222);
        rect(m,x+2,y+3,172,134,0x24383d);
        rect(m,x+54,y+20,68,110,0x182a30);
        for(int i=0;i<5;i++)rect(m,x+56,y+30+i*22,64,1,0x2b4046);
        net.minecraft.entity.player.PlayerEntity player=field_230706_i_.field_71439_g;
        if(player!=null){
            Integer saved=CyberwareDisplay.visuals.put(player,previewMask());
            try{InventoryScreen.func_228187_a_(x+88,y+121,43,x+88-mx,y+60-my,player);}
            finally{if(saved==null)CyberwareDisplay.visuals.remove(player);else CyberwareDisplay.visuals.put(player,saved);}
        }
        for(int i=0;i<36;i++){
            int a=x+menu.func_75139_a(i).field_75223_e,b=y+menu.func_75139_a(i).field_75221_f;
            Item it=menu.func_75139_a(i).func_75211_c().func_77973_b();
            rect(m,a-1,b-1,18,18,i+1==v[4]?GOLD:0xe7eceb);rect(m,a-1,b-1,17,17,0x39464c);
            rect(m,a,b,16,16,it instanceof Implant||it instanceof Native?0x477f78:0x828a8c);
        }
    }
    void row(MatrixStack m,int row,ItemStack item,int was,int now,int id){
        int y=49+row*18;
        rect(m,181,y,125,17,now!=was?0x3c4b42:0x2b4046);
        RenderSystem.color4f(1,1,1,1);field_230706_i_.func_175599_af().func_180450_b(item,182,y);
        String label=field_230712_o_.func_238412_a_(item.func_200301_q().getString(),76);
        line(m,label,201,y+4,now>0?PAPER:MUTED);
        line(m,now!=was?was+">"+now:now==0?"—":"×"+now,284,y+4,now!=was?GOLD:now==0?MUTED:AQUA);
        target(181,y,125,17,now>0?id:-1,item);
    }
    @Override protected void func_230451_b_(MatrixStack m,int mx,int my){
        boxes.clear();tips.clear();int tab=v[0];
        line(m,"义体手术台",7,7,PAPER);
        line(m,"精华 "+((v[100]<<16)|(v[5]&65535))+" → "+((v[101]<<16)|(v[6]&65535)),88,7,((v[101]<<16)|(v[6]&65535))<((v[103]<<16)|(v[102]&65535))?RED:AQUA);
        for(int i=0;i<12;i++){
            int x=i<6?7:126,y=23+i%6*18;boolean danger=false;
            for(int j=0;j<12;j++)if(group(j)==i&&(v[7]&1<<j)!=0)danger=true;
            btn(m,x,y,43,SECTION[i],88+i,i==tab);
            if(danger)rect(m,x,y,3,13,RED);
        }
        line(m,SECTION[tab]+"  ·  预览",181,9,GOLD);
        int charge=(v[9]&65535)|(v[10]<<16),cap=(v[11]&65535)|(v[12]<<16);
        line(m,"电量 "+charge+"/"+cap,181,23,PAPER);
        line(m,"背包添加 · 点已装项移除",181,36,MUTED);
        int row=0;
        for(int i=0;i<12;i++)if(group(i)==tab)row(m,row++,new ItemStack(NATIVE.get(i).get()),(v[13]>>i)&1,(v[14]>>i)&1,76+i);
        for(String k:KEYS[tab].split(" ")){
            int i=menu.keys.indexOf(k);if(i>=0)row(m,row++,stack(k),v[16+i],v[56+i],36+i);
        }
        for(int i=0;i<36;i++)target(menu.func_75139_a(i).field_75223_e-1,menu.func_75139_a(i).field_75221_f-1,18,18,i,ItemStack.field_190927_a);
        String[] response={"","前置、互斥或数量不符","请先卸下附属件","设备或物品有变，已取消","已完成部件更换","本次手术已取消","缺关键部位，再按会致命"};
        String status=v[3]==0?(v[7]!=0?"有原生部位缺失":((v[101]<<16)|(v[6]&65535))<((v[103]<<16)|(v[102]&65535))?"精华偏低，有排斥风险":v[97]==0&&v[96]>0?"无自主供能，请及时充电":"已选 "+v[1]+" 项"):response[Math.min(6,v[3])];
        line(m,status,181,178,v[3]==4?AQUA:v[3]>0||v[7]!=0||((v[101]<<16)|(v[6]&65535))<((v[103]<<16)|(v[102]&65535))?RED:GOLD);
        if(v[2]>0){
            rect(m,181,194,124,5,0x435258);rect(m,181,194,124*Math.min(v[2],80)/80,5,AQUA);
            btn(m,181,206,125,v[98]>0?"术后检查":"中止手术  "+v[2]+"/80",v[98]>0?-1:100,false);
        }else{
            btn(m,181,193,61,"撤销",v[1]>0?102:-1,false);btn(m,245,193,61,"清空",v[1]>0?100:-1,false);
            btn(m,181,210,125,v[3]==6?"确认风险并执行":"开始手术",v[1]>0?101:-1,v[1]>0&&v[3]!=6);
        }
    }
    @Override public void func_230430_a_(MatrixStack m,int x,int y,float t){
        func_230446_a_(m);super.func_230430_a_(m,x,y,t);func_230459_a_(m,x,y);
        int[] z=hit(x,y);if(z!=null&&!tips.get(z[5]).func_190926_b())func_230457_a_(m,tips.get(z[5]),x,y);
    }
}
