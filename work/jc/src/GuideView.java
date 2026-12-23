package local.jurassic;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.entity.Entity;
import net.minecraft.potion.Effects;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import static local.jurassic.Jurassic.*;

final class GuideView extends Screen {
    static final ResourceLocation PAPER=new ResourceLocation(ID,"textures/field_guide/background.png");
    final List<String[]> pages=new ArrayList<>();
    Dino subject;
    int page;
    GuideView(Dino d){super(new StringTextComponent("侏罗纪野外手册"));subject=d;}
    static void open(int id){
        Minecraft mc=Minecraft.func_71410_x();if(mc.field_71441_e==null)return;
        Entity entity=mc.field_71441_e.func_73045_a(id);
        if(id<0||entity instanceof Dino)mc.func_147108_a(new GuideView(id<0?null:(Dino)entity));
    }
    @Override public boolean func_231177_au__(){return false;}
    @Override protected void func_231160_c_(){
        pages.clear();
        if(subject!=null){
            pages.add(null);
            String name=new TranslationTextComponent("entity."+ID+"."+subject.k.id).getString();
            String text=new TranslationTextComponent("guide."+ID+"."+subject.k.id).getString();
            List<String> lines=split(text,98);
            for(int start=0;start<lines.size();start+=22){
                int n=(Math.min(22,lines.size()-start)+1)/2;
                pages.add(new String[]{name,join(lines,start,n),"物种笔记",join(lines,start+n,n)});
            }
        }
        pages.add(new String[]{"发掘与清洗","侏罗纪和白垩纪的化石多在 Y 38 至 59 出现。先用石膏绷带包裹，再挖下送入清洗站。一桶水可洗八份。","收集组织","研磨骨骼、蛋化石、植物化石或硅化木。普通化石可能只留下燧石或骨粉。新鲜骨骼一定能得到软组织。"});
        pages.add(new String[]{"提取和测序","琥珀或鲜肉用提取机，软组织用测序仪。两者都消耗空白光盘。蚜虫琥珀里保存的是植物样本。","合成 DNA","在组合机中合并同物种光盘。品质满 100% 后，配合空试管和 DNA 基础材料进行合成。用过的母盘会返还。"});
        pages.add(new String[]{"孵化恐龙","把合成 DNA、培养皿和空注射器放入胚胎机。用鸡蛋钙化，再配合泥煤苔孵化。每个蛋槽可独立调温，超过 50 为雄性。","复原植物","熔炼江蓠，制作琼脂培养皿。用空注射器右键植物取细胞，加入培养皿。搭配植物 DNA 和空注射器，在胚胎机得到愈伤组织，种入耕地。"});
        pages.add(new String[]{"放生与指令","拿着幼体在开阔地放生，潜行可保留野性。霸王龙和腕龙不会认主。空手右键向已认主的恐龙下达指令，成年后潜行右键可查看驮包。","饲养和观察","喂食机上排放肉，下排放植物。不要堵住出口。围栏内留出可步行抵达的浅水岸。手持本书右键恐龙查看状态，指向图标可读说明。"});
        pages.add(new String[]{"实验室操作","手持原料右键单件加工，耗材从背包扣除。空手右键取回成品。潜行空手右键可随时查看机器队列。","自动输送","上方输入原料，侧面输入耗材，下方取出成品。合成仪可切换母盘返回原料槽以连续合成。测序仪支持三路并行，孵化器支持五路。"});
        page=Math.min(page,pages.size()-1);
    }
    static String join(List<String> lines,int start,int n){
        if(start>=lines.size())return "";
        return String.join("\n",lines.subList(start,Math.min(start+n,lines.size())));
    }
    List<String> split(String text,int width){
        List<String> lines=new ArrayList<>();
        for(String para:text.split("\n",-1)){
            StringBuilder line=new StringBuilder();int size=0;
            for(int i=0;i<para.length();){
                int code=para.codePointAt(i);String c=new String(Character.toChars(code));i+=c.length();
                if(Character.isDigit(code)){
                    int start=i;
                    while(i<para.length()&&"0123456789-~".indexOf(para.charAt(i))>=0&&i-start<7)i++;
                    c+=para.substring(start,i);
                }
                int n=field_230712_o_.func_78256_a(c);
                if(size+n>width&&line.length()>0){
                    if("。,，、！；：？.?!）”".contains(c)&&line.length()>1){
                        char prev=line.charAt(line.length()-1);
                        lines.add(line.substring(0,line.length()-1));line.setLength(0);line.append(prev);
                        size=field_230712_o_.func_78256_a(line.toString());
                    }else{lines.add(line.toString());line.setLength(0);size=0;}
                }
                line.append(c);size+=n;
            }
            lines.add(line.toString());
        }
        return lines;
    }
    int x(){return (field_230708_k_-256)/2;}
    int y(){return (field_230709_l_-192)/2;}
    void print(MatrixStack m,String s,int dx,int dy,int color){field_230712_o_.func_238421_b_(m,s,x()+dx,y()+dy,color);}
    void bar(MatrixStack m,String title,int dy,int amount,int maximum,int color,String detail){
        int a=x()+145,b=y()+dy;
        print(m,title,145,dy,0x342619);print(m,detail,184,dy,0x362918);
        func_238467_a_(m,a,b+12,a+94,b+18,0xff604a38);
        func_238467_a_(m,a+1,b+13,a+93,b+17,0xffd1bc92);
        func_238467_a_(m,a+1,b+13,a+1+Math.min(92,Math.max(0,92*amount/Math.max(1,maximum))),b+17,color);
    }
    String animal(MatrixStack m,int mx,int my){
        Dino d=subject;Life l=d.life;int state=l.get(Dino.VITAL);
        int food=state&127,water=state>>7&127,quality=state>>14&127;
        float health=d.func_110143_aJ(),max=d.func_110138_aP();
        String shortName=new TranslationTextComponent("entity."+ID+"."+d.k.id).getString();
        print(m,shortName,16,12,0x553518);
        print(m,(l.dead()?"遗骸":Life.STAGES[l.stage()])+"  /  "+(l.has(Life.MALE)?"雄性":"雌性"),16,26,0x3b3924);
        print(m,"个体记录",145,12,0x553518);
        bar(m,"生命",34,Math.round(health),Math.round(max),0xffa43c2a,Math.round(health)+"/"+Math.round(max));
        bar(m,"能量",59,food,100,0xff8a9f35,food+"%");
        bar(m,"水分",84,water,100,0xff3e8993,water+"%");
        bar(m,"成长",109,l.get(Dino.GROWN),1000,0xffcb8839,(l.get(Dino.GROWN)/10)+"%");
        print(m,"基因品质 "+quality+"%",145,136,0x38422e);
        print(m,d.func_184212_Q().func_187225_a(Dino.SEQUENCE),145,150,0x554331);
        int size=(int)(46/Math.max(.36,Math.max(d.func_213302_cg(),d.func_213311_cf())));
        InventoryScreen.func_228187_a_(x()+65,y()+104,Math.max(4,size),Math.max(-85,Math.min(85,x()+65-mx)),Math.max(-36,Math.min(36,y()+78-my)),d);
        print(m,"年龄 "+Math.round(Life.DAYS[l.key]*l.fraction())+" 天",23,116,0x4a3726);
        Map<String,String> flags=new LinkedHashMap<>();
        flags.put(d.k.carnivore?"carnivorous":"herbivorous",d.k.carnivore?"肉食":"植食");
        flags.put(d.k==Kind.DILOPHOSAURUS?"nocturnal":"diurnal",d.k==Kind.DILOPHOSAURUS?"夜间活动":"白天活动");
        if((state&1<<21)!=0)flags.put("tamed","已认主");
        if((state&1<<22)!=0)flags.put("flocking","随群活动");
        if((state&1<<23)!=0)flags.put("scared","正在逃离威胁");
        if((state&1<<24)!=0)flags.put(d.k.carnivore?"hunting":"angry",d.k.carnivore?"正在捕猎":"正在还击");
        if(d.func_70086_ai()<200)flags.put("drowning","缺氧");
        if(l.has(Life.SLEEP))flags.put("sleepy","正在睡觉");
        if(health<max*.3f)flags.put("low_health","生命值过低");
        if((state&1<<25)!=0)flags.put("hungry","正在寻找食物");
        if(water<34)flags.put("thirsty","缺水");
        if(d.func_70644_a(Effects.field_76436_u))flags.put("poisoned","中毒");
        String tip=null;int i=0;
        for(Map.Entry<String,String> f:flags.entrySet()){
            int u=x()+17+i%6*16,v=y()+132+i/6*16;i++;
            RenderSystem.color4f(1,1,1,1);RenderSystem.enableBlend();
            field_230706_i_.func_110434_K().func_110577_a(new ResourceLocation(ID,"textures/field_guide/status/"+f.getKey()+".png"));
            func_238463_a_(m,u,v,0,0,16,16,16,16);
            if(mx>=u&&mx<u+16&&my>=v&&my<v+16)tip=f.getValue();
        }
        return tip;
    }
    int button(int mx,int my){
        int u=mx-x(),v=my-y();
        if(v<179||v>=192)return 0;
        return u>=18&&u<41&&page>0?-1:u>=215&&u<238&&page<pages.size()-1?1:0;
    }
    @Override public boolean func_231044_a_(double x,double y,int b){
        int delta=button((int)x,(int)y);if(b==0&&delta!=0){page+=delta;return true;}
        return super.func_231044_a_(x,y,b);
    }
    @Override public boolean func_231046_a_(int key,int scan,int mods){
        if(key==263||key==262){page=Math.max(0,Math.min(pages.size()-1,page+(key==263?-1:1)));return true;}
        return super.func_231046_a_(key,scan,mods);
    }
    @Override public void func_230430_a_(MatrixStack m,int mx,int my,float partial){
        func_230446_a_(m);
        RenderSystem.enableBlend();RenderSystem.color4f(1,1,1,1);field_230706_i_.func_110434_K().func_110577_a(PAPER);
        func_238474_b_(m,x(),y(),0,0,256,179);
        if(page>0)func_238474_b_(m,x()+18,y()+179,button(mx,my)==-1?23:0,207,23,13);
        if(page+1<pages.size())func_238474_b_(m,x()+215,y()+179,button(mx,my)==1?23:0,194,23,13);
        func_238471_a_(m,field_230712_o_,(page+1)+" / "+pages.size(),x()+128,y()+181,0xffecce);
        String[] content=pages.get(page);String tip=null;
        if(content==null)tip=animal(m,mx,my);
        else for(int i=0;i<2;i++){
            int left=16+129*i;print(m,content[2*i],left,15,0x663919);int y=36;
            String text=content[2*i+1];
            List<String> lines=text.indexOf('\n')>=0?Arrays.asList(text.split("\n")):split(text,98);
            for(String s:lines){print(m,s,left,y,0x382e20);y+=11;}
        }
        if(tip!=null)func_238652_a_(m,new StringTextComponent(tip),mx,my);
    }
}

