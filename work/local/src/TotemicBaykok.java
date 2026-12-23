package local.heritage;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import java.util.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.client.renderer.entity.model.*;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.util.*;
import local.heritage.Totemic.Baykok;

/** 原版 Baykok 的 13 块骨骼与 16 块半透明外层使用两次独立绘制。 */
final class TotemicBaykok extends EntityModel<Baykok> implements IHasArm {
    static final ResourceLocation TEXTURE=new ResourceLocation("totemic","textures/entity/baykok.png");
    static final class Renderer extends MobRenderer<Baykok,TotemicBaykok>{
        Renderer(EntityRendererManager manager){
            super(manager,new TotemicBaykok(),.5f);
            func_177094_a(new LayerRenderer<Baykok,TotemicBaykok>(this){
                @Override public void func_225628_a_(MatrixStack m,IRenderTypeBuffer buffers,int l,Baykok entity,float swing,float strength,float time,float age,float yaw,float pitch){
                    if(entity.func_82150_aj())return;
                    IVertexBuilder layer=buffers.getBuffer(RenderType.func_228644_e_(TEXTURE));
                    func_215332_c().draw(func_215332_c().skin,m,layer,l,LivingRenderer.func_229117_c_(entity,0),1,1,1,1);
                }
            });
            func_177094_a(new HeldItemLayer<>(this));
        }
        @Override public ResourceLocation func_110775_a(Baykok boss){return TEXTURE;}
    }
    final Map<String,ModelRenderer> parts=new HashMap<>();
    final ModelRenderer[] skeleton,skin;
    TotemicBaykok(){
        field_78090_t=256;field_78089_u=256;
        box("rightleg",99,110,false,-1.0f, 9.0f, 1.0f,-2.5f, 0.0f, -1.5f, 3, 8, 3,-0.27925268f, -0.0f, 0.06981317f);
        box("clavicle",45,47,false,0.0f, 1.0f, 0.0f,-5.0f, -9.0f, -1.0f, 10, 2, 4,0.08726646f, -0.0f, 0.0f);
        box("righthand",18,69,false,-6.0f, -6.0f, 0.0f,-2.0f, 6.0f, 0.9f, 3, 8, 4,-0.286234f, -0.0f, 0.0f);
        box("torso2",47,56,false,0.0f, 1.0f, 0.0f,-4.0f, -7.0f, -1.0f, 8, 5, 4,0.08726646f, -0.0f, 0.0f);
        box("rightarm",18,53,false,-6.0f, -6.0f, 0.0f,-2.0f, 0.0f, -1.6f, 3, 8, 4,0.08726646f, -0.0f, 0.0f);
        box("leftarm",18,53,true,7.0f, -6.0f, 0.0f,-2.0f, 0.0f, -1.6f, 3, 8, 4,0.08726646f, -0.0f, 0.0f);
        box("rightfoot",99,125,false,-1.0f, 9.0f, 1.0f,-3.0f, 7.0f, -3.5f, 3, 8, 3,0,0,0);
        box("leftfoot",99,125,false,1.0f, 9.0f, 1.0f,0.0f, 7.0f, -3.5f, 3, 8, 3,0,0,0);
        box("pelvis",47,82,false,0.0f, 5.0f, 0.0f,-3.5f, -1.0f, -0.5f, 7, 5, 4,-0.13962634f, -0.0f, 0.0f);
        box("torso1",47,68,false,0.0f, 1.0f, 0.0f,-4.0f, -2.0f, -1.0f, 8, 6, 4,0.08726646f, -0.0f, 0.0f);
        box("shoulder2",18,43,false,-5.0f, -6.0f, 0.0f,-3.0f, -2.0f, -1.6f, 3, 2, 4,0.08726646f, -0.0f, 0.0f);
        box("shoulder1",18,43,true,8.0f, -6.0f, 0.0f,-3.0f, -2.0f, -1.6f, 3, 2, 4,0.08726646f, -0.0f, 0.0f);
        box("leftleg",99,110,false,1.0f, 9.0f, 1.0f,-0.5f, 0.0f, -1.5f, 3, 8, 3,-0.27925268f, -0.0f, -0.06981317f);
        box("neck",48,37,false,0.0f, 1.0f, -0.5f,-3.0f, -10.0f, -0.5f, 6, 1, 4,0.08726646f, -0.0f, 0.0f);
        box("head",45,20,false,0.0f, -9.0f, -0.5f,-3.0f, -6.0f, -1.5f, 6, 6, 6,0.08726646f, -0.0f, 0.0f);
        box("lefthand",18,69,true,7.0f, -6.0f, 0.0f,-2.0f, 6.0f, 0.9f, 3, 8, 4,-0.286234f, -0.0f, 0.0f);
        box("leftfootbone",120,125,false,1.0f, 9.0f, 1.0f,0.5f, 7.0f, -3.0f, 2, 8, 2,0,0,0);
        box("rightfootbone",120,125,false,-1.0f, 9.0f, 1.0f,-2.5f, 7.0f, -3.0f, 2, 8, 2,0,0,0);
        box("leftlegbone",120,110,false,1.0f, 9.0f, 1.0f,0.0f, -1.0f, -1.0f, 2, 9, 2,-0.27925268f, 0.0f, -0.06981317f);
        box("rightlegbone",120,110,false,-1.0f, 9.0f, 1.0f,-2.0f, -1.0f, -1.0f, 2, 9, 2,-0.27925268f, 0.0f, 0.06981317f);
        box("claviclebone",145,47,false,0.0f, 1.0f, 0.0f,-7.5f, -8.5f, 0.0f, 15, 1, 2,0.08726646f, -0.0f, 0.0f);
        box("leftarmbone",120,53,true,7.0f, -6.0f, 0.0f,-1.5f, -0.5f, -0.6f, 2, 8, 2,0.08726646f, -0.0f, 0.0f);
        box("rightarmbone",120,53,false,-6.0f, -6.0f, 0.0f,-1.5f, -0.5f, -0.6f, 2, 8, 2,0.08726646f, -0.0f, 0.0f);
        box("lefthandbone",120,69,true,7.0f, -6.0f, 0.0f,-1.5f, 6.5f, 1.9f, 2, 7, 2,-0.286234f, -0.0f, 0.0f);
        box("righthandbone",120,69,false,-6.0f, -6.0f, 0.0f,-1.5f, 6.5f, 1.9f, 2, 7, 2,-0.286234f, -0.0f, 0.0f);
        box("skull",120,20,false,0.0f, -9.0f, -0.5f,-2.5f, -5.5f, -1.0f, 5, 5, 5,0.08726646f, -0.0f, 0.0f);
        box("spine",95,37,false,0.0f, 1.0f, -0.5f,-1.0f, -10.0f, 1.0f, 2, 16, 2,0.08726646f, -0.0f, 0.0f);
        box("pelvisbone",120,82,false,0.0f, 5.0f, 0.0f,-3.0f, 1.3f, 0.0f, 6, 2, 3,-0.13962634f, -0.0f, 0.0f);
        box("ribs",145,56,false,0.0f, 1.0f, 0.0f,-3.5f, -7.0f, -0.6f, 7, 11, 3,0.08726646f, -0.0f, 0.0f);
        skeleton=group("ribs leftfootbone rightfootbone leftlegbone rightlegbone claviclebone leftarmbone rightarmbone lefthandbone righthandbone skull spine pelvisbone");
        skin=group("leftfoot rightfoot leftleg rightleg pelvis torso1 torso2 clavicle shoulder1 shoulder2 lefthand righthand leftarm rightarm head neck");
    }
    private ModelRenderer[] group(String ids){
        return Arrays.stream(ids.split(" ")).map(parts::get).toArray(ModelRenderer[]::new);
    }
    private void box(String id,int u,int v,boolean mirror,float px,float py,float pz,float x,float y,float z,float w,float h,float d,float rx,float ry,float rz){
        ModelRenderer b=new ModelRenderer(this,u,v);
        b.field_78809_i=mirror;b.field_78800_c=px;b.field_78797_d=py;b.field_78798_e=pz;
        b.func_228301_a_(x,y,z,w,h,d,0);
        b.field_78795_f=rx;b.field_78796_g=ry;b.field_78808_h=rz;
        parts.put(id,b);
    }
    private void pose(String side,String shoulder,float swing,float armOffset){
        float a=swing+armOffset;
        parts.get(shoulder).field_78795_f=parts.get(side+"arm").field_78795_f=parts.get(side+"armbone").field_78795_f=a+.08726646f;
        parts.get(side+"hand").field_78795_f=parts.get(side+"handbone").field_78795_f=a-.286234f;
        parts.get(side+"leg").field_78795_f=parts.get(side+"legbone").field_78795_f=swing*1.4f-.27925268f;
        parts.get(side+"foot").field_78795_f=parts.get(side+"footbone").field_78795_f=swing*1.4f;
    }
    @Override public void func_225597_a_(Baykok boss,float swing,float amount,float age,float yaw,float pitch){
        parts.get("head").field_78795_f=parts.get("skull").field_78795_f=pitch*.0174532925f+.08726646f;
        parts.get("head").field_78796_g=parts.get("skull").field_78796_g=yaw*.0174532925f;
        float step=(float)Math.cos(swing*.6662f)*amount;
        pose("left","shoulder1",step,0);
        pose("right","shoulder2",-step,-.62831855f);
    }
    @Override public void func_225599_a_(HandSide hand,MatrixStack m){
        boolean right=hand==HandSide.RIGHT;
        parts.get(right?"righthand":"lefthand").func_228307_a_(m);
        m.func_227861_a_(right?-.075:.075,.25,.09);
    }
    void draw(ModelRenderer[] boxes,MatrixStack m,IVertexBuilder v,int light,int overlay,float r,float g,float b,float a){
        for(ModelRenderer box:boxes)box.func_228309_a_(m,v,light,overlay,r,g,b,a);
    }
    @Override public void func_225598_a_(MatrixStack m,IVertexBuilder v,int light,int overlay,float r,float g,float b,float a){
        draw(skeleton,m,v,light,overlay,r,g,b,a);
    }
}
