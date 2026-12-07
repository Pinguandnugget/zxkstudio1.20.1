package com.zxkstudio.vidas.net;

import com.zxkstudio.missions.MissionAdmin;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Cliente -> servidor (solo admins; se comprueba en el servidor): pedir datos, cambiar el dia, guardar o borrar una mision. */
public record MissionAdminPacket(int action, int day, CompoundTag mission) {
    public static final int REQUEST = 0, SET_DAY = 1, SAVE = 2, DELETE = 3;

    public static void encode(MissionAdminPacket m, FriendlyByteBuf buf) {
        buf.writeVarInt(m.action);
        buf.writeVarInt(m.day);
        buf.writeNbt(m.mission == null ? new CompoundTag() : m.mission);
    }

    public static MissionAdminPacket decode(FriendlyByteBuf buf) {
        int a = buf.readVarInt(), d = buf.readVarInt();
        CompoundTag t = buf.readNbt();
        return new MissionAdminPacket(a, d, t == null ? new CompoundTag() : t);
    }

    public static void handle(MissionAdminPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            if (c.getSender() != null) MissionAdmin.handle(c.getSender(), msg);
        });
        c.setPacketHandled(true);
    }
}
