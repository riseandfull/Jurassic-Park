package jurassic.local;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.text.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.inventory.EquipmentSlotType;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraftforge.energy.*;

@Mod("durabilityshow")
public final class Durability {
    public Durability(){net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->Display::activate);}
    @Mod.EventBusSubscriber(modid="durabilityshow", value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static final class Init {
        @SubscribeEvent public static void init(FMLClientSetupEvent event){
            event.enqueueWork(()->{ClientRegistry.registerKeyBinding(Display.toggle);Display.load();});
        }
    }
    @Mod.EventBusSubscriber(modid="durabilityshow",value=Dist.CLIENT)
    public static final class Display {
        static final KeyBinding toggle=new KeyBinding("key.durabilityshow.toggle",72,"key.categories.durabilityshow");
        static boolean visible=true,portrait=false,creative=false;
        static int overrideTicks=0;
        static final EquipmentSlotType[] slots={EquipmentSlotType.FEET,EquipmentSlotType.LEGS,EquipmentSlotType.CHEST,EquipmentSlotType.HEAD};
        static final ItemStack[] last=new ItemStack[4];
        static final int[] damage=new int[4];
        static void activate(){
            net.minecraftforge.fml.ModLoadingContext.get().registerExtensionPoint(net.minecraftforge.fml.ExtensionPoint.CONFIGGUIFACTORY,()->(mc,parent)->new Panel(parent));
        }
        static int corner=0,color=7,fade=10;
        static final java.nio.file.Path file=net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("durabilityshow.properties");
        static void load(){
            if(!java.nio.file.Files.isRegularFile(file))return;
            Properties p=new Properties();
            try(java.io.InputStream in=java.nio.file.Files.newInputStream(file)){
                p.load(in);corner=Integer.parseInt(p.getProperty("position","0"))&3;color=Integer.parseInt(p.getProperty("tooltip","7"))&15;
                visible=Boolean.parseBoolean(p.getProperty("visible","true"));
                portrait=Boolean.parseBoolean(p.getProperty("portrait","false"));
                creative=Boolean.parseBoolean(p.getProperty("creative","false"));
                fade=visible?10:0;
            }catch(Exception e){System.err.println("耐久设置读取失败 "+e);}
        }
        static void store(){
            Properties p=new Properties();p.setProperty("position",""+corner);p.setProperty("tooltip",""+color);p.setProperty("visible",""+visible);
            p.setProperty("portrait",""+portrait);p.setProperty("creative",""+creative);
            try(java.io.OutputStream out=java.nio.file.Files.newOutputStream(file)){p.store(out,"Durability Show");}catch(Exception e){System.err.println("耐久设置保存失败 "+e);}
        }
        static final class Panel extends Screen{
            final Screen parent;
            Panel(Screen parent){super(new StringTextComponent("耐久显示"));this.parent=parent;}
            String mode(boolean state){return state?"开":"关";}
            void add(int n,String label,Runnable change){
                int x=field_230708_k_/2-103,y=field_230709_l_/2-66+n*23;
                func_230480_a_(new Button(x,y,206,20,new StringTextComponent(label),b->{
                    change.run();store();field_230706_i_.func_147108_a(new Panel(parent));
                }));
            }
            @Override protected void func_231160_c_(){
                add(0,"装备面板    "+mode(visible),()->visible=!visible);
                add(1,"显示位置    "+new String[]{"右下","左下","右上","左上"}[corner],()->corner=(corner+1)%4);
                add(2,"提示颜色    "+color+"   §"+Integer.toHexString(color)+"耐久度  92 / 128",()->color=(color+1)%16);
                add(3,"人物预览    "+mode(portrait),()->{portrait=!portrait;overrideTicks=0;});
                add(4,"在创造模式显示    "+mode(creative),()->creative=!creative);
                func_230480_a_(new Button(field_230708_k_/2-103,field_230709_l_/2+60,206,20,new StringTextComponent("完成"),b->func_231175_as__()));
            }
            @Override public void func_231175_as__(){field_230706_i_.func_147108_a(parent);}
            @Override public void func_230430_a_(MatrixStack m,int x,int y,float t){
                func_230446_a_(m);
                func_238471_a_(m,field_230712_o_,"耐久显示",field_230708_k_/2,field_230709_l_/2-87,0xffebd2);
                super.func_230430_a_(m,x,y,t);
            }
        }
        static void press(boolean ctrl,boolean shift){
            if(ctrl){Minecraft.func_71410_x().func_147108_a(new Panel(null));return;}
            if(shift){portrait=!portrait;overrideTicks=0;}
            else visible=!visible;
            store();
        }
        @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
            if(event.phase!=TickEvent.Phase.END)return;
            while(toggle.func_151468_f())if(Minecraft.func_71410_x().field_71462_r==null)press(Screen.func_231172_r_(),Screen.func_231173_s_());
            fade=Math.max(0,Math.min(10,fade+(visible?1:-1)));
            if(overrideTicks>0)overrideTicks--;
        }
        static int remaining(ItemStack s){
            if(s.func_77973_b().getRegistryName()!=null&&s.func_77973_b().getRegistryName().toString().equals("apple_shields:rf_apple_shield")){
                IEnergyStorage cell=s.getCapability(CapabilityEnergy.ENERGY).orElse(null);
                if(cell!=null)return cell.getEnergyStored();
            }
            return Math.max(0,s.func_77958_k()-s.func_77952_i());
        }
        @SubscribeEvent public static void tip(ItemTooltipEvent event){
            ItemStack s=event.getItemStack();
            if(s.func_77951_h()&&!event.getFlags().func_194127_a()){
                String text="§"+Integer.toHexString(color)+new TranslationTextComponent("durabilityshow.info",remaining(s),s.func_77958_k()).getString().replace("§7","");
                for(ITextComponent l:event.getToolTip())if(l.getString().equals(text))return;
                event.getToolTip().add(new StringTextComponent(text));
            }
        }
        static LivingEntity target(Minecraft mc){
            PlayerEntity p=mc.field_71439_g;
            if(p==null)return null;
            if(p.func_175149_v()){
                if(!(mc.func_175606_aa() instanceof PlayerEntity)||mc.func_175606_aa()==p)return null;
                p=(PlayerEntity)mc.func_175606_aa();
            }else if(!creative&&p.field_71075_bZ.field_75098_d)return null;
            if(mc.field_71476_x instanceof EntityRayTraceResult){
                net.minecraft.entity.Entity looked=((EntityRayTraceResult)mc.field_71476_x).func_216348_a();
                if(looked instanceof ArmorStandEntity)return (ArmorStandEntity)looked;
            }
            return p;
        }
        static boolean changed(LivingEntity who){
            boolean changed=false;
            for(int i=0;i<slots.length;i++){
                ItemStack s=who.func_184582_a(slots[i]);
                if(last[i]==null||last[i].func_77973_b()!=s.func_77973_b()||damage[i]!=s.func_77952_i()){
                    last[i]=s.func_77946_l();damage[i]=s.func_77952_i();changed=true;
                }
            }
            return changed;
        }
        static ItemStack arrow(PlayerEntity p){
            if(p.func_184592_cb().func_77973_b() instanceof ArrowItem)return p.func_184592_cb();
            if(p.func_184614_ca().func_77973_b() instanceof ArrowItem)return p.func_184614_ca();
            for(int i=0;i<p.field_71071_by.func_70302_i_();i++){
                ItemStack s=p.field_71071_by.func_70301_a(i);if(s.func_77973_b() instanceof ArrowItem)return s;
            }
            return ItemStack.field_190927_a;
        }
        static int count(PlayerEntity p){
            int total=0;
            for(int i=0;i<p.field_71071_by.func_70302_i_();i++){
                ItemStack s=p.field_71071_by.func_70301_a(i);if(s.func_77973_b() instanceof ArrowItem)total+=s.func_190916_E();
            }
            return total;
        }
        static boolean ranged(ItemStack tool){return tool.func_77973_b() instanceof BowItem||tool.func_77973_b() instanceof CrossbowItem;}
        static int width(Minecraft mc,ItemStack item,int amount){return item.func_190926_b()?0:22+mc.field_71466_p.func_78256_a(Integer.toString(amount));}
        static void icon(MatrixStack pose,Minecraft mc,ItemStack s,int x,int y,boolean left,int amount,boolean ammo){
            if(s.func_190926_b())return;
            mc.func_175599_af().func_180450_b(s,x,y);
            if(!s.func_77984_f()&&!ammo)return;
            String value=Integer.toString(amount);
            int rgb=ammo?0xfff0c4:amount<=s.func_77958_k()*.10?0xff5050:amount<=s.func_77958_k()*.30?0xffbe4d:0xffffff;
            mc.field_71466_p.func_238405_a_(pose,value,left?x+18:x-2-mc.field_71466_p.func_78256_a(value),y+4,rgb|((fade*25)<<24));
        }
        @SubscribeEvent public static void draw(RenderGameOverlayEvent.Post e){
            Minecraft mc=Minecraft.func_71410_x();
            if(fade==0||e.getType()!=RenderGameOverlayEvent.ElementType.ALL||mc.field_71474_y.field_74319_N||mc.field_71462_r!=null)return;
            LivingEntity who=target(mc);
            if(who==null)return;
            if(changed(who))overrideTicks=40;
            boolean left=(corner&1)!=0,top=(corner&2)!=0;
            int w=e.getWindow().func_198107_o(),h=e.getWindow().func_198087_p();
            int dir=left?1:-1,step=top?17:-17;
            if(portrait&&overrideTicks==0&&who instanceof PlayerEntity){
                int at=left?16:w-16;
                InventoryScreen.func_228187_a_(at-dir*(10-fade)*4,top?48:h-3,21,left?-50:50,-who.field_70125_A,who);
                return;
            }
            ItemStack main=who.func_184614_ca(),off=who.func_184592_cb();
            if(!main.func_77984_f()){main=off;off=ItemStack.field_190927_a;}
            if(!main.func_77984_f())main=ItemStack.field_190927_a;
            if(!off.func_77984_f())off=ItemStack.field_190927_a;
            ItemStack arrows=ItemStack.field_190927_a;
            int count=0;
            if((ranged(main)||ranged(off))&&who instanceof PlayerEntity){arrows=arrow((PlayerEntity)who);count=count((PlayerEntity)who);}
            int handWidth=Math.max(width(mc,arrows,count),Math.max(width(mc,main,remaining(main)),width(mc,off,remaining(off))));
            int armorWidth=0;
            for(EquipmentSlotType slot:slots){
                ItemStack piece=who.func_184582_a(slot);armorWidth=Math.max(armorWidth,width(mc,piece,remaining(piece)));
            }
            int x=(left?3:w-19)-dir*(int)Math.ceil((10-fade)*(armorWidth+handWidth+6)/10.0);
            int y=top?4:h-20;
            for(int i=0;i<4;i++){
                ItemStack piece=who.func_184582_a(slots[i]);
                icon(e.getMatrixStack(),mc,piece,x,y+(top?3-i:i)*step,left,remaining(piece),false);
            }
            x+=dir*armorWidth;
            icon(e.getMatrixStack(),mc,main,x,y,left,remaining(main),false);
            icon(e.getMatrixStack(),mc,off,x,y+step,left,remaining(off),false);
            if(count>0)icon(e.getMatrixStack(),mc,arrows,x,y+(off.func_190926_b()?1:2)*step,left,count,true);
        }
    }
}
