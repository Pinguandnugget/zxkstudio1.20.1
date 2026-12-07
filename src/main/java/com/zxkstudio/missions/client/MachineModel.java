package com.zxkstudio.missions.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Modelo animado de la maquina de informes, leido de assets/vidas/machine/maquina_informes.json
 * (lo genera tools/convert_bbmodel.py a partir del .bbmodel de Blockbench: grupos, cubos con UV por cara y animaciones).
 */
public final class MachineModel {
    public static final ResourceLocation JSON = new ResourceLocation("vidas", "machine/maquina_informes.json");
    public static final ResourceLocation TEXTURE = new ResourceLocation("vidas", "textures/block/maquina_informes.png");
    private static MachineModel instance;

    public static final class Cube {
        public float[] from = new float[3], to = new float[3];
        public final Map<String, float[]> uv = new HashMap<>();
    }

    public static final class Node {
        public String name;
        public float[] origin = new float[3];
        public boolean glow;
        public final List<Cube> cubes = new ArrayList<>();
        public final List<Node> children = new ArrayList<>();
    }

    public static final class Key {
        final float t;
        final float[] v;
        Key(float t, float[] v) { this.t = t; this.v = v; }
    }

    public static final class Anim {
        public float length;
        public boolean loop;
        /** nodo -> canal ("position", "rotation", "scale") -> keyframes */
        public final Map<String, Map<String, List<Key>>> tracks = new HashMap<>();
    }

    public float texW, texH;
    public final List<Node> roots = new ArrayList<>();
    public final Map<String, Anim> anims = new HashMap<>();

    /** Carga perezosa; devuelve null si el recurso falta o esta mal. */
    public static MachineModel get() {
        if (instance == null) {
            try (var in = Minecraft.getInstance().getResourceManager().getResource(JSON).orElseThrow().open()) {
                instance = parse(new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class));
            } catch (Exception e) {
                com.mojang.logging.LogUtils.getLogger().error("No se pudo cargar la maquina de informes", e);
                instance = new MachineModel();
            }
        }
        return instance;
    }

    public static void reset() { instance = null; }

    private static float[] arr(JsonArray a) {
        float[] r = new float[a.size()];
        for (int i = 0; i < r.length; i++) r[i] = a.get(i).getAsFloat();
        return r;
    }

    private static boolean glows(String n) {
        return n.startsWith("led_") || n.startsWith("pantalla_") || n.startsWith("punto_") || n.equals("barra_progreso") || n.equals("baliza");
    }

    private static Node node(JsonObject o) {
        Node n = new Node();
        n.name = o.get("name").getAsString();
        n.origin = arr(o.getAsJsonArray("origin"));
        n.glow = glows(n.name);
        for (JsonElement ce : o.getAsJsonArray("cubes")) {
            JsonObject co = ce.getAsJsonObject();
            Cube c = new Cube();
            c.from = arr(co.getAsJsonArray("from"));
            c.to = arr(co.getAsJsonArray("to"));
            for (var e : co.getAsJsonObject("uv").entrySet()) c.uv.put(e.getKey(), arr(e.getValue().getAsJsonArray()));
            n.cubes.add(c);
        }
        for (JsonElement ch : o.getAsJsonArray("children")) n.children.add(node(ch.getAsJsonObject()));
        return n;
    }

    private static MachineModel parse(JsonObject o) {
        MachineModel m = new MachineModel();
        m.texW = o.get("texW").getAsFloat();
        m.texH = o.get("texH").getAsFloat();
        for (JsonElement e : o.getAsJsonArray("nodes")) m.roots.add(node(e.getAsJsonObject()));
        for (var ae : o.getAsJsonObject("anims").entrySet()) {
            JsonObject ao = ae.getValue().getAsJsonObject();
            Anim a = new Anim();
            a.length = ao.get("length").getAsFloat();
            a.loop = ao.get("loop").getAsBoolean();
            for (var te : ao.getAsJsonObject("tracks").entrySet()) {
                Map<String, List<Key>> ch = new HashMap<>();
                for (var ce : te.getValue().getAsJsonObject().entrySet()) {
                    List<Key> keys = new ArrayList<>();
                    for (JsonElement ke : ce.getValue().getAsJsonArray()) {
                        JsonObject ko = ke.getAsJsonObject();
                        keys.add(new Key(ko.get("t").getAsFloat(), arr(ko.getAsJsonArray("v"))));
                    }
                    ch.put(ce.getKey(), keys);
                }
                a.tracks.put(te.getKey(), ch);
            }
            m.anims.put(ae.getKey(), a);
        }
        return m;
    }

    /** Valor del canal en el instante t (interpolacion lineal; fuera de rango se mantiene el primero / ultimo). */
    public static float[] sample(Anim a, String node, String channel, float t, float def) {
        float[] d = {def, def, def};
        if (a == null) return d;
        var ch = a.tracks.get(node);
        List<Key> ks = ch == null ? null : ch.get(channel);
        if (ks == null || ks.isEmpty()) return d;
        if (t <= ks.get(0).t) return ks.get(0).v;
        Key last = ks.get(ks.size() - 1);
        if (t >= last.t) return last.v;
        for (int i = 1; i < ks.size(); i++) {
            Key b = ks.get(i);
            if (t <= b.t) {
                Key p = ks.get(i - 1);
                float f = b.t == p.t ? 1f : (t - p.t) / (b.t - p.t);
                return new float[]{p.v[0] + (b.v[0] - p.v[0]) * f, p.v[1] + (b.v[1] - p.v[1]) * f, p.v[2] + (b.v[2] - p.v[2]) * f};
            }
        }
        return last.v;
    }
}
