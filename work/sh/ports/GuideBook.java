package jurassic.ports;

import java.util.Arrays;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaRecipeCategoryUid;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

// 基于 Creysys 的旧版指南书功能，使用 JEI 的实时配方和分类。
@Mod("guidebook")
@Mod.EventBusSubscriber(modid="guidebook")
public final class GuideBook {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS,"guidebook");
    public static final RegistryObject<Item> BOOK = ITEMS.register("guidebook",Book::new);
    public GuideBook() {
        GuideBookTransfer.init();
        ITEMS.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
    @SubscribeEvent public static void join(PlayerEvent.PlayerLoggedInEvent e) {
        PlayerEntity p = e.getPlayer();
        if(p.field_70170_p.field_72995_K) return;
        CompoundNBT tag = p.getPersistentData();
        CompoundNBT persisted = tag.func_74775_l(PlayerEntity.PERSISTED_NBT_TAG);
        if(persisted.func_74767_n("guidebook_given")) return;
        ItemStack book = new ItemStack(BOOK.get());
        if(!p.field_71071_by.func_70441_a(book)) p.func_199701_a_(book);
        persisted.func_74757_a("guidebook_given",true);
        tag.func_218657_a(PlayerEntity.PERSISTED_NBT_TAG,persisted);
    }
    static final class Book extends Item {
        Book(){super(new Properties().func_200917_a(1).func_200916_a(ItemGroup.field_78040_i));}
        @Override public ActionResult<ItemStack> func_77659_a(World world, PlayerEntity p, Hand hand){
            if(world.field_72995_K) {
                ItemStack target=p.func_184586_b(hand==Hand.MAIN_HAND ? Hand.OFF_HAND : Hand.MAIN_HAND);
                GuideBookView.open(target,p.func_225608_bj_());
            }
            return ActionResult.func_226248_a_(p.func_184586_b(hand));
        }
        @Override public void func_77624_a(ItemStack s,World w,List<ITextComponent> text,ITooltipFlag f){
            text.add(new TranslationTextComponent("guidebook.open"));
            text.add(new TranslationTextComponent("guidebook.focus"));
        }
    }
    @JeiPlugin
    public static final class Bridge implements IModPlugin {
        static IJeiRuntime jei;
        @Override public ResourceLocation getPluginUid(){return new ResourceLocation("guidebook","recipes");}
        @Override public void onRuntimeAvailable(IJeiRuntime runtime){jei=runtime;GuideBookView.clear();}
        static void open(ItemStack target,boolean use) {
            if(jei==null) return;
            if(!target.func_190926_b() && target.func_77973_b()!=BOOK.get()) {
                IFocus<ItemStack> focus=jei.getRecipeManager().createFocus(use?IFocus.Mode.INPUT:IFocus.Mode.OUTPUT,target.func_77946_l());
                if(!jei.getRecipeManager().getRecipeCategories(focus).isEmpty()){
                    jei.getRecipesGui().show(focus);
                    return;
                }
            }
            jei.getRecipesGui().showCategories(Arrays.asList(VanillaRecipeCategoryUid.CRAFTING,
                VanillaRecipeCategoryUid.FURNACE,VanillaRecipeCategoryUid.BLASTING,VanillaRecipeCategoryUid.SMOKING,
                VanillaRecipeCategoryUid.CAMPFIRE,VanillaRecipeCategoryUid.BREWING,VanillaRecipeCategoryUid.SMITHING,
                VanillaRecipeCategoryUid.STONECUTTING,VanillaRecipeCategoryUid.ANVIL,VanillaRecipeCategoryUid.INFORMATION));
        }
    }
}
