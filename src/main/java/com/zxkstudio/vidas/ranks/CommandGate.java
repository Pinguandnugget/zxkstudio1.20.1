package com.zxkstudio.vidas.ranks;

import com.mojang.brigadier.ParseResults;
import com.zxkstudio.vidas.Vidas;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Intercepta los comandos de jugadores que NO son OP y, segun su rango, los bloquea o los
 * ejecuta con permisos elevados (solo ese comando). Ver Perms.check().
 */
@Mod.EventBusSubscriber(modid = Vidas.MODID)
public final class CommandGate {
    /** Evita que el comando elevado vuelva a pasar por este filtro. */
    private static boolean elevating = false;

    private CommandGate() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCommand(CommandEvent event) {
        if (elevating) return;

        ParseResults<CommandSourceStack> parse = event.getParseResults();
        CommandSourceStack src = parse.getContext().getSource();
        if (!(src.getEntity() instanceof ServerPlayer player)) return; // consola, command blocks...
        if (src.hasPermission(2)) return;                               // OP real: sin restricciones

        String raw = parse.getReader().getString().trim();
        if (raw.startsWith("/")) raw = raw.substring(1);
        if (raw.isEmpty()) return;

        MinecraftServer server = src.getServer();
        Rank rank = RankManager.get(server, player.getUUID());
        Perms.Result result = Perms.check(server, rank, raw.split("\\s+"));

        if (result.verdict() == Perms.Verdict.DENY) {
            event.setCanceled(true);
            src.sendFailure(Component.literal(result.message()).withStyle(ChatFormatting.RED));
        } else if (result.verdict() == Perms.Verdict.ELEVATE) {
            event.setCanceled(true);
            elevating = true;
            try {
                server.getCommands().performPrefixedCommand(src.withPermission(2), raw);
            } finally {
                elevating = false;
            }
        }
    }
}
