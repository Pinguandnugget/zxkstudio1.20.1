package com.zxkstudio.vidas.net;

import com.zxkstudio.vidas.Vidas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Network {
    private static final String PROTOCOL = "4";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Vidas.MODID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals);

    private static boolean registered = false;

    private Network() {}

    public static void register() {
        if (registered) return;
        registered = true;
        CHANNEL.registerMessage(0, SyncLivesPacket.class,
                SyncLivesPacket::encode, SyncLivesPacket::decode, SyncLivesPacket::handle);
        CHANNEL.registerMessage(1, RollPacket.class,
                RollPacket::encode, RollPacket::decode, RollPacket::handle);
        CHANNEL.registerMessage(2, AdminPacket.class,
                AdminPacket::encode, AdminPacket::decode, AdminPacket::handle);
        CHANNEL.registerMessage(3, ConfigPacket.class,
                ConfigPacket::encode, ConfigPacket::decode, ConfigPacket::handle);
        CHANNEL.registerMessage(4, MissionAdminPacket.class,
                MissionAdminPacket::encode, MissionAdminPacket::decode, MissionAdminPacket::handle);
        CHANNEL.registerMessage(5, MissionsSyncPacket.class,
                MissionsSyncPacket::encode, MissionsSyncPacket::decode, MissionsSyncPacket::handle);
        CHANNEL.registerMessage(6, com.zxkstudio.pozo.net.OpenPozoPacket.class,
                com.zxkstudio.pozo.net.OpenPozoPacket::encode, com.zxkstudio.pozo.net.OpenPozoPacket::decode,
                com.zxkstudio.pozo.net.OpenPozoPacket::handle);
        CHANNEL.registerMessage(7, com.zxkstudio.pozo.net.PozoRevivePacket.class,
                com.zxkstudio.pozo.net.PozoRevivePacket::encode, com.zxkstudio.pozo.net.PozoRevivePacket::decode,
                com.zxkstudio.pozo.net.PozoRevivePacket::handle);
        CHANNEL.registerMessage(8, com.zxkstudio.pozo.net.SyncTeethPacket.class,
                com.zxkstudio.pozo.net.SyncTeethPacket::encode, com.zxkstudio.pozo.net.SyncTeethPacket::decode,
                com.zxkstudio.pozo.net.SyncTeethPacket::handle);
    }

    public static void sendToServer(Object message) {
        CHANNEL.sendToServer(message);
    }

    public static void sendTo(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }
}
