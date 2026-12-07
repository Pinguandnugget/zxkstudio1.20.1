package com.zxkstudio.missions;

import com.zxkstudio.ruleta.RuletaServer;
import com.zxkstudio.vidas.net.MissionAdminPacket;
import com.zxkstudio.vidas.net.MissionsSyncPacket;
import com.zxkstudio.vidas.net.Network;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Atiende los paquetes del panel de misiones. Todo se valida aqui: el cliente no es de fiar. */
public final class MissionAdmin {
    private MissionAdmin() {}

    public static void sync(ServerPlayer to, MissionsData data) {
        CompoundTag t = new CompoundTag();
        t.putInt("day", data.currentDay());
        t.put("missions", data.missionsTag());
        Network.sendTo(to, new MissionsSyncPacket(t));
    }

    public static void handle(ServerPlayer p, MissionAdminPacket msg) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        if (!RuletaServer.isAdmin(p)) {
            p.sendSystemMessage(Component.literal("§cSolo los administradores pueden editar las misiones."));
            return;
        }
        MissionsData data = MissionsData.get(server);
        int day = Math.max(1, Math.min(MissionsData.MAX_DAY, msg.day()));
        switch (msg.action()) {
            case MissionAdminPacket.SET_DAY -> {
                data.setCurrentDay(day);
                MissionManager.announceDay(server);
            }
            case MissionAdminPacket.SAVE -> data.putMission(day, Mission.fromTag(msg.mission()));
            case MissionAdminPacket.DELETE -> data.removeMission(day);
            default -> { }
        }
        sync(p, data);
    }
}
