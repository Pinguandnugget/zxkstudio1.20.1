package com.zxkstudio.pozo.net;

import com.zxkstudio.pozo.PozoDead;
import com.zxkstudio.pozo.PozoRegistry;
import com.zxkstudio.pozo.TeethManager;
import com.zxkstudio.pozo.client.PozoClient;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** Servidor -> cliente: abre la GUI del pozo con los caidos, tus deseos y tus dientes de oro. */
public record OpenPozoPacket(BlockPos pos, int teeth, int gold, List<Dead> dead) {
    public record Dead(UUID id, String name, long since) {}

    public static OpenPozoPacket create(ServerPlayer player, BlockPos pos) {
        int gold = player.getInventory().countItem(PozoRegistry.DIENTE_ORO.get());
        return new OpenPozoPacket(pos, TeethManager.get(player.getServer(), player.getUUID()), gold,
                PozoDead.list(player.getServer()));
    }

    public static void encode(OpenPozoPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.teeth);
        buf.writeVarInt(msg.gold);
        buf.writeVarInt(msg.dead.size());
        for (Dead d : msg.dead) {
            buf.writeUUID(d.id());
            buf.writeUtf(d.name(), 64);
            buf.writeLong(d.since());
        }
    }

    public static OpenPozoPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int teeth = buf.readVarInt();
        int gold = buf.readVarInt();
        int n = buf.readVarInt();
        List<Dead> dead = new ArrayList<>();
        for (int i = 0; i < n; i++) dead.add(new Dead(buf.readUUID(), buf.readUtf(64), buf.readLong()));
        return new OpenPozoPacket(pos, teeth, gold, dead);
    }

    public static void handle(OpenPozoPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PozoClient.open(msg)));
        c.setPacketHandled(true);
    }
}
