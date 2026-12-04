package com.zxkstudio.vidas;

import com.mojang.authlib.GameProfile;
import com.zxkstudio.vidas.net.Network;
import com.zxkstudio.vidas.net.SyncLivesPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.UserBanList;
import net.minecraft.server.players.UserBanListEntry;
import net.minecraft.util.Mth;

import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Toda la logica de vidas: cambiar vidas, sincronizar con el cliente y banear a los 3 segundos. */
public final class LivesManager {
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    private static final class Pending {
        final GameProfile profile;
        int ticks = Vidas.BAN_DELAY_TICKS;

        Pending(GameProfile profile) {
            this.profile = profile;
        }
    }

    private LivesManager() {}

    public static int get(MinecraftServer server, UUID id) {
        return LivesData.get(server).get(id);
    }

    /** Fija las vidas de un jugador (online u offline) y se encarga de animacion, cuenta atras y desbaneo. */
    public static void set(MinecraftServer server, GameProfile profile, int target) {
        target = Mth.clamp(target, 0, Vidas.MAX_LIVES);
        UUID id = profile.getId();
        LivesData data = LivesData.get(server);
        int old = data.get(id);
        ServerPlayer player = server.getPlayerList().getPlayer(id);

        if (target != old) {
            data.set(id, target);
            if (player != null) {
                int action = target < old ? SyncLivesPacket.LOSE : SyncLivesPacket.GAIN;
                Network.sendTo(player, new SyncLivesPacket(target, action, old));
            }
        }

        if (target > 0) {
            PENDING.remove(id);
            unbanIfOurs(server, profile);
        } else if (player != null) {
            startCountdown(player);
        }
    }

    /** Llamado cuando un jugador muere de verdad (no cuenta si un totem lo salva). */
    public static void onDeath(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        int old = get(server, player.getUUID());
        if (old <= 0) return; // ya esta en cuenta atras

        int now = old - 1;
        set(server, player.getGameProfile(), now);

        if (now > 0) {
            player.sendSystemMessage(Component.literal("Perdiste una vida. Te quedan ")
                    .withStyle(ChatFormatting.RED)
                    .append(Component.literal(String.valueOf(now)).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD))
                    .append(Component.literal(now == 1 ? " vida." : " vidas.").withStyle(ChatFormatting.RED)));
        }
    }

    public static void onLogin(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        int lives = get(server, player.getUUID());
        Network.sendTo(player, new SyncLivesPacket(lives, SyncLivesPacket.SYNC, lives));
        if (lives <= 0) startCountdown(player);
    }

    private static void startCountdown(ServerPlayer player) {
        if (PENDING.containsKey(player.getUUID())) return;
        PENDING.put(player.getUUID(), new Pending(player.getGameProfile()));

        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 50, 10));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.literal("Seras expulsado del servidor en 3 segundos").withStyle(ChatFormatting.GRAY)));
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.literal("SIN VIDAS").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD)));
    }

    public static void tick(MinecraftServer server) {
        if (PENDING.isEmpty()) return;
        Iterator<Pending> it = PENDING.values().iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            if (--p.ticks <= 0) {
                it.remove();
                banNow(server, p.profile);
            }
        }
    }

    private static void banNow(MinecraftServer server, GameProfile profile) {
        UserBanList bans = server.getPlayerList().getBans();
        if (!bans.isBanned(profile)) {
            bans.add(new UserBanListEntry(profile, new Date(), Vidas.BAN_SOURCE, null, "Te quedaste sin vidas"));
        }
        ServerPlayer player = server.getPlayerList().getPlayer(profile.getId());
        if (player != null) {
            player.connection.disconnect(Component.literal("Te quedaste sin vidas.\nHas sido baneado del servidor.")
                    .withStyle(ChatFormatting.RED));
        }
    }

    private static void unbanIfOurs(MinecraftServer server, GameProfile profile) {
        UserBanList bans = server.getPlayerList().getBans();
        UserBanListEntry entry = bans.get(profile);
        if (entry != null && Vidas.BAN_SOURCE.equals(entry.getSource())) {
            bans.remove(profile);
        }
    }

    public static void clear() {
        PENDING.clear();
    }

    /** Corazones en texto para chat: rojos los que tiene, grises los que le faltan. */
    public static MutableComponent hearts(int lives) {
        return Component.literal("❤".repeat(Math.max(0, lives))).withStyle(ChatFormatting.RED)
                .append(Component.literal("❤".repeat(Math.max(0, Vidas.MAX_LIVES - lives)))
                        .withStyle(ChatFormatting.DARK_GRAY));
    }
}
