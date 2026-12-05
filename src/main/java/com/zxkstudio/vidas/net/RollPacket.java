package com.zxkstudio.vidas.net;

import com.zxkstudio.ruleta.client.RollOverlay;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente. action: START = tirar el cubo {@code color} (ordinal de RuletaColor), STOP = parar la tirada. */
public record RollPacket(int action, int color) {
    public static final int START = 0;
    public static final int STOP = 1;

    public static void encode(RollPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.action);
        buf.writeVarInt(msg.color);
    }

    public static RollPacket decode(FriendlyByteBuf buf) {
        return new RollPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(RollPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> RollOverlay.onPacket(msg.action(), msg.color())));
        c.setPacketHandled(true);
    }
}
