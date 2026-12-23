package jurassic.ports;

import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.*;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.*;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;
import static jurassic.ports.InventoryTweaksSort.*;

@Mod.EventBusSubscriber(modid="inventorytweaks",value=Dist.CLIENT)
public final class InventoryTweaksView extends Screen{
    static final KeyBinding R=new KeyBinding("invtweaks.key.sort",82,"key.categories.inventory");
    static final String[] names={"AllItems","Everything","OneItem","ToUpperSection","ToLowerSection","Drop"};
    static final String[] shortcuts={"转移同类","转移全部","转移一个","向上移动","向下移动","丢弃物品"};
    static final String[] defaults={"LCONTROL+LSHIFT, RCONTROL+RSHIFT","SPACE","LCONTROL, RCONTROL","UP","DOWN","LALT, RALT"};
    static final Map<String,Integer> KEYS=new LinkedHashMap<>();
    static final String[] settings={"enableMiddleClick","showChestButtons","enableSortingOnPickup","enableAutoRefill","autoRefillBeforeBreak","enableSounds","enableShortcuts","enableAutoEquipArmor","enableConfigLoadedMesssage","invertToolDamageSorting","enableServerItemSwap"};
    static final String[] labels={"中键整理","箱子按钮","拾取时整理","用尽后补充","损坏前更换","整理音效","快捷转移","自动换装","加载提示","先用旧工具","快速同步"};
    static final boolean[] initial={true,true,false,true,false,true,true,false,false,true,true};
    static long held,cycled;static boolean inGamePressed;
    static final String[] tips={"按行整理","按列整理","按注册名整理","整理设置"};
    static{
        for(java.lang.reflect.Field f:GLFW.class.getFields())if(f.getName().startsWith("GLFW_KEY_"))try{KEYS.put(f.getName().substring(9),f.getInt(null));}catch(Exception ignored){}
        String[] legacy={"LCONTROL","RCONTROL","LSHIFT","RSHIFT","LALT","RALT","LCTRL","RCTRL","RETURN","BACK","PRIOR","NEXT","GRAVE","ADD","SUBTRACT","MULTIPLY","DIVIDE","DECIMAL"};
        int[] code={341,345,340,344,342,346,341,345,257,259,266,267,96,334,333,332,331,330};
        for(int i=0;i<legacy.length;i++)KEYS.put(legacy[i],code[i]);
        for(int i=0;i<=9;i++)KEYS.put("NUMPAD"+i,320+i);
    }
    static void activate(){ModLoadingContext.get().registerExtensionPoint(ExtensionPoint.CONFIGGUIFACTORY,()->(mc,p)->new InventoryTweaksView(p));}
    @Mod.EventBusSubscriber(modid="inventorytweaks",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static class Setup{
        @SubscribeEvent public static void setup(FMLClientSetupEvent e){e.enqueueWork(()->ClientRegistry.registerKeyBinding(R));}
    }
    static boolean down(int k){
        return k>0&&k<=348&&InputMappings.func_216506_a(Minecraft.func_71410_x().func_228018_at_().func_198092_i(),k);
    }
    static boolean pressed(String keys,java.util.function.IntPredicate down){
        for(String chord:keys.toUpperCase(Locale.ROOT).split(",")){
            boolean all=true;
            for(String part:chord.split("\\+")){
                int code=KEYS.getOrDefault(part.trim(),-1);if(code<0||!down.test(code)){all=false;break;}
            }
            if(all&&!chord.trim().isEmpty())return true;
        }return false;
    }
    static int flags(InventoryTweaksRules cfg,boolean right,java.util.function.IntPredicate down){
        boolean[] active=new boolean[6];for(int i=0;i<6;i++)active[i]=pressed(cfg.options.getProperty("shortcutKey"+names[i],defaults[i]),down);
        int scope=active[0]?ALL:active[1]?EVERY:active[2]?ONE:STACK;
        int dir=active[5]?DROP:active[3]?UP:active[4]?DOWN:0;
        return scope==0&&dir==0?-1:scope|dir|(right?EMPTY:0);
    }
    static ContainerScreen<?> gui(Screen s){
        if(!(s instanceof ContainerScreen))return null;
        ContainerScreen<?> view=(ContainerScreen<?>)s;
        return s instanceof InventoryScreen||candidate(view.func_212873_a_())?view:null;
    }
    static InventoryTweaksRules config(){return InventoryTweaksRules.current==null?InventoryTweaksRules.load():InventoryTweaksRules.current;}
    static boolean visible(ContainerScreen<?> g,int at){
        boolean inventory=g instanceof InventoryScreen;
        return at==3?inventory:!inventory&&config().flag("showChestButtons",true)&&(!overlap(g)||g.getGuiLeft()>=16||g.getGuiTop()>=17);
    }
    // 部分大箱子第一行从顶边开始。用实际槽位判定，避免挡住物品或误触整理。
    static boolean overlap(ContainerScreen<?> g){
        if(g instanceof InventoryScreen)return false;
        int width=g.getXSize();
        for(Slot s:g.func_212873_a_().field_75151_b){
            if(s.field_75223_e+17>width-49&&s.field_75223_e<width-7&&s.field_75221_f+17>4&&s.field_75221_f<17)return true;
        }
        return false;
    }
    static int left(ContainerScreen<?> g,int at){
        if(overlap(g)&&g.getGuiLeft()>=16)return g.getGuiLeft()-15;
        return g.getGuiLeft()+g.getXSize()-(at==3?17:49-at*14);
    }
    static int top(ContainerScreen<?> g,int at){
        return g.getGuiTop()+(overlap(g)?(g.getGuiLeft()>=16?4+at*14:-16):4);
    }
    static int button(ContainerScreen<?> g,double x,double y){
        for(int i=0;i<4;i++)if(visible(g,i)&&y>=top(g,i)&&y<top(g,i)+12&&x>=left(g,i)&&x<left(g,i)+13)return i;
        return -1;
    }
    static void send(ContainerScreen<?> gui,int mode,boolean fromButton,int modifiers){
        Minecraft mc=Minecraft.func_71410_x();if(mc.field_71439_g==null)return;
        Container c=gui==null?mc.field_71439_g.field_71070_bA:gui.func_212873_a_();
        Slot slot=gui==null?null:gui.getSlotUnderMouse();
        boolean top=candidate(c)&&(fromButton||slot==null||!(slot.field_75224_c instanceof PlayerInventory));
        int group=Math.floorMod(InventoryTweaksRules.selection,InventoryTweaksRules.load().profiles.size());
        InventoryTweaks.CHANNEL.sendToServer(new InventoryTweaks.Order(c,top,mode,slot==null?-1:slot.field_75222_d,modifiers,group));
    }
    static void group(int index){
        InventoryTweaksRules cfg=InventoryTweaksRules.load();
        InventoryTweaksRules.selection=Math.floorMod(index,cfg.profiles.size());
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g!=null)mc.field_71439_g.func_146105_b(new StringTextComponent("整理方案  "+cfg.profile(InventoryTweaksRules.selection).name),true);
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void key(GuiScreenEvent.KeyboardKeyPressedEvent.Pre e){
        ContainerScreen<?> view=gui(e.getGui());if(view==null)return;
        if(held>0&&e.getKeyCode()>=49&&e.getKeyCode()<=57){
            group(e.getKeyCode()-49);send(view,0,false,0);e.setCanceled(true);return;
        }
        if(!R.func_197976_a(e.getKeyCode(),e.getScanCode())||func_231173_s_()||func_231172_r_()||func_231174_t_())return;
        if(held==0){held=System.currentTimeMillis();send(view,0,false,0);}
        e.setCanceled(true);
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        Minecraft mc=Minecraft.func_71410_x();
        if(mc.field_71439_g==null){held=0;inGamePressed=false;return;}
        if(mc.field_71462_r==null){
            net.minecraft.entity.Entity vehicle=mc.field_71439_g.func_184187_bx();
            if(vehicle!=null&&"vc".equals(vehicle.func_200600_R().getRegistryName().func_110624_b())){held=0;inGamePressed=false;return;}
            if(R.func_151470_d()&&!inGamePressed){send(null,0,false,0);held=System.currentTimeMillis();}
            inGamePressed=R.func_151470_d();
        }else inGamePressed=false;
        if(held==0)return;
        if(!down(R.getKey().func_197937_c())||mc.field_71462_r!=null&&gui(mc.field_71462_r)==null){held=0;return;}
        long now=System.currentTimeMillis();
        if(now-held>1000&&now-cycled>1000&&config().profiles.size()>1){
            cycled=now;group(InventoryTweaksRules.selection+1);send(gui(mc.field_71462_r),0,false,0);
        }
    }
    @SubscribeEvent public static void click(GuiScreenEvent.MouseClickedEvent.Pre e){
        ContainerScreen<?> view=gui(e.getGui());if(view==null)return;
        int b=button(view,e.getMouseX(),e.getMouseY());
        InventoryTweaksRules cfg=config();int key=e.getButton();
        if(key==2&&cfg.flag("enableMiddleClick",true))send(view,0,b>=0||e.getMouseY()<view.getGuiTop()+view.getYSize()-94,0);
        else if(key==0&&b>=0){
            if(b==3)Minecraft.func_71410_x().func_147108_a(new InventoryTweaksView(view));else send(view,b,true,0);
        }else if(key<=1&&cfg.flag("enableShortcuts",true)&&view.getSlotUnderMouse()!=null){
            int f=flags(cfg,key==1,InventoryTweaksView::down);if(f<0)return;
            Slot src=view.getSlotUnderMouse();
            if(src.field_75224_c instanceof PlayerInventory?src.getSlotIndex()>=36:!allowed(src))return;
            send(view,3,false,f);
        }else return;
        e.setCanceled(true);
    }
    @SubscribeEvent public static void draw(GuiScreenEvent.DrawScreenEvent.Post e){
        ContainerScreen<?> g=gui(e.getGui());if(g==null)return;
        int active=button(g,e.getMouseX(),e.getMouseY());
        MatrixStack m=e.getMatrixStack();
        for(int i=0;i<4;i++)if(visible(g,i)){
            int x=left(g,i),top=top(g,i);AbstractGui.func_238467_a_(m,x,top,x+13,top+12,i==active?0xFF365D46:0xFF53575A);
            AbstractGui.func_238476_c_(m,Minecraft.func_71410_x().field_71466_p,new String[]{"=","|","A","..."}[i],x+3,top+2,0xffffff);
        }
        if(active>=0){
            int x=Math.max(41,left(g,active)),y=Math.max(3,top(g,active)-14);
            AbstractGui.func_238467_a_(m,x-40,y-2,x+37,y+11,0xef14101d);
            AbstractGui.func_238471_a_(m,Minecraft.func_71410_x().field_71466_p,tips[active],x-2,y,0xffedcd);
        }
    }
    final Screen parent;
    boolean binds;int waiting=-1;
    InventoryTweaksView(Screen parent){super(new StringTextComponent("背包整理"));this.parent=parent;}
    void action(int x,int y,int w,String label,Runnable handler){
        func_230480_a_(new Button(x,y,w,18,new StringTextComponent(label),b->handler.run()));
    }
    void update(){func_231158_b_(Minecraft.func_71410_x(),field_230708_k_,field_230709_l_);}
    @Override protected void func_231160_c_(){
        int x=field_230708_k_/2-150,y=field_230709_l_/2-73;
        InventoryTweaksRules cfg=InventoryTweaksRules.load();
        if(!binds){
            for(int i=0;i<settings.length;i++){
                final int id=i;boolean value=cfg.flag(settings[i],initial[i]);
                action(x+i%2*152,y+i/2*20,148,labels[i]+"   "+(value?"§a开":"§c关"),()->{
                    InventoryTweaksRules.option(settings[id],String.valueOf(!value));update();
                });
            }
            int limit=cfg.threshold();
            action(x+152,y+100,148,"更换剩余耐久   "+limit,()->{InventoryTweaksRules.option("autoRefillDamageThreshhold",String.valueOf(limit>=20?1:limit+1));update();});
        }else{
            for(int i=0;i<shortcuts.length;i++){
                final int id=i;
                String bound=cfg.options.getProperty("shortcutKey"+names[i],defaults[i]).replace("CONTROL","Ctrl").replace("SHIFT","Shift");
                action(x,y+i*20,300,shortcuts[i]+"    "+(i==waiting?"§e按键或组合键，退格清除":bound),()->{waiting=id;update();});
            }
        }
        action(x,y+127,96,binds?"常规设置":"快捷键",()->{waiting=-1;binds=!binds;update();});
        action(x+102,y+127,96,binds?"恢复默认":"切换方案",()->{
            if(binds){for(int j=0;j<names.length;j++)InventoryTweaksRules.option("shortcutKey"+names[j],defaults[j]);waiting=-1;}
            else group(InventoryTweaksRules.selection+1);
            update();
        });
        action(x+204,y+127,96,"完成",this::func_231175_as__);
    }
    String modifier="";
    void bind(String name){
        if(waiting<0)return;InventoryTweaksRules.option("shortcutKey"+names[waiting],name);waiting=-1;modifier="";update();
    }
    @Override public boolean func_231046_a_(int key,int scan,int mods){
        if(waiting<0)return super.func_231046_a_(key,scan,mods);
        if(key==256){waiting=-1;modifier="";update();return true;}
        if(key==259){bind("NONE");return true;}
        String name=null;
        for(Map.Entry<String,Integer> e:KEYS.entrySet())if(e.getValue()==key){name=e.getKey();break;}
        if(name==null)return true;
        List<String> keys=new ArrayList<>();
        for(int i=340;i<=347;i++)if(i!=key&&down(i)){
            for(Map.Entry<String,Integer> e:KEYS.entrySet())if(e.getValue()==i){keys.add(e.getKey());break;}
        }
        keys.add(name);String combo=String.join("+",keys);
        if(key>=340&&key<=347)modifier=combo;else bind(combo);
        return true;
    }
    @Override public boolean func_223281_a_(int key,int scan,int mods){
        if(waiting>=0&&key>=340&&key<=347&&!modifier.isEmpty()){bind(modifier);return true;}
        return super.func_223281_a_(key,scan,mods);
    }
    @Override public void func_231175_as__(){Minecraft.func_71410_x().func_147108_a(parent);}
    @Override public void func_230430_a_(MatrixStack m,int mx,int my,float dt){
        func_230446_a_(m);int x=field_230708_k_/2,y=field_230709_l_/2;
        func_238471_a_(m,field_230712_o_,binds?"背包整理  ·  快捷转移":"背包整理  ·  "+config().profile(InventoryTweaksRules.selection).name,x,y-99,0xffedae);
        func_238471_a_(m,field_230712_o_,binds?"按住组合键点击物品，右键优先放入空格":"按住整理键一秒切换方案，规则保存在 InvTweaksRules.txt",x,y-86,0xcad5de);
        super.func_230430_a_(m,mx,my,dt);
    }
}

