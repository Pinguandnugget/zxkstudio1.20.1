package com.zxkstudio.pozo.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zxkstudio.pozo.Pozo;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * HUD de deseos: 3 dientes blancos pixel-art arriba a la izquierda, dibujados por codigo.
 * Gastar un deseo: el diente tiembla, se pone dorado, sale volando hacia arriba y se desvanece con chispas.
 * Recuperarlo: reaparece con un "pop" brillante.
 */
public class TeethHud implements IGuiOverlay {
    private static final int S = 2;          // pixeles de GUI por pixel del diente
    private static final int GAP = 5;
    private static final int X0 = 8, Y0 = 8;

    private static final float SHAKE_MS = 650f, FLY_MS = 750f, GAIN_MS = 700f;

    private static final String[] TOOTH = {
            ".XX...XX.",
            "XXXX.XXXX",
            "XXXXXXXXX",
            "XXXXXXXXX",
            "XXXXXXXXX",
            ".XXXXXXX.",
            ".XXX.XXX.",
            ".XXX.XXX.",
            ".XX...XX.",
            ".XX...XX.",
    };
    public static final int W = 9, H = 10;
    private static final boolean[][] MASK = new boolean[H][W];
    private static final boolean[][] EDGE = new boolean[H][W];

    static {
        for (int r = 0; r < H; r++) for (int x = 0; x < W; x++) MASK[r][x] = TOOTH[r].charAt(x) == 'X';
        for (int r = 0; r < H; r++) {
            for (int x = 0; x < W; x++) {
                if (!MASK[r][x]) continue;
                EDGE[r][x] = !solid(r - 1, x) || !solid(r + 1, x) || !solid(r, x - 1) || !solid(r, x + 1);
            }
        }
    }

    private static boolean solid(int r, int x) {
        return r >= 0 && r < H && x >= 0 && x < W && MASK[r][x];
    }

    private static final int TOP = 0xFFFFFFFF, MID = 0xFFF1EEE4, BOT = 0xFFCFC9B8, OUT = 0xFF4A4636, HL = 0xFFFFFFFF;
    private static final int G_TOP = 0xFFFFF29A, G_MID = 0xFFFFC93A, G_BOT = 0xFFC9861B, G_OUT = 0xFF5A3A05;
    private static final int EMPTY_OUT = 0x99D8D4C4, EMPTY_IN = 0x33000000;

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        int teeth = ClientTeeth.teeth;
        Minecraft mc = Minecraft.getInstance();
        if (teeth < 0 || mc.player == null || mc.options.hideGui) return;
        long now = Util.getMillis();
        for (int i = 0; i < Pozo.MAX_TEETH; i++) {
            float cx = X0 + i * (W * S + GAP) + W * S / 2f;
            float cy = Y0 + H * S / 2f;
            slot(g, i, cx, cy, now, teeth);
        }
    }

    private void slot(GuiGraphics g, int i, float cx, float cy, long now, int teeth) {
        PoseStack ps = g.pose();
        int type = ClientTeeth.type[i];
        float t = now - ClientTeeth.start[i];
        if (type == ClientTeeth.LOSE && t >= SHAKE_MS + FLY_MS) type = ClientTeeth.type[i] = ClientTeeth.NONE;
        if (type == ClientTeeth.GAIN && t >= GAIN_MS) type = ClientTeeth.type[i] = ClientTeeth.NONE;

        boolean full = type == ClientTeeth.NONE && i < teeth;
        boolean waiting = (type == ClientTeeth.LOSE || type == ClientTeeth.GAIN) && t < 0;
        // hueco vacio siempre al fondo (salvo diente lleno en reposo o a punto de irse)
        if (!full && !(type == ClientTeeth.LOSE && t < 0)) {
            begin(ps, cx, cy, 1f, 0f);
            drawEmpty(g);
            ps.popPose();
        }

        if (type == ClientTeeth.LOSE && t >= 0) {
            lose(g, i, cx, cy, t);
        } else if (type == ClientTeeth.GAIN && t >= 0) {
            float p = t / GAIN_MS;
            if (ClientTeeth.sound[i] == 0) {
                ClientTeeth.sound[i] = 1;
                play(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.6f, 0.8f);
            }
            float pop = 1f + 0.5f * (float) Math.sin(Math.PI * Math.min(1f, p * 1.4f));
            begin(ps, cx, cy, pop, 0f);
            drawTooth(g, 0f, 1f);
            drawFlash(g, 0.8f * (1f - p), 0xFFFFF6C0);
            ps.popPose();
        } else if (full || (type == ClientTeeth.LOSE && t < 0)) {
            begin(ps, cx, cy, 1f, 0f);
            drawShadow(g);
            drawTooth(g, 0f, 1f);
            ps.popPose();
        } else if (waiting) {
            // gain todavia no empieza: se ve el hueco
        }
    }

    private void lose(GuiGraphics g, int i, float cx, float cy, float t) {
        PoseStack ps = g.pose();
        if (ClientTeeth.sound[i] == 0) {
            ClientTeeth.sound[i] = 1;
            play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.3f, 1f);
        }
        if (t < SHAKE_MS) {
            float p = t / SHAKE_MS;
            float amp = 0.5f + 1.6f * p;
            float dx = (float) Math.sin(t * 0.10) * amp;
            float rot = (float) Math.sin(t * 0.12) * amp * 2f;
            begin(ps, cx + dx, cy, 1f + 0.3f * p, rot);
            drawShadow(g);
            drawTooth(g, smooth(p), 1f);
            ps.popPose();
        } else {
            if (ClientTeeth.sound[i] == 1) {
                ClientTeeth.sound[i] = 2;
                play(SoundEvents.ALLAY_ITEM_GIVEN, 1.4f, 0.8f);
            }
            float u = clamp01((t - SHAKE_MS) / FLY_MS);
            float e = 1f - (1f - u) * (1f - u);
            begin(ps, cx, cy - 26f * e, 1.3f + 0.3f * u, 25f * u);
            drawTooth(g, 1f, 1f - u * u);
            ps.popPose();
            for (int n = 0; n < 9; n++) {
                double ang = n * 0.698 + i;
                float dist = (5f + (n % 3) * 4f) * e;
                int px = Math.round(cx + (float) Math.cos(ang) * dist);
                int py = Math.round(cy - 18f * e + (float) Math.sin(ang) * dist);
                g.fill(px, py, px + 2, py + 2, withAlpha(n % 2 == 0 ? G_TOP : G_MID, 1f - u));
            }
        }
    }

    // ------------------------------------------------------------------ dibujo (coordenadas locales W x H)

    /** Deja el PoseStack centrado en (cx, cy), con el origen del diente en su esquina arriba-izquierda. */
    public static void begin(PoseStack ps, float cx, float cy, float scale, float rotDeg) {
        ps.pushPose();
        ps.translate(cx, cy, 0f);
        if (rotDeg != 0f) ps.mulPose(Axis.ZP.rotationDegrees(rotDeg));
        ps.scale(S * scale, S * scale, 1f);
        ps.translate(-W / 2f, -H / 2f, 0f);
    }

    /** gold: 0 blanco .. 1 dorado. Dibuja en coordenadas locales (usar tras {@link #begin}). */
    public static void drawTooth(GuiGraphics g, float gold, float alpha) {
        for (int r = 0; r < H; r++) {
            for (int x = 0; x < W; x++) {
                if (!MASK[r][x]) continue;
                int col;
                if (EDGE[r][x]) col = lerp(OUT, G_OUT, gold);
                else if ((r == 1 && x <= 2) || (r == 2 && x == 1)) col = lerp(HL, G_TOP, gold);
                else {
                    float t = r / (float) (H - 1);
                    int w = t < 0.5f ? lerp(TOP, MID, t * 2f) : lerp(MID, BOT, (t - 0.5f) * 2f);
                    int y = t < 0.5f ? lerp(G_TOP, G_MID, t * 2f) : lerp(G_MID, G_BOT, (t - 0.5f) * 2f);
                    col = lerp(w, y, gold);
                }
                g.fill(x, r, x + 1, r + 1, withAlpha(col, alpha));
            }
        }
    }

    public static void drawEmpty(GuiGraphics g) {
        for (int r = 0; r < H; r++) {
            for (int x = 0; x < W; x++) {
                if (MASK[r][x]) g.fill(x, r, x + 1, r + 1, EDGE[r][x] ? EMPTY_OUT : EMPTY_IN);
            }
        }
    }

    public static void drawShadow(GuiGraphics g) {
        for (int r = 0; r < H; r++) {
            for (int x = 0; x < W; x++) {
                if (MASK[r][x]) g.fill(x + 1, r + 1, x + 2, r + 2, 0x55000000);
            }
        }
    }

    private static void drawFlash(GuiGraphics g, float alpha, int color) {
        int col = withAlpha(color, alpha);
        for (int r = 0; r < H; r++) {
            for (int x = 0; x < W; x++) {
                if (MASK[r][x]) g.fill(x, r, x + 1, r + 1, col);
            }
        }
    }

    // ------------------------------------------------------------------ utilidades

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : Math.min(v, 1f);
    }

    private static float smooth(float p) {
        p = clamp01(p);
        return p * p * (3f - 2f * p);
    }

    public static int lerp(int a, int b, float t) {
        t = clamp01(t);
        int aa = a >>> 24, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = b >>> 24, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return (Math.round(aa + (ba - aa) * t) << 24) | (Math.round(ar + (br - ar) * t) << 16)
                | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
    }

    public static int withAlpha(int color, float alpha) {
        int a = Math.round(((color >>> 24) & 0xFF) * clamp01(alpha));
        return (a << 24) | (color & 0xFFFFFF);
    }
}
