package com.zxkstudio.ruleta;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.zxkstudio.vidas.net.Network;
import com.zxkstudio.vidas.net.RollPacket;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.Collection;
import java.util.Locale;

/**
 * Solo admins (OP). La tirada de un jugador no se puede cancelar desde su cliente; esta es la unica forma de forzarla.
 * /ruletaadmin parar [jugadores]          -> corta la tirada en curso (sin argumento: a todos los conectados)
 * /ruletaadmin tirar <color> [jugadores]  -> lanza la tirada en la pantalla de los jugadores (sin argumento: a todos)
 */
public final class RuletaAdminCommand {
    private RuletaAdminCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("ruletaadmin")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("parar")
                        .executes(ctx -> parar(ctx.getSource(), ctx.getSource().getServer().getPlayerList().getPlayers()))
                        .then(Commands.argument("jugadores", EntityArgument.players())
                                .executes(ctx -> parar(ctx.getSource(), EntityArgument.getPlayers(ctx, "jugadores")))))
                .then(Commands.literal("tirar")
                        .then(Commands.argument("color", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(RuletaColor.values()).map(c -> c.name().toLowerCase(Locale.ROOT)), b))
                                .executes(ctx -> tirar(ctx.getSource(), StringArgumentType.getString(ctx, "color"),
                                        ctx.getSource().getServer().getPlayerList().getPlayers()))
                                .then(Commands.argument("jugadores", EntityArgument.players())
                                        .executes(ctx -> tirar(ctx.getSource(), StringArgumentType.getString(ctx, "color"),
                                                EntityArgument.getPlayers(ctx, "jugadores")))))));
    }

    private static int parar(CommandSourceStack src, Collection<ServerPlayer> players) {
        for (ServerPlayer p : players) Network.sendTo(p, new RollPacket(RollPacket.STOP, 0));
        src.sendSuccess(() -> Component.literal("Ruleta detenida para " + players.size() + " jugador(es)."), true);
        return players.size();
    }

    private static int tirar(CommandSourceStack src, String name, Collection<ServerPlayer> players) throws CommandSyntaxException {
        RuletaColor color = null;
        for (RuletaColor c : RuletaColor.values()) if (c.name().equalsIgnoreCase(name)) color = c;
        if (color == null) {
            src.sendFailure(Component.literal("Color desconocido: " + name));
            return 0;
        }
        for (ServerPlayer p : players) Network.sendTo(p, new RollPacket(RollPacket.START, color.ordinal()));
        RuletaColor shown = color;
        src.sendSuccess(() -> Component.literal("Cubo " + shown.name().toLowerCase(Locale.ROOT) + " lanzado a "
                + players.size() + " jugador(es)."), true);
        return players.size();
    }
}
