package com.zxkstudio.ruleta.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.zxkstudio.ruleta.RuletaColor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;

import java.util.Random;

/**
 * Momento Revil. Misma esencia del video de referencia: el sprite entra a tirones con glitch de franjas y
 * borrones tipo VHS, reaparece en rafagas periodicas, lo rodean rayos pixelados rojos y blancos y se
 * deshace en glitch al final. El cráneo es el zombie con el cerebro al aire; boca y lengua animadas
 * (spritesheet 4x4 de 96x144). Paleta: verde oscuro + rojo.
 */
public class RevilMomentScreen extends Screen {
    private static final ResourceLocation SKULL = new ResourceLocation("zxkstudio", "textures/gui/revil/revil_skull.png");
    private static final int FW = 96, FH = 144, SHEET_COLS = 4, FRAMES = 16, SHEET_W = FW * SHEET_COLS, SHEET_H = FH * 4;
    private static final int STRIP = 6, STRIPS = FH / STRIP;
    private static final int TOTAL = 170, ENTER = 20, EXIT = 26, PERIOD = 46;
    private static final int RED = 0xFFE02828, WHITE = 0xFFFFFFFF, GREEN = 0xFF1E8C32;

    private final RuletaColor color;
    private final int flashRgb;     // color del destello de entrada (el de la pantalla anterior)
    private int age;

    public RevilMomentScreen(RuletaColor color) {
        this(color, 0xFFFFFF);
    }

    public RevilMomentScreen(RuletaColor color, int flashRgb) {
        super(Component.translatable("ruleta.zxkstudio.revil"));
        this.color = color;
        this.flashRgb = flashRgb & 0xFFFFFF;
    }

    @Override
    protected void init() {
        if (age == 0) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ZOMBIE_VILLAGER_CONVERTED, 0.7f));
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WITHER_SPAWN, 1.7f));
        }
    }

    @Override
    public void tick() {
        age++;
        if (age == 44 || age == 90 || age == 136) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ZOMBIE_AMBIENT, 0.55f));
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GLASS_BREAK, 0.6f));
        }
        if (age >= TOTAL) onClose();
    }

    /** Intensidad del glitch 0..1: entrada, rafagas periodicas y desintegracion final. */
    private float glitch(float t) {
        if (t < ENTER) return 1f - t / ENTER * 0.85f;
        float exit = t - (TOTAL - EXIT);
        if (exit > 0) return Math.min(1f, 0.35f + exit / EXIT);
        float ph = (t - ENTER - 18) % PERIOD;
        if (ph >= 0 && ph < 6 && t > ENTER + 18) return 0.95f - ph * 0.12f;
        return 0.04f;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float t = age + pt;
        float gl = glitch(t);
        float beat = Math.max(0f, (float) Math.sin(t * 0.5f));
        g.fill(0, 0, width, height, 0xFF0C0B12);

        float s = Math.max(1f, Math.min(5f, (float) Math.floor(height * 0.60f / FH)));   // escala entera: pixel art nitido
        float cx = width / 2f, cy = height / 2f - 4;

        // aura verde oscuro + pulso rojo detras del craneo
        CubeRenderer.glow(g, cx, cy, height * 0.62f, 0.04f, 0.42f, 0.10f, 0.50f + 0.18f * beat);
        CubeRenderer.glow(g, cx, cy + 10, height * 0.36f, 0.75f, 0.04f, 0.06f, 0.10f + 0.22f * gl);

        // visibilidad: parpadea al entrar y al salir (como el video)
        Random vr = new Random(age * 2654435761L);
        boolean visible = true;
        float alpha = 1f;
        if (t < 4) visible = false;
        else if (t < ENTER) visible = vr.nextFloat() > 0.35f * (1f - t / ENTER);
        float exit = t - (TOTAL - EXIT);
        if (exit > 0) {
            alpha = 1f - (exit / EXIT) * (exit / EXIT);
            visible = vr.nextFloat() < alpha + 0.15f;
        }
        int frame = ((int) (t * 0.5f)) % FRAMES;

        PoseStack ps = g.pose();
        if (visible) {
            float jx = (vr.nextFloat() - 0.5f) * 2f * gl * 8f, jy = (vr.nextFloat() - 0.5f) * gl * 4f;
            // borron: copias estiradas hacia abajo y a los lados
            if (gl > 0.3f) {
                for (int i = 1; i <= 3; i++) {
                    float k = gl * i / 3f;
                    skull(g, ps, cx + jx * 0.3f, cy + jy + k * 7f * s, s * (1f + k * 0.18f), s * (1f + k * 0.45f),
                            frame, 0.75f, 1f, 0.75f, 0.22f * alpha, 0f, vr);
                }
            }
            // aberracion cromatica (rojo / verde)
            if (gl > 0.12f) {
                skull(g, ps, cx + jx - gl * 6f * s * 0.3f, cy + jy, s, s, frame, 1f, 0.15f, 0.15f, 0.55f * alpha, gl, vr);
                skull(g, ps, cx + jx + gl * 6f * s * 0.3f, cy + jy, s, s, frame, 0.15f, 0.9f, 0.3f, 0.55f * alpha, gl, vr);
            }
            skull(g, ps, cx + jx + (gl < 0.1f ? (beat * 0.6f - 0.3f) : 0f), cy + jy, s, s, frame, 1f, 1f, 1f, alpha, gl, vr);
        }

        // rayos pixelados alrededor (rojos y blancos), mas en las rafagas
        Random ar = new Random((age / 2) * 7919L + 13);
        int arcs = gl > 0.1f ? 3 + (int) (gl * 9f) : ((age % 40) < 4 ? 2 : 0);
        for (int i = 0; i < arcs; i++) arc(g, ar, cx, cy, s, ar.nextFloat() < 0.3f + gl * 0.45f);
        g.flush();

        // titulo con el mismo glitch RGB
        float ts = 3f;
        Component title = Component.translatable("ruleta.zxkstudio.revil");
        float ty = cy + FH * s / 2f + 6;
        int tw = font.width(title);
        float off = 1f + gl * 5f;
        for (int pass = 0; pass < 3; pass++) {
            ps.pushPose();
            ps.translate(cx + (pass == 0 ? -off : pass == 1 ? off : 0), ty, 0);
            ps.scale(ts, ts, 1f);
            g.drawString(font, title, -tw / 2, 0, pass == 0 ? 0xAAE02828 : pass == 1 ? 0xAA1E8C32 : 0xFFF2F2F2, false);
            ps.popPose();
        }
        g.drawCenteredString(font, color.displayName(), (int) cx, (int) (ty + 10 * ts), color.argb());

        // destello blanco inicial (el video de la ruleta cerraba en blanco)
        if (t < 7) g.fill(0, 0, width, height, ((int) ((1f - t / 7f) * 255) << 24) | flashRgb);
        if (exit > EXIT - 6) g.fill(0, 0, width, height, ((int) ((exit - (EXIT - 6)) / 6f * 255) << 24));
    }

    /** Dibuja el sprite en franjas horizontales desplazadas (glitch). gl=0 -> sprite limpio. */
    private void skull(GuiGraphics g, PoseStack ps, float x, float y, float sx, float sy, int frame,
                       float r, float gg, float b, float a, float gl, Random rnd) {
        if (a <= 0.01f) return;
        g.flush();
        int u0 = (frame % SHEET_COLS) * FW, v0 = (frame / SHEET_COLS) * FH;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(r, gg, b, a);
        Random sr = new Random(rnd.nextLong());
        for (int i = 0; i < STRIPS; i++) {
            float dx = 0f;
            if (gl > 0.05f && sr.nextFloat() < gl * 0.75f) dx = (sr.nextFloat() - 0.5f) * 2f * gl * 16f;
            if (gl > 0.5f && sr.nextFloat() < (gl - 0.4f) * 0.35f) continue;       // franjas que se pierden
            ps.pushPose();
            ps.translate(x, y, 0);
            ps.scale(sx, sy, 1f);
            ps.translate(dx, 0, 0);
            g.blit(SKULL, -FW / 2, -FH / 2 + i * STRIP, u0, v0 + i * STRIP, FW, STRIP, SHEET_W, SHEET_H);
            ps.popPose();
        }
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    /** Rayo pixelado: camino aleatorio de cuadraditos como los del video de referencia. */
    private void arc(GuiGraphics g, Random r, float cx, float cy, float s, boolean white) {
        int px = Math.max(2, Math.round(s * 0.75f));
        float ang = r.nextFloat() * 6.2832f, rad = (0.42f + r.nextFloat() * 0.5f) * FH * s * 0.62f;
        float x = cx + (float) Math.cos(ang) * rad * 0.8f, y = cy + (float) Math.sin(ang) * rad;
        float dir = r.nextFloat() * 6.2832f;
        int steps = 10 + r.nextInt(20);
        int col = white ? WHITE : (r.nextFloat() < 0.22f ? GREEN : RED);
        for (int i = 0; i < steps; i++) {
            dir += (r.nextFloat() - 0.5f) * 1.3f;
            x += (float) Math.cos(dir) * px;
            y += (float) Math.sin(dir) * px;
            if (r.nextFloat() < 0.14f) continue;                          // trazo discontinuo
            int ix = Math.round(x / px) * px, iy = Math.round(y / px) * px;
            g.fill(ix, iy, ix + px, iy + px, col);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (age > 30) { onClose(); return true; }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
