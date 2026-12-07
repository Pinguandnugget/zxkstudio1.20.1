package com.zxkstudio.missions;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public final class MissionCommand {
    private MissionCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("mision").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            MissionManager.show(p);
            return 1;
        }));
        d.register(Commands.literal("misiondia").requires(s -> s.hasPermission(2))
                .then(Commands.argument("dia", IntegerArgumentType.integer(1, MissionsData.MAX_DAY)).executes(c -> {
                    var server = c.getSource().getServer();
                    MissionsData.get(server).setCurrentDay(IntegerArgumentType.getInteger(c, "dia"));
                    MissionManager.announceDay(server);
                    return 1;
                })));
    }
}
