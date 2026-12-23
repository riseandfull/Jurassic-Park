package jurassic.local;

import java.util.List;
import lazy.baubles.api.bauble.*;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.ExperienceOrbEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.loot.*;
import net.minecraft.loot.conditions.RandomChance;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;

@Mod("xprings")
public final class Rings {
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "xprings");
    static final RegistryObject<Ring> SMALL = ITEMS.register("xpr2", () -> new Ring(2));
    static { for (int r : new int[]{5,12}) ITEMS.register("xpr"+r, () -> new Ring(r)); }
    static final RegistryObject<RingsRules.Mining> MINER=ITEMS.register("miners_ring",RingsRules.Mining::new);
    public Rings() {
        RingsRules.register();
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.register(this);
    }
    @SubscribeEvent public void dungeon(LootTableLoadEvent event) {
        if (RingsRules.AVAILABLE.get()&&RingsRules.DUNGEON.get()>0&&event.getName().toString().equals("minecraft:chests/simple_dungeon")) {
            event.getTable().addPool(LootPool.func_216096_a().name("xprings_lesser")
                .func_216046_a(ConstantRange.func_215835_a(1))
                .func_212840_b_(RandomChance.func_216004_a(RingsRules.DUNGEON.get()/100f))
                .func_216045_a(ItemLootEntry.func_216168_a(SMALL.get())).func_216044_b());
        }
    }
    // 阻止 Baubles Reborn 将右键存取经验误判为佩戴操作。
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void use(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.func_77973_b() instanceof Ring)) return;
        event.setCanceled(true);
        event.setCancellationResult(ActionResultType.SUCCESS);
        if (event.getWorld().field_72995_K) return;
        PlayerEntity p=event.getPlayer();
        Ring ring=(Ring)stack.func_77973_b();
        int stored=ring.read(stack);
        if (p.func_225608_bj_()) {
            if (stored>0) ring.release(p,stack);
            else {
                ring.store(p,stack);
            }
        } else ring.write(stack,stored+ring.collect(p,Integer.MAX_VALUE-stored));
        p.func_146105_b(new TranslationTextComponent("xprings.saved",ring.read(stack)),true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public void share(PlayerInteractEvent.EntityInteract event){
        ItemStack stack=event.getItemStack();
        if(!(stack.func_77973_b() instanceof Ring)||!(event.getTarget() instanceof PlayerEntity)||!event.getPlayer().func_225608_bj_())return;
        event.setCancellationResult(stack.func_77973_b().func_111207_a(stack,event.getPlayer(),(PlayerEntity)event.getTarget(),event.getHand()));
        event.setCanceled(true);
    }
    public static final class Ring extends Item implements IBauble {
        final int radius;
        Ring(int radius) { super(new Properties().func_200917_a(1).func_200916_a(ItemGroup.field_78026_f)); this.radius=radius; }
        int reach(){return RingsRules.radius(radius);}
        @Override public void func_150895_a(ItemGroup group,NonNullList<ItemStack> list){
            if(RingsRules.AVAILABLE.get())super.func_150895_a(group,list);
        }
        static long actual(PlayerEntity p){
            int lv=p.field_71068_ca;
            double total=lv<17?(double)lv*(lv+6):lv<32?(2.5*lv-40.5)*lv+360:(4.5*lv-162.5)*lv+2220;
            return Math.round(total+p.field_71106_cc*p.func_71050_bK());
        }
        void store(PlayerEntity p,ItemStack s){
            if(p.field_70170_p.field_72995_K||read(s)>0)return;
            long total=actual(p);
            if(total<=0||total>Integer.MAX_VALUE)return;
            write(s,(int)total);
            p.field_71067_cb=0;p.field_71068_ca=0;p.field_71106_cc=0;
            p.func_195068_e(0);
        }
        int read(ItemStack s) { return s.func_77942_o() ? Math.max(0,s.func_77978_p().func_74762_e("experience")):0; }
        void write(ItemStack s,int xp) { s.func_196082_o().func_74768_a("experience",xp); }
        void release(PlayerEntity p,ItemStack s) {
            int xp=read(s);
            if(xp>0&&!p.field_70170_p.field_72995_K){
                int take=(int)Math.min(xp,Math.max(0L,Integer.MAX_VALUE-Math.max(actual(p),p.field_71067_cb)));
                if(take>0){write(s,xp-take);p.func_195068_e(take);}
            }
        }
        int collect(PlayerEntity p,int limit) {
            int xp=0;
            for (ExperienceOrbEntity orb : p.field_70170_p.func_217357_a(ExperienceOrbEntity.class,p.func_174813_aQ().func_72314_b(reach(),5,reach()))) {
                int value=orb.func_70526_d();
                if (!orb.func_70089_S() || value<=0 || value>limit-xp) continue;
                xp+=value; orb.func_70106_y();
            }
            return xp;
        }
        @Override public BaubleType getBaubleType(ItemStack s){return BaubleType.RING;}
        @Override public void onWornTick(LivingEntity wearer,ItemStack s) {
            if (wearer instanceof PlayerEntity && !wearer.field_70170_p.field_72995_K) {
                PlayerEntity p=(PlayerEntity)wearer;
                int xp=collect(p,(int)Math.max(0L,Integer.MAX_VALUE-Math.max(actual(p),p.field_71067_cb)));
                if (xp>0) p.func_195068_e(xp);
            }
        }
        @Override public void onEquipped(LivingEntity wearer,ItemStack s) {
            if (wearer instanceof PlayerEntity) release((PlayerEntity)wearer,s);
        }
        @Override public ActionResultType func_111207_a(ItemStack s,PlayerEntity p,LivingEntity target,Hand hand) {
            if(!(target instanceof PlayerEntity)||target==p||!p.func_225608_bj_())return ActionResultType.PASS;
            if(!p.field_70170_p.field_72995_K){
                if(read(s)>0)release((PlayerEntity)target,s);
                else if(reach()>=5&&RingsRules.TRANSFER.get()&&p.func_70681_au().nextInt(5)==0)store((PlayerEntity)target,s);
                p.func_146105_b(new TranslationTextComponent("xprings.saved",read(s)),true);
            }
            return ActionResultType.SUCCESS;
        }
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> lines,ITooltipFlag f) {
            lines.add(new TranslationTextComponent("xprings.saved",read(s)));
            lines.add(new TranslationTextComponent("xprings.radius",reach()));
            lines.add(new TranslationTextComponent("xprings.use"));
            if(reach()>=5&&RingsRules.TRANSFER.get())lines.add(new TranslationTextComponent("xprings.transfer"));
        }
    }
}
