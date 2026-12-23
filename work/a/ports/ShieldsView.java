package jurassic.local;

import java.lang.reflect.Method;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.model.*;
import net.minecraft.client.renderer.tileentity.ItemStackTileEntityRenderer;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** 盾柄与盾钉沿用旧版网格参数，正面由当前资源包的苹果物品模型绘制。 */
@Mod.EventBusSubscriber(modid="apple_shields",bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ShieldsView extends ItemStackTileEntityRenderer {
    static final ResourceLocation METAL=new ResourceLocation("apple_shields","textures/models/shield_boss_and_handle.png");
    final ModelRenderer handle=new ModelRenderer(64,64,26,0).func_228300_a_(-1,-3,-1,2,6,6);
    final ModelRenderer boss=new ModelRenderer(64,64,7,4).func_228300_a_(-1.5f,-1.5f,-3,3,3,1);
    final ModelRenderer pin=new ModelRenderer(64,64,7,9).func_228300_a_(-.5f,-.5f,-4,1,1,1);
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){
        e.enqueueWork(()->{
            try{
                Method register=ItemModelsProperties.class.getDeclaredMethod("func_239418_a_",Item.class,ResourceLocation.class,IItemPropertyGetter.class);
                register.setAccessible(true);
                IItemPropertyGetter blocking=(s,w,p)->p!=null&&p.func_184587_cr()&&p.func_184607_cu()==s?1:0;
                for(net.minecraftforge.fml.RegistryObject<Item> entry:Shields.ITEMS.getEntries())if(entry.get() instanceof Shields.AppleShield)
                    register.invoke(null,entry.get(),new ResourceLocation("blocking"),blocking);
            }catch(ReflectiveOperationException ex){throw new IllegalStateException("无法挂接苹果盾格挡姿态",ex);}
        });
    }
    @Override public void func_239207_a_(ItemStack stack,ItemCameraTransforms.TransformType view,MatrixStack pose,IRenderTypeBuffer buffers,int light,int overlay){
        if(!(stack.func_77973_b() instanceof Shields.AppleShield))return;
        Shields.AppleShield shield=(Shields.AppleShield)stack.func_77973_b();
        pose.func_227860_a_();
        pose.func_227862_a_(1,-1,-1);
        IVertexBuilder b=buffers.getBuffer(RenderType.func_228638_b_(METAL));
        handle.func_228308_a_(pose,b,light,overlay);
        boss.func_228308_a_(pose,b,light,overlay);
        pin.func_228308_a_(pose,b,light,overlay);
        pose.func_227865_b_();
        pose.func_227860_a_();
        pose.func_227861_a_(0,.15,.1);
        pose.func_227862_a_(1.25f,1.25f,1.25f);
        Minecraft.func_71410_x().func_175599_af().func_229110_a_(new ItemStack(shield.face()),ItemCameraTransforms.TransformType.NONE,light,overlay,pose,buffers);
        pose.func_227865_b_();
    }
}
