package jurassic.ports;

import java.util.*;
import java.util.function.Supplier;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.screen.inventory.CraftingScreen;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.CraftResultInventory;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.container.*;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.ICraftingRecipe;
import net.minecraft.item.crafting.IRecipeType;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.SSetSlotPacket;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.network.*;
import net.minecraftforge.fml.network.simple.SimpleChannel;

// 依据 stimmedcow/GotoLink 的原模块，改为基于当前服务端合成格进行选择。
@Mod("recipehandler")
public final class RecipeConflict {
    private static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
        new ResourceLocation("recipehandler","switch"),()->"1","1"::equals,"1"::equals);
    static final ForgeConfigSpec SPEC;
    static final ForgeConfigSpec.BooleanValue CUSTOM,BUTTON,SWITCH,TIP;
    static final ForgeConfigSpec.IntValue X,Y;
    static{
        ForgeConfigSpec.Builder b=new ForgeConfigSpec.Builder();
        CUSTOM=b.comment("识别附属工作台的单组合成区和结果格。").define("customCraftingDetection",true);
        BUTTON=b.comment("在结果上方显示配方切换按钮。").define("cycleButton",true);
        SWITCH=b.comment("允许在容器内按快捷键切换配方，默认小键盘加号。").define("switchKey",false);
        TIP=b.comment("在右上角显示可选合成数量。").define("cornerText",false);
        X=b.comment("按钮横向偏移，正数向右。").defineInRange("horizontalOffset",0,-1024,1024);
        Y=b.comment("按钮纵向偏移，正数向上。").defineInRange("verticalOffset",0,-1024,1024);
        SPEC=b.build();
    }
    public RecipeConflict(){
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON,SPEC);
        CHANNEL.registerMessage(0,Choose.class,Choose::write,Choose::new,Choose::receive,Optional.of(NetworkDirection.PLAY_TO_SERVER));
        if(net.minecraftforge.fml.ModList.get().isLoaded("guidebook"))GuideHook.init();
    }
    static final class GuideHook{
        static void init(){net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(GuideHook::request);}
        static void request(GuideBookTransfer.Request e){select(e.player,e.key);}
    }
    static final class Grid{
        CraftingInventory input;Slot result;
        CraftResultInventory output(){return (CraftResultInventory)result.field_75224_c;}
    }
    // 只接管单组且可识别出全部格子的普通合成台。避开有多个配方区、预览格和幽灵槽的机器。
    static Grid find(Container c){
        if(c==null||c.field_75151_b.size()<2)return null;
        if(!(c instanceof PlayerContainer||c instanceof WorkbenchContainer)&&(!CUSTOM.get()||c.field_75151_b.size()>512))return null;
        Grid g=new Grid();int seen=0;
        for(Slot slot:c.field_75151_b){
            if(slot.field_75224_c instanceof CraftResultInventory&&slot instanceof CraftingResultSlot){
                if(g.result!=null||slot.getSlotIndex()!=0)return null;
                g.result=slot;
            }else if(slot.field_75224_c instanceof CraftingInventory){
                if(g.input!=null&&g.input!=slot.field_75224_c)return null;
                g.input=(CraftingInventory)slot.field_75224_c;
                int n=slot.getSlotIndex();
                if(n<0||n>=25||(seen&(1<<n))!=0)return null;
                seen|=1<<n;
            }
        }
        return g.input!=null&&g.result!=null&&Integer.bitCount(seen)==g.input.func_70302_i_()?g:null;
    }
    static CraftingInventory matrix(Container c){Grid g=find(c);return g==null?null:g.input;}
    private static boolean equivalent(List<ItemStack> a,List<ItemStack> b){
        if(a.size()!=b.size())return false;
        for(int i=0;i<a.size();i++)if(!ItemStack.func_77989_b(a.get(i),b.get(i)))return false;
        return true;
    }
    // 若其他启动器未加载选方补丁，只允许选返还物相同的配方。
    private static List<ICraftingRecipe> matching(CraftingInventory grid,World world){
        List<ICraftingRecipe> recipes = new ArrayList<>();
        if(grid.func_191420_l())return recipes;
        Optional<ICraftingRecipe> first=world.func_199532_z().func_215371_a(IRecipeType.field_222149_a,grid,world);
        if(!first.isPresent())return recipes;
        List<ItemStack> left=RecipeConflictChoice.installed?Collections.emptyList():first.get().func_179532_b(grid);
        List<ItemStack> results=new ArrayList<>();
        for(ICraftingRecipe r:world.func_199532_z().func_215370_b(IRecipeType.field_222149_a,grid,world)){
            if(!RecipeConflictChoice.installed&&!equivalent(left,r.func_179532_b(grid)))continue;
            ItemStack result=r.func_77572_b(grid);
            if(result.func_190926_b() || results.stream().anyMatch(it->ItemStack.func_77989_b(it,result))) continue;
            recipes.add(r);
            results.add(result);
        }
        recipes.sort(Comparator.comparing(r->r.func_199560_c().toString()));
        return recipes;
    }
    private static int current(List<ICraftingRecipe> matches,CraftingInventory g,ItemStack result) {
        for(int i=0;i<matches.size();i++)if(ItemStack.func_77989_b(result,matches.get(i).func_77572_b(g)))return i;
        return -1;
    }
    static final class Choose {
        final int id;
        final boolean reverse;
        Choose(int window, boolean prev){id=window;reverse=prev;}
        Choose(PacketBuffer in){this(in.readInt(),in.readBoolean());}
        void write(PacketBuffer out){out.writeInt(id);out.writeBoolean(reverse);}
        void receive(Supplier<NetworkEvent.Context> ctx){
            NetworkEvent.Context c=ctx.get();
            ServerPlayerEntity player=c.getSender();
            if(player!=null)c.enqueueWork(()->apply(player));
            c.setPacketHandled(true);
        }
        void apply(ServerPlayerEntity p){
            Container c=p.field_71070_bA;
            if(c.field_75152_c!=id||!c.func_75145_c(p)||p.func_175149_v()||!p.func_70089_S())return;
            Grid g=find(c);
            if(g==null||!g.result.func_82869_a(p))return;
            List<ICraftingRecipe> matches=matching(g.input,p.field_70170_p);
            int i=current(matches,g.input,g.result.func_75211_c());
            if(matches.size()<2||i<0)return;
            for(int j=1;j<matches.size();j++){
                ICraftingRecipe r=matches.get(Math.floorMod(i+(reverse?-j:j),matches.size()));
                if(choose(p,c,g,r))return;
            }
        }
    }
    static boolean select(ServerPlayerEntity p,ResourceLocation key){
        Container c=p.field_71070_bA;Grid g=find(c);
        if(g==null||!c.func_75145_c(p)||p.func_175149_v()||!p.func_70089_S()||!g.result.func_82869_a(p))return false;
        List<ICraftingRecipe> matches=matching(g.input,p.field_70170_p);
        if(current(matches,g.input,g.result.func_75211_c())<0)return false;
        for(ICraftingRecipe r:matches)if(r.func_199560_c().equals(key))return choose(p,c,g,r);
        return false;
    }
    static boolean choose(ServerPlayerEntity p,Container c,Grid g,ICraftingRecipe r){
        ItemStack output=r.func_77572_b(g.input);
        if(output.func_190926_b()||!r.func_77569_a(g.input,p.field_70170_p)||!g.output().func_201561_a(p.field_70170_p,p,r))return false;
        RecipeConflictChoice.set(g.input,r.func_199560_c());
        g.output().func_70299_a(0,output);
        c.func_75142_b();
        p.field_71135_a.func_147359_a(new SSetSlotPacket(c.field_75152_c,g.result.field_75222_d,output));
        return true;
    }
    @Mod.EventBusSubscriber(modid="recipehandler",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Bindings{
        static final net.minecraft.client.settings.KeyBinding CYCLE=new net.minecraft.client.settings.KeyBinding(
            "key.recipehandler.cycle",net.minecraftforge.client.settings.KeyConflictContext.GUI,net.minecraft.client.util.InputMappings.Type.KEYSYM,334,"key.categories.recipehandler");
        @SubscribeEvent public static void setup(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e){
            net.minecraftforge.fml.client.registry.ClientRegistry.registerKeyBinding(CYCLE);
        }
    }
    @Mod.EventBusSubscriber(modid="recipehandler",value=Dist.CLIENT)
    public static final class Overlay {
        private static Container last;
        private static long timestamp;
        private static List<ICraftingRecipe> cache=Collections.emptyList();
        static boolean act(Screen screen,double x,double y,MatrixStack stack,int btn){
            if(btn==2&&stack==null&&!SWITCH.get())return false;
            if(!(screen instanceof ContainerScreen)){last=null;return false;}
            ContainerScreen<?> gui=(ContainerScreen<?>)screen;
            Container c=gui.func_212873_a_();
            PlayerEntity p=Minecraft.func_71410_x().field_71439_g;
            Grid target=find(c);
            if(p==null||target==null||!target.result.func_75216_d()){last=null;return false;}
            CraftingInventory g=target.input;
            long now=System.nanoTime();
            if(c!=last||now-timestamp>220000000L){
                cache=matching(g,p.field_70170_p);last=c;timestamp=now;
            }
            if(cache.size()<2)return false;
            Slot result=target.result;
            int i=current(cache,g,result.func_75211_c());
            if(i<0)return false;
            if(btn==2&&stack==null){CHANNEL.sendToServer(new Choose(c.field_75152_c,Screen.func_231173_s_()));return true;}
            if(stack!=null&&TIP.get()){
                net.minecraft.client.gui.FontRenderer font=Minecraft.func_71410_x().field_71466_p;
                String text="合成结果 "+(i+1)+" / "+cache.size();
                font.func_238421_b_(stack,text,screen.field_230708_k_-font.func_78256_a(text)-7,8,0xFFFAE394);
            }
            if(!BUTTON.get())return false;
            int left=gui.getGuiLeft()+result.field_75223_e-5+X.get();
            int top=gui.getGuiTop()+result.field_75221_f-17-Y.get();
            boolean hover=x>=left && y>=top && x<left+26 && y<top+13;
            if(stack!=null){
                AbstractGui.func_238467_a_(stack,left,top,left+26,top+13,hover?0xFF365D46:0xFF343A42);
                AbstractGui.func_238476_c_(stack,Minecraft.func_71410_x().field_71466_p,(i+1)+"/"+cache.size(),left+4,top+2,0xFFFFFF);
            }else if(hover && (btn==0 || btn==1)){
                CHANNEL.sendToServer(new Choose(c.field_75152_c,btn==1));
                return true;
            }
            return false;
        }
        @SubscribeEvent public static void close(net.minecraftforge.client.event.GuiOpenEvent e){last=null;cache=Collections.emptyList();}
        @SubscribeEvent public static void key(GuiScreenEvent.KeyboardKeyPressedEvent.Pre e){
            if(SWITCH.get()&&Bindings.CYCLE.isActiveAndMatches(net.minecraft.client.util.InputMappings.func_197954_a(e.getKeyCode(),e.getScanCode()))
                &&act(e.getGui(),0,0,null,2))e.setCanceled(true);
        }
        @SubscribeEvent public static void draw(GuiScreenEvent.DrawScreenEvent.Post e){act(e.getGui(),e.getMouseX(),e.getMouseY(),e.getMatrixStack(),-1);}
        @SubscribeEvent public static void click(GuiScreenEvent.MouseClickedEvent.Pre e){if(e.getButton()<2&&act(e.getGui(),e.getMouseX(),e.getMouseY(),null,e.getButton()))e.setCanceled(true);}
    }
}
