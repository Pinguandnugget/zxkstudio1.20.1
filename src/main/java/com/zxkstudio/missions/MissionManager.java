package com.zxkstudio.missions;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Map;

/** Logica servidor de las misiones: progreso, entrega del Informe y canje de la recompensa. */
public final class MissionManager {
    private MissionManager() {}

    private static boolean matches(String want, String got) {
        return want.isEmpty() || want.equals(got);
    }

    /** Suma progreso del jugador a las misiones activas que coincidan. */
    public static void progress(ServerPlayer p, MissionType type, MissionAction action, String id, int n) {
        MinecraftServer server = p.getServer();
        if (server == null || n <= 0) return;
        MissionsData data = MissionsData.get(server);
        for (Map.Entry<Integer, Mission> e : data.missions().entrySet()) {
            int day = e.getKey();
            Mission m = e.getValue();
            if (m.type != type || !data.isActive(day, m)) continue;
            if (type == MissionType.ACTION && m.action != action) continue;
            if (type != MissionType.TALK_NPC && !matches(m.target, id)) continue;
            MissionsData.Progress pr = data.progress(p.getUUID(), day);
            if (pr.done) continue;
            pr.count = Math.min(m.amount, pr.count + n);
            data.setDirty();
            if (pr.count >= m.amount) complete(p, data, day, m, pr);
            else p.displayClientMessage(Component.literal("§6Misión (día " + day + "): §f" + pr.count + "/" + m.amount), true);
        }
    }

    private static void complete(ServerPlayer p, MissionsData data, int day, Mission m, MissionsData.Progress pr) {
        pr.done = true;
        data.setDirty();
        ItemStack report = MissionReportItem.create(day, p.getUUID(), p.getGameProfile().getName());
        if (!p.getInventory().add(report)) p.drop(report, false);
        p.sendSystemMessage(Component.literal("§6§l¡Misión completada! §r§eRecibiste tu Informe de misión. Canjéalo en la Máquina de informes."));
        p.level().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1f);
    }

    /** Clic derecho en la maquina con el Informe en la mano principal: empieza a procesar y entrega al terminar. */
    public static void redeem(ServerPlayer p, MissionMachineBlockEntity be, net.minecraft.core.BlockPos pos) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        net.minecraft.server.level.ServerLevel level = p.serverLevel();
        if (be.busy(level.getGameTime())) {
            p.displayClientMessage(Component.literal("\u00A7eLa máquina está procesando otro informe."), true);
            return;
        }
        ItemStack held = p.getMainHandItem();
        int day = MissionReportItem.day(held);
        java.util.UUID owner = MissionReportItem.owner(held);
        MissionsData data = MissionsData.get(server);
        Mission m = data.mission(day);
        if (owner == null || m == null) {
            p.displayClientMessage(Component.literal("\u00A7cEste informe ya no es válido."), true);
            return;
        }
        if (!owner.equals(p.getUUID())) {
            p.displayClientMessage(Component.literal("\u00A7cEste informe pertenece a otro jugador."), true);
            return;
        }
        MissionsData.Progress pr = data.progress(p.getUUID(), day);
        if (pr.claimed) {
            held.shrink(1);
            p.displayClientMessage(Component.literal("\u00A7cYa canjeaste la recompensa de este día."), true);
            return;
        }
        if (!data.isActive(day, m)) {
            p.displayClientMessage(Component.literal("\u00A7cEsta misión caducó: solo se podía canjear el día " + day + "."), true);
            return;
        }
        pr.claimed = true;
        data.setDirty();
        held.shrink(1);
        be.startTick = level.getGameTime();
        be.player = p.getUUID();
        be.rewards = m.toTag().getList("rewards", net.minecraft.nbt.Tag.TAG_COMPOUND);
        be.setChanged();
        level.sendBlockUpdated(pos, be.getBlockState(), be.getBlockState(), 3);
        level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.8f, 0.7f);
        level.scheduleTick(pos, be.getBlockState().getBlock(), MissionMachineBlockEntity.DELIVER_TICKS);
    }

    /** Fin del procesado: entrega las recompensas guardadas en la maquina (al jugador, o al suelo si no esta). */
    public static void deliver(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, MissionMachineBlockEntity be) {
        if (be.rewards.isEmpty()) return;
        ServerPlayer p = be.player == null ? null : level.getServer().getPlayerList().getPlayer(be.player);
        for (int i = 0; i < be.rewards.size(); i++) {
            var e = be.rewards.getCompound(i);
            ResourceLocation rl = ResourceLocation.tryParse(e.getString("item"));
            if (rl == null || !BuiltInRegistries.ITEM.containsKey(rl)) continue;
            Item it = BuiltInRegistries.ITEM.get(rl);
            int left = Math.max(1, e.getInt("count"));
            while (left > 0) {
                int c = Math.min(left, Math.max(1, it.getMaxStackSize()));
                ItemStack s = new ItemStack(it, c);
                if (p == null || !p.getInventory().add(s)) net.minecraft.world.level.block.Block.popResource(level, pos.above(), s);
                left -= c;
            }
        }
        if (p != null) p.sendSystemMessage(Component.literal("\u00A7a\u00A7l¡Recompensa canjeada!"));
        level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 1f, 1f);
        be.rewards = new net.minecraft.nbt.ListTag();
        be.player = null;
        be.setChanged();
    }

    /** Texto de las misiones activas del jugador (para /mision). */
    public static void show(ServerPlayer p) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        MissionsData data = MissionsData.get(server);
        p.sendSystemMessage(Component.literal("§6§l— Misiones — §r§eDía actual: " + data.currentDay()));
        boolean any = false;
        for (Map.Entry<Integer, Mission> e : data.missions().entrySet()) {
            int day = e.getKey();
            Mission m = e.getValue();
            if (!data.isActive(day, m)) continue;
            any = true;
            MissionsData.Progress pr = data.progressOrNull(p.getUUID(), day);
            String st = pr != null && pr.claimed ? "§a[canjeada]" : pr != null && pr.done ? "§b[canjéala en la máquina]"
                    : "§f" + (pr == null ? 0 : pr.count) + "/" + m.amount;
            p.sendSystemMessage(Component.literal("§7Día " + day + ": §f").append(m.describe()).append(Component.literal(" " + st)));
        }
        if (!any) p.sendSystemMessage(Component.literal("§7No hay misiones para hoy."));
    }

    /** Avisa a todos al cambiar el dia. */
    public static void announceDay(MinecraftServer server) {
        MissionsData data = MissionsData.get(server);
        Mission m = data.mission(data.currentDay());
        Component msg = Component.literal("§6§lDía " + data.currentDay() + " §r§e— ")
                .append(m == null ? Component.literal("sin misión hoy") : m.describe());
        for (ServerPlayer p : server.getPlayerList().getPlayers()) p.sendSystemMessage(msg);
    }
}
