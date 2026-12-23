package squeek.applecore.api.hunger;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraftforge.eventbus.api.*;

public abstract class HealthRegenEvent extends Event {
    public final PlayerEntity player;
    public HealthRegenEvent(PlayerEntity p){player=p;}
    @Event.HasResult public static class AllowRegen extends HealthRegenEvent {
        public AllowRegen(PlayerEntity p){super(p);}
    }
    @Event.HasResult public static class AllowSaturatedRegen extends HealthRegenEvent {
        public AllowSaturatedRegen(PlayerEntity p){super(p);}
    }
    public static class GetRegenTickPeriod extends HealthRegenEvent {
        public int regenTickPeriod=80;
        public GetRegenTickPeriod(PlayerEntity p){super(p);}
    }
    public static class GetSaturatedRegenTickPeriod extends HealthRegenEvent {
        public int regenTickPeriod=10;
        public GetSaturatedRegenTickPeriod(PlayerEntity p){super(p);}
    }
    @Cancelable public static class PeacefulRegen extends HealthRegenEvent {
        public float deltaHealth=1;
        public PeacefulRegen(PlayerEntity p){super(p);}
    }
    @Cancelable public static class Regen extends HealthRegenEvent {
        public float deltaHealth=1,deltaExhaustion=4;
        public Regen(PlayerEntity p){super(p);}
    }
    @Cancelable public static class SaturatedRegen extends HealthRegenEvent {
        public float deltaHealth,deltaExhaustion;
        public SaturatedRegen(PlayerEntity p){
            super(p);
            deltaExhaustion=Math.min(4,p.func_71024_bL().func_75115_e());
            deltaHealth=deltaExhaustion/4;
        }
    }
}
