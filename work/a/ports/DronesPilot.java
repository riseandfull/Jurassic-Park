package jurassic.local;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static jurassic.local.Drones.*;

@Mod.EventBusSubscriber(modid="drones",value=Dist.CLIENT)
public final class DronesPilot{
    static final KeyBinding[] keys=new KeyBinding[7];
    static{
        int[] defaults={328,322,324,326,329,323,325};
        for(int i=0;i<7;i++)keys[i]=new KeyBinding("key.drones.move"+i,defaults[i],"key.categories.drones");
    }
    static int previous=-1,sent,active=-1;
    static void tick(PlayerEntity p,Copter d){
        CompoundNBT style=d.func_184212_Q().func_187225_a(Copter.STYLE);
        if(!style.func_74767_n("pilot")||style.func_74762_e("mode")!=2)return;
        int mask=0;
        if(Minecraft.func_71410_x().field_71462_r==null)for(int i=0;i<7;i++)if(keys[i].func_151470_d())mask|=1<<i;
        if(active!=d.func_145782_y()||mask!=previous||++sent>=5){
            active=d.func_145782_y();sent=0;previous=mask;DronesSystems.WIRE.sendToServer(new DronesSystems.Stick(active,mask));
        }
    }
    @SubscribeEvent public static void camera(EntityViewRenderEvent.CameraSetup e){
        Minecraft mc=Minecraft.func_71410_x();
        if(!(mc.func_175606_aa() instanceof Copter)||mc.field_71439_g==null)return;
        Copter d=(Copter)mc.func_175606_aa();CompoundNBT a=d.func_184212_Q().func_187225_a(Copter.STYLE);
        int mode=a.func_74762_e("camera");
        float yaw=a.func_74762_e("mode")==2?mc.field_71439_g.field_70177_z:d.field_70177_z;
        e.setYaw(yaw+(mode==2?180:0));e.setPitch(mode==1?89:Math.min(89,Math.max(-89,a.func_74762_e("pitch")+(a.func_74762_e("mode")==2?mc.field_71439_g.field_70125_A:0))));
    }
    @SubscribeEvent public static void hud(RenderGameOverlayEvent.Post e){
        Minecraft mc=Minecraft.func_71410_x();
        if(e.getType()!=RenderGameOverlayEvent.ElementType.ALL||!(mc.func_175606_aa() instanceof Copter)||mc.field_71462_r!=null)return;
        Copter d=(Copter)mc.func_175606_aa();CompoundNBT a=d.func_184212_Q().func_187225_a(Copter.STYLE);
        String info="无人机   "+DronesSystems.coord(d.func_233580_cy_())+"   电量 "+a.func_74762_e("charge")+"/"+a.func_74762_e("max")+"   油门 "+a.func_74762_e("power")+"%";
        mc.field_71466_p.func_238405_a_(e.getMatrixStack(),info,6,6,0xafffed);
    }
}
