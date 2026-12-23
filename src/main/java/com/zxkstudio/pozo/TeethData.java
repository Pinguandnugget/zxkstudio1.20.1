package com.zxkstudio.pozo;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Deseos (dientes blancos) de cada jugador, guardados en el mundo. */
public class TeethData extends SavedData {
    private static final String NAME = "deseos_data";

    private final Map<UUID, Integer> teeth = new HashMap<>();

    public static TeethData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TeethData::load, TeethData::new, NAME);
    }

    public int get(UUID id) {
        return teeth.getOrDefault(id, Pozo.MAX_TEETH);
    }

    public void set(UUID id, int value) {
        teeth.put(id, Mth.clamp(value, 0, Pozo.MAX_TEETH));
        setDirty();
    }

    public static TeethData load(CompoundTag tag) {
        TeethData data = new TeethData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (entry.hasUUID("id")) {
                data.teeth.put(entry.getUUID("id"), Mth.clamp(entry.getInt("teeth"), 0, Pozo.MAX_TEETH));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Integer> e : teeth.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", e.getKey());
            entry.putInt("teeth", e.getValue());
            list.add(entry);
        }
        tag.put("players", list);
        return tag;
    }
}
