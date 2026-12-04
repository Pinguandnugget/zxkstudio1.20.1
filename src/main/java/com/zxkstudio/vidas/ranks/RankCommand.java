package com.zxkstudio.vidas.ranks;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.Component;

import java.util.Collection;

/**
 * /admin <jugadores>   -> [ADMIN] rojo
 * /mod <jugadores>     -> [MOD] cian
 * /rol <jugadores>     -> [ROL] rosa
 * /miembro <jugadores> -> [MIEMBRO] verde claro (predeterminado)
 * Solo OP nivel 3+ (como /op). Funcionan con jugadores offline.
 * ADMIN da OP real; los demas rangos se limitan por comando en Perms/CommandGate.
 */
public final class RankCommand {
    private RankCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        for (Rank rank : Rank.values()) {
            dispatcher.register(Commands.literal(rank.command)
                    .requires(src -> src.hasPermission(3)) // igual que /op: un OP nivel 2 no puede hacerse admin
                    .then(Commands.argument("jugadores", GameProfileArgument.gameProfile())
                            .executes(ctx -> assign(ctx.getSource(),
                                    GameProfileArgument.getGameProfiles(ctx, "jugadores"), rank))));
        }
    }

    private static int assign(CommandSourceStack src, Collection<GameProfile> profiles, Rank rank) {
        int count = 0;
        for (GameProfile profile : profiles) {
            RankManager.set(src.getServer(), profile, rank);
            count++;
            src.sendSuccess(() -> Component.literal(profile.getName() + " ahora es ").withStyle(ChatFormatting.GRAY)
                    .append(rank.tag()), true);
        }
        return count;
    }
}
