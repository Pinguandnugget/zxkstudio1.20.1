package com.zxkstudio.vidas.net;

import com.zxkstudio.ruleta.client.RollOverlay;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Servidor -> cliente. START = tirar el cubo {@code color} (ordinal de RuletaColor) y, cuando la animacion termina,
 * mandar {@code title}/{@code text} al chat con el timbre. STOP = parar la tirada (fuerza de admin).
 */
public record RollPacket(int action, int color, String title, String text) {
    public static final int START = 0;
    public static final int STOP = 1;

    public static void encode(RollPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.action);
        buf.writeVarInt(msg.color);
        buf.writeUtf(msg.title, 256);
        buf.writeUtf(msg.text, 1200);
    }

    public static RollPacket decode(FriendlyByteBuf buf) {
        return new RollPacket(buf.readVarInt(), buf.readVarInt(), buf.readUtf(256), buf.readUtf(1200));
    }

    public static void handle(RollPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> RollOverlay.onPacket(msg.action(), msg.color(), msg.title(), msg.text())));
        c.setPacketHandled(true);
    }
}
