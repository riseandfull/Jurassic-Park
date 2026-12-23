package local.test;

import java.nio.FloatBuffer;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.util.ScreenShotHelper;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import static local.test.Checks.*;

/** 仅隔离环境。采样 OptiFine 交换缓冲区，不改变纹理或最终着色结果。 */
final class ShaderProbe {
    static FloatBuffer data;
    static void sample(int index,int phase,Minecraft mc)throws Exception{
        Class<?> sh=Class.forName("net.optifine.shaders.Shaders");
        int before=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try{
            Object flip=read(read(sh,"dfb"),"colorTexturesFlip");
            int n=Math.min(8,(Integer)read(sh,"usedColorBuffers"));
            for(int i=0;i<n;i++){
                for(String side:new String[]{"A","B"}){
                    int id=(Integer)call(flip,"get"+side,i);
                    if(!GL11.glIsTexture(id))continue;
                    GL11.glBindTexture(GL11.GL_TEXTURE_2D,id);
                    int w=GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D,0,GL11.GL_TEXTURE_WIDTH);
                    int h=GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D,0,GL11.GL_TEXTURE_HEIGHT);
                    if(w<1||h<1||w>2048||h>2048)continue;
                    if(data==null||data.capacity()<w*h*4)data=BufferUtils.createFloatBuffer(w*h*4);
                    data.clear();
                    GL11.glGetTexImage(GL11.GL_TEXTURE_2D,0,GL11.GL_RGBA,GL11.GL_FLOAT,data);
                    double[] sums=new double[4];int bad=0,count=0;
                    double min=Double.MAX_VALUE,max=-min;
                    for(int y=0;y<h;y+=7)for(int x=0;x<w;x+=7){
                        int p=4*(y*w+x);
                        for(int c=0;c<4;c++){
                            float v=data.get(p+c);
                            if(!Float.isFinite(v)){bad++;continue;}
                            sums[c]+=v;
                            if(c!=3){min=Math.min(min,v);max=Math.max(max,v);}
                        }
                        count++;
                    }
                    System.out.println(String.format(Locale.ROOT,
                        "JC_QA PROBE %02d %d %d%s %dx%d mean=%.5g,%.5g,%.5g,%.5g min=%.5g max=%.5g nonfinite=%d",
                        index,phase,i,side,w,h,sums[0]/count,sums[1]/count,sums[2]/count,sums[3]/count,min,max,bad));
                }
            }
        }finally{GL11.glBindTexture(GL11.GL_TEXTURE_2D,before);}
        String name=String.format(Locale.ROOT,"QA-probe-%02d-%03d.png",index,phase);
        ScreenShotHelper.func_148259_a(mc.field_71412_D,name,mc.func_228018_at_().func_198109_k(),
            mc.func_228018_at_().func_198091_l(),mc.func_147110_a(),msg->System.out.println("JC_QA PROBE_SHOT "+msg.getString()));
    }
}

