package jurassic.local;

import java.util.Locale;
import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileHelper;
import net.minecraft.util.math.*;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import static jurassic.local.Binoculars.Control.*;

final class BinocularsSight {
    static final String[] directions={"北","东北","东","东南","南","西南","西","西北"};
    static int lastTick=-1;
    static PlayerEntity previous;
    static RayTraceResult cached;
    static RayTraceResult hit(PlayerEntity p){
        if(p==previous&&lastTick==p.field_70173_aa&&cached!=null)return cached;
        previous=p;lastTick=p.field_70173_aa;
        Vector3d eye=p.func_174824_e(1);
        RayTraceResult block=p.func_213324_a(1000,1,false);
        double length=block.func_216346_c()==RayTraceResult.Type.MISS?1000:eye.func_72438_d(block.func_216347_e());
        Vector3d offset=p.func_70040_Z().func_186678_a(length);
        EntityRayTraceResult ent=ProjectileHelper.func_221273_a(p,eye,eye.func_178787_e(offset),
            p.func_174813_aQ().func_216361_a(offset).func_186662_g(1),e->e instanceof LivingEntity&&e!=p&&e.func_70089_S()&&!e.func_175149_v(),length*length);
        cached=ent!=null&&eye.func_72436_e(ent.func_216347_e())<length*length?ent:block;
        return cached;
    }
    static String time(long tick){
        int total=(int)Math.floorMod(tick,24000L),hour=(total/1000+6)%24;
        return String.format(Locale.ROOT,"%02d:%02d %s",hour%12==0?12:hour%12,(total%1000)*60/1000,hour<12?"AM":"PM");
    }
    static String compass(float yaw){
        int bearing=Math.floorMod(Math.round(yaw)+180,360);
        return directions[((bearing+22)/45)%8]+String.format(Locale.ROOT," %03d°",bearing);
    }
    static String button(int key){return keys[key].func_238171_j_().getString();}
    static void draw(RenderGameOverlayEvent.Post e,PlayerEntity p,boolean focused){
        Minecraft mc=Minecraft.func_71410_x();
        MatrixStack m=e.getMatrixStack();FontRenderer font=mc.field_71466_p;
        int w=e.getWindow().func_198107_o(),h=e.getWindow().func_198087_p(),cx=w/2,cy=h/2;
        String clock=time(p.field_70170_p.func_72820_D()),heading=compass(p.field_70177_z);
        String xyz=position(p.func_233580_cy_()),title="",where="",distance="";
        RayTraceResult trace=hit(p);LivingEntity living=null;
        if(trace!=null&&trace.func_216346_c()!=RayTraceResult.Type.MISS){
            double meters=trace.func_216347_e().func_72438_d(p.func_174824_e(1));
            distance=String.format(Locale.ROOT,"%.1f m",meters);
            if(trace instanceof EntityRayTraceResult){
                living=(LivingEntity)((EntityRayTraceResult)trace).func_216348_a();
                title=living.func_200200_C_().getString()+String.format(Locale.ROOT,"  %.1f / %.1f",living.func_110143_aJ(),living.func_110138_aP());
                where=position(living.func_233580_cy_());
            }else{
                BlockPos pos=((BlockRayTraceResult)trace).func_216350_a();
                if(p.field_70170_p.func_175667_e(pos)){
                    title=p.field_70170_p.func_180495_p(pos).func_177230_c().func_235333_g_().getString();
                    where=position(pos);
                }else distance="";
            }
        }
        if(!focused){
            String line=clock+"  "+heading+"   "+xyz+"    §e"+title+"  §7"+where+"  §a"+distance;
            m.func_227860_a_();m.func_227862_a_(.82f,.82f,1);
            String text=font.func_238412_a_(line,(int)(w/.82)-14);
            AbstractGui.func_238467_a_(m,4,3,12+font.func_78256_a(text),17,0x99081419);
            font.func_238405_a_(m,text,8,6,0xffe4eeee);m.func_227865_b_();return;
        }
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.color4f(1,1,1,1);
        mc.func_110434_K().func_110577_a(MASK);
        int side=Math.max(w,h);
        AbstractGui.func_238463_a_(m,(w-side)/2,(h-side)/2,0,0,side,side,side,side);
        RenderSystem.disableBlend();
        String line=clock+"   "+heading;
        AbstractGui.func_238471_a_(m,font,line,cx,9,0xfff3f5d3);
        String[] hints={"放大","缩小","重置","锁定","夜视","速览","标记","列表"};
        m.func_227860_a_();m.func_227862_a_(.76f,.76f,1);
        for(int i=0;i<hints.length;i++){
            boolean on=i==3&&lock||i==4&&night||i==5&&info;
            font.func_238405_a_(m,hints[i]+"  "+button(i),10,11+i*12,on?0xff75f2ad:0xffd1dace);
        }
        m.func_227865_b_();
        String scale=String.format(Locale.ROOT,"%.2f×  %+.1f%%",1/zoom,100-zoom*100);
        font.func_238405_a_(m,scale,w-9-font.func_78256_a(scale),9,0xffa0fbb6);
        if(!title.isEmpty()){
            int tw=Math.min(w-40,Math.max(font.func_78256_a(title),font.func_78256_a(where+"   "+distance))+18);
            AbstractGui.func_238467_a_(m,cx-tw/2,h-66,cx+tw/2,h-40,0xb1091615);
            AbstractGui.func_238471_a_(m,font,font.func_238412_a_(title,tw-8),cx,h-62,0xffffdc7b);
            AbstractGui.func_238471_a_(m,font,where+"   §a"+distance,cx,h-51,0xffe7f0e7);
        }
        if(living!=null){
            int scaleEntity=Math.max(1,(int)(48/Math.max(1,Math.max(living.func_213311_cf(),living.func_213302_cg()))));
            InventoryScreen.func_228187_a_(w-42,81,scaleEntity,0,0,living);
            float fraction=Math.min(1,living.func_110143_aJ()/Math.max(1,living.func_110138_aP()));
            AbstractGui.func_238467_a_(m,w-70,85,w-14,88,0xff53312a);
            AbstractGui.func_238467_a_(m,w-70,85,w-70+(int)(56*fraction),88,0xff75df84);
        }
        AbstractGui.func_238467_a_(m,cx-6,cy,cx+7,cy+1,0xccdbfbe6);
        AbstractGui.func_238467_a_(m,cx,cy-6,cx+1,cy+7,0xccdbfbe6);
        AbstractGui.func_238471_a_(m,font,"XYZ  "+xyz,cx,h-23,0xffdbeed8);
        if(!BinocularsBook.points.isEmpty()){
            BinocularsData.Way point=BinocularsBook.points.get(0);
            font.func_238405_a_(m,font.func_238412_a_(point.name,82),8,h-34,0xffffda8a);
            font.func_238405_a_(m,position(point.feet()),8,h-22,0xffc6d3cb);
        }
    }
}
