package local.survival;

import static local.survival.Survival.ID;
import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.*;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.Stats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.util.FakePlayer;
import sereneseasons.api.season.SeasonHelper;

// 将原版生存成就页迁入 1.16 进度系统，保留制作、捡起、点火和使用这些动作的区别。
final class TrailProgress {
    static void setup(IEventBus game){
        game.addListener(TrailProgress::crafted);
        game.addListener(TrailProgress::picked);
    }
    static void grant(PlayerEntity owner,String id){
        if(!(owner instanceof ServerPlayerEntity)||owner instanceof FakePlayer||owner.func_184102_h()==null)return;
        ServerPlayerEntity player=(ServerPlayerEntity)owner;
        Advancement goal=player.func_184102_h().func_191949_aK().func_192778_a(new ResourceLocation(ID,"trail/"+id));
        if(goal!=null&&!player.func_192039_O().func_192747_a(goal).func_192105_a())
            player.func_192039_O().func_192750_a(goal,"earned");
    }
    static String creation(ItemStack result){
        if(result.func_190926_b())return null;
        String id=result.func_77973_b().getRegistryName().toString();
        if(id.equals("toughasnails:empty_canteen"))return "thirst_quencher";
        if(id.startsWith(ID+":juice_"))return "thirst_ender";
        if(id.equals(ID+":thermometer"))return "hot_or_cold";
        if(id.equals(ID+":season_clock"))return "that_time_of_year";
        return null;
    }
    static void crafted(PlayerEvent.ItemCraftedEvent e){
        String id=creation(e.getCrafting());
        if(id!=null)grant(e.getPlayer(),id);
    }
    static void picked(PlayerEvent.ItemPickupEvent e){
        if(e.getStack().func_77973_b()==TrailItems.ROD.get())grant(e.getPlayer(),"into_ice");
    }
    static boolean fullYear(int sinceDeath,int duration){return duration>0&&sinceDeath>=duration;}
    static void year(ServerPlayerEntity p){
        if(p.field_70173_aa%200!=0||p instanceof FakePlayer||p.func_184812_l_()||p.func_175149_v())return;
        int lived=p.func_147099_x().func_199060_a(Stats.field_199092_j,Stats.field_188098_h);
        if(fullYear(lived,SeasonHelper.getSeasonState(p.field_70170_p).getCycleDuration()))grant(p,"year_one");
    }
}
