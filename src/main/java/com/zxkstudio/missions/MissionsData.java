package com.zxkstudio.missions;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/** Misiones por dia, dia actual y progreso de cada jugador. Se guarda en el mundo. */
public class MissionsData extends SavedData {
    private static final String NAME = "zxkstudio_misiones";
    public static final int MAX_DAY = 365;

    public static final class Progress {
        public int count;
        public boolean done, claimed;
    }

    private int currentDay = 1;
    private final Map<Integer, Mission> missions = new TreeMap<>();
    private final Map<UUID, Map<Integer, Progress>> progress = new HashMap<>();

    public static MissionsData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(MissionsData::load, MissionsData::new, NAME);
    }

    public int currentDay() { return currentDay; }

    public void setCurrentDay(int d) {
        currentDay = Math.max(1, Math.min(MAX_DAY, d));
        setDirty();
    }

    public Map<Integer, Mission> missions() { return missions; }

    public Mission mission(int day) { return missions.get(day); }

    public void putMission(int day, Mission m) {
        missions.put(day, m);
        setDirty();
    }

    public void removeMission(int day) {
        missions.remove(day);
        setDirty();
    }

    /** La mision de ese dia puede completarse/canjearse ahora: es el dia actual, o un dia anterior marcado como vigente. */
    public boolean isActive(int day, Mission m) {
        return day == currentDay || (day < currentDay && m.persistent);
    }

    public Progress progress(UUID player, int day) {
        return progress.computeIfAbsent(player, k -> new HashMap<>()).computeIfAbsent(day, k -> new Progress());
    }

    public Progress progressOrNull(UUID player, int day) {
        Map<Integer, Progress> m = progress.get(player);
        return m == null ? null : m.get(day);
    }

    public static MissionsData load(CompoundTag tag) {
        MissionsData d = new MissionsData();
        d.currentDay = Math.max(1, Math.min(MAX_DAY, tag.getInt("day")));
        ListTag ms = tag.getList("missions", Tag.TAG_COMPOUND);
        for (int i = 0; i < ms.size(); i++) {
            CompoundTag e = ms.getCompound(i);
            d.missions.put(e.getInt("day"), Mission.fromTag(e.getCompound("m")));
        }
        ListTag ps = tag.getList("progress", Tag.TAG_COMPOUND);
        for (int i = 0; i < ps.size(); i++) {
            CompoundTag e = ps.getCompound(i);
            if (!e.hasUUID("id")) continue;
            Progress p = new Progress();
            p.count = e.getInt("count");
            p.done = e.getBoolean("done");
            p.claimed = e.getBoolean("claimed");
            d.progress.computeIfAbsent(e.getUUID("id"), k -> new HashMap<>()).put(e.getInt("day"), p);
        }
        return d;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("day", currentDay);
        tag.put("missions", missionsTag());
        ListTag ps = new ListTag();
        for (Map.Entry<UUID, Map<Integer, Progress>> pe : progress.entrySet()) {
            for (Map.Entry<Integer, Progress> e : pe.getValue().entrySet()) {
                CompoundTag t = new CompoundTag();
                t.putUUID("id", pe.getKey());
                t.putInt("day", e.getKey());
                t.putInt("count", e.getValue().count);
                t.putBoolean("done", e.getValue().done);
                t.putBoolean("claimed", e.getValue().claimed);
                ps.add(t);
            }
        }
        tag.put("progress", ps);
        return tag;
    }

    /** Lista [{day, m}] para guardar o mandar al panel. */
    public ListTag missionsTag() {
        ListTag ms = new ListTag();
        for (Map.Entry<Integer, Mission> e : missions.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putInt("day", e.getKey());
            t.put("m", e.getValue().toTag());
            ms.add(t);
        }
        return ms;
    }
}
