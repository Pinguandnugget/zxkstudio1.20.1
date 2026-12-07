package com.zxkstudio.ruleta.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import java.util.Random;

/**
 * Momento Revil (parte final del video "ruleta invoca zombi"): la cabeza de zombie verde (voxel, cerebro al aire,
 * ojos rojos, lengua) entra a tirones con glitch de franjas, aberracion cromatica y rayos pixelados verdes / rosas /
 * blancos; se apaga un momento dejando solo los ojos; se lanza hacia la camara con glitch y termina en un
 * acercamiento brutal. La cabeza sale del propio video (spritesheet de 24 frames con tools/gen_revil_head.py).
 * Se dibuja como overlay: no hay pantalla ni cursor, el jugador sigue jugando.
 */
public final class RevilRenderer {
    private static final ResourceLocation HEAD = new ResourceLocation("zxkstudio", "textures/gui/revil/revil_head.png");
    private static final int FW = 320, FH = 440, COLS = 6, FRAMES = 24, SHEET_W = 1920, SHEET_H = 1760;
    private static final int STRIP = 10, STRIPS = FH / STRIP;
    private static final float K = FW / 160f;          // el sprite tiene el doble de resolucion que el diseño original (160x220)
    /** Duracion en ticks (14,58 s = lo que dura el audio ruleta_revil.ogg). */
    public static final int TICKS = 292;
    private static final int GREEN = 0xFF6BE040, WHITE = 0xFFFFFFFF, PINK = 0xFFFF6A86;

    /** Linea de tiempo tomada del video: {segundos, glitch 0..1, escala, opacidad}. */
    private static final float[][] KF = {
            {0.00f, 1.00f, 1.00f, 0.00f},
            {0.35f, 1.00f, 1.00f, 0.85f},
            {1.10f, 0.55f, 1.00f, 1.00f},
            {1.60f, 0.10f, 1.00f, 1.00f},
            {2.20f, 0.04f, 1.00f, 0.14f},      // se apaga: solo se ven los ojos
            {2.60f, 0.04f, 1.00f, 0.14f},
            {3.00f, 0.04f, 1.00f, 1.00f},
            {4.30f, 0.05f, 1.00f, 1.00f},
            {4.65f, 0.95f, 1.10f, 1.00f},      // glitch + primer acercamiento
            {5.10f, 0.85f, 1.22f, 1.00f},
            {5.60f, 0.12f, 1.55f, 1.00f},      // se lanza hacia la camara
            {6.10f, 0.05f, 1.00f, 1.00f},
            {7.30f, 0.05f, 1.00f, 1.00f},
            {7.65f, 0.95f, 1.00f, 1.00f},
            {8.20f, 0.10f, 1.00f, 1.00f},
            {11.00f, 0.05f, 1.00f, 1.00f},
            {11.15f, 0.85f, 1.00f, 1.00f},
            {11.60f, 0.08f, 1.00f, 1.00f},
            {12.50f, 0.08f, 1.00f, 1.00f},
            {12.65f, 0.90f, 1.45f, 1.00f},     // segundo lanzamiento
            {13.10f, 0.25f, 1.20f, 1.00f},
            {13.60f, 0.70f, 1.00f, 1.00f},
            {14.10f, 1.00f, 2.30f, 1.00f},     // acercamiento final
            {14.60f, 1.00f, 2.60f, 1.00f}};

    private RevilRenderer() {}

    private static float[] key(float sec) {
        if (sec <= KF[0][0]) return new float[]{KF[0][1], KF[0][2], KF[0][3]};
        for (int i = 1; i < KF.length; i++) {
            if (sec <= KF[i][0]) {
                float p = (sec - KF[i - 1][0]) / (KF[i][0] - KF[i - 1][0]);
                p = p * p * (3f - 2f * p);
                return new float[]{KF[i - 1][1] + (KF[i][1] - KF[i - 1][1]) * p,
                        KF[i - 1][2] + (KF[i][2] - KF[i - 1][2]) * p,
                        KF[i - 1][3] + (KF[i][3] - KF[i - 1][3]) * p};
            }
        }
        float[] l = KF[KF.length - 1];
        return new float[]{l[1], l[2], l[3]};
    }

    /** Frame del bucle ida y vuelta (24 frames unicos -> sin saltos). */
    private static int frameAt(float sec) {
        int n = (int) (sec * 10f);
        int period = FRAMES * 2 - 2;
        int m = Math.floorMod(n, period);
        return m < FRAMES ? m : period - m;
    }

    /** @param t ticks (con fraccion) desde que empezo el Momento Revil. */
    public static void render(GuiGraphics g, int width, int height, float t) {
        float sec = t / 20f;
        float[] k = key(sec);
        float gl = k[0], sc = k[1], al = k[2];
        int age = (int) t;

        g.fill(0, 0, width, height, 0x78050408);                       // velo oscuro suave (se ve el juego debajo)

        float s = height * 0.58f / FH * sc;
        float cx = width / 2f, cy = height / 2f;
        float beat = Math.max(0f, (float) Math.sin(t * 0.5f));

        // aura roja detras de la cabeza (como el video) + un toque verde
        CubeRenderer.glow(g, cx, cy, height * 0.75f, 0.62f, 0.04f, 0.06f, 0.14f + 0.10f * gl + 0.04f * beat);
        CubeRenderer.glow(g, cx, cy, height * 0.45f, 0.05f, 0.40f, 0.10f, 0.14f * al);

        Random vr = new Random(age * 2654435761L);
        boolean visible = gl < 0.6f || vr.nextFloat() > 0.12f;          // parpadeo en las rafagas
        int frame = frameAt(sec);
        PoseStack ps = g.pose();

        if (visible && al > 0.01f) {
            float jx = (vr.nextFloat() - 0.5f) * 2f * gl * 10f * K * s, jy = (vr.nextFloat() - 0.5f) * gl * 5f * K * s;
            if (gl > 0.3f) {                                             // borron: copias estiradas
                for (int i = 1; i <= 3; i++) {
                    float q = gl * i / 3f;
                    head(g, ps, cx + jx * 0.3f, cy + jy + q * 8f * K * s, s * (1f + q * 0.16f), s * (1f + q * 0.42f), frame,
                            0.75f, 1f, 0.75f, 0.20f * al, 0f, vr);
                }
            }
            if (gl > 0.12f) {                                            // aberracion cromatica
                head(g, ps, cx + jx - gl * 7f * K * s * 0.3f, cy + jy, s, s, frame, 1f, 0.15f, 0.15f, 0.55f * al, gl, vr);
                head(g, ps, cx + jx + gl * 7f * K * s * 0.3f, cy + jy, s, s, frame, 0.15f, 0.9f, 0.3f, 0.55f * al, gl, vr);
            }
            head(g, ps, cx + jx, cy + jy, s, s, frame, 1f, 1f, 1f, al, gl, vr);
        }
        // mientras esta apagada solo brillan los ojos
        if (al < 0.6f) {
            float ea = (1f - al) * (0.75f + 0.25f * beat);
            CubeRenderer.glow(g, cx - 22f * K * s, cy - 13f * K * s, 11f * K * s, 1f, 0.12f, 0.1f, ea);
            CubeRenderer.glow(g, cx + 36f * K * s, cy - 15f * K * s, 11f * K * s, 1f, 0.12f, 0.1f, ea);
        }

        // rayos pixelados alrededor
        Random ar = new Random((age / 2) * 7919L + 13);
        int arcs = gl > 0.1f ? 3 + (int) (gl * 10f) : ((age % 46) < 3 ? 2 : 0);
        for (int i = 0; i < arcs; i++) arc(g, ar, cx, cy, s);
        g.flush();

        // el flash lima del cubo zombie se desvanece sobre el craneo
        if (t < 10f) {
            float p = 1f - t / 10f;
            g.fill(0, 0, width, height, ((int) (p * p * 0.8f * 255) << 24) | 0x5CC030);
        }
    }

    /** Dibuja la cabeza en franjas horizontales desplazadas (glitch). gl = 0 -> sprite limpio. */
    private static void head(GuiGraphics g, PoseStack ps, float x, float y, float sx, float sy, int frame,
                             float r, float gg, float b, float a, float gl, Random rnd) {
        if (a <= 0.01f) return;
        g.flush();
        int u0 = (frame % COLS) * FW, v0 = (frame / COLS) * FH;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(r, gg, b, Math.min(1f, a));
        Random sr = new Random(rnd.nextLong());
        for (int i = 0; i < STRIPS; i++) {
            float dx = 0f;
            if (gl > 0.05f && sr.nextFloat() < gl * 0.75f) dx = (sr.nextFloat() - 0.5f) * 2f * gl * 22f * K;
            if (gl > 0.5f && sr.nextFloat() < (gl - 0.4f) * 0.30f) continue;       // franjas que se pierden
            ps.pushPose();
            ps.translate(x, y, 0);
            ps.scale(sx, sy, 1f);
            ps.translate(dx, 0, 0);
            g.blit(HEAD, -FW / 2, -FH / 2 + i * STRIP, u0, v0 + i * STRIP, FW, STRIP, SHEET_W, SHEET_H);
            ps.popPose();
        }
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    /** Rayo pixelado: camino aleatorio de cuadraditos (verde, blanco o rosa). */
    private static void arc(GuiGraphics g, Random r, float cx, float cy, float s) {
        int px = Math.max(1, Math.round(s * K * 0.9f));
        float ang = r.nextFloat() * 6.2832f, rad = (0.35f + r.nextFloat() * 0.6f) * FH * s * 0.62f;
        float x = cx + (float) Math.cos(ang) * rad * 0.85f, y = cy + (float) Math.sin(ang) * rad;
        float dir = r.nextFloat() * 6.2832f;
        int steps = 10 + r.nextInt(22);
        float c = r.nextFloat();
        int col = c < 0.5f ? GREEN : (c < 0.82f ? WHITE : PINK);
        for (int i = 0; i < steps; i++) {
            dir += (r.nextFloat() - 0.5f) * 1.3f;
            x += (float) Math.cos(dir) * px;
            y += (float) Math.sin(dir) * px;
            if (r.nextFloat() < 0.14f) continue;                          // trazo discontinuo
            int ix = Math.round(x / px) * px, iy = Math.round(y / px) * px;
            g.fill(ix, iy, ix + px, iy + px, col);
        }
    }
}
