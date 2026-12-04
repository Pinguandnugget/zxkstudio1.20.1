package com.zxkstudio.vidas;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

import java.util.Collection;

/**
 * /vidas estado [jugadores]          -> ver vidas (sin argumento: las tuyas; con argumento: solo OP)
 * /vidas dar <jugadores> [cantidad]  -> dar vidas (solo OP, por defecto 1)
 * /vidas quitar <jugadores> [cantidad] -> quitar vidas (solo OP, por defecto 1)
 */
public final class VidasCommand {
    private VidasCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("vidas")
                .then(Commands.literal("estado")
                        .executes(ctx -> estadoPropio(ctx.getSource()))
                        .then(Commands.argument("jugadores", GameProfileArgument.gameProfile())
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> estado(ctx.getSource(),
                                        GameProfileArgument.getGameProfiles(ctx, "jugadores")))))
                .then(Commands.literal("dar")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("jugadores", GameProfileArgument.gameProfile())
                                .executes(ctx -> cambiar(ctx.getSource(),
                                        GameProfileArgument.getGameProfiles(ctx, "jugadores"), 1))
                                .then(Commands.argument("cantidad", IntegerArgumentType.integer(1, Vidas.MAX_LIVES))
                                        .executes(ctx -> cambiar(ctx.getSource(),
                                                GameProfileArgument.getGameProfiles(ctx, "jugadores"),
                                                IntegerArgumentType.getInteger(ctx, "cantidad"))))))
                .then(Commands.literal("quitar")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("jugadores", GameProfileArgument.gameProfile())
                                .executes(ctx -> cambiar(ctx.getSource(),
                                        GameProfileArgument.getGameProfiles(ctx, "jugadores"), -1))
                                .then(Commands.argument("cantidad", IntegerArgumentType.integer(1, Vidas.MAX_LIVES))
                                        .executes(ctx -> cambiar(ctx.getSource(),
                                                GameProfileArgument.getGameProfiles(ctx, "jugadores"),
                                                -IntegerArgumentType.getInteger(ctx, "cantidad")))))));
    }

    private static int estadoPropio(CommandSourceStack src) throws CommandSyntaxException {
        ServerPlayer player = src.getPlayerOrException();
        int lives = LivesManager.get(src.getServer(), player.getUUID());
        src.sendSuccess(() -> Component.literal("Tus vidas: ").withStyle(ChatFormatting.GRAY)
                .append(LivesManager.hearts(lives))
                .append(Component.literal(" (" + lives + "/" + Vidas.MAX_LIVES + ")").withStyle(ChatFormatting.GRAY)), false);
        return lives;
    }

    private static int estado(CommandSourceStack src, Collection<GameProfile> profiles) {
        for (GameProfile profile : profiles) {
            int lives = LivesManager.get(src.getServer(), profile.getId());
            src.sendSuccess(() -> Component.literal(profile.getName() + ": ").withStyle(ChatFormatting.GRAY)
                    .append(LivesManager.hearts(lives))
                    .append(Component.literal(" (" + lives + "/" + Vidas.MAX_LIVES + ")").withStyle(ChatFormatting.GRAY)), false);
        }
        return profiles.size();
    }

    private static int cambiar(CommandSourceStack src, Collection<GameProfile> profiles, int delta) {
        int count = 0;
        for (GameProfile profile : profiles) {
            int before = LivesManager.get(src.getServer(), profile.getId());
            int after = Mth.clamp(before + delta, 0, Vidas.MAX_LIVES);
            LivesManager.set(src.getServer(), profile, after);
            count++;
            src.sendSuccess(() -> Component.literal(profile.getName() + ": ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(before + " -> " + after).withStyle(delta > 0 ? ChatFormatting.GREEN : ChatFormatting.RED))
                    .append(Component.literal(" ").append(LivesManager.hearts(after))), true);
        }
        return count;
    }
}
