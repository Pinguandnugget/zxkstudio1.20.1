package com.zxkstudio.missions.client;

import com.zxkstudio.missions.ModItems;
import com.zxkstudio.vidas.Vidas;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Registra el renderer de la maquina animada (solo cliente). */
@Mod.EventBusSubscriber(modid = Vidas.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MissionClientSetup {
    private MissionClientSetup() {}

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerBlockEntityRenderer(ModItems.MACHINE_BE.get(), MissionMachineRenderer::new);
    }

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent e) {
        e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> MachineModel.reset());
    }
}
