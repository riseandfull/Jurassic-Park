package de.ellpeck.actuallyadditions.mod.jurassic;

import de.ellpeck.actuallyadditions.mod.ActuallyAdditions;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderTypeLookup;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** 仅在物理客户端接入透明纹理。 */
@Mod.EventBusSubscriber(modid=ActuallyAdditions.MODID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class FrontierClient {
    @SubscribeEvent public static void colors(net.minecraftforge.client.event.ColorHandlerEvent.Item event){
        event.getItemColors().register((stack,layer)->layer>0?7723338:0xffffff,Gear.emeraldTool.get());
        event.getItemColors().register((stack,layer)->layer>0?4166:0xffffff,Gear.obsidianTool.get());
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event){
        event.enqueueWork(()->{
            RenderTypeLookup.setRenderLayer(de.ellpeck.actuallyadditions.mod.blocks.ActuallyBlocks.GREENHOUSE_GLASS.get(),RenderType.cutout());
            RenderTypeLookup.setRenderLayer(de.ellpeck.actuallyadditions.mod.blocks.ActuallyBlocks.TINY_TORCH.get(),RenderType.cutout());
            RenderTypeLookup.setRenderLayer(Decoration.CLOUD.get(),RenderType.cutout());
            RenderTypeLookup.setRenderLayer(Decoration.STAND.get(),RenderType.cutout());
            net.minecraftforge.fml.client.registry.ClientRegistry.bindTileEntityRenderer(Decoration.type(),DecorationClient.CloudRenderer::new);
        });
        event.enqueueWork(()->Workshop.BLOCKS.values().forEach(b->RenderTypeLookup.setRenderLayer(b.get(),RenderType.cutout())));
        event.enqueueWork(()->Frontier.WILD.forEach(b->RenderTypeLookup.setRenderLayer(b.get(),RenderType.cutout())));
    }
}
