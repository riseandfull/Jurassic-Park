package jurassic.forest;

import java.util.*;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.container.*;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.util.text.*;
import net.minecraft.world.World;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.registries.*;

@Mod(Forest.ID)
public final class Forest {
    static final String ID="jurassicforest";
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,ID);
    static final DeferredRegister<ContainerType<?>> MENUS=DeferredRegister.create(ForgeRegistries.CONTAINERS,ID);
    static final RegistryObject<Item> INFUSER=ITEMS.register("infuser",Infuser::new);
    static final RegistryObject<Item> SHORT=ITEMS.register("mead_short",()->new Mead(false));
    static final RegistryObject<Item> CURATIVE=ITEMS.register("mead_curative",()->new Mead(true));
    static final RegistryObject<ContainerType<Infusion>> MENU=MENUS.register("infuser",()->IForgeContainerType.create(
        (id,inv,b)->new Infusion(id,inv,b.readBoolean()?Hand.OFF_HAND:Hand.MAIN_HAND)));
    static final ItemGroup GROUP=new ItemGroup(ID){
        @Override public ItemStack func_78016_d(){return new ItemStack(INFUSER.get());}
    };
    public Forest(){
        net.minecraftforge.eventbus.api.IEventBus bus=FMLJavaModLoadingContext.get().getModEventBus();
        Kiln.register();
        ForestJobs.register(bus);
        MushroomFarm.register(bus);
        OrchardPath.register(bus);
        Greenhouse.register(bus);
        FruitCrates.register();
        VesselRecipe.register(bus);
        bus.addListener(StampRule::setup);
        ITEMS.register(bus);
        MENUS.register(bus);
    }
    static Item.Properties handTool(){return new Item.Properties().func_200916_a(GROUP).func_200917_a(1);}
    static final class Infuser extends Item {
        Infuser(){super(handTool());}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand h){
            if(p instanceof ServerPlayerEntity&&!p.func_175149_v()){
                NetworkHooks.openGui((ServerPlayerEntity)p,new SimpleNamedContainerProvider(
                    (id,inv,user)->new Infusion(id,inv,h),new TranslationTextComponent("item.jurassicforest.infuser")),
                    b->b.writeBoolean(h==Hand.OFF_HAND));
            }
            return ActionResult.func_226248_a_(p.func_184586_b(h));
        }
        @Override public void func_77624_a(ItemStack stack,World world,List<ITextComponent> tip,ITooltipFlag flag){
            tip.add(new StringTextComponent("右键打开。加入短酿蜂蜜酒及普通或结晶花粉。"));
        }
    }
    static final class Mead extends Item {
        final boolean curative;
        Mead(boolean curative){super(handTool());this.curative=curative;}
        @Override public UseAction func_77661_b(ItemStack stack){return UseAction.DRINK;}
        @Override public int func_77626_a(ItemStack stack){return 32;}
        @Override public ActionResult<ItemStack> func_77659_a(World w,PlayerEntity p,Hand h){
            p.func_184598_c(h);
            return new ActionResult<>(ActionResultType.CONSUME,p.func_184586_b(h));
        }
        static int strength(ItemStack s){
            if(s.func_77973_b()==SHORT.get())return 0;
            return s.func_77942_o()&&s.func_77978_p().func_74762_e("Antidote")==20?20:21;
        }
        @Override public ItemStack func_77654_b(ItemStack stack,World w,LivingEntity entity){
            if(!w.field_72995_K&&entity instanceof PlayerEntity){
                PlayerEntity p=(PlayerEntity)entity;
                int effect=strength(stack);
                p.func_71024_bL().func_75122_a(1,.2f);
                if(effect==21||effect==20&&w.field_73012_v.nextFloat()<.5f)p.func_195063_d(Effects.field_76436_u);
                if(!curative&&w.field_73012_v.nextFloat()<.2f)p.func_195064_c(new EffectInstance(Effects.field_76431_k,500));
                p.func_71029_a(net.minecraft.stats.Stats.field_75929_E.func_199076_b(this));
                if(!p.func_184812_l_())stack.func_190918_g(1);
            }
            return stack;
        }
        @Override public void func_77624_a(ItemStack stack,World world,List<ITextComponent> tip,ITooltipFlag flag){
            tip.add(new StringTextComponent(!curative?"可用浸泡器加入花粉。饮用有 20% 几率眩晕。":
                strength(stack)==21?"解毒 III  ·  解除中毒":"解毒 II  ·  50% 几率解除中毒"));
        }
    }
}
