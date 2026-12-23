package jurassic.forest;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import forestry.storage.items.ItemCrated;
import forestry.storage.models.CrateModel;
import net.minecraft.client.gui.ScreenManager;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.IModelLoader;
import net.minecraftforge.client.model.ModelLoaderRegistry;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import static jurassic.forest.Forest.*;

@Mod.EventBusSubscriber(modid=ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
public final class ForestView extends ContainerScreen<Infusion> {
    static final ResourceLocation ART=new ResourceLocation(ID,"textures/gui/infuser.png");
    @SubscribeEvent public static void setup(FMLClientSetupEvent event){
        event.enqueueWork(()->ScreenManager.func_216911_a(MENU.get(),ForestView::new));
        event.enqueueWork(GreenView::setup);
        event.enqueueWork(()->{
            RenderTypeLookup.setRenderLayer(MushroomFarm.BROWN.get(),RenderType.func_228643_e_());
            RenderTypeLookup.setRenderLayer(MushroomFarm.RED.get(),RenderType.func_228643_e_());
        });
    }
    @SubscribeEvent public static void colors(ColorHandlerEvent.Item e){
        e.getItemColors().func_199877_a((s,n)->n==1?(s.func_77973_b()==SHORT.get()?15505945:12975871):0xffffff,SHORT.get(),CURATIVE.get());
        FruitCrates.CRATES.values().forEach(ref->{
            ItemCrated box=ref.get();
            e.getItemColors().func_199877_a(box::getColorFromItemStack,box);
        });
    }
    // 正式版加载器固定查询 forestry 命名空间。仅改查找入口，几何、材质和内容图层继续由 CrateModel 处理。
    @SubscribeEvent public static void crates(ModelRegistryEvent ignored){
        ModelLoaderRegistry.registerLoader(new ResourceLocation(ID,"crate-filled"),new IModelLoader<CrateModel>(){
            public void func_195410_a(net.minecraft.resources.IResourceManager resources){CrateModel.clearCachedQuads();}
            public CrateModel read(JsonDeserializationContext ctx,JsonObject json){
                return new CrateModel(FruitCrates.CRATES.get(json.get("variant").getAsString()).get());
            }
        });
    }
    final Infusion menu;
    ForestView(Infusion menu,PlayerInventory inventory,ITextComponent title){
        super(menu,inventory,title);this.menu=menu;
        field_146999_f=176;field_147000_g=185;
    }
    @Override protected void func_230450_a_(MatrixStack m,float tick,int mouseX,int mouseY){
        RenderSystem.color4f(1,1,1,1);
        field_230706_i_.func_110434_K().func_110577_a(ART);
        func_238474_b_(m,field_147003_i,field_147009_r,0,0,176,185);
    }
    @Override protected void func_230451_b_(MatrixStack m,int mx,int my){
        for(int i=0;i<4;i++){
            int type=Infusion.pollen(menu.contents.func_70301_a(i+2));
            String text=type==21?"普通花粉 · 解毒 III":type==20?"结晶花粉 · 解毒 II":"放入花粉";
            field_230712_o_.func_238421_b_(m,text,32,16+i*20,type==21?0xffce71:type==20?0x9ee1ff:0x909ba1);
        }
    }
    @Override public void func_230430_a_(MatrixStack m,int x,int y,float tick){
        func_230446_a_(m);super.func_230430_a_(m,x,y,tick);func_230459_a_(m,x,y);
    }
}
