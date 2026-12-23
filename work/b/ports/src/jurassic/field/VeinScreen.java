package jurassic.field;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.*;
import static jurassic.field.Veins.*;
import static jurassic.field.VeinRules.*;

/** 模组菜单和 Ctrl + 重音键共用。联机世界只读服务端快照，设置走原命令权限。 */
final class VeinScreen extends Screen {
    static final String[] modes={"关闭","按住启用","松开启用","潜行启用","非潜行启用"};
    static final String[] names={"镐","斧","锹","锄","剪刀"};
    static final String[] numbers={"方块上限","半径","每刻方块数","额外饥饿","额外经验"};
    static final String[] switches={"任意工具","任意方块","识别模组工具","识别矿石标签","识别原木和树叶","识别树叶标签"};
    final Screen parent;
    CompoundNBT data;
    TextFieldWidget field;
    String query="",notice="";
    int tab,group,page=1,x,y,limit;
    boolean items;
    VeinScreen(Screen parent){super(new StringTextComponent("连锁采矿"));this.parent=parent;}
    static void activate(){ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY,()->(mc,p)->new VeinScreen(p));}
    static void receive(CompoundNBT n){
        Screen active=Minecraft.func_71410_x().field_71462_r;
        if(!(active instanceof VeinScreen))return;
        VeinScreen screen=(VeinScreen)active;
        if(screen.list()!=n.func_74762_e("list"))return;
        screen.data=n;screen.page=Math.max(1,n.func_74762_e("page"));screen.refresh();
    }
    boolean online(){return field_230706_i_.field_71439_g!=null;}
    int list(){return tab==2?group*2+(items?1:0):-1;}
    void request(){
        VeinSync.Query q=new VeinSync.Query(list(),page,query);
        if(online()){WIRE.sendToServer(q);return;}
        data=VeinSync.snapshot(null,q);
        refresh();
    }
    void refresh(){func_231158_b_(Minecraft.func_71410_x(),field_230708_k_,field_230709_l_);}
    void update(String k,String v){
        if(online())field_230706_i_.field_71439_g.func_71165_d("/veinminer "+k+" "+v);
        else {cfg.setProperty(k.equals("mode")?"preferredMode":k,v);save();}
        notice="";request();
    }
    Button add(int dx,int dy,int w,String title,Runnable action){
        return func_230480_a_(new Button(x+dx,y+dy,w,18,new StringTextComponent(title),b->action.run()));
    }
    void text(int dx,int dy,int w,String value){
        field=new TextFieldWidget(field_230712_o_,x+dx,y+dy,w,14,new StringTextComponent("输入值"));
        field.func_146203_f(128);field.func_146180_a(value);func_230481_d_(field);
    }
    void saveNumber(){
        try{
            int n=Integer.parseInt(field.func_146179_b().trim());
            if(n>MAX[limit]||n<(limit<2?-1:limit==2?1:0)||n==0&&limit<2)throw new NumberFormatException();
            update(LIMITS[limit],Integer.toString(n));
        }catch(NumberFormatException e){notice="§c请输入有效的整数";}
    }
    void adjust(String action,String id){
        if(!id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")){notice="§c请输入完整注册名，如 minecraft:iron_ore";return;}
        query="";page=1;
        update((items?"toollist":"blocklist")+" "+TOOLS[group]+" "+action,id);
    }
    @Override protected void func_231160_c_(){
        x=field_230708_k_/2-150;y=field_230709_l_/2-92;field=null;
        if(data==null){request();return;}
        boolean admin=data.func_74767_n("admin");
        String[] sections={"触发模式","采掘设置","工具和方块"};
        for(int i=0;i<3;i++){
            final int n=i;
            add(101*i,0,98,(tab==i?"§e":"")+sections[i],()->{
                tab=n;query="";page=1;notice="";
                if(n==2)request();else refresh();
            }).field_230693_o_=n!=2||online();
        }
        if(tab==0){
            for(int i=0;i<MODES.length;i++){
                final String mode=MODES[i];
                add(55,28+i*21,190,(mode.equals(data.func_74779_i("mode"))?"§a✓  ":"")+modes[i],()->update("mode",mode));
            }
        }else if(tab==1){
            for(int i=0;i<LIMITS.length;i++){
                final int j=i;
                add(0,25+21*i,148,(i==limit?"§e":"")+numbers[i]+"  "+data.func_74762_e(LIMITS[i]),()->{limit=j;notice="";refresh();});
            }
            for(int i=0;i<SWITCHES.length;i++){
                final String k=SWITCHES[i];boolean state=data.func_74767_n(k);
                add(152,25+21*i,148,switches[i]+(state?"  §a开":"  §c关"),()->update(k,""+!state)).field_230693_o_=admin;
            }
            text(2,132,86,""+data.func_74762_e(LIMITS[limit]));
            add(94,130,54,"应用",this::saveNumber).field_230693_o_=admin;
        }else{
            add(0,23,62,names[group]+"  ›",()->{group=(group+1)%TOOLS.length;page=1;query="";request();});
            add(65,23,55,items?"工具":"方块",()->{items=!items;page=1;query="";request();});
            text(125,25,130,query);
            add(260,23,40,"查找",()->{query=field.func_146179_b().trim();page=1;request();});
            for(int i=0;i<5;i++){
                final String id=data.func_74779_i("row"+i);if(id.isEmpty())break;
                add(0,44+20*i,247,field_230712_o_.func_238412_a_(id,238),()->field.func_146180_a(id));
                add(251,44+20*i,49,"移除",()->adjust("remove",id)).field_230693_o_=admin;
            }
            add(0,145,24,"‹",()->{page--;request();}).field_230693_o_=page>1;
            add(98,145,24,"›",()->{page++;request();}).field_230693_o_=page<data.func_74762_e("max");
            add(128,145,83,"加入名单",()->adjust("add",field.func_146179_b().trim())).field_230693_o_=admin;
            add(214,145,86,"恢复该项",()->adjust("reset",field.func_146179_b().trim())).field_230693_o_=admin;
        }
        add(201,168,99,"完成",this::func_231175_as__);
    }
    @Override public boolean func_231177_au__(){return false;}
    @Override public void func_231175_as__(){field_230706_i_.func_147108_a(parent);}
    @Override public void func_230430_a_(MatrixStack m,int mx,int my,float dt){
        func_230446_a_(m);
        func_238471_a_(m,field_230712_o_,"连锁采矿",x+150,y-16,0xffefbd);
        if(data==null){func_238471_a_(m,field_230712_o_,"正在读取服务器设置…",x+150,y+80,0xffffff);return;}
        String info=tab==0?(online()?"当前玩家 · Ctrl + 重音键打开":"本地世界默认模式 · 名单需进入世界后查看"):
            tab==1?(!data.func_74767_n("admin")?"仅管理员可修改采掘参数":limit<2?"-1 取消限制，其他值取正整数":limit==2?"每刻可采掘 1 至 1000 格":limit==3?"每单位每格额外消耗 0.025 消耗度":"每格额外消耗的经验点数"):
            "共 "+data.func_74762_e("total")+" 项，点击一行复制注册名";
        if(tab==2)func_238471_a_(m,field_230712_o_,page+" / "+data.func_74762_e("max"),x+61,y+150,0xffffff);
        func_238476_c_(m,field_230712_o_,notice.isEmpty()?info:notice,x,y+173,0xd4e1e8);
        super.func_230430_a_(m,mx,my,dt);if(field!=null)field.func_230430_a_(m,mx,my,dt);
    }
}
