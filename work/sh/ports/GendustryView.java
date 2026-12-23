package jurassic.ports;

import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import genetics.api.mutation.IMutation;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid="gendustry",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class GendustryView extends ContainerScreen<GendustryMenu>{
    @SubscribeEvent public static void colors(net.minecraftforge.client.event.ColorHandlerEvent.Item e){
        for(int i=0;i<16;i++){
            String id=GendustryBeePlugin.IDS[i];final int rgb=GendustryBeePlugin.RGB[i];
            for(String type:new String[]{"honey_comb_","honey_drop_"}){
                net.minecraft.item.Item item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation("gendustry",type+id));
                if(item!=null)e.getItemColors().func_199877_a((s,index)->index==0?0xe8d56a:rgb,item);
            }
        }
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event){
        event.enqueueWork(()->{
            net.minecraft.client.gui.ScreenManager.func_216911_a(GendustryMenu.TYPE.get(),GendustryView::new);
            for(GendustryMedia.Liquid type:GendustryMedia.TYPES){
                net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(type.still.get(),net.minecraft.client.renderer.RenderType.func_228645_f_());
                net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(type.flowing.get(),net.minecraft.client.renderer.RenderType.func_228645_f_());
            }
        });
    }
    final GendustryMenu menu;
    final ResourceLocation sheet;
    final int[] v;
    final List<int[]> targets=new ArrayList<>();
    final Map<Integer,String> names=new HashMap<>();
    final Map<Integer,ItemStack> icons=new HashMap<>();
    ItemStack first=ItemStack.field_190927_a,second=ItemStack.field_190927_a;
    final String[] messages={"工作中","等待原料","需要实验器皿","储液不足","请取走产物","已暂停","电量不足","请检查模板或个体","无可用组合","请选择结果","处理完成"};
    private static final String[] REDSTONE={"始终运行","通电运行","断电运行","始终停止"};
    private static final String[] TEMPERATURE={"未知","冰寒","寒冷","适中","温暖","炎热","酷热"};
    private static final String[] HUMIDITY={"干燥","适中","潮湿"};
    static final int PAPER=0xeaf7f5,GRAY=0xadc4c9,MINT=0x74e5b4,GOLD=0xffd179,INK=0x243037;
    GendustryView(GendustryMenu m,PlayerInventory inv,ITextComponent title){
        super(m,inv,title);menu=m;v=m.v;sheet=new ResourceLocation("gendustry","textures/gui/"+m.machine+".png");field_146999_f=314;field_147000_g=217;
    }
    void box(MatrixStack m,int x,int y,int w,int h,int c){if(w>0&&h>0)func_238467_a_(m,x,y,x+w,y+h,0xff000000|c);}
    void line(MatrixStack m,int x,int y,String s,int color){field_230712_o_.func_238421_b_(m,s,x,y,color);}
    int scale(int current,int total,int length){return total==0?0:(int)Math.min(length,(long)Math.max(0,current)*length/total);}
    void liquid(MatrixStack m,int x,int y,int key,int color){
        int height=scale(v[key]&65535,v[key+1]&65535,58);
        box(m,x,y+58-height,16,height,color);
        for(int j=0;j<10;j++)box(m,x,y+j*6,7,1,0x773f34);
    }
    @Override protected void func_230450_a_(MatrixStack m,float tick,int mouseX,int mouseY){
        int x=field_147003_i,y=field_147009_r;
        box(m,x,y,314,217,0x12242a);box(m,x+1,y+1,312,215,0x869fa1);
        box(m,x+2,y+2,310,213,INK);box(m,x+178,y+3,133,189,0x19292f);
        RenderSystem.color4f(1,1,1,1);
        field_230706_i_.func_110434_K().func_110577_a(sheet);
        func_238474_b_(m,x,y,0,0,176,menu.adv?188:166);
        int h=scale(menu.value(0),menu.value(2),58);box(m,x+8,y+77-h,16,h,0xdb563a);
        if(menu.tanks()){
            boolean rep=menu.machine.equals("replicator");
            liquid(m,x+(rep||menu.machine.startsWith("mutatron")?32:152),y+19,14,rep||menu.machine.equals("extractor")?0x63acd7:menu.machine.equals("liquifier")?0xe4bb83:0x8bc267);
            if(rep)liquid(m,x+56,y+19,16,0xe4bb83);
        }
        if(menu.hive){box(m,x+68,y+40,39,38,0xc6c6c6);box(m,x+68,y+44,39,4,0x566269);box(m,x+68,y+44,scale(v[10],100,39),4,0x1e918f);}
        for(int i=0;i<menu.size;i++){
            Slot s=menu.func_75139_a(i);if(s.field_75223_e<0)continue;
            int a=x+s.field_75223_e,b=y+s.field_75221_f;
            if(s.field_75223_e>175||s.field_75221_f>165){
                box(m,a-1,b-1,18,18,0xd5e1e0);box(m,a-1,b-1,17,17,0x415054);box(m,a,b,16,16,0x879697);
            }
        }
    }
    void button(MatrixStack m,int x,int y,int w,String title,int code){
        targets.add(new int[]{x,y,w,14,code});box(m,x,y,w,14,0x4e6b70);box(m,x+1,y+1,w-2,12,0x345158);
        line(m,x+(w-field_230712_o_.func_78256_a(title))/2,y+3,title,PAPER);
    }
    void options(){
        ItemStack a=menu.inv.func_70301_a(0),b=menu.inv.func_70301_a(1);
        if(ItemStack.func_77989_b(first,a)&&ItemStack.func_77989_b(second,b))return;
        first=a.func_77946_l();second=b.func_77946_l();names.clear();icons.clear();
        try{
            for(IMutation option:GendustryGenes.options(null,first,second)){
                int key=option.getResultingSpecies().getRegistryName().toString().hashCode()&32767;
                names.put(key,option.getResultingSpecies().getDisplayName().getString());
                icons.put(key,GendustryGenes.mutate(first,option));
            }
        }catch(RuntimeException ignored){}
    }
    String label(int n){
        if(menu.hive)return n==0?"蜂王或公主蜂":n==1?"雄蜂":n<9?"升级卡":"蜂箱产物";
        switch(n){
            case 0:return menu.machine.equals("transposer")?"样本或已有模板":menu.machine.equals("replicator")?"完整模板":menu.machine.startsWith("mutatron")?"公主蜂或树苗":"原料";
            case 1:switch(menu.machine){case "sampler":return "空白样本";case "transposer":return "空白样本或目标模板";case "imprinter":return "已写入的模板";default:return "雄蜂或花粉";}
            case 2:return "实验器皿 · 消耗概率 "+v[10]+"%";
            case 3:return "产物";
            case 4:return "待装或待倒的容器";
            case 5:return "返回的容器";
            default:return "红石粉或红石块";
        }
    }
    @Override protected void func_230451_b_(MatrixStack m,int mx,int my){
        targets.clear();
        line(m,8,6,field_230704_d_.getString(),INK);
        line(m,186,9,messages[Math.max(0,Math.min(10,v[8]))],v[8]==0||v[8]==10?MINT:GOLD);
        line(m,186,26,menu.value(0)+" / "+menu.value(2)+" FE",PAPER);
        box(m,186,39,116,4,0x405862);box(m,186,39,scale(menu.value(0),menu.value(2),116),4,0xe57040);
        if(menu.hive){
            button(m,236,6,66,REDSTONE[v[14]&3],3);
            line(m,186,50,"负载 "+v[9]+" FE/t",PAPER);
            line(m,186,65,"蜂群进度 "+v[10]+"%",MINT);
            line(m,186,80,"温度 "+TEMPERATURE[v[11]]+"  湿度 "+HUMIDITY[v[12]],GRAY);
            if(v[13]>0&&v[13]<=forestry.core.errors.EnumErrorCode.values().length){
                String text=new TranslationTextComponent(forestry.core.errors.EnumErrorCode.values()[v[13]-1].getUnlocalizedDescription()).getString();
                line(m,186,94,field_230712_o_.func_238412_a_(text,117),GOLD);
            }
            line(m,186,108,"产物暂存",GRAY);line(m,141,179,"升级",MINT);
        }else{
            button(m,261,6,41,v[11]==1?"继续":"暂停",0);
            line(m,186,50,"进度 "+scale(menu.value(4),menu.value(6),100)+"%   "+v[9]+" FE/t",PAPER);
            box(m,186,63,116,4,0x405862);box(m,186,63,scale(menu.value(4),menu.value(6),116),4,MINT);
            line(m,186,72,"每次 "+menu.value(6)+" FE",GRAY);
            if(menu.tanks()){
                String type=menu.machine.equals("liquifier")?"蛋白液":menu.machine.equals("replicator")||menu.machine.equals("extractor")?"液态 DNA":"诱变剂";
                line(m,186,88,type+" "+(v[14]&65535)+" mB",MINT);
                if(v[17]!=0)line(m,186,102,"蛋白液 "+(v[16]&65535)+" mB",GOLD);
                else if(v[18]>0)line(m,186,102,"本次产出 "+v[18]+" mB",GRAY);
                if(menu.machine.equals("extractor"))line(m,215,119,"回收样本",GRAY);
                line(m,186,146,"容器    返回",GRAY);line(m,214,165,"→",MINT);
            }else{
                line(m,186,91,"器皿消耗 "+v[10]+"%",GRAY);
                line(m,186,108,menu.machine.equals("sampler")?"取样会消耗一个个体":menu.machine.equals("imprinter")?"保留模板，替换性状":"保留母版，写入副本",GOLD);
            }
            line(m,277,146,"充电",GOLD);
            if(menu.adv){
                options();
                button(m,6,86,16,"<",1);button(m,40,86,16,">",2);line(m,25,89,""+(v[19]+1),INK);
                for(int i=0;i<6&&i+v[19]*6<v[13];i++){
                    int x=62+18*i;int hash=v[20+i];boolean chosen=v[12]==v[19]*6+i+1;
                    box(m,x,85,16,16,chosen?MINT:0x697c81);targets.add(new int[]{x,85,16,16,10+i});
                    if(icons.containsKey(hash))field_230706_i_.func_175599_af().func_180450_b(icons.get(hash),x,85);
                    else line(m,x+4,89,""+(i+1),PAPER);
                }
                line(m,186,118,"候选 "+v[13]+"    已选 "+(v[12]==0?"无":v[12]),GOLD);
            }
        }
        String help=Gendustry.msg("use."+menu.machine).getString();
        line(m,8,201,field_230712_o_.func_238412_a_(help,298),PAPER);
    }
    int hit(double x,double y){
        x-=field_147003_i;y-=field_147009_r;
        for(int[] t:targets)if(x>=t[0]&&x<t[0]+t[2]&&y>=t[1]&&y<t[1]+t[3])return t[4];
        return -1;
    }
    @Override public boolean func_231044_a_(double x,double y,int b){
        int code=hit(x,y);
        if(code>=0&&b==0&&field_230706_i_.field_71442_b!=null){field_230706_i_.field_71442_b.func_78756_a(menu.field_75152_c,code);return true;}
        return super.func_231044_a_(x,y,b);
    }
    @Override public void func_230430_a_(MatrixStack m,int x,int y,float tick){
        func_230446_a_(m);super.func_230430_a_(m,x,y,tick);func_230459_a_(m,x,y);
        int code=hit(x,y);
        if(code==3)func_238652_a_(m,new StringTextComponent("红石控制，点击切换到"+REDSTONE[(v[14]+1)&3]),x,y);
        if(code>=10)func_238652_a_(m,new StringTextComponent(names.getOrDefault(v[20+code-10],"结果 "+(v[19]*6+code-9))),x,y);
        for(int i=0;i<menu.size;i++){
            Slot slot=menu.func_75139_a(i);if(slot.func_75216_d())continue;
            int dx=x-field_147003_i-slot.field_75223_e,dy=y-field_147009_r-slot.field_75221_f;
            if(dx>=0&&dx<16&&dy>=0&&dy<16)func_238652_a_(m,new StringTextComponent(label(i)),x,y);
        }
    }
}

