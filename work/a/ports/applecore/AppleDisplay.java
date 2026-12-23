package squeek.applecore;

import java.util.*;
import java.io.IOException;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.ForgeIngameGui;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import squeek.applecore.api.AppleCoreAPI;
import squeek.applecore.api.food.FoodValues;

@Mod.EventBusSubscriber(modid="applecore",value=Dist.CLIENT)
public final class AppleDisplay {
    private static final ResourceLocation ICONS=new ResourceLocation("applecore","textures/icons.png");
    private static final String[] KEYS={"show.food.exhaustion.hud.underlay","show.food.stats.in.debug.overlay",
        "show.food.values.hud.overlay","show.food.values.in.tooltip","show.food.values.in.tooltip.always","show.saturation.hud.overlay"};
    private static final boolean[] settings={true,true,true,true,false,true};
    static {
        Path cfg=FMLPaths.CONFIGDIR.get().resolve("AppleCore.cfg");
        try{
            if(!Files.exists(cfg)){
                List<String> lines=new ArrayList<>();
                lines.add("# 依次控制耗尽底纹、调试信息、手持预览、Shift 提示、常驻提示、饱和度覆盖。");
                lines.add("client {");
                for(int i=0;i<KEYS.length;i++)lines.add("    B:"+KEYS[i]+"="+settings[i]);
                lines.add("}");
                Files.write(cfg,lines,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
            }
            for(String l:Files.readAllLines(cfg,StandardCharsets.UTF_8)){
                String line=l.trim();
                for(int i=0;i<KEYS.length;i++)if(line.startsWith("B:"+KEYS[i]+"="))settings[i]=Boolean.parseBoolean(line.substring(line.indexOf('=')+1).trim());
            }
        }catch(IOException ex){System.err.println("AppleCore 无法读取界面配置 "+ex);}
    }
    static void receive(AppleCore.Status s){
        PlayerEntity p=Minecraft.func_71410_x().field_71439_g;
        if(p==null||p.func_145782_y()!=s.id)return;
        AppleCoreAPI.mutator.setSaturation(p,s.saturation);
        AppleCoreAPI.mutator.setExhaustion(p,s.exhaustion);
    }
    public static int duration(ItemStack stack){
        return Math.max(1,FoodHooks.duration(stack,Minecraft.func_71410_x().field_71439_g));
    }
    private static String decimal(float value){return String.format(Locale.ROOT,"%.2f",value).replaceAll("0+$","").replaceAll("\\.$","");}
    @SubscribeEvent public static void debug(RenderGameOverlayEvent.Text e){
        Minecraft mc=Minecraft.func_71410_x();PlayerEntity p=mc.field_71439_g;
        if(p==null||!settings[1]||!mc.field_71474_y.field_74330_P)return;
        FoodStats s=p.func_71024_bL();
        e.getLeft().add(new TranslationTextComponent("applecore.debug",s.func_75116_a(),decimal(s.func_75115_e()),
            decimal(AppleCoreAPI.accessor.getExhaustion(p)),decimal(AppleCoreAPI.accessor.getMaxExhaustion(p))).getString());
    }
    static boolean details(){return settings[4]||settings[3]&&Screen.func_231173_s_();}
    @SubscribeEvent(priority=EventPriority.LOW) public static void tip(ItemTooltipEvent e){
        if(!details()||e.getPlayer()==null)return;
        ItemStack stack=e.getItemStack();
        FoodValues raw=FoodValues.get(stack),v=FoodValues.get(stack,e.getPlayer());
        if(raw==null||v==null||v.hunger==0&&raw.hunger==0&&v.saturationModifier==0)return;
        String hunger=raw.hunger==v.hunger?""+v.hunger:raw.hunger+" → "+v.hunger;
        String sat=raw.getSaturationIncrement()==v.getSaturationIncrement()?decimal(v.getSaturationIncrement()):
            decimal(raw.getSaturationIncrement())+" → "+decimal(v.getSaturationIncrement());
        e.getToolTip().add(new TranslationTextComponent("applecore.nutrition",hunger,sat));
    }
    private static void alpha(float opacity){
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        RenderSystem.color4f(1,1,1,opacity);
    }
    private static void reset(Minecraft mc){
        RenderSystem.color4f(1,1,1,1);
        mc.func_110434_K().func_110577_a(AbstractGui.field_230665_h_);
    }
    private static void icon(MatrixStack m,int x,int y,int u,int v){AbstractGui.func_238463_a_(m,x,y,u,v,9,9,256,256);}
    private static void saturation(Minecraft mc,MatrixStack m,int right,int y,float start,float end,float opacity){
        if(start>=end)return;
        mc.func_110434_K().func_110577_a(ICONS);alpha(opacity);
        for(int i=Math.max(0,(int)(start/2));i<10&&2*i<end;i++){
            float n=end-2*i;
            icon(m,right-9-i*8,y,n>=2?27:n>1?18:n>.5?9:0,0);
        }
        reset(mc);
    }
    @SubscribeEvent(priority=EventPriority.LOW) public static void pre(RenderGameOverlayEvent.Pre e){
        if(!settings[0]||e.getType()!=RenderGameOverlayEvent.ElementType.FOOD)return;
        Minecraft mc=Minecraft.func_71410_x();PlayerEntity p=mc.field_71439_g;
        if(p==null)return;
        int x=e.getWindow().func_198107_o()/2+91,y=e.getWindow().func_198087_p()-ForgeIngameGui.right_height;
        float limit=AppleCoreAPI.accessor.getMaxExhaustion(p);
        int width=limit<=0?0:Math.min(81,(int)(81*AppleCoreAPI.accessor.getExhaustion(p)/limit));
        if(width<=0)return;
        mc.func_110434_K().func_110577_a(ICONS);alpha(.75f);
        AbstractGui.func_238463_a_(e.getMatrixStack(),x-width,y,81-width,18,width,9,256,256);
        reset(mc);
    }
    @SubscribeEvent(priority=EventPriority.LOW) public static void post(RenderGameOverlayEvent.Post e){
        if(e.getType()!=RenderGameOverlayEvent.ElementType.FOOD||!settings[2]&&!settings[5])return;
        Minecraft mc=Minecraft.func_71410_x();PlayerEntity p=mc.field_71439_g;
        if(p==null)return;
        MatrixStack m=e.getMatrixStack();FoodStats stats=p.func_71024_bL();
        int right=e.getWindow().func_198107_o()/2+91,y=e.getWindow().func_198087_p()-ForgeIngameGui.right_height+10;
        if(settings[5])saturation(mc,m,right,y,0,stats.func_75115_e(),1);
        if(!settings[2])return;
        ItemStack held=p.func_184587_cr()?p.func_184607_cu():p.func_184614_ca();
        FoodValues food=FoodValues.get(held,p);
        if(food==null)food=FoodValues.get(p.func_184592_cb(),p);
        if(food==null)return;
        float opacity=.48f+.36f*(float)Math.sin((p.field_70173_aa+e.getPartialTicks())*.27);
        int current=stats.func_75116_a(),after=Math.min(20,current+food.hunger);
        mc.func_110434_K().func_110577_a(AbstractGui.field_230665_h_);
        alpha(opacity);
        for(int i=Math.max(0,current/2);i<10&&i*2<after;i++){
            int base=p.func_70644_a(net.minecraft.potion.Effects.field_76438_s)?88:52;
            icon(m,right-9-i*8,y,base+(i*2+1==after?9:0),27);
        }
        reset(mc);
        if(settings[5])saturation(mc,m,right,y,stats.func_75115_e(),Math.min(after,stats.func_75115_e()+food.getSaturationIncrement()),opacity);
    }
}
