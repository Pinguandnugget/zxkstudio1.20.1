package com.zxkstudio.pozo;

import com.mojang.authlib.GameProfile;
import com.zxkstudio.pozo.net.OpenPozoPacket;
import com.zxkstudio.vidas.Vidas;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.UserBanList;
import net.minecraft.server.players.UserBanListEntry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Los "caidos": jugadores baneados por el sistema de vidas. */
public final class PozoDead {
    private PozoDead() {}

    public static List<OpenPozoPacket.Dead> list(MinecraftServer server) {
        UserBanList bans = server.getPlayerList().getBans();
        List<OpenPozoPacket.Dead> out = new ArrayList<>();
        for (String key : bans.getUserList()) {
            UUID id;
            try {
                id = UUID.fromString(key);
            } catch (IllegalArgumentException e) {
                continue;
            }
            UserBanListEntry e = bans.get(new GameProfile(id, null));
            if (e == null || !Vidas.BAN_SOURCE.equals(e.getSource())) continue;
            out.add(new OpenPozoPacket.Dead(id, e.getDisplayName().getString(), e.getCreated().getTime()));
        }
        out.sort(Comparator.comparingLong(OpenPozoPacket.Dead::since).reversed());
        return out;
    }

    /** El perfil del caido, o null si ya no esta baneado por "Vidas". */
    public static GameProfile find(MinecraftServer server, UUID id) {
        UserBanList bans = server.getPlayerList().getBans();
        UserBanListEntry e = bans.get(new GameProfile(id, null));
        if (e == null || !Vidas.BAN_SOURCE.equals(e.getSource())) return null;
        return new GameProfile(id, e.getDisplayName().getString());
    }
}
