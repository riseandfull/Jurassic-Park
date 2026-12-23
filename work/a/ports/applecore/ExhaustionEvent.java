package squeek.applecore.api.hunger;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.Difficulty;
import net.minecraftforge.eventbus.api.*;

public abstract class ExhaustionEvent extends Event {
    public final PlayerEntity player;
    public ExhaustionEvent(PlayerEntity p){player=p;}
    @Event.HasResult public static class AllowExhaustion extends ExhaustionEvent {
        public AllowExhaustion(PlayerEntity p){super(p);}
    }
    public static class GetMaxExhaustion extends ExhaustionEvent {
        public float maxExhaustionLevel=4f;
        public GetMaxExhaustion(PlayerEntity p){super(p);}
    }
    @Cancelable public static class Exhausted extends ExhaustionEvent {
        public final float currentExhaustionLevel;
        public float deltaExhaustion,deltaSaturation;
        public int deltaHunger;
        public Exhausted(PlayerEntity p,float amount,float current){
            super(p);currentExhaustionLevel=current;deltaExhaustion=-amount;
            if(p.func_71024_bL().func_75115_e()>0)deltaSaturation=-1;
            else if(p.field_70170_p.func_175659_aa()!=Difficulty.PEACEFUL)deltaHunger=-1;
        }
    }
}
