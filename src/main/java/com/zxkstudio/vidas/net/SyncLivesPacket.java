package com.zxkstudio.vidas.net;

import com.zxkstudio.vidas.client.ClientLives;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Servidor -> cliente.
 * SYNC: solo fija las vidas (login). LOSE: se rompen los corazones [lives, other). GAIN: se rellenan [other, lives).
 */
public record SyncLivesPacket(int lives, int action, int other) {
    public static final int SYNC = 0;
    public static final int LOSE = 1;
    public static final int GAIN = 2;

    public static void encode(SyncLivesPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.lives);
        buf.writeVarInt(msg.action);
        buf.writeVarInt(msg.other);
    }

    public static SyncLivesPacket decode(FriendlyByteBuf buf) {
        return new SyncLivesPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(SyncLivesPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientLives.apply(msg.lives(), msg.action(), msg.other())));
        c.setPacketHandled(true);
    }
}
