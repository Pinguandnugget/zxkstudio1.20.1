package com.zxkstudio.vidas.net;

import com.zxkstudio.missions.client.MissionsClientState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Servidor -> admin: dia actual y todas las misiones. */
public record MissionsSyncPacket(CompoundTag data) {
    public static void encode(MissionsSyncPacket m, FriendlyByteBuf buf) {
        buf.writeNbt(m.data);
    }

    public static MissionsSyncPacket decode(FriendlyByteBuf buf) {
        CompoundTag t = buf.readNbt();
        return new MissionsSyncPacket(t == null ? new CompoundTag() : t);
    }

    public static void handle(MissionsSyncPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> MissionsClientState.apply(msg.data())));
        c.setPacketHandled(true);
    }
}
