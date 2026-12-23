package squeek.applecore.api;

import net.minecraft.entity.player.PlayerEntity;

public interface IAppleCoreMutator {
    void setHunger(PlayerEntity p,int hunger);
    void setSaturation(PlayerEntity p,float value);
    void setExhaustion(PlayerEntity p,float value);
    void setHealthRegenTickCounter(PlayerEntity p,int ticks);
    void setStarveDamageTickCounter(PlayerEntity p,int ticks);
}
