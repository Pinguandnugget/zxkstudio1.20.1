package com.zxkstudio.missions;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;

/** Una mision (la de un dia) con su recompensa. Se guarda y se manda por red como NBT. */
public final class Mission {
    public static final int MAX_REWARDS = 12;

    public record Reward(String item, int count) {}

    public MissionType type = MissionType.KILL_MOB;
    public MissionAction action = MissionAction.BREAK_BLOCK;
    /** id de registro (minecraft:zombie, minecraft:iron_sword...). Vacio = cualquiera (si el tipo lo permite). */
    public String target = "";
    public int amount = 1;
    public int x, y, z, radius = 10;
    public String dim = "minecraft:overworld";
    /** Nombre del NPC (opcional) para HABLAR_CON_NPC. */
    public String npc = "";
    /** false = solo se completa/canjea el dia asignado; true = sigue vigente los dias siguientes. */
    public boolean persistent;
    public final List<Reward> rewards = new ArrayList<>();

    public Mission copy() {
        return fromTag(toTag());
    }

    public CompoundTag toTag() {
        CompoundTag t = new CompoundTag();
        t.putString("type", type.name());
        t.putString("action", action.name());
        t.putString("target", target);
        t.putInt("amount", amount);
        t.putInt("x", x);
        t.putInt("y", y);
        t.putInt("z", z);
        t.putInt("radius", radius);
        t.putString("dim", dim);
        t.putString("npc", npc);
        t.putBoolean("persistent", persistent);
        ListTag list = new ListTag();
        for (Reward r : rewards) {
            CompoundTag e = new CompoundTag();
            e.putString("item", r.item());
            e.putInt("count", r.count());
            list.add(e);
        }
        t.put("rewards", list);
        return t;
    }

    /** Lee y SANEA (lo que venga de un cliente no se cree: limites, ids validos, tamanos). */
    public static Mission fromTag(CompoundTag t) {
        Mission m = new Mission();
        m.type = MissionType.byName(t.getString("type"));
        m.action = MissionAction.byName(t.getString("action"));
        m.target = idOrEmpty(t.getString("target"));
        m.amount = clamp(t.getInt("amount"), 1, 100000);
        m.x = clamp(t.getInt("x"), -30000000, 30000000);
        m.y = clamp(t.getInt("y"), -2048, 2048);
        m.z = clamp(t.getInt("z"), -30000000, 30000000);
        m.radius = clamp(t.getInt("radius"), 1, 1000);
        m.dim = idOrEmpty(t.getString("dim"));
        if (m.dim.isEmpty()) m.dim = "minecraft:overworld";
        String npc = t.getString("npc");
        m.npc = npc.length() > 64 ? npc.substring(0, 64) : npc.replace("§", "");
        m.persistent = t.getBoolean("persistent");
        ListTag list = t.getList("rewards", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && m.rewards.size() < MAX_REWARDS; i++) {
            CompoundTag e = list.getCompound(i);
            String id = idOrEmpty(e.getString("item"));
            ResourceLocation rl = id.isEmpty() ? null : ResourceLocation.tryParse(id);
            if (rl == null || !BuiltInRegistries.ITEM.containsKey(rl)) continue;
            m.rewards.add(new Reward(id, clamp(e.getInt("count"), 1, 6400)));
        }
        if (m.type == MissionType.REACH_LOCATION || m.type == MissionType.TALK_NPC) m.amount = 1;
        return m;
    }

    private static String idOrEmpty(String s) {
        if (s == null || s.isEmpty() || s.length() > 128) return "";
        return ResourceLocation.tryParse(s) == null ? "" : s;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    // ------------------------------------------------------------------ texto
    private static Component mobName(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl != null) {
            var t = BuiltInRegistries.ENTITY_TYPE.getOptional(rl);
            if (t.isPresent()) return ((EntityType<?>) t.get()).getDescription();
        }
        return Component.literal(id);
    }

    private static Component itemName(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl != null) {
            var it = BuiltInRegistries.ITEM.getOptional(rl);
            if (it.isPresent()) return ((Item) it.get()).getDescription();
        }
        return Component.literal(id);
    }

    private static Component blockName(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl != null) {
            var b = BuiltInRegistries.BLOCK.getOptional(rl);
            if (b.isPresent()) return b.get().getName();
        }
        return Component.literal(id);
    }

    /** Frase de la mision para jugadores y paneles ("Mata 10 Zombie"). */
    public Component describe() {
        MutableComponent out = Component.empty();
        switch (type) {
            case KILL_MOB -> out.append("Mata " + amount + " ").append(target.isEmpty() ? Component.literal("mobs") : mobName(target));
            case CRAFT_ITEM -> out.append("Craftea " + amount + " ").append(target.isEmpty() ? Component.literal("objetos") : itemName(target));
            case CONSUME_ITEM -> out.append("Consume " + amount + " ").append(target.isEmpty() ? Component.literal("objetos") : itemName(target));
            case ENCHANT_ITEM -> out.append("Encanta " + amount + " ").append(target.isEmpty() ? Component.literal("objeto(s)") : itemName(target));
            case ACTION -> {
                switch (action) {
                    case BREAK_BLOCK -> out.append("Rompe " + amount + " ").append(target.isEmpty() ? Component.literal("bloques") : blockName(target));
                    case PLACE_BLOCK -> out.append("Coloca " + amount + " ").append(target.isEmpty() ? Component.literal("bloques") : blockName(target));
                    case FISH -> out.append("Pesca " + amount + " vez/veces");
                    case BREED -> out.append("Cria " + amount + " vez/veces ").append(target.isEmpty() ? Component.literal("animales") : mobName(target));
                }
            }
            case REACH_LOCATION -> out.append("Ve a " + x + ", " + y + ", " + z + " (radio " + radius + ", " + dim + ")");
            case TALK_NPC -> {
                out.append("Habla con ");
                out.append(!npc.isEmpty() ? Component.literal(npc) : target.isEmpty() ? Component.literal("un NPC") : mobName(target));
            }
        }
        return out;
    }
}
