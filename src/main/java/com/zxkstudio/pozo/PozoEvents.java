package com.zxkstudio.pozo;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.zxkstudio.vidas.Vidas;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;

/** Login (dientes + llegada de revividos) y el comando /deseos. */
@Mod.EventBusSubscriber(modid = Vidas.MODID)
public final class PozoEvents {
    private PozoEvents() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TeethManager.onLogin(player);
            arrive(player);
        }
    }

    /** Si este jugador acaba de ser revivido y todavia no ha vuelto, lo lleva a donde cayo el orbe. */
    public static void arrive(ServerPlayer player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        ReviveData.Arrival a = ReviveData.get(server).take(player.getUUID());
        if (a == null) return;

        ResourceLocation dimId = ResourceLocation.tryParse(a.dim());
        ServerLevel level = dimId == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, dimId));
        if (level == null) level = server.getLevel(Level.OVERWORLD);
        if (level == null) return;

        player.teleportTo(level, a.x(), a.y(), a.z(), player.getYRot(), 0f);
        player.fallDistance = 0f;
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 25));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.literal("Te trajo " + a.by()).withStyle(ChatFormatting.GRAY)));
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.literal("HAS REVIVIDO").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, a.x(), a.y() + 1, a.z(), 80, 0.5, 0.9, 0.5, 0.4);
        level.playSound(null, BlockPos.containing(a.x(), a.y(), a.z()), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    // /deseos estado [jugadores] | dar <jugadores> [n] | quitar <jugadores> [n]   (OP nivel 2)
    private static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("deseos").requires(s -> s.hasPermission(2))
                .then(Commands.literal("estado")
                        .executes(ctx -> estado(ctx.getSource(), java.util.List.of(ctx.getSource().getPlayerOrException().getGameProfile())))
                        .then(Commands.argument("jugadores", GameProfileArgument.gameProfile())
                                .executes(ctx -> estado(ctx.getSource(), GameProfileArgument.getGameProfiles(ctx, "jugadores")))))
                .then(Commands.literal("dar")
                        .then(Commands.argument("jugadores", GameProfileArgument.gameProfile())
                                .executes(ctx -> cambiar(ctx.getSource(), GameProfileArgument.getGameProfiles(ctx, "jugadores"), 1))
                                .then(Commands.argument("cantidad", IntegerArgumentType.integer(1, Pozo.MAX_TEETH))
                                        .executes(ctx -> cambiar(ctx.getSource(), GameProfileArgument.getGameProfiles(ctx, "jugadores"),
                                                IntegerArgumentType.getInteger(ctx, "cantidad"))))))
                .then(Commands.literal("quitar")
                        .then(Commands.argument("jugadores", GameProfileArgument.gameProfile())
                                .executes(ctx -> cambiar(ctx.getSource(), GameProfileArgument.getGameProfiles(ctx, "jugadores"), -1))
                                .then(Commands.argument("cantidad", IntegerArgumentType.integer(1, Pozo.MAX_TEETH))
                                        .executes(ctx -> cambiar(ctx.getSource(), GameProfileArgument.getGameProfiles(ctx, "jugadores"),
                                                -IntegerArgumentType.getInteger(ctx, "cantidad")))))));
    }

    private static int estado(CommandSourceStack src, Collection<GameProfile> profiles) {
        for (GameProfile p : profiles) {
            int n = TeethManager.get(src.getServer(), p.getId());
            src.sendSuccess(() -> Component.literal(p.getName() + ": ").withStyle(ChatFormatting.GRAY)
                    .append(Component.literal(n + "/" + Pozo.MAX_TEETH + " deseos").withStyle(ChatFormatting.GOLD)), false);
        }
        return profiles.size();
    }

    private static int cambiar(CommandSourceStack src, Collection<GameProfile> profiles, int delta) {
        for (GameProfile p : profiles) {
            int now = TeethManager.get(src.getServer(), p.getId()) + delta;
            TeethManager.set(src.getServer(), p.getId(), now);
            int shown = TeethManager.get(src.getServer(), p.getId());
            src.sendSuccess(() -> Component.literal(p.getName() + ": " + shown + "/" + Pozo.MAX_TEETH + " deseos")
                    .withStyle(ChatFormatting.GOLD), true);
        }
        return profiles.size();
    }
}
