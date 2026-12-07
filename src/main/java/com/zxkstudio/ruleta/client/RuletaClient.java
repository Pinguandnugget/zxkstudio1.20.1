package com.zxkstudio.ruleta.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.zxkstudio.vidas.Vidas;
import net.minecraftforge.api.distmarker.Dist;
import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Tecla J (configurable en Controles) o /ruleta: abre el panel de administracion de la ruleta de cubos. */
public final class RuletaClient {
    public static final KeyMapping OPEN_KEY = new KeyMapping("key.zxkstudio.ruleta",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.zxkstudio");

    private RuletaClient() {}

    /** Abre el panel de administracion (solo admins; el servidor lo vuelve a comprobar en cada accion). */
    private static void openPanel() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (AdminClientState.isAdmin()) {
            mc.setScreen(new AdminHomeScreen());
        } else {
            mc.player.displayClientMessage(net.minecraft.network.chat.Component.literal("Solo los administradores pueden abrir este panel."), true);
        }
    }

    @Mod.EventBusSubscriber(modid = Vidas.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent e) {
            e.register(OPEN_KEY);
        }

        /** La ruleta se dibuja por encima de todo el HUD (jugando) y, mas abajo, por encima de cualquier pantalla abierta. */
        @SubscribeEvent
        public static void registerOverlay(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("ruleta_roll", (gui, g, pt, w, h) -> {
                if (Minecraft.getInstance().screen == null) RollOverlay.render(g, w, h, pt);
            });
        }
    }

    @Mod.EventBusSubscriber(modid = Vidas.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeBus {
        /** Alternativa a la tecla: escribe /ruleta en el chat. */
        @SubscribeEvent
        public static void registerCommand(RegisterClientCommandsEvent e) {
            e.getDispatcher().register(Commands.literal("ruleta").executes(ctx -> {
                Minecraft mc = Minecraft.getInstance();
                // el chat se cierra despues de ejecutar el comando; abrimos el menu en el siguiente tick
                mc.tell(RuletaClient::openPanel);
                return Command.SINGLE_SUCCESS;
            }));
        }

        @SubscribeEvent
        public static void onScreenRender(ScreenEvent.Render.Post e) {
            RollOverlay.render(e.getGuiGraphics(), e.getScreen().width, e.getScreen().height, e.getPartialTick());
        }

        @SubscribeEvent
        public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
            RollOverlay.forceStop();
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            RollOverlay.tick();
            while (OPEN_KEY.consumeClick()) {
                if (mc.player != null && mc.screen == null) openPanel();
            }
        }
    }
}
