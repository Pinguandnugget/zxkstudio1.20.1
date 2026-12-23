package com.zxkstudio.pozo.net;

import com.zxkstudio.pozo.client.ClientTeeth;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> cliente. SYNC: fija los dientes. LOSE: se quitan los dientes [teeth, other). GAIN: aparecen [other, teeth). */
public record SyncTeethPacket(int teeth, int action, int other) {
    public static final int SYNC = 0;
    public static final int LOSE = 1;
    public static final int GAIN = 2;

    public static void encode(SyncTeethPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.teeth);
        buf.writeVarInt(msg.action);
        buf.writeVarInt(msg.other);
    }

    public static SyncTeethPacket decode(FriendlyByteBuf buf) {
        return new SyncTeethPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(SyncTeethPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientTeeth.apply(msg.teeth(), msg.action(), msg.other())));
        c.setPacketHandled(true);
    }
}
