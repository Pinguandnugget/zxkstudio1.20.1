package com.zxkstudio.pozo;

import com.zxkstudio.pozo.net.SyncTeethPacket;
import com.zxkstudio.vidas.net.Network;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

import java.util.UUID;

/** Deseos de cada jugador: leer, cambiar y avisar al cliente para el HUD de dientes. */
public final class TeethManager {
    private TeethManager() {}

    public static int get(MinecraftServer server, UUID id) {
        return TeethData.get(server).get(id);
    }

    /** Fija los deseos de un jugador (online u offline). Si esta conectado, anima el HUD. */
    public static void set(MinecraftServer server, UUID id, int target) {
        target = Mth.clamp(target, 0, Pozo.MAX_TEETH);
        TeethData data = TeethData.get(server);
        int old = data.get(id);
        if (target == old) return;
        data.set(id, target);
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player != null) {
            int action = target < old ? SyncTeethPacket.LOSE : SyncTeethPacket.GAIN;
            Network.sendTo(player, new SyncTeethPacket(target, action, old));
        }
    }

    public static void onLogin(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        int teeth = get(server, player.getUUID());
        Network.sendTo(player, new SyncTeethPacket(teeth, SyncTeethPacket.SYNC, teeth));
    }
}
