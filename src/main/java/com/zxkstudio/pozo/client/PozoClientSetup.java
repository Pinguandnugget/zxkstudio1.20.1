package com.zxkstudio.pozo.client;

import com.zxkstudio.pozo.PozoRegistry;
import com.zxkstudio.vidas.Vidas;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public final class PozoClientSetup {
    private PozoClientSetup() {}

    @Mod.EventBusSubscriber(modid = Vidas.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        private ModBus() {}

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
            e.registerBlockEntityRenderer(PozoRegistry.BLOCK_ENTITY.get(), PozoRenderer::new);
        }

        @SubscribeEvent
        public static void reload(RegisterClientReloadListenersEvent e) {
            e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> PozoModel.reset());
        }

        @SubscribeEvent
        public static void overlays(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("dientes", new TeethHud());
        }
    }

    @Mod.EventBusSubscriber(modid = Vidas.MODID, value = Dist.CLIENT)
    public static final class ForgeBus {
        private ForgeBus() {}

        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientTeeth.reset();
        }
    }
}
