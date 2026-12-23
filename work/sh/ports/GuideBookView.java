package jurassic.ports;
import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.*;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.*;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.settings.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import static jurassic.ports.GuideBookIndex.*;

@Mod.EventBusSubscriber(modid="guidebook",value=Dist.CLIENT)
public final class GuideBookView extends Screen{
    @Mod.EventBusSubscriber(modid="guidebook",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Bindings{
        @SubscribeEvent public static void setup(FMLClientSetupEvent event){
            ClientRegistry.registerKeyBinding(RECIPE);ClientRegistry.registerKeyBinding(USAGE);
        }
    }
    static final KeyBinding RECIPE=new KeyBinding("key.guidebook.recipe",KeyConflictContext.GUI,KeyModifier.SHIFT,InputMappings.Type.KEYSYM,82,"key.categories.guidebook");
    static final KeyBinding USAGE=new KeyBinding("key.guidebook.usage",KeyConflictContext.GUI,KeyModifier.SHIFT,InputMappings.Type.KEYSYM,85,"key.categories.guidebook");
    static final String[] TABS={"合成","烧炼","酿造","说明"};
    static final int RED=0x93381e,BROWN=0x5b331d;
    static GuideBookIndex cached;
    static Object recipes;
    static void clear(){cached=null;recipes=null;}
    static GuideBookIndex data(){
        Object active=Minecraft.func_71410_x().field_71441_e.func_199532_z();
        if(cached==null||recipes!=active){cached=new GuideBookIndex(GuideBook.Bridge.jei);recipes=active;}
        return cached;
    }
    @SubscribeEvent public static void changed(RecipesUpdatedEvent event){clear();}
    @SubscribeEvent public static void leave(ClientPlayerNetworkEvent.LoggedOutEvent e){clear();}
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void key(GuiScreenEvent.KeyboardKeyPressedEvent.Pre e){
        Minecraft mc=Minecraft.func_71410_x();
        if(!(e.getGui() instanceof ContainerScreen)||!GuideBookTransfer.access(mc.field_71439_g))return;
        InputMappings.Input input=InputMappings.func_197954_a(e.getKeyCode(),e.getScanCode());
        boolean uses=USAGE.isActiveAndMatches(input);if(!uses&&!RECIPE.isActiveAndMatches(input))return;
        Slot slot=((ContainerScreen<?>)e.getGui()).getSlotUnderMouse();
        if(slot==null||!slot.func_75216_d()||!mc.field_71439_g.field_71071_by.func_70445_o().func_190926_b())return;
        ItemStack s=slot.func_75211_c().func_77946_l();
        e.setCanceled(true);mc.field_71439_g.func_71053_j();open(s,uses);
    }
    static void open(ItemStack target,boolean use){Minecraft.func_71410_x().func_147108_a(new GuideBookView(target,use));}
    static final class State{
        ItemStack item;boolean use;int tab,page;String query="";
        final List<List<Page>> lists=Arrays.asList(new ArrayList<>(),new ArrayList<>(),new ArrayList<>(),new ArrayList<>());
        State(ItemStack target,boolean usage){
            item=target.func_77946_l();use=usage;
            if(!home()){
                for(Page p:data().pages)if(p.has(item,usage))lists.get(p.kind).add(p);
                for(int i=0;i<4;i++)if(!lists.get(i).isEmpty()){tab=i;break;}
            }
        }
        boolean home(){return item.func_190926_b();}
        int per(){return home()?36:tab<2?2:1;}
    }
    static final class Target{
        final int x,y,w,h;final String title;final Runnable action;final ItemStack s;
        Target(int x,int y,int w,int h,String text,Runnable job,ItemStack s){this.x=x;this.y=y;this.w=w;this.h=h;title=text;action=job;this.s=s;}
        boolean has(double a,double b){return a>=x&&a<x+w&&b>=y&&b<y+h;}
    }
    State current;
    final Deque<State> history=new ArrayDeque<>();
    final List<Target> targets=new ArrayList<>();
    List<ItemStack> results=Collections.emptyList();
    TextFieldWidget search;int x,y,ticks,flash;String notice="";boolean table;
    final Set<Integer> missing=new HashSet<>();Page warning;
    GuideBookView(ItemStack target,boolean uses){
        super(new StringTextComponent("合成指南书"));
        current=new State(ItemStack.field_190927_a,false);
        if(!target.func_190926_b()&&target.func_77973_b()!=GuideBook.BOOK.get()){history.push(current);current=new State(target,uses);}
    }
    @Override protected void func_231160_c_(){
        x=(field_230708_k_-225)/2;y=(field_230709_l_-192)/2;
        search=new TextFieldWidget(field_230712_o_,x+39,y+23,108,13,new StringTextComponent("搜索"));
        search.func_146203_f(70);search.func_212954_a(q->{if(current.home()){current.query=q;results=data().find(q);current.page=0;}});
        restore();table=GuideBookTransfer.nearest(field_230706_i_.field_71439_g)!=null;
    }
    void restore(){
        int page=current.page;
        if(current.home()){search.func_146180_a(current.query);results=data().find(current.query);search.func_146195_b(true);}
        current.page=page;flash=0;
    }
    void sound(){field_230706_i_.field_71439_g.func_184185_a(SoundEvents.field_219617_ah,.6F,1F);}
    void visit(ItemStack s,boolean use){
        if(s.func_190926_b())return;
        history.push(current);if(history.size()>64)history.removeLast();
        current=new State(s,use);restore();sound();
    }
    void back(){
        if(history.isEmpty()){func_231175_as__();return;}
        current=history.pop();restore();sound();
    }
    void home(){history.clear();current=new State(ItemStack.field_190927_a,false);restore();sound();}
    int pages(){return Math.max(1,((current.home()?results.size():current.lists.get(current.tab).size())+current.per()-1)/current.per());}
    void turn(int by){int next=current.page+by;if(next>=0&&next<pages()){current.page=next;flash=0;sound();}}
    @Override public void func_231023_e_(){
        ticks++;search.func_146178_a();
        if(ticks%20==0)table=GuideBookTransfer.nearest(field_230706_i_.field_71439_g)!=null;
    }
    @Override public boolean func_231177_au__(){return false;}
    @Override public boolean func_231046_a_(int key,int scan,int mods){
        if(key==256){back();return true;}
        if(key==266||key==267){turn(key==266?-1:1);return true;}
        if(key==259&&!current.home()){back();return true;}
        if(current.home()&&search.func_231046_a_(key,scan,mods))return true;
        if(!current.home()&&(key==263||key==262)){turn(key==263?-1:1);return true;}
        return super.func_231046_a_(key,scan,mods);
    }
    @Override public boolean func_231042_a_(char c,int mods){return current.home()&&search.func_231042_a_(c,mods);}
    @Override public boolean func_231043_a_(double mx,double my,double d){turn(d>0?-1:1);return true;}
    @Override public boolean func_231044_a_(double mx,double my,int b){
        if(b==3){back();return true;}
        if(current.home()&&mx>=x+38&&mx<=x+148&&my>=y+22&&my<=y+37){
            if(b==1)search.func_146180_a("");else search.func_231044_a_(mx,my,b);
            return true;
        }
        for(Target t:targets)if(t.has(mx,my)){
            if(t.s!=null)visit(t.s,b==1);else if(b==0)t.action.run();
            return true;
        }
        if(!current.home()&&b==1)back();return true;
    }
    void bind(String name){RenderSystem.color4f(1,1,1,1);field_230706_i_.func_110434_K().func_110577_a(new ResourceLocation("guidebook","textures/gui/"+name+".png"));}
    void line(MatrixStack m,String text,int a,int b,int color){field_230712_o_.func_238421_b_(m,text,x+a,y+b,color);}
    void center(MatrixStack m,String text,int a,int b,int color){line(m,text,a-field_230712_o_.func_78256_a(text)/2,b,color);}
    void target(int a,int b,int w,int h,String text,Runnable action){targets.add(new Target(x+a,y+b,w,h,text,action,null));}
    void icon(MatrixStack m,ItemStack s,int a,int b,boolean count){
        if(s==null||s.func_190926_b())return;
        field_230707_j_.func_180450_b(s,x+a,y+b);
        if(count)field_230707_j_.func_175030_a(field_230712_o_,s,x+a,y+b);
        targets.add(new Target(x+a,y+b,17,17,null,null,s));
    }
    void button(MatrixStack m,String text,int row,boolean active,Runnable click){
        int b=12+23*row;
        func_238467_a_(m,x+164,y+b,x+211,y+b+19,0xff482919);
        func_238467_a_(m,x+164,y+b+1,x+210,y+b+18,active?0xfff5d59a:0xff995138);
        center(m,text,187,b+5,active?BROWN:0xfff6e4);target(164,b,47,19,text,click);
    }
    void arrange(Page page){
        if(!table){notice="四格内需要工作台";flash=ticks+45;return;}
        net.minecraft.item.crafting.IRecipe<?> recipe=field_230706_i_.field_71441_e.func_199532_z().func_215367_a(page.key).orElse(null);
        if(!(recipe instanceof net.minecraft.item.crafting.ICraftingRecipe))return;
        net.minecraft.item.crafting.Ingredient[] needs=GuideBookTransfer.pattern((net.minecraft.item.crafting.ICraftingRecipe)recipe);
        net.minecraft.entity.player.PlayerInventory inv=field_230706_i_.field_71439_g.field_71071_by;
        if(GuideBookTransfer.plan(inv,needs)==null){
            warning=page;missing.clear();flash=ticks+45;notice="缺少材料";
            for(int i=0;i<9;i++)if(!needs[i].func_203189_d()){
                net.minecraft.item.crafting.Ingredient held=needs[i];needs[i]=net.minecraft.item.crafting.Ingredient.field_193370_a;
                if(GuideBookTransfer.plan(inv,needs)!=null)missing.add(i);needs[i]=held;
            }
            if(missing.isEmpty())for(int i=0;i<9;i++)if(!needs[i].func_203189_d()){
                boolean any=false;for(int j=0;j<36;j++)if(needs[i].test(inv.func_70301_a(j)))any=true;if(!any)missing.add(i);
            }
            return;
        }
        GuideBookTransfer.NET.sendToServer(page.key);func_231175_as__();
    }
    void page(MatrixStack m,Page p,int pos){
        int a=38,b=20+pos*65,cycle=ticks/30;
        if(p.kind==0){
            bind("craftinggrid");func_238463_a_(m,x+a,y+b,0,0,112,54,126,54);
            for(int i=0;i<9;i++){
                int dx=a+i%3*18+1,dy=b+i/3*18+1;
                icon(m,p.icon(i,cycle),dx,dy,false);
                if(flash>ticks&&warning==p&&missing.contains(i)&&ticks%10<6)func_238467_a_(m,x+dx,y+dy,x+dx+16,y+dy+16,0x88ee3740);
            }
            icon(m,p.output,a+91,b+19,true);
            bind("craftinggrid");func_238463_a_(m,x+a+57,y+b+36,112,table?0:28,14,14,126,54);
            target(a+57,b+36,15,15,table?"放入工作台":"四格内需要工作台",()->arrange(p));
        }else if(p.kind==1){
            a=50;bind("smeltinggrid");func_238463_a_(m,x+a,y+b,0,0,82,54,105,54);
            int burn=ticks%40*14/40,arrow=ticks%40*22/40;
            func_238463_a_(m,x+a+2,y+b+20+burn,83,29+burn,13,14-burn,105,54);
            if(arrow>0)func_238463_a_(m,x+a+25,y+b+19,83,8,arrow,16,105,54);
            icon(m,p.icon(0,cycle),a+1,b+1,false);icon(m,p.output,a+61,b+19,true);
            icon(m,new ItemStack(Items.field_151044_h),a+1,b+37,false);center(m,p.note,104,b+48,BROWN);
        }else if(p.kind==2){
            bind("brewinggrid");func_238463_a_(m,x+34,y+38,0,0,107,60,130,60);
            int steps=1+ticks/4%6,h=Math.min(28,steps*5),arrow=ticks%40*22/40;
            func_238463_a_(m,x+53,y+65-h,108,55-h,11,h,130,60);
            if(arrow>0)func_238463_a_(m,x+89,y+46,108,6,arrow,16,130,60);
            ItemStack reagent=p.icon(0,cycle),base=p.icon(1,cycle);
            icon(m,reagent,69,40,false);icon(m,base,46,74,false);icon(m,base,69,81,false);icon(m,base,92,74,false);
            icon(m,p.output,120,46,true);icon(m,new ItemStack(Items.field_151065_br),35,39,false);
            center(m,p.note,94,114,BROWN);
        }else{
            icon(m,current.item,85,26,false);int dy=50;
            for(IReorderingProcessor line:field_230712_o_.func_238425_b_(new StringTextComponent(p.note),109)){
                field_230712_o_.func_238422_b_(m,line,x+39,y+dy,BROWN);dy+=11;
            }
        }
    }
    @Override public void func_230430_a_(MatrixStack m,int mx,int my,float delta){
        func_230446_a_(m);targets.clear();bind("guidebook");func_238474_b_(m,x,y,0,0,192,183);
        if(current.home()){
            line(m,"搜索",38,10,RED);line(m,"@ 模组",106,10,BROWN);
            search.func_230430_a_(m,mx,my,delta);
            for(int i=0;i<36&&i+current.page*36<results.size();i++)icon(m,results.get(i+current.page*36),40+i%6*18,41+i/6*18,false);
            if(results.isEmpty())center(m,"没找到匹配物品",94,88,BROWN);
            button(m,"JEI",0,false,()->GuideBook.Bridge.open(ItemStack.field_190927_a,false));
        }else{
            String title=(current.use?"用途 · ":"")+current.item.func_200301_q().getString();
            center(m,field_230712_o_.func_238412_a_(title,115),94,8,RED);
            List<Page> list=current.lists.get(current.tab);
            if(list.isEmpty()){center(m,"无内置配方",94,70,BROWN);center(m,"可查 JEI",94,83,RED);}
            for(int j=0;j<current.per();j++){
                int i=current.page*current.per()+j;if(i<list.size())page(m,list.get(i),j);
            }
            for(int i=0;i<4;i++)if(!current.lists.get(i).isEmpty()){
                final int tab=i;button(m,TABS[i],i,current.tab==i,()->{current.tab=tab;current.page=0;sound();});
            }
            button(m,current.use?"查合成":"查用途",4,false,()->visit(current.item,!current.use));
            button(m,"JEI",5,false,()->GuideBook.Bridge.open(current.item,current.use));
            button(m,"目录",6,false,this::home);
            bind("guidebook");func_238474_b_(m,x+11,y+80,3,220,18,12);target(11,79,19,14,"返回",this::back);
        }
        if(current.page>0){bind("guidebook");func_238474_b_(m,x+32,y+153,3,207,18,10);target(32,151,19,14,"上一页",()->turn(-1));}
        if(current.page+1<pages()){bind("guidebook");func_238474_b_(m,x+133,y+153,3,194,18,10);target(133,151,19,14,"下一页",()->turn(1));}
        center(m,flash>ticks?notice:(current.page+1)+" / "+pages(),93,154,flash>ticks?RED:BROWN);
        String help=current.home()?"左键查配方   右键查用途   滚轮翻页":"点击材料继续查询   退格键返回";
        func_238471_a_(m,field_230712_o_,help,field_230708_k_/2,y+189,0xfff3cd);
        for(Target t:targets)if(t.has(mx,my)){
            if(t.s!=null)func_230457_a_(m,t.s,mx,my);
            else if(t.title!=null)func_238652_a_(m,new StringTextComponent(t.title),mx,my);break;
        }
    }
}

