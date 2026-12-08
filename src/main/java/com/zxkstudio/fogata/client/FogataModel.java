package com.zxkstudio.fogata.client;

import com.google.gson.Gson;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** Modelo de la fogata, leido del json que genera tools/convert_fogata.py. */
public final class FogataModel {
    private static final ResourceLocation JSON = new ResourceLocation("vidas", "fogata/fogata_campamento.json");
    public static final ResourceLocation TEXTURE = new ResourceLocation("vidas", "textures/block/fogata_campamento.png");
    private static FogataModel instance;

    public static final class Cube {
        float[] from, to, origin, rotation;
        Map<String, float[]> uv;
    }

    public static final class Node {
        String name;
        float[] origin, rotation;
        List<Cube> cubes;
        List<Node> children;
    }

    public static final class Key {
        float t;
        float[] v;
        boolean smooth;
    }

    public static final class Anim {
        float length;
        Map<String, Map<String, List<Key>>> tracks;
    }

    float texW, texH;
    List<Node> nodes = List.of();
    Map<String, Anim> anims = Map.of();

    static FogataModel get() {
        if (instance == null) {
            try (var in = Minecraft.getInstance().getResourceManager().getResource(JSON).orElseThrow().open()) {
                instance = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), FogataModel.class);
            } catch (Exception e) {
                com.mojang.logging.LogUtils.getLogger().error("No se pudo cargar la fogata", e);
                instance = new FogataModel();
            }
        }
        return instance;
    }

    static void reset() { instance = null; }

    /** Valor del canal en el instante t, lineal o Catmull-Rom segun los keyframes. */
    static float[] sample(Anim a, String node, String channel, float t, float def) {
        var ch = a == null ? null : a.tracks.get(node);
        List<Key> ks = ch == null ? null : ch.get(channel);
        if (ks == null || ks.isEmpty()) return new float[]{def, def, def};
        if (t <= ks.get(0).t) return ks.get(0).v;
        for (int i = 1; i < ks.size(); i++) {
            Key b = ks.get(i);
            if (t > b.t) continue;
            Key p = ks.get(i - 1);
            float f = b.t == p.t ? 1f : (t - p.t) / (b.t - p.t);
            float[] out = new float[3];
            Key p0 = ks.get(Math.max(0, i - 2)), p3 = ks.get(Math.min(ks.size() - 1, i + 1));
            for (int j = 0; j < 3; j++) {
                out[j] = p.smooth || b.smooth
                        ? net.minecraft.util.Mth.catmullrom(f, p0.v[j], p.v[j], b.v[j], p3.v[j])
                        : p.v[j] + (b.v[j] - p.v[j]) * f;
            }
            return out;
        }
        return ks.get(ks.size() - 1).v;
    }
}
