package com.zxkstudio.vidas.net;

import com.zxkstudio.ruleta.client.AdminClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> admin: titulo y texto guardados de cada cubo (por orden de RuletaColor). */
public record ConfigPacket(String[] titles, String[] texts) {
    public static void encode(ConfigPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.titles.length);
        for (int i = 0; i < m.titles.length; i++) {
            buf.writeUtf(m.titles[i], 256);
            buf.writeUtf(m.texts[i], 1200);
        }
    }

    public static ConfigPacket decode(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        String[] t = new String[n], x = new String[n];
        for (int i = 0; i < n; i++) {
            t[i] = buf.readUtf(256);
            x[i] = buf.readUtf(1200);
        }
        return new ConfigPacket(t, x);
    }

    public static void handle(ConfigPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> AdminClientState.apply(msg.titles(), msg.texts())));
        c.setPacketHandled(true);
    }
}
