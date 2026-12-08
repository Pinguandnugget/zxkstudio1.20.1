package com.zxkstudio.vidas;

import com.zxkstudio.vidas.ranks.Rank;
import com.zxkstudio.vidas.ranks.RankCommand;
import com.zxkstudio.vidas.ranks.RankManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

@Mod.EventBusSubscriber(modid = Vidas.MODID)
public final class ServerEvents {
    private ServerEvents() {}

    // LOWEST: si otro mod cancela la muerte (totems custom, etc.) no se pierde la vida.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LivesManager.onDeath(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LivesManager.onLogin(player);
            RankManager.onLogin(player);
        }
    }

    // Rangos: prefijo y color en el chat (y mensajes de muerte). Solo se aplica en el servidor.
    @SubscribeEvent
    public static void onNameFormat(PlayerEvent.NameFormat event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        Rank rank = RankManager.get(server, player.getUUID());
        event.setDisplayname(rank.decorate(player.getGameProfile().getName()));
    }

    // Chat sin los < > de Minecraft: el servidor arma la linea "nombre: mensaje" y la envia el mismo.
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void onChat(net.minecraftforge.event.ServerChatEvent event) {
        event.setCanceled(true);
        ServerPlayer player = event.getPlayer();
        player.getServer().getPlayerList().broadcastSystemMessage(net.minecraft.network.chat.Component.empty()
                .append(player.getDisplayName())
                .append(": ")
                .append(event.getMessage()), false);
    }

    // Rangos: prefijo y color en la lista de jugadores (tab).
    @SubscribeEvent
    public static void onTabListName(PlayerEvent.TabListNameFormat event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;
        Rank rank = RankManager.get(server, player.getUUID());
        event.setDisplayName(rank.decorateTab(player.getGameProfile().getName()));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) LivesManager.tick(server);
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        VidasCommand.register(event.getDispatcher());
        com.zxkstudio.ruleta.RuletaAdminCommand.register(event.getDispatcher());
        RankCommand.register(event.getDispatcher());
        com.zxkstudio.missions.MissionCommand.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LivesManager.clear();
    }
}
