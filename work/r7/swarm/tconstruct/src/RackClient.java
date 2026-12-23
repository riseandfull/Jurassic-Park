package local.tinker;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.model.ItemCameraTransforms;
import net.minecraft.client.renderer.tileentity.*;
import net.minecraft.item.*;
import net.minecraft.util.math.vector.Vector3f;

/** 把正在晾晒的物品挂在横梁下，保留物品的自定义贴图、附魔光效和材质。 */
final class RackClient extends TileEntityRenderer<LegacyRack.Hook> {
    RackClient(TileEntityRendererDispatcher dispatcher){super(dispatcher);}
    @Override public void func_225616_a_(LegacyRack.Hook hook,float delta,MatrixStack m,IRenderTypeBuffer buffer,int light,int overlay){
        ItemStack stack=hook.stack();
        if(stack.func_190926_b()||!(hook.func_195044_w().func_177230_c() instanceof LegacyRack))return;
        int face=hook.func_195044_w().func_177229_b(LegacyRack.FACE);
        boolean block=stack.func_77973_b() instanceof BlockItem;
        float scale=block?.5f:.875f;
        m.func_227860_a_();
        m.func_227861_a_(.5,(block?.5:.40625)-(face>=6?.75:0),.5);
        m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(-90*(face<4?face:face%2)));
        if(face<4)m.func_227861_a_(0,0,block?-.249:-.375);
        m.func_227862_a_(scale,scale,scale);
        Minecraft.func_71410_x().func_175599_af().func_229110_a_(stack,ItemCameraTransforms.TransformType.FIXED,light,overlay,m,buffer);
        m.func_227865_b_();
    }
}
