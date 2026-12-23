package local.jurassic;
import java.util.*;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.tileentity.*;
import net.minecraft.client.renderer.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;

final class LabRenderer extends TileEntityRenderer<Lab.Device>{
    final Map<String,Client.Body> models=new HashMap<>();
    LabRenderer(TileEntityRendererDispatcher dispatcher){
        super(dispatcher);
        for(int i=1;i<8;i++)add(Jurassic.MACHINES[i]);
        add("embryo_calcification_machine_egg");add("incubator_egg");
    }
    void add(String id){
        Client.Body body=new Client.Body(id);
        body.func_225597_a_(null,0,0,0,0,0);models.put(id,body);
    }
    void solid(Client.Body model,String skin,MatrixStack m,IRenderTypeBuffer buf,int light,int overlay){
        m.func_227860_a_();m.func_227862_a_(1,-1,1);
        model.func_225598_a_(m,buf.getBuffer(RenderType.func_228644_e_(new ResourceLocation("jurassicraft","textures/lab/"+skin+".png"))),light,overlay,1,1,1,1);
        m.func_227865_b_();
    }
    static final double[] X={-.3,-.3,0,.3,.3},Z={-.3,.3,0,.3,-.3};
    @Override public void func_225616_a_(Lab.Device d,float delta,MatrixStack m,IRenderTypeBuffer buf,int light,int overlay){
        Block block=d.func_195044_w().func_177230_c();
        if(!(block instanceof Lab.Machine)||d.func_145831_w()==null)return;
        int step=((Lab.Machine)block).step;
        String id=Jurassic.MACHINES[step];
        long now=d.func_145831_w().func_82737_E();
        m.func_227860_a_();m.func_227861_a_(.5,1.5,.5);
        m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_(-d.facing*90f));
        if(step>0&&step<8){
            boolean loaded=!d.sample.func_190926_b();
            Client.Body body=models.get(step==5&&loaded?id+"_egg":id);
            if(step==4)for(Client.Part p:body.parts)if(p.name.startsWith("petri dish"))p.bone.field_78806_j=loaded;
            solid(body,step==4&&!loaded?id+"_no_test_tubes":id,m,buf,light,overlay);
        }
        for(int lane=0;lane<d.lanes();lane++){
            ItemStack stack=d.active(lane);
            if(stack.func_190926_b()||step==4||step==5)continue;
            m.func_227860_a_();
            if(step==6){
                m.func_227861_a_(X[lane],lane==2?-.2:-.25,Z[lane]);
                m.func_227862_a_(.5f,.5f,.5f);
                solid(models.get("incubator_egg"),"incubator_egg",m,buf,light,overlay);
            }else{
                if(step==2){
                    m.func_227861_a_(.2,-.6-.15*lane+.01*Math.sin((now%120+delta)*.05),.15);
                    m.func_227863_a_(Vector3f.field_229179_b_.func_229187_a_(90));
                }else{
                    m.func_227861_a_(step==1?.225:0,step==1?-.25:-.28,step==1?-.125:0);
                    m.func_227863_a_(Vector3f.field_229181_d_.func_229187_a_((now%120+delta)*3f));
                }
                m.func_227862_a_(.31f,.31f,.31f);
                Minecraft.func_71410_x().func_175599_af().func_229110_a_(stack,ItemCameraTransforms.TransformType.FIXED,now>=d.end(lane)?15728880:light,overlay,m,buf);
            }
            m.func_227865_b_();
        }
        m.func_227865_b_();
    }
}

