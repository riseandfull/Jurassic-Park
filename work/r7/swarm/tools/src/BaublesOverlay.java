package jurassic.utilities.wheel;

import lazy.baubles.api.BaublesAPI;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 死亡、重生和换维度时旧玩家的物品能力会先失效，此时跳过该帧，下一帧重取当前玩家。 */
@Mixin(targets="lazy.baublesinterface.InterfaceRenderer",remap=false)
abstract class BaublesOverlay {
    @Inject(method="renderInterface(II)V",at=@At("HEAD"),cancellable=true,remap=false)
    private static void jurassic$checkPlayer(int width,int height,CallbackInfo ci){
        PlayerEntity player=Minecraft.func_71410_x().field_71439_g;
        if(player==null||!player.func_70089_S()||!BaublesAPI.getBaublesHandler(player).isPresent())ci.cancel();
    }
}
