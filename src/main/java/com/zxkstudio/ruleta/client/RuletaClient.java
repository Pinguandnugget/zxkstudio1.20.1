package com.zxkstudio.ruleta.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Tecla J (configurable en Controles) para abrir el menu de la ruleta de cubos. */
public final class RuletaClient {
    public static final KeyMapping OPEN_KEY = new KeyMapping("key.zxkstudio.ruleta",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.zxkstudio");

    private RuletaClient() {}

    @Mod.EventBusSubscriber(modid = "zxkstudio", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent e) {
            e.register(OPEN_KEY);
        }
    }

    @Mod.EventBusSubscriber(modid = "zxkstudio", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            while (OPEN_KEY.consumeClick()) {
                if (mc.player != null && mc.screen == null) mc.setScreen(new RuletaMenuScreen());
            }
        }
    }
}
