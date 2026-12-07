package com.zxkstudio.missions;

/** Acciones para las misiones de tipo ACTION. */
public enum MissionAction {
    BREAK_BLOCK("Romper bloques", MissionType.Pick.BLOCK, true),
    PLACE_BLOCK("Colocar bloques", MissionType.Pick.BLOCK, true),
    FISH("Pescar", MissionType.Pick.NONE, false),
    BREED("Criar animales", MissionType.Pick.MOB, true);

    public final String label;
    public final MissionType.Pick pick;
    public final boolean optional;

    MissionAction(String label, MissionType.Pick pick, boolean optional) {
        this.label = label;
        this.pick = pick;
        this.optional = optional;
    }

    public static MissionAction byName(String s) {
        for (MissionAction a : values()) if (a.name().equals(s)) return a;
        return BREAK_BLOCK;
    }
}
