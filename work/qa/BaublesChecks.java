package local.test;

import lazy.baubles.api.BaublesAPI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.entity.player.*;
import net.minecraft.world.GameType;
import static local.test.Checks.*;

/** 只在独立测试世界的最后阶段触发真正的死亡、能力销毁和玩家替换。 */
final class BaublesChecks {
    static PlayerEntity old;
    static void die(ServerPlayerEntity player){
        ok(player.field_70170_p.toString().contains("QA_Jurassic_1165_07_utilityui"),"隔离测试世界");
        player.func_71053_j();player.func_71033_a(GameType.SURVIVAL);
        player.field_71075_bZ.field_75102_a=false;
        ok(BaublesAPI.getBaublesHandler(player).isPresent()&&player.func_70089_S(),"死亡前玩家及饰品栏");
        player.func_174812_G();
        ok(!player.func_70089_S(),"服务端触发死亡");
    }
    static void screen(Minecraft mc,int tick)throws Exception{
        PlayerEntity p=mc.field_71439_g;
        if(tick==300){
            old=p;
            ok(mc.field_71462_r instanceof DeathScreen&&!p.func_70089_S(),"死亡界面 "+mc.field_71462_r);
            call(Class.forName("lazy.baublesinterface.InterfaceRenderer"),"renderInterface",mc.func_228018_at_().func_198107_o(),mc.func_228018_at_().func_198087_p());
            System.out.println("JC_QA BAUBLES_DEATH_CAP "+BaublesAPI.getBaublesHandler(p).isPresent());
            p.func_71004_bE();
        }else{
            ok(old!=null&&p!=old&&p.func_70089_S()&&!(mc.field_71462_r instanceof DeathScreen),"玩家未重生 "+mc.field_71462_r);
            ok(BaublesAPI.getBaublesHandler(p).isPresent(),"重生后饰品能力");
            old=null;
        }
    }
}
