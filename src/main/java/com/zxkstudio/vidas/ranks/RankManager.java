package com.zxkstudio.vidas.ranks;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

public final class RankManager {
    private RankManager() {}

    public static Rank get(MinecraftServer server, UUID id) {
        return RanksData.get(server).get(id);
    }

    /**
     * Cambia el rango (jugador online u offline).
     * ADMIN = OP real; al dejar de ser ADMIN se le quita el OP. Refresca nombre en chat y tab.
     */
    public static void set(MinecraftServer server, GameProfile profile, Rank rank) {
        RanksData data = RanksData.get(server);
        Rank old = data.get(profile.getId());
        data.set(profile.getId(), rank);

        if (rank == Rank.ADMIN) {
            if (!server.getPlayerList().isOp(profile)) server.getPlayerList().op(profile);
        } else if (old == Rank.ADMIN) {
            server.getPlayerList().deop(profile);
        }

        ServerPlayer player = server.getPlayerList().getPlayer(profile.getId());
        if (player != null) refresh(player);
    }

    /** Al entrar: si es ADMIN y alguien le quito el OP a mano, se lo devuelve. */
    public static void onLogin(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server != null && get(server, player.getUUID()) == Rank.ADMIN
                && !server.getPlayerList().isOp(player.getGameProfile())) {
            server.getPlayerList().op(player.getGameProfile());
        }
        refresh(player);
    }

    public static void refresh(ServerPlayer player) {
        player.refreshDisplayName();
        player.refreshTabListName();
    }
}
