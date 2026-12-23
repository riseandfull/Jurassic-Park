package local.tinker;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.SpriteRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** 复用官方材质渲染，投出时保留手中四种材质与强化外观。 */
@Mod.EventBusSubscriber(modid=LegacyTools.ID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class BladeClient {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(LegacyGadgets.HOOK.get(),RackClient::new);
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(LegacyWorkshop.TILE.get(),WorkshopScreen.View::new);
        net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(OldSmeltery.CORE.get(),
            slimeknights.tconstruct.smeltery.client.render.HeatingStructureTileEntityRenderer::new);
        event.enqueueWork(()->{
            net.minecraft.client.gui.ScreenManager.func_216911_a(LegacyWorkshop.MENU.get(),WorkshopScreen::new);
            for(net.minecraftforge.fml.RegistryObject<net.minecraft.block.Block> o:java.util.Arrays.asList(OldConstruction.TORCH,OldConstruction.WALL,OldConstruction.RAIL,OldConstruction.LADDER))
                net.minecraft.client.renderer.RenderTypeLookup.setRenderLayer(o.get(),net.minecraft.client.renderer.RenderType.func_228643_e_());
            // 使用 Mantle 的附加书库，保留其他资源包与官方各章的原始索引。
            String repo=LegacyTools.ID+":book/legacy";
            slimeknights.tconstruct.library.book.TinkerBook.MATERIALS_AND_YOU.addRepository(
                new slimeknights.mantle.client.book.repository.FileRepository(repo));
            slimeknights.tconstruct.library.book.TinkerBook.ENCYCLOPEDIA.addRepository(
                new slimeknights.mantle.client.book.repository.FileRepository(repo));
        });
        RenderingRegistry.registerEntityRenderingHandler(LegacyTools.PROJECTILE.get(),
            manager->new SpriteRenderer<>(manager,Minecraft.func_71410_x().func_175599_af(),.75f,false));
    }
}
