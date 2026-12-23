package com.zxkstudio.pozo;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Revividos que todavia no han vuelto a conectarse: en cuanto entren aparecen donde cayo el orbe del pozo.
 * (Los caidos estan baneados, asi que en el momento de revivir siguen desconectados.)
 */
public class ReviveData extends SavedData {
    private static final String NAME = "pozo_revividos";

    public record Arrival(String dim, double x, double y, double z, String by) {}

    private final Map<UUID, Arrival> pending = new HashMap<>();

    public static ReviveData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(ReviveData::load, ReviveData::new, NAME);
    }

    public void put(UUID id, Arrival arrival) {
        pending.put(id, arrival);
        setDirty();
    }

    /** Devuelve y borra la llegada pendiente de ese jugador (o null). */
    public Arrival take(UUID id) {
        Arrival a = pending.remove(id);
        if (a != null) setDirty();
        return a;
    }

    public static ReviveData load(CompoundTag tag) {
        ReviveData data = new ReviveData();
        ListTag list = tag.getList("pending", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            if (!e.hasUUID("id")) continue;
            data.pending.put(e.getUUID("id"), new Arrival(e.getString("dim"), e.getDouble("x"), e.getDouble("y"),
                    e.getDouble("z"), e.getString("by")));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, Arrival> en : pending.entrySet()) {
            CompoundTag e = new CompoundTag();
            Arrival a = en.getValue();
            e.putUUID("id", en.getKey());
            e.putString("dim", a.dim());
            e.putDouble("x", a.x());
            e.putDouble("y", a.y());
            e.putDouble("z", a.z());
            e.putString("by", a.by());
            list.add(e);
        }
        tag.put("pending", list);
        return tag;
    }
}
