package com.zxkstudio.vidas.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zxkstudio.vidas.Vidas;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * HUD de vidas: placa oscura con 4 corazones pixel-art encima de la hotbar.
 * Todo se dibuja por codigo (sin texturas), asi la animacion es fluida.
 *
 * Perder una vida: el corazon crece, tiembla, se vuelve verde, se parte en dos y cae,
 * dejando la silueta vacia. Ganar una vida: el corazon se rellena con un "pop" brillante.
 * Con 1 sola vida: el corazon y la placa laten en rojo.
 */
public class LivesHud implements IGuiOverlay {
    // ---- layout (en pixeles de GUI) ----
    private static final int S = 2;               // cada "pixel" del corazon = 2 px de GUI
    private static final int GAP = 6;             // espacio entre corazones
    private static final int PAD_X = 9;
    private static final int PAD_Y = 7;
    private static final int BOTTOM_OFFSET = 72;  // distancia desde abajo de la pantalla a la base de la placa

    // ---- duraciones de la animacion (ms) ----
    private static final float GROW_MS = 250f;
    private static final float SHAKE_END_MS = 800f;   // aqui se parte
    private static final float FALL_MS = 800f;
    private static final float BREAK_TOTAL_MS = SHAKE_END_MS + FALL_MS;
    private static final float GAIN_MS = 700f;

    // ---- silueta del corazon (11 x 10) ----
    private static final String[] HEART = {
            ".XXX...XXX.",
            "XXXXX.XXXXX",
            "XXXXXXXXXXX",
            "XXXXXXXXXXX",
            "XXXXXXXXXXX",
            ".XXXXXXXXX.",
            "..XXXXXXX..",
            "...XXXXX...",
            "....XXX....",
            ".....X....."
    };
    private static final int W = 11;
    private static final int H = 10;
    private static final boolean[][] MASK = new boolean[H][W];
    private static final boolean[][] EDGE = new boolean[H][W];
    /** Columna de la grieta en zigzag por fila: x <= CRACK es mitad izquierda, x > CRACK mitad derecha. */
    private static final int[] CRACK = {5, 5, 4, 6, 5, 4, 5, 5, 5, 5};

    static {
        for (int r = 0; r < H; r++) {
            for (int x = 0; x < W; x++) {
                MASK[r][x] = HEART[r].charAt(x) == 'X';
            }
        }
        for (int r = 0; r < H; r++) {
            for (int x = 0; x < W; x++) {
                if (!MASK[r][x]) continue;
                EDGE[r][x] = !isSolid(r - 1, x) || !isSolid(r + 1, x) || !isSolid(r, x - 1) || !isSolid(r, x + 1);
            }
        }
    }

    private static boolean isSolid(int r, int x) {
        return r >= 0 && r < H && x >= 0 && x < W && MASK[r][x];
    }

    // ---- paleta ----
    private static final int RED_TOP = 0xFFFF5566, RED_MID = 0xFFE3243B, RED_BOT = 0xFF9E1028;
    private static final int RED_OUT = 0xFF3D0510, RED_HL = 0xFFFFC9CF;
    private static final int GRN_TOP = 0xFF8DFF98, GRN_MID = 0xFF33D45F, GRN_BOT = 0xFF0F7F30;
    private static final int GRN_OUT = 0xFF06310F, GRN_HL = 0xFFDDFFE0;
    private static final int CRACK_COL = 0xFF021A08;
    private static final int EMPTY_OUT = 0xFF6A4A56, EMPTY_IN = 0x66141018;

    @Override
    public void render(ForgeGui gui, GuiGraphics g, float partialTick, int screenWidth, int screenHeight) {
        int lives = ClientLives.lives;
        if (lives < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        long now = Util.getMillis();
        int n = Vidas.MAX_LIVES;
        int heartW = W * S;
        int heartH = H * S;
        int plateW = n * heartW + (n - 1) * GAP + PAD_X * 2;
        int plateH = heartH + PAD_Y * 2;
        int x0 = screenWidth / 2 - plateW / 2;
        int y0 = screenHeight - BOTTOM_OFFSET - plateH;

        drawPlate(g, x0, y0, plateW, plateH, lives, now);

        float cy = y0 + plateH / 2f;
        for (int i = 0; i < n; i++) {
            float cx = x0 + PAD_X + i * (heartW + GAP) + heartW / 2f;
            renderSlot(g, i, cx, cy, now, lives);
        }
    }

    // ------------------------------------------------------------------ placa

    private static void drawPlate(GuiGraphics g, int x, int y, int w, int h, int lives, long now) {
        float danger = lives == 1 ? 0.5f + 0.5f * (float) Math.sin(now / 180.0) : 0f;
        int border = lives <= 0 ? 0xFF55555F : lerp(0xFF8E1B2E, 0xFFFF3B4E, danger);

        roundRect(g, x - 2, y - 2, w + 4, h + 4, withAlpha(border, 0.16f + 0.26f * danger)); // resplandor
        roundRect(g, x, y, w, h, border);
        roundRect(g, x + 1, y + 1, w - 2, h - 2, 0xE60A0A12);
        g.fill(x + 3, y + 2, x + w - 3, y + h / 2, 0x10FFFFFF);          // brillo superior
        g.fill(x + 3, y + h - 4, x + w - 3, y + h - 2, 0x22000000);      // sombra inferior
        // tachuelas decorativas en las esquinas
        g.fill(x + 3, y + 3, x + 5, y + 5, withAlpha(border, 0.9f));
        g.fill(x + w - 5, y + 3, x + w - 3, y + 5, withAlpha(border, 0.9f));
        g.fill(x + 3, y + h - 5, x + 5, y + h - 3, withAlpha(border, 0.9f));
        g.fill(x + w - 5, y + h - 5, x + w - 3, y + h - 3, withAlpha(border, 0.9f));
    }

    /** Rectangulo con esquinas cortadas (2 px). */
    private static void roundRect(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
    }

    // ------------------------------------------------------------------ cada corazon

    private void renderSlot(GuiGraphics g, int i, float cx, float cy, long now, int lives) {
        PoseStack ps = g.pose();
        int type = ClientLives.type[i];
        float t = now - ClientLives.start[i];

        // animaciones terminadas -> estado normal
        if (type == ClientLives.BREAK && t >= BREAK_TOTAL_MS) {
            ClientLives.type[i] = ClientLives.NONE;
            type = ClientLives.NONE;
        }
        if (type == ClientLives.GAIN && t >= GAIN_MS) {
            ClientLives.type[i] = ClientLives.NONE;
            type = ClientLives.NONE;
        }

        // silueta vacia siempre de fondo (salvo corazon lleno en reposo)
        boolean restingFull = type == ClientLives.NONE && i < lives;
        boolean waitingToBreak = type == ClientLives.BREAK && t < 0;
        if (!restingFull && !waitingToBreak) {
            begin(ps, cx, cy, 1f, 0f);
            drawEmpty(g);
            ps.popPose();
        }

        if (type == ClientLives.BREAK && t >= 0) {
            renderBreak(g, i, cx, cy, t);
            return;
        }

        if (type == ClientLives.GAIN) {
            if (t < 0) return; // todavia vacio
            float p = t / GAIN_MS;
            float pop = 1f + 0.45f * (float) Math.sin(Math.PI * Math.min(1f, p * 1.4f));
            if (ClientLives.sound[i] == 0) {
                ClientLives.sound[i] = 1;
                play(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.5f, 0.8f);
            }
            begin(ps, cx, cy, pop, 0f);
            drawShadow(g);
            drawHeart(g, 0, 0f, 1f, 0f);
            drawFlash(g, 0.75f * (1f - p));
            ps.popPose();
            return;
        }

        // reposo
        if (i < lives || waitingToBreak) {
            float k = 1f;
            if (lives == 1 && i == 0) {
                k = 1f + 0.07f * (float) Math.sin(now / 170.0); // ultima vida: late
            }
            begin(ps, cx, cy, k, 0f);
            drawShadow(g);
            drawHeart(g, 0, 0f, 1f, 0f);
            ps.popPose();
        }
    }

    private void renderBreak(GuiGraphics g, int i, float cx, float cy, float t) {
        PoseStack ps = g.pose();

        // sonidos (latidos, y el cristal al partirse)
        if (ClientLives.sound[i] == 0) {
            ClientLives.sound[i] = 1;
            play(SoundEvents.WARDEN_HEARTBEAT, 0.8f, 1f);
        }
        if (ClientLives.sound[i] == 1 && t >= 380f) {
            ClientLives.sound[i] = 2;
            play(SoundEvents.WARDEN_HEARTBEAT, 0.7f, 1f);
        }
        if (ClientLives.sound[i] == 2 && t >= SHAKE_END_MS) {
            ClientLives.sound[i] = 3;
            play(SoundEvents.GLASS_BREAK, 0.7f, 1f);
        }

        if (t < SHAKE_END_MS) {
            // 1) crece  2) tiembla  3) se vuelve verde y aparece la grieta
            float grow = t < GROW_MS ? easeOut(t / GROW_MS) : 1f;
            float k = 1f + 0.35f * grow;
            float dx = 0f, dy = 0f, rot = 0f;
            if (t >= GROW_MS) {
                float p = (t - GROW_MS) / (SHAKE_END_MS - GROW_MS);
                float amp = 0.6f + 2.2f * p;
                dx = (float) Math.sin(t * 0.09) * amp;
                dy = (float) Math.cos(t * 0.13) * amp * 0.5f;
                rot = (float) Math.sin(t * 0.11) * amp * 1.6f;
            }
            float green = smooth(clamp01((t - 200f) / 500f));
            float crack = clamp01((t - 560f) / 240f);

            begin(ps, cx + dx, cy + dy, k, rot);
            drawShadow(g);
            drawHeart(g, 0, green, 1f, crack);
            ps.popPose();
        } else {
            // 4) se parte en dos mitades que se separan, giran, caen y se desvanecen
            float u = clamp01((t - SHAKE_END_MS) / FALL_MS);
            float e = easeOut(u);
            float fall = 22f * u * u;
            float alpha = 1f - u * u;
            float k = 1.35f - 0.15f * u;

            begin(ps, cx - 7f * e, cy + fall, k, -38f * u);
            drawHeart(g, 1, 1f, alpha, 1f);
            ps.popPose();

            begin(ps, cx + 7f * e, cy + fall * 1.15f, k, 42f * u);
            drawHeart(g, 2, 1f, alpha, 1f);
            ps.popPose();

            // esquirlas verdes que salen disparadas de la grieta
            for (int n = 0; n < 8; n++) {
                double ang = n * 0.785398 + i * 0.7;
                float dist = (10f + (n % 3) * 5f) * e;
                int px = Math.round(cx + (float) Math.cos(ang) * dist);
                int py = Math.round(cy + (float) Math.sin(ang) * dist + 10f * u * u);
                g.fill(px, py, px + 2, py + 2, withAlpha(n % 2 == 0 ? GRN_MID : GRN_TOP, alpha));
            }
        }
    }

    /** Deja el PoseStack centrado en (cx, cy) con escala/rotacion y el origen en la esquina del corazon. */
    private static void begin(PoseStack ps, float cx, float cy, float scale, float rotDeg) {
        ps.pushPose();
        ps.translate(cx, cy, 0f);
        if (rotDeg != 0f) ps.mulPose(Axis.ZP.rotationDegrees(rotDeg));
        ps.scale(S * scale, S * scale, 1f);
        ps.translate(-W / 2f, -H / 2f, 0f);
    }

    // ------------------------------------------------------------------ dibujo de pixeles (coordenadas locales 0..11 x 0..10)

    /**
     * side: 0 entero, 1 mitad izquierda, 2 mitad derecha.
     * green: 0 rojo .. 1 verde. crack: intensidad de la grieta oscura.
     */
    private static void drawHeart(GuiGraphics g, int side, float green, float alpha, float crack) {
        for (int r = 0; r < H; r++) {
            for (int x = 0; x < W; x++) {
                if (!MASK[r][x]) continue;
                if (side == 1 && x > CRACK[r]) continue;
                if (side == 2 && x <= CRACK[r]) continue;

                int col;
                if (EDGE[r][x]) {
                    col = lerp(RED_OUT, GRN_OUT, green);
                } else if ((r == 1 && (x == 1 || x == 2)) || (r == 2 && x == 1)) {
                    col = lerp(RED_HL, GRN_HL, green);
                } else {
                    col = fillColor(r, green);
                }
                if (crack > 0f && x == CRACK[r]) col = lerp(col, CRACK_COL, crack);
                g.fill(x, r, x + 1, r + 1, withAlpha(col, alpha));
            }
        }
    }

    private static void drawEmpty(GuiGraphics g) {
        for (int r = 0; r < H; r++) {
            for (int x = 0; x < W; x++) {
                if (!MASK[r][x]) continue;
                g.fill(x, r, x + 1, r + 1, EDGE[r][x] ? EMPTY_OUT : EMPTY_IN);
            }
        }
    }

    private static void drawShadow(GuiGraphics g) {
        for (int r = 0; r < H; r++) {
            for (int x = 0; x < W; x++) {
                if (MASK[r][x]) g.fill(x + 1, r + 1, x + 2, r + 2, 0x55000000);
            }
        }
    }

    private static void drawFlash(GuiGraphics g, float alpha) {
        int col = withAlpha(0xFFFFFFFF, alpha);
        for (int r = 0; r < H; r++) {
            for (int x = 0; x < W; x++) {
                if (MASK[r][x]) g.fill(x, r, x + 1, r + 1, col);
            }
        }
    }

    private static int fillColor(int row, float green) {
        float t = row / (float) (H - 1);
        int red = t < 0.5f ? lerp(RED_TOP, RED_MID, t * 2f) : lerp(RED_MID, RED_BOT, (t - 0.5f) * 2f);
        if (green <= 0f) return red;
        int grn = t < 0.5f ? lerp(GRN_TOP, GRN_MID, t * 2f) : lerp(GRN_MID, GRN_BOT, (t - 0.5f) * 2f);
        return lerp(red, grn, green);
    }

    // ------------------------------------------------------------------ utilidades

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : Math.min(v, 1f);
    }

    private static float easeOut(float p) {
        float q = 1f - clamp01(p);
        return 1f - q * q * q;
    }

    private static float smooth(float p) {
        return p * p * (3f - 2f * p);
    }

    private static int lerp(int a, int b, float t) {
        t = clamp01(t);
        int aa = a >>> 24, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = b >>> 24, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int ra = Math.round(aa + (ba - aa) * t);
        int rr = Math.round(ar + (br - ar) * t);
        int rg = Math.round(ag + (bg - ag) * t);
        int rb = Math.round(ab + (bb - ab) * t);
        return (ra << 24) | (rr << 16) | (rg << 8) | rb;
    }

    private static int withAlpha(int color, float alpha) {
        int a = Math.round(((color >>> 24) & 0xFF) * clamp01(alpha));
        return (a << 24) | (color & 0xFFFFFF);
    }
}
