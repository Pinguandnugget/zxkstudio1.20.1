package com.zxkstudio.ruleta;

import com.zxkstudio.vidas.net.AdminPacket;
import com.zxkstudio.vidas.net.ConfigPacket;
import com.zxkstudio.vidas.net.Network;
import com.zxkstudio.vidas.net.RollPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;

/** Logica del lado servidor de la ruleta: aqui se decide quien es admin. Nada de lo que mande un cliente se cree sin esto. */
public final class RuletaServer {
    private RuletaServer() {}

    /** OP (nivel 2+) o el dueno del mundo en un mundo de un jugador. */
    public static boolean isAdmin(ServerPlayer p) {
        MinecraftServer server = p.getServer();
        return p.hasPermissions(2) || (server != null && server.isSingleplayerOwner(p.getGameProfile()));
    }

    public static void sendConfig(ServerPlayer to, RuletaConfig cfg) {
        Network.sendTo(to, new ConfigPacket(cfg.titles(), cfg.texts()));
    }

    /** Lanza la tirada en la pantalla de los jugadores indicados, con el titulo y texto guardados del cubo. */
    public static void startFor(MinecraftServer server, Collection<ServerPlayer> players, RuletaColor color) {
        RuletaConfig cfg = RuletaConfig.get(server);
        for (ServerPlayer p : players) {
            Network.sendTo(p, new RollPacket(RollPacket.START, color.ordinal(), cfg.title(color.ordinal()), cfg.text(color.ordinal())));
        }
    }

    public static void stopFor(Collection<ServerPlayer> players) {
        for (ServerPlayer p : players) Network.sendTo(p, new RollPacket(RollPacket.STOP, 0, "", ""));
    }

    public static void handle(ServerPlayer p, AdminPacket msg) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        if (!isAdmin(p)) {
            p.sendSystemMessage(Component.literal("§cSolo los administradores pueden usar la ruleta."));
            return;
        }
        RuletaConfig cfg = RuletaConfig.get(server);
        boolean validColor = msg.color() >= 0 && msg.color() < RuletaColor.values().length;
        switch (msg.action()) {
            case AdminPacket.REQUEST -> sendConfig(p, cfg);
            case AdminPacket.SAVE -> {
                if (!validColor) return;
                cfg.set(msg.color(), msg.title(), msg.text());
                sendConfig(p, cfg);
            }
            case AdminPacket.ROLL -> {
                if (!validColor) return;
                cfg.set(msg.color(), msg.title(), msg.text());
                Collection<ServerPlayer> targets = msg.everyone() ? server.getPlayerList().getPlayers() : List.of(p);
                startFor(server, targets, RuletaColor.values()[msg.color()]);
                sendConfig(p, cfg);
            }
            case AdminPacket.STOP -> stopFor(server.getPlayerList().getPlayers());
            default -> { }
        }
    }
}
