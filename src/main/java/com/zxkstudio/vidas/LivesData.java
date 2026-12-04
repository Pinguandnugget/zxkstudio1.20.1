package com.zxkstudio.vidas;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Vidas de cada jugador, guardadas en el mundo (sobreviven a muertes, reinicios y jugadores offline). */
public class LivesData extends SavedData {
    private static final String NAME = "vidas_data";

    private final Map<UUID, Integer> lives = new HashMap<>();

    public static LivesData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(LivesData::load, LivesData::new, NAME);
    }

    public int get(UUID id) {
        return lives.getOrDefault(id, Vidas.MAX_LIVES);
    }

    public void set(UUID id, int value) {
        lives.put(id, Mth.clamp(value, 0, Vidas.MAX_LIVES));
        setDirty();
    }

    public static LivesData load(CompoundTag tag) {
        LivesData data = new LivesData();
        ListTag list = tag.getList("players", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (entry.hasUUID("id")) {
                data.lives.put(entry.getUUID("id"), Mth.clamp(entry.getInt("lives"), 0, Vidas.MAX_LIVES));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Integer> e : lives.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("id", e.getKey());
            entry.putInt("lives", e.getValue());
            list.add(entry);
        }
        tag.put("players", list);
        return tag;
    }
}
