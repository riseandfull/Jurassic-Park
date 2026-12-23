package squeek.applecore.api.hunger;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraftforge.eventbus.api.*;

public class HungerRegenEvent extends Event {
    public final PlayerEntity player;
    public HungerRegenEvent(PlayerEntity p){player=p;}
    @Cancelable public static class PeacefulRegen extends HungerRegenEvent {
        public int deltaHunger=1;
        public PeacefulRegen(PlayerEntity p){super(p);}
    }
}
