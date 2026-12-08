package com.zxkstudio.vidas.mina;

import com.zxkstudio.vidas.Vidas;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Reabastece la mina, avisa a los jugadores y mantiene el contador flotante. */
@Mod.EventBusSubscriber(modid = Vidas.MODID)
public final class MinaManager {
    public static final int ANCHO = 16;
    public static final int ALTO = 4;
    private static final String TAG_CONTADOR = "zxk_mina_contador";

    private MinaManager() {}

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        MinaData data = MinaData.get(server);
        if (data.esquina == null) return;
        ServerLevel level = nivel(server, data);
        if (level == null) return;

        data.restanteTicks--;
        data.setDirty();
        if (data.restanteTicks <= 0) {
            reabastecer(server);
            return;
        }
        if (data.restanteTicks % 20 != 0) return;

        int segundos = data.restanteTicks / 20;
        if (segundos == 60 || segundos == 10) {
            Component aviso = Component.literal("La mina se reabastece en " + segundos + " segundos.")
                    .withStyle(ChatFormatting.YELLOW);
            for (ServerPlayer p : jugadoresDentro(level, data)) p.sendSystemMessage(aviso);
        }
        actualizarContador(level, data);
    }

    @Nullable
    static ServerLevel nivel(MinecraftServer server, MinaData data) {
        return server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(data.dimension)));
    }

    /** Rellena la mina, reinicia el temporizador y avisa a todos. False si no hay mina creada. */
    static boolean reabastecer(MinecraftServer server) {
        MinaData data = MinaData.get(server);
        if (data.esquina == null) return false;
        ServerLevel level = nivel(server, data);
        if (level == null) return false;

        sacarJugadores(level, data);

        RandomSource random = level.getRandom();
        boolean malaSuerte = random.nextDouble() * 100 < data.malaSuerte;
        List<Block> bloques = new ArrayList<>();
        List<Double> porcentajes = new ArrayList<>();
        data.minerales.forEach((id, mineral) -> {
            // Mala suerte: solo salen hierro y oro.
            if (malaSuerte) {
                if (!id.equals("minecraft:iron_ore") && !id.equals("minecraft:gold_ore")) return;
            } else if (random.nextDouble() * 100 >= mineral.aparicion()) {
                return;
            }
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
            if (block == null || block == Blocks.AIR) return; // p. ej. se quito el mod de ese mineral
            bloques.add(block);
            porcentajes.add(mineral.porcentaje());
        });

        BlockPos fin = data.esquina.offset(ANCHO - 1, ALTO - 1, ANCHO - 1);
        for (BlockPos pos : BlockPos.betweenClosed(data.esquina, fin)) {
            Block elegido = null;
            double tirada = random.nextDouble() * 100;
            for (int i = 0; i < bloques.size(); i++) {
                tirada -= porcentajes.get(i);
                if (tirada < 0) {
                    elegido = bloques.get(i);
                    break;
                }
            }
            if (elegido == null) elegido = relleno(random);
            level.setBlock(pos, elegido.defaultBlockState(), Block.UPDATE_CLIENTS);
        }

        data.restanteTicks = data.intervaloTicks;
        data.setDirty();
        actualizarContador(level, data);

        server.getPlayerList().broadcastSystemMessage(Component.literal("¡Atención Soldados! ")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD)
                .append(Component.literal("La mina del cuartel fue reabastecida.")
                        .withStyle(style -> style.withColor(ChatFormatting.GREEN).withBold(false))), false);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.playNotifySound(SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.MASTER, 1.0F, 1.0F);
        }
        return true;
    }

    private static Block relleno(RandomSource random) {
        int n = random.nextInt(100);
        if (n < 50) return Blocks.STONE;
        if (n < 70) return Blocks.COBBLESTONE;
        if (n < 82) return Blocks.ANDESITE;
        if (n < 91) return Blocks.DIORITE;
        return Blocks.GRANITE;
    }

    private static List<ServerPlayer> jugadoresDentro(ServerLevel level, MinaData data) {
        AABB area = new AABB(data.esquina, data.esquina.offset(ANCHO, ALTO, ANCHO));
        return level.getPlayers(p -> !p.isSpectator() && p.getBoundingBox().intersects(area));
    }

    /** Para que nadie quede enterrado: los sube encima de la mina o los lleva a la salida. */
    private static void sacarJugadores(ServerLevel level, MinaData data) {
        for (ServerPlayer p : jugadoresDentro(level, data)) {
            p.stopRiding();
            if (data.salida != null) {
                p.teleportTo(data.salida.getX() + 0.5, data.salida.getY(), data.salida.getZ() + 0.5);
            } else {
                p.teleportTo(p.getX(), data.esquina.getY() + ALTO, p.getZ());
            }
            p.fallDistance = 0;
        }
    }

    private static BlockPos posContador(MinaData data) {
        return data.contador != null ? data.contador : data.esquina.offset(ANCHO / 2, ALTO + 1, ANCHO / 2);
    }

    static void actualizarContador(ServerLevel level, MinaData data) {
        BlockPos pos = posContador(data);
        // Sin jugadores cerca no se toca, para no crear contadores duplicados.
        if (!level.areEntitiesLoaded(ChunkPos.asLong(pos)) || !level.isPositionEntityTicking(pos)) return;

        Entity contador = data.contadorId == null ? null : level.getEntity(data.contadorId);
        if (contador == null) {
            borrarContadores(level, pos);
            contador = crearContador(level, pos);
            if (contador == null) return;
            data.contadorId = contador.getUUID();
            data.setDirty();
        }
        int segundos = (data.restanteTicks + 19) / 20;
        contador.setCustomName(Component.literal("Mina del cuartel - se reabastece en ")
                .withStyle(ChatFormatting.GOLD)
                .append(Component.literal(String.format("%02d:%02d", segundos / 60, segundos % 60))
                        .withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
    }

    /** Armor stand invisible y sin hitbox que solo muestra su nombre. */
    @Nullable
    private static Entity crearContador(ServerLevel level, BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:armor_stand");
        tag.putBoolean("Marker", true);
        tag.putBoolean("Invisible", true);
        tag.putBoolean("NoGravity", true);
        tag.putBoolean("CustomNameVisible", true);
        Entity entity = EntityType.loadEntityRecursive(tag, level, e -> {
            e.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
            e.addTag(TAG_CONTADOR);
            return e;
        });
        return entity != null && level.addFreshEntity(entity) ? entity : null;
    }

    static void borrarContadores(ServerLevel level, BlockPos pos) {
        for (ArmorStand stand : level.getEntitiesOfClass(ArmorStand.class, new AABB(pos).inflate(2),
                s -> s.getTags().contains(TAG_CONTADOR))) {
            stand.discard();
        }
    }

    /** Quita el contador actual (al mover o borrar la mina). */
    static void quitarContador(MinecraftServer server, MinaData data) {
        if (data.esquina == null) return;
        ServerLevel level = nivel(server, data);
        if (level == null) return;
        BlockPos pos = posContador(data);
        level.getChunkAt(pos);
        Entity actual = data.contadorId == null ? null : level.getEntity(data.contadorId);
        if (actual != null) actual.discard();
        borrarContadores(level, pos);
        data.contadorId = null;
        data.setDirty();
    }
}
