package com.zxkstudio.missions.client;

import com.zxkstudio.missions.Mission;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.Map;
import java.util.TreeMap;

/** Copia en el cliente (solo admins) del dia actual y las misiones. */
public final class MissionsClientState {
    public static int day = 1;
    public static final Map<Integer, Mission> missions = new TreeMap<>();
    public static int version = 0;

    private MissionsClientState() {}

    public static void apply(CompoundTag t) {
        day = Math.max(1, t.getInt("day"));
        missions.clear();
        ListTag l = t.getList("missions", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag e = l.getCompound(i);
            missions.put(e.getInt("day"), Mission.fromTag(e.getCompound("m")));
        }
        version++;
    }
}
