package com.zxkstudio.ruleta.client;

import com.zxkstudio.ruleta.RuletaColor;
import com.zxkstudio.ruleta.RuletaResultEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.common.MinecraftForge;

import java.util.Random;

/**
 * Tirada de un cubo a pantalla completa, en el centro. Dura lo mismo que el audio del video de la ruleta
 * (13,8 s) y sigue su linea de tiempo:
 *   0.0-0.6s aparece con destello blanco     0.6-8.6s gira (desenfoque) y frena hasta quedar de frente
 *   8.6-10.2s quieto (silencio del audio)    10.2s flash; 10.3-12.0s se rellena sector por sector
 *   12.0-13.1s brilla                        13.1-13.45s se encoge; 13.45-13.8s estallido blanco
 * Al terminar: si el cubo es el ROJO se abre el Momento Revil; con cualquier otro color se cierra.
 */
public class CubeRollScreen extends Screen {
    private static final SoundEvent ROLL_SOUND =
            SoundEvent.createVariableRangeEvent(new ResourceLocation("zxkstudio", "ruleta_cubo"));

    // linea de tiempo en ticks (20 por segundo)
    private static final int T_APPEAR = 12, T_FAST_END = 100, T_SPIN_END = 172, T_PAUSE_END = 206,
            T_FILL_END = 240, T_HOLD_END = 262, T_SHRINK_END = 269, T_END = 276;
    private static final float SPEED = 38f;
    private static final float YAW_AT_FAST_END = SPEED * T_FAST_END;                         // 3800
    private static final float DECEL = 790f;                                                // 3800 + 790 = 4590 = 51 * 90

    private final RuletaColor color;
    private int age;
    private SimpleSoundInstance sound;
    private boolean finished;

    public CubeRollScreen(RuletaColor color) {
        super(Component.translatable("ruleta.zxkstudio.title"));
        this.color = color;
    }

    @Override
    protected void init() {
        if (sound == null) {
            sound = SimpleSoundInstance.forUI(ROLL_SOUND, 1.0f, 1.0f);
            minecraft.getSoundManager().play(sound);
        }
    }

    @Override
    public void tick() {
        age++;
        if (age >= T_END && !finished) {
            finished = true;
            MinecraftForge.EVENT_BUS.post(new RuletaResultEvent(color));
            if (color == RuletaColor.ROJO) {
                minecraft.setScreen(new RevilMomentScreen(color));   // solo el cubo rojo lanza el Momento Revil
            } else {
                minecraft.setScreen(null);
            }
        }
    }

    private static float easeOutBack(float x) {
        float c1 = 1.70158f, c3 = c1 + 1f, t = x - 1f;
        return 1f + c3 * t * t * t + c1 * t * t;
    }

    private static float clamp01(float v) { return v < 0f ? 0f : Math.min(1f, v); }

    /** Angulo de giro acumulado (grados) en el tick fraccionario t, y su velocidad por tick. */
    private static float yawAt(float t) {
        if (t <= T_FAST_END) return SPEED * t;
        if (t >= T_SPIN_END) return YAW_AT_FAST_END + DECEL;
        float p = (t - T_FAST_END) / (T_SPIN_END - T_FAST_END);
        return YAW_AT_FAST_END + DECEL * (1f - (1f - p) * (1f - p) * (1f - p));
    }

    private static float speedAt(float t) {
        if (t <= T_FAST_END) return t < T_APPEAR ? SPEED * 0.4f : SPEED;
        if (t >= T_SPIN_END) return 0f;
        float p = (t - T_FAST_END) / (T_SPIN_END - T_FAST_END);
        return DECEL * 3f * (1f - p) * (1f - p) / (T_SPIN_END - T_FAST_END);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        float t = age + pt;
        renderBackground(g);
        g.fill(0, 0, width, height, 0x99070610);

        float cx = width / 2f, cy = height / 2f;
        float base = Math.min(Math.min(width, height) * 0.22f, 84f);
        float rr = color.r() / 255f, gg = color.g() / 255f, bb = color.b() / 255f;

        float scale = 1f, alpha = 1f, glowWhite = 0f, coreWhite = 0f, fill = 0f, blur = 0f, sway = 0f;
        float colorAura = 0f;

        if (t < T_APPEAR) {                                         // aparicion: destello blanco -> cubo
            float p = clamp01(t / T_APPEAR);
            scale = Math.max(0.05f, easeOutBack(p));
            alpha = clamp01(p * 2.5f);
            glowWhite = (1f - p) * (1f - p);
            coreWhite = (1f - p) * 0.8f;
        } else if (t < T_SPIN_END) {                                // giro con desenfoque, frena
            blur = Math.min(46f, speedAt(t) * 1.0f);
        } else if (t < T_PAUSE_END) {                               // quieto, flotando un poco
            sway = (float) Math.sin((t - T_SPIN_END) * 0.25f) * 2f;
            float f = clamp01((t - (T_PAUSE_END - 5f)) / 3f) * (1f - clamp01((t - (T_PAUSE_END - 2f)) / 3f));
            glowWhite = f * 0.9f;                                   // destello justo antes de rellenar
        } else if (t < T_FILL_END) {                                // sectores se tinen del color
            fill = (t - T_PAUSE_END) / (T_FILL_END - T_PAUSE_END) * 8f;
            colorAura = 0.25f + 0.2f * clamp01(fill / 8f);
        } else if (t < T_HOLD_END) {                                // brilla
            fill = 8f;
            float w = (float) Math.sin((t - T_FILL_END) * 0.5f);
            scale = 1f + 0.05f * w;
            colorAura = 0.45f + 0.15f * w;
            glowWhite = 0.12f + 0.1f * w;
        } else if (t < T_SHRINK_END) {                              // se encoge
            fill = 8f;
            float p = clamp01((t - T_HOLD_END) / (T_SHRINK_END - T_HOLD_END));
            scale = 1f - 0.5f * p * p * (3f - 2f * p);
            colorAura = 0.5f;
            glowWhite = 0.25f * p;
        } else {                                                    // estallido blanco
            fill = 8f;
            float p = clamp01((t - T_SHRINK_END) / (T_END - T_SHRINK_END));
            scale = 0.5f + 1.7f * p * p;
            alpha = 1f - p * p;
            glowWhite = 0.25f + 0.75f * p;
            coreWhite = p;
            colorAura = 0.5f * (1f - p);
        }

        float half = base * scale;
        float yaw = yawAt(t) + sway * 3f;
        float pitch = t < T_FAST_END ? 22f : 22f - 14f * clamp01((t - T_FAST_END) / (T_SPIN_END - T_FAST_END));
        float cyy = cy + sway;

        if (colorAura > 0f) CubeRenderer.glow(g, cx, cyy, base * 3.1f, rr, gg, bb, colorAura);
        if (glowWhite > 0f) CubeRenderer.glow(g, cx, cyy, base * 2.6f * Math.max(0.6f, scale), 1f, 1f, 1f, glowWhite * 0.7f);

        CubeRenderer.draw(g, cx, cyy, half, yaw, pitch, color, fill, alpha, blur);

        if (coreWhite > 0f) CubeRenderer.glow(g, cx, cyy, base * 2.0f * Math.max(0.6f, scale), 1f, 1f, 1f, coreWhite);

        // destellos alrededor mientras se rellena / brilla
        if (t >= T_PAUSE_END && t < T_SHRINK_END) {
            Random r = new Random(color.ordinal() * 97L + 5);
            for (int i = 0; i < 16; i++) {
                float ang = r.nextFloat() * 6.2832f, rad = base * (1.1f + r.nextFloat() * 0.9f), ph = r.nextFloat() * 6.2832f;
                float tw = 0.5f + 0.5f * (float) Math.sin(t * 0.4f + ph);
                CubeRenderer.spark(g, cx + (float) Math.cos(ang) * rad, cyy + (float) Math.sin(ang) * rad,
                        base * (0.10f + 0.12f * tw), 1f, 0.95f, 0.8f, tw);
            }
        }

        // nombre del color al brillar
        if (t >= T_FILL_END - 20 && t < T_SHRINK_END) {
            g.drawCenteredString(font, color.displayName(), (int) cx, (int) (cy + base * 1.9f), color.argb());
        }

        // el estallido termina en blanco puro (el Revil arranca con ese mismo blanco y se desvanece)
        if (t >= T_SHRINK_END) {
            float p = clamp01((t - T_SHRINK_END) / (T_END - T_SHRINK_END));
            g.fill(0, 0, width, height, ((int) (p * p * 255) << 24) | 0xFFFFFF);
        }
    }

    @Override
    public void onClose() {
        if (sound != null) minecraft.getSoundManager().stop(sound);
        minecraft.setScreen(null);
    }

    @Override
    public void removed() {
        // si se cambia a otra pantalla (Revil / cerrar) el audio de la tirada no debe quedar sonando mas alla de su duracion
        if (sound != null && age < T_END) minecraft.getSoundManager().stop(sound);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
