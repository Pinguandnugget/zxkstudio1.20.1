package com.zxkstudio.vidas.net;

import com.zxkstudio.ruleta.RuletaServer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Cliente -> servidor, solo para administradores (el servidor lo comprueba siempre).
 * REQUEST = pedir la config de titulos/textos, SAVE = guardar el cubo, ROLL = guardar y lanzar (a todos o solo al admin),
 * STOP = forzar el stop de la ruleta a todos.
 */
public record AdminPacket(int action, int color, String title, String text, boolean everyone) {
    public static final int REQUEST = 0, SAVE = 1, ROLL = 2, STOP = 3;

    public static AdminPacket request() { return new AdminPacket(REQUEST, 0, "", "", false); }

    public static AdminPacket stop() { return new AdminPacket(STOP, 0, "", "", true); }

    public static void encode(AdminPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.action);
        buf.writeVarInt(m.color);
        buf.writeUtf(m.title, 256);
        buf.writeUtf(m.text, 1200);
        buf.writeBoolean(m.everyone);
    }

    public static AdminPacket decode(FriendlyByteBuf buf) {
        return new AdminPacket(buf.readVarInt(), buf.readVarInt(), buf.readUtf(256), buf.readUtf(1200), buf.readBoolean());
    }

    public static void handle(AdminPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            if (c.getSender() != null) RuletaServer.handle(c.getSender(), msg);
        });
        c.setPacketHandled(true);
    }
}
