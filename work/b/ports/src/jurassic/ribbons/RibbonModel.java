package jurassic.ribbons;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.entity.LivingEntity;
import java.io.*;
import java.util.*;

final class RibbonModel extends BipedModel<LivingEntity> {
    static final Map<String,RibbonModel> CACHE=new HashMap<>();
    final float[] vertices;
    static RibbonModel get(String color){return CACHE.computeIfAbsent(color,RibbonModel::new);}
    private RibbonModel(String color){
        super(0f);
        try(DataInputStream in=new DataInputStream(new BufferedInputStream(RibbonModel.class.getResourceAsStream("/jurassic/ribbons/"+color+".mesh")))){
            vertices=new float[in.readInt()*8];
            for(int i=0;i<vertices.length;i++)vertices[i]=in.readFloat();
        }catch(IOException ex){throw new IllegalStateException("无法读取发圈模型 "+color,ex);}
    }
    @Override public void func_225598_a_(MatrixStack matrices,IVertexBuilder vertex,int light,int overlay,float r,float g,float b,float a){
        // 头部节点继承人物姿势和视角。顶点坐标与法线已经在构建时变换到 1.16.5 的局部空间。
        matrices.func_227860_a_();
        field_78116_c.func_228307_a_(matrices);
        MatrixStack.Entry transform=matrices.func_227866_c_();
        for(int i=0;i<vertices.length;i+=8){
            vertex.func_227888_a_(transform.func_227870_a_(),vertices[i],vertices[i+1],vertices[i+2])
                  .func_227885_a_(r,g,b,a).func_225583_a_(vertices[i+3],vertices[i+4])
                  .func_227891_b_(overlay).func_227886_a_(light)
                  .func_227887_a_(transform.func_227872_b_(),vertices[i+5],vertices[i+6],vertices[i+7])
                  .func_181675_d();
        }
        matrices.func_227865_b_();
    }
}
