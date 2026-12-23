package squeek.applecore.api.hunger;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.Difficulty;
import net.minecraftforge.eventbus.api.*;

public abstract class StarvationEvent extends Event {
    public final PlayerEntity player;
    public StarvationEvent(PlayerEntity p){player=p;}
    @Event.HasResult public static class AllowStarvation extends StarvationEvent {
        public AllowStarvation(PlayerEntity p){super(p);}
    }
    public static class GetStarveTickPeriod extends StarvationEvent {
        public int starveTickPeriod=80;
        public GetStarveTickPeriod(PlayerEntity p){super(p);}
    }
    @Cancelable public static class Starve extends StarvationEvent {
        public float starveDamage;
        public Starve(PlayerEntity p){
            super(p);
            Difficulty d=p.field_70170_p.func_175659_aa();
            if(p.func_110143_aJ()>10||d==Difficulty.HARD||p.func_110143_aJ()>1&&d==Difficulty.NORMAL)starveDamage=1;
        }
    }
}
