package com.zxkstudio.missions;

/** Tipos de mision. {@code pick} dice que selector de objetivo usa el panel de admin. */
public enum MissionType {
    KILL_MOB("Matar mobs", Pick.MOB, false),
    CRAFT_ITEM("Craftear", Pick.ITEM, false),
    CONSUME_ITEM("Consumir", Pick.ITEM, false),
    ENCHANT_ITEM("Encantar", Pick.ITEM, true),
    ACTION("Realizar una accion", Pick.NONE, false),
    REACH_LOCATION("Ir a un lugar", Pick.NONE, false),
    TALK_NPC("Hablar con un NPC", Pick.MOB, false);

    public enum Pick { NONE, ITEM, BLOCK, MOB }

    public final String label;
    public final Pick pick;
    /** true = el objetivo es opcional (vacio = cualquiera). */
    public final boolean optional;

    MissionType(String label, Pick pick, boolean optional) {
        this.label = label;
        this.pick = pick;
        this.optional = optional;
    }

    public static MissionType byName(String s) {
        for (MissionType t : values()) if (t.name().equals(s)) return t;
        return KILL_MOB;
    }
}
