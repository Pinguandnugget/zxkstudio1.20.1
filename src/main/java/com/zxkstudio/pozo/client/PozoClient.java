package com.zxkstudio.pozo.client;

import com.zxkstudio.pozo.net.OpenPozoPacket;
import net.minecraft.client.Minecraft;

/** Puerta de entrada del cliente (solo se carga en el cliente). */
public final class PozoClient {
    private PozoClient() {}

    public static void open(OpenPozoPacket msg) {
        Minecraft.getInstance().setScreen(new PozoScreen(msg));
    }
}
