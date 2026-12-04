package com.zxkstudio.vidas.ranks;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Rango de cada jugador, guardado en el mundo. Quien no aparece aqui es MIEMBRO. */
public class RanksData extends SavedData {
    private static final String NAME = "vidas_ranks";

    private final Map<UUID, Rank> ranks = new HashMap<>();

    public static RanksData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(RanksData::load, RanksData::new, NAME);
    }

    public Rank get(UUID id) {
        return ranks.getOrDefault(id, Rank.MIEMBRO);
    }

    public void set(UUID id, Rank rank) {
        if (rank == Rank.MIEMBRO) {
            ranks.remove(id);
        } else {
            ranks.put(id, rank);
        }
        setDirty();
    }

    public static RanksData load(CompoundTag tag) {
        RanksData data = new RanksData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (!entry.hasUUID("id")) continue;
            try {
                data.ranks.put(entry.getUUID("id"), Rank.valueOf(entry.getString("rank")));
            } catch (IllegalArgumentException ignored) {
                // rango desconocido: se queda como MIEMBRO
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Rank> e : ranks.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", e.getKey());
            entry.putString("rank", e.getValue().name());
            list.add(entry);
        }
        tag.put("players", list);
        return tag;
    }
}
