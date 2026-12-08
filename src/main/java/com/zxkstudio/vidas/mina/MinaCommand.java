package com.zxkstudio.vidas.mina;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.zxkstudio.vidas.Vidas;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;

/**
 * /mina estado                      -> tiempo que falta (cualquiera)
 * El resto es solo OP:
 * /mina crear [esquina]             -> crea la mina 16x16x4 hacia +X, arriba y +Z
 * /mina reset | borrar
 * /mina salida [pos] | contador [pos]
 * /mina intervalo <minutos>
 * /mina malasuerte <porcentaje>
 * /mina mineral agregar <bloque> <porcentaje> [aparicion]   (si ya existe, lo cambia)
 * /mina mineral quitar <bloque>
 * /mina mineral lista
 */
@Mod.EventBusSubscriber(modid = Vidas.MODID)
public final class MinaCommand {
    private MinaCommand() {}

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher(), event.getBuildContext());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext build) {
        dispatcher.register(Commands.literal("mina")
                .then(Commands.literal("estado").executes(ctx -> estado(ctx.getSource())))
                .then(Commands.literal("crear").requires(s -> s.hasPermission(2))
                        .executes(ctx -> crear(ctx.getSource(), BlockPos.containing(ctx.getSource().getPosition())))
                        .then(Commands.argument("esquina", BlockPosArgument.blockPos())
                                .executes(ctx -> crear(ctx.getSource(), BlockPosArgument.getLoadedBlockPos(ctx, "esquina")))))
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .executes(ctx -> reset(ctx.getSource())))
                .then(Commands.literal("borrar").requires(s -> s.hasPermission(2))
                        .executes(ctx -> borrar(ctx.getSource())))
                .then(Commands.literal("salida").requires(s -> s.hasPermission(2))
                        .executes(ctx -> salida(ctx.getSource(), BlockPos.containing(ctx.getSource().getPosition())))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> salida(ctx.getSource(), BlockPosArgument.getBlockPos(ctx, "pos")))))
                .then(Commands.literal("contador").requires(s -> s.hasPermission(2))
                        .executes(ctx -> contador(ctx.getSource(), BlockPos.containing(ctx.getSource().getPosition()).above(2)))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(ctx -> contador(ctx.getSource(), BlockPosArgument.getBlockPos(ctx, "pos")))))
                .then(Commands.literal("intervalo").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("minutos", IntegerArgumentType.integer(1, 1440))
                                .executes(ctx -> intervalo(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "minutos")))))
                .then(Commands.literal("malasuerte").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("porcentaje", DoubleArgumentType.doubleArg(0, 100))
                                .executes(ctx -> malaSuerte(ctx.getSource(), DoubleArgumentType.getDouble(ctx, "porcentaje")))))
                .then(Commands.literal("mineral").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("lista").executes(ctx -> lista(ctx.getSource())))
                        .then(Commands.literal("quitar")
                                .then(Commands.argument("bloque", BlockStateArgument.block(build))
                                        .executes(ctx -> quitar(ctx.getSource(), bloque(ctx)))))
                        .then(Commands.literal("agregar")
                                .then(Commands.argument("bloque", BlockStateArgument.block(build))
                                        .then(Commands.argument("porcentaje", DoubleArgumentType.doubleArg(0.01, 100))
                                                .executes(ctx -> agregar(ctx.getSource(), bloque(ctx),
                                                        DoubleArgumentType.getDouble(ctx, "porcentaje"), 100))
                                                .then(Commands.argument("aparicion", DoubleArgumentType.doubleArg(0, 100))
                                                        .executes(ctx -> agregar(ctx.getSource(), bloque(ctx),
                                                                DoubleArgumentType.getDouble(ctx, "porcentaje"),
                                                                DoubleArgumentType.getDouble(ctx, "aparicion")))))))));
    }

    private static Block bloque(CommandContext<CommandSourceStack> ctx) {
        return BlockStateArgument.getBlock(ctx, "bloque").getState().getBlock();
    }

    private static int ok(CommandSourceStack src, String texto) {
        src.sendSuccess(() -> Component.literal(texto).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int error(CommandSourceStack src, String texto) {
        src.sendFailure(Component.literal(texto));
        return 0;
    }

    private static int estado(CommandSourceStack src) {
        MinaData data = MinaData.get(src.getServer());
        if (data.esquina == null) return error(src, "Todavia no hay mina.");
        int s = data.restanteTicks / 20;
        src.sendSuccess(() -> Component.literal(String.format("La mina se reabastece en %02d:%02d", s / 60, s % 60))
                .withStyle(ChatFormatting.GOLD), false);
        return 1;
    }

    private static int crear(CommandSourceStack src, BlockPos esquina) throws CommandSyntaxException {
        if (src.getLevel().isOutsideBuildHeight(esquina)
                || src.getLevel().isOutsideBuildHeight(esquina.above(MinaManager.ALTO - 1))) {
            return error(src, "La mina se sale de la altura del mundo.");
        }
        MinaData data = MinaData.get(src.getServer());
        MinaManager.quitarContador(src.getServer(), data);
        data.esquina = esquina.immutable();
        data.dimension = src.getLevel().dimension().location().toString();
        data.salida = null;
        data.contador = null;
        data.setDirty();
        MinaManager.reabastecer(src.getServer());
        BlockPos fin = esquina.offset(MinaManager.ANCHO - 1, MinaManager.ALTO - 1, MinaManager.ANCHO - 1);
        return ok(src, "Mina creada de " + esquina.toShortString() + " a " + fin.toShortString());
    }

    private static int reset(CommandSourceStack src) {
        return MinaManager.reabastecer(src.getServer())
                ? ok(src, "Mina reabastecida.")
                : error(src, "Todavia no hay mina. Usa /mina crear");
    }

    private static int borrar(CommandSourceStack src) {
        MinaData data = MinaData.get(src.getServer());
        if (data.esquina == null) return error(src, "Todavia no hay mina.");
        MinaManager.quitarContador(src.getServer(), data);
        data.esquina = null;
        data.setDirty();
        return ok(src, "Mina desactivada (los bloques se quedan).");
    }

    private static int salida(CommandSourceStack src, BlockPos pos) {
        MinaData data = MinaData.get(src.getServer());
        if (data.esquina == null) return error(src, "Primero usa /mina crear");
        if (!src.getLevel().dimension().location().toString().equals(data.dimension)) {
            return error(src, "La salida debe estar en la misma dimension que la mina.");
        }
        data.salida = pos.immutable();
        data.setDirty();
        return ok(src, "Salida de la mina: " + pos.toShortString());
    }

    private static int contador(CommandSourceStack src, BlockPos pos) {
        MinaData data = MinaData.get(src.getServer());
        if (data.esquina == null) return error(src, "Primero usa /mina crear");
        if (!src.getLevel().dimension().location().toString().equals(data.dimension)) {
            return error(src, "El contador debe estar en la misma dimension que la mina.");
        }
        MinaManager.quitarContador(src.getServer(), data);
        data.contador = pos.immutable();
        data.setDirty();
        MinaManager.actualizarContador(src.getLevel(), data);
        return ok(src, "Contador movido a " + pos.toShortString());
    }

    private static int intervalo(CommandSourceStack src, int minutos) {
        MinaData data = MinaData.get(src.getServer());
        data.intervaloTicks = minutos * 60 * 20;
        data.restanteTicks = data.intervaloTicks;
        data.setDirty();
        return ok(src, "La mina se reabastecera cada " + minutos + " minutos.");
    }

    private static int malaSuerte(CommandSourceStack src, double porcentaje) {
        MinaData data = MinaData.get(src.getServer());
        data.malaSuerte = porcentaje;
        data.setDirty();
        return ok(src, "Probabilidad de mala suerte: " + num(porcentaje) + "%");
    }

    private static int agregar(CommandSourceStack src, Block block, double porcentaje, double aparicion) {
        if (block.defaultBlockState().isAir()) return error(src, "No puedes agregar aire.");
        MinaData data = MinaData.get(src.getServer());
        String id = String.valueOf(ForgeRegistries.BLOCKS.getKey(block));
        double otros = data.minerales.entrySet().stream()
                .filter(e -> !e.getKey().equals(id))
                .mapToDouble(e -> e.getValue().porcentaje()).sum();
        if (otros + porcentaje > 100) {
            return error(src, "Los minerales pasarian el 100%. Queda libre: " + num(100 - otros) + "%");
        }
        data.minerales.put(id, new MinaData.Mineral(porcentaje, aparicion));
        data.setDirty();
        return ok(src, id + ": " + num(porcentaje) + "% de los bloques, sale el " + num(aparicion)
                + "% de las veces. Se aplica en el proximo reabastecimiento.");
    }

    private static int quitar(CommandSourceStack src, Block block) {
        MinaData data = MinaData.get(src.getServer());
        String id = String.valueOf(ForgeRegistries.BLOCKS.getKey(block));
        if (data.minerales.remove(id) == null) return error(src, id + " no esta en la mina.");
        data.setDirty();
        return ok(src, id + " quitado de la mina.");
    }

    private static int lista(CommandSourceStack src) {
        MinaData data = MinaData.get(src.getServer());
        double total = 0;
        for (var e : data.minerales.entrySet()) {
            MinaData.Mineral m = e.getValue();
            total += m.porcentaje();
            src.sendSuccess(() -> Component.literal(e.getKey() + " - " + num(m.porcentaje())
                    + "% (sale el " + num(m.aparicion()) + "% de las veces)"), false);
        }
        double relleno = 100 - total;
        src.sendSuccess(() -> Component.literal("Relleno minimo: " + num(relleno) + "% | Mala suerte: "
                + num(data.malaSuerte) + "%").withStyle(ChatFormatting.GRAY), false);
        return data.minerales.size();
    }

    private static String num(double d) {
        return String.format(Locale.ROOT, "%.2f", d).replaceAll("\\.?0+$", "");
    }
}
