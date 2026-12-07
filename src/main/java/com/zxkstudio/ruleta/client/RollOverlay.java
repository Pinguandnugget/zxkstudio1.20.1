package com.zxkstudio.ruleta.client;

import com.zxkstudio.ruleta.RuletaColor;
import com.zxkstudio.ruleta.RuletaResultEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.common.MinecraftForge;

import java.util.Random;

/**
 * Tirada del cubo como OVERLAY (no es una pantalla): se dibuja encima del juego, sin cursor ni bloqueo de controles,
 * asi el jugador se sigue moviendo y haciendo lo que estaba haciendo. Ningun jugador puede cerrarla (ESC, F1, abrir
 * inventarios... no la detienen): solo termina sola o la fuerza un admin con /ruletaadmin parar.
 *
 * Linea de tiempo = video "cubo ruleta zombie" (16,35 s) y, si el cubo es el ROJO, "Momento Revil" (14,6 s):
 *   0.0-0.5s destello blanco y aparece el cubo    0.5-8.9s gira en los 3 ejes (6 caras de colores) y frena
 *   8.9-11s quieto, la cara elegida al frente     11.0-12.3s aro y chispas del color elegido, luego rayos de luz
 *   (solo ROJO) 11.9-14.6s se agrieta con venas verdes y se cubre de pixeles hasta ser un cubo zombie
 *   (solo ROJO) 14.0-15.2s aro verde               15.2-15.8s se encoge    15.8-16.35s flash (lima si es el rojo)
 *   (solo ROJO) cabeza de zombie verde con glitch, se apaga, se lanza a la camara (RevilRenderer)
 */
public final class RollOverlay {
    private static final SoundEvent ROLL_SOUND =
            SoundEvent.createVariableRangeEvent(new ResourceLocation("zxkstudio", "ruleta_cubo"));
    private static final SoundEvent REVIL_SOUND =
            SoundEvent.createVariableRangeEvent(new ResourceLocation("zxkstudio", "ruleta_revil"));
    /** Timbre de 0,75 s que arranca con su golpe principal en el primer instante (pico a los 15 ms). */
    private static final SoundEvent CHIME_SOUND =
            SoundEvent.createVariableRangeEvent(new ResourceLocation("zxkstudio", "ruleta_timbre"));

    // linea de tiempo en ticks (20 por segundo)
    private static final int T_APPEAR = 10, T_SPIN_END = 178, T_BURST = 220, T_BURST_END = 246, T_RAYS = 238,
            T_VEIN = 238, T_RING2 = 282, T_RING2_END = 306, T_SHRINK = 304, T_SHRINK_END = 316, T_END = 327;
    private static final float FINAL_PITCH = -20f, FINAL_YAW = -28f;      // pose final: se ven frente, arriba y derecha
    private static final float[] GREEN = {0.36f, 0.95f, 0.22f};
    /** Colores de las demas caras (arriba, derecha, izquierda, atras, abajo), en este orden de preferencia. */
    private static final RuletaColor[] OTHERS = {RuletaColor.AMARILLO, RuletaColor.AZUL, RuletaColor.ROSA,
            RuletaColor.MORADO, RuletaColor.VERDE, RuletaColor.CIAN, RuletaColor.NARANJA, RuletaColor.ROJO};

    private static final RuletaColor[] faces = new RuletaColor[6];
    private static RuletaColor color;
    private static String title = "", text = "";
    private static boolean active;
    private static int age;
    private static SimpleSoundInstance cubeSound, revilSound;

    private RollOverlay() {}

    public static boolean isActive() { return active; }

    /** Empieza una tirada. Si ya hay una en curso no hace nada (no se puede reiniciar ni apilar). */
    public static boolean start(RuletaColor c, String chatTitle, String chatText) {
        if (active) return false;
        color = c;
        title = chatTitle == null ? "" : chatTitle;
        text = chatText == null ? "" : chatText;
        // indices de CubeRenderer: 0 frente, 1 atras, 2 derecha, 3 izquierda, 4 abajo, 5 arriba
        faces[0] = c;
        int[] order = {5, 2, 3, 1, 4};
        int k = 0;
        for (RuletaColor o : OTHERS) {
            if (o == c || k >= order.length) continue;
            faces[order[k++]] = o;
        }
        age = 0;
        active = true;
        cubeSound = SimpleSoundInstance.forUI(ROLL_SOUND, 1.0f, 1.0f);
        Minecraft.getInstance().getSoundManager().play(cubeSound);
        return true;
    }

    /** Corta la tirada al instante. Solo lo usan el admin (paquete del servidor) y la desconexion. */
    public static void forceStop() {
        if (!active) return;
        active = false;
        SoundManager sm = Minecraft.getInstance().getSoundManager();
        if (cubeSound != null) sm.stop(cubeSound);
        if (revilSound != null) sm.stop(revilSound);
        cubeSound = revilSound = null;
    }

    /** Paquete del servidor: accion 0 = tirar el color, 1 = parar. */
    public static void onPacket(int action, int colorIndex, String chatTitle, String chatText) {
        if (action == 1) {
            forceStop();
        } else if (colorIndex >= 0 && colorIndex < RuletaColor.values().length) {
            start(RuletaColor.values()[colorIndex], chatTitle, chatText);
        }
    }

    /**
     * Fin de la animacion: el mensaje del cubo entra al chat y suena el timbre EN EL MISMO TICK, justo cuando
     * se apaga el overlay. Si un admin fuerza el stop, no hay mensaje ni timbre.
     */
    private static void announce(Minecraft mc) {
        if (!RollChat.isEmpty(title, text)) {
            for (Component line : RollChat.lines(color, title, text)) mc.gui.getChat().addMessage(line);
        }
        mc.getSoundManager().play(SimpleSoundInstance.forUI(CHIME_SOUND, 1.0f, 1.0f));
    }

    private static int totalTicks() {
        return T_END + (color == RuletaColor.ROJO ? RevilRenderer.TICKS : 0);
    }

    public static void tick() {
        if (!active) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {                                  // desconexion: se limpia sin dejar sonidos
            forceStop();
            return;
        }
        mc.options.hideGui = false;                               // F1 no esconde la ruleta
        age++;
        if (age == T_END) {
            MinecraftForge.EVENT_BUS.post(new RuletaResultEvent(color));
            if (color == RuletaColor.ROJO) {                      // solo el cubo rojo lanza el Momento Revil
                revilSound = SimpleSoundInstance.forUI(REVIL_SOUND, 1.0f, 1.0f);
                mc.getSoundManager().play(revilSound);
            }
        }
        if (age >= totalTicks()) {
            active = false;
            cubeSound = revilSound = null;
            announce(mc);
        }
    }

    public static void render(GuiGraphics g, int width, int height, float pt) {
        if (!active) return;
        float t = age + pt;
        if (age < T_END) renderCube(g, width, height, t);
        else RevilRenderer.render(g, width, height, t - T_END);
    }

    private static float easeOutBack(float x) {
        float c1 = 1.70158f, c3 = c1 + 1f, t = x - 1f;
        return 1f + c3 * t * t * t + c1 * t * t;
    }

    private static float clamp01(float v) { return v < 0f ? 0f : Math.min(1f, v); }

    private static float smooth(float t, float a, float b) {
        float p = clamp01((t - a) / (b - a));
        return p * p * (3f - 2f * p);
    }

    /** Pose {pitch, yaw, roll} en el tick fraccionario t: gira en 3 ejes con frenado cuadratico hasta la pose final. */
    private static float[] pose(float t) {
        float p = clamp01(t / T_SPIN_END);
        float rem = (1f - p) * (1f - p);
        float sway = smooth(t, T_SPIN_END - 20f, T_SPIN_END + 20f);                  // flota un poco al quedar quieto
        return new float[]{
                FINAL_PITCH - 4 * 360f * rem + (float) Math.sin(t * 0.07f) * 1.6f * sway,
                FINAL_YAW + 6 * 360f * rem + (float) Math.cos(t * 0.05f) * 2.2f * sway,
                3 * 360f * rem};
    }

    private static void renderCube(GuiGraphics g, int width, int height, float t) {
        Font font = Minecraft.getInstance().font;
        boolean zombieRoll = color == RuletaColor.ROJO;

        // velo oscuro suave: se ve el juego debajo y el jugador sigue en control
        float dim = smooth(t, 0f, 14f);
        if (!zombieRoll) dim *= 1f - smooth(t, T_SHRINK_END, T_END);
        g.fill(0, 0, width, height, ((int) (0x66 * dim) << 24) | 0x070610);

        float cx = width / 2f;
        float base = Math.min(Math.min(width, height) * 0.22f, 84f);
        float cy = height / 2f + base * 0.2f;
        float rr = color.r() / 255f, gg = color.g() / 255f, bb = color.b() / 255f;

        // ---- estado del cubo
        float scale = 1f, alpha = 1f, glowWhite = 0f, coreWhite = 0f;
        if (t < T_APPEAR) {
            float p = clamp01(t / T_APPEAR);
            scale = Math.max(0.05f, easeOutBack(p));
            alpha = clamp01(p * 2.5f);
            glowWhite = (1f - p) * (1f - p) * 1.2f;
            coreWhite = (1f - p) * 0.8f;
        } else if (t >= T_SHRINK) {
            float p = clamp01((t - T_SHRINK) / (T_SHRINK_END - T_SHRINK));
            scale = 1f - 0.5f * p * p * (3f - 2f * p);
        }
        float fl = clamp01((t - 316f) / (T_END - 316f));                  // flash final
        alpha *= 1f - fl * fl;

        float zombie = 0f;
        if (zombieRoll && t >= T_VEIN) {
            if (t < 256) zombie = (t - T_VEIN) / 18f;
            else if (t < 268) zombie = 1f + (t - 256) / 12f;
            else if (t < 280) zombie = 2f + (t - 268) / 12f;
            else if (t < 292) zombie = 3f + (t - 280) / 12f;
            else zombie = 4f;
        }

        // ---- pose, fantasmas de desenfoque y color que mira al frente
        float speed = 52f * (1f - clamp01(t / T_SPIN_END));
        int ghosts = speed > 6f ? 3 : 0;
        float[][] list = new float[ghosts + 1][];
        for (int i = 0; i < ghosts; i++) list[i] = pose(Math.max(0f, t - (ghosts - i) * 0.5f));
        float[] now = pose(t);
        list[ghosts] = now;
        float[][] poses = list;
        RuletaColor front = faces[CubeRollRenderer.facing(now)];
        float fr = front.r() / 255f, fg = front.g() / 255f, fb = front.b() / 255f;

        // color del halo: el de la cara al frente; con el zombi vira al verde
        float gm = zombieRoll ? smooth(zombie, 1.2f, 3.4f) : 0f;
        float ar = fr + (GREEN[0] - fr) * gm, ag = fg + (GREEN[1] - fg) * gm, ab = fb + (GREEN[2] - fb) * gm;
        float settle = smooth(t, T_SPIN_END - 30f, T_BURST + 20f);
        float auraA = (0.22f + 0.30f * settle) * (1f - fl);

        float half = base * scale;

        // ---- fondo: halo, chispas ambientales y rayos
        CubeRenderer.glow(g, cx, cy, base * 3.4f * Math.max(0.6f, scale), ar, ag, ab, auraA);
        if (t >= T_RAYS) {
            float ra = 0.55f * smooth(t, T_RAYS - 4f, T_RAYS + 14f) * (1f - smooth(t, T_SHRINK, T_SHRINK_END));
            CubeRollRenderer.additive(g, CubeRollRenderer.RAYS, cx, cy, base * 4.6f * Math.max(0.7f, scale), t * 0.35f, ar, ag, ab, ra);
        }
        if (glowWhite > 0f) CubeRenderer.glow(g, cx, cy, base * 2.8f * Math.max(0.6f, scale), 1f, 1f, 1f, glowWhite * 0.7f);

        Random sr = new Random(11);
        float ambient = (1f - smooth(t, T_SHRINK - 10f, T_SHRINK_END)) * clamp01(t / 14f);
        for (int i = 0; i < 28; i++) {
            float ang = sr.nextFloat() * 6.2832f, rad = base * (1.05f + sr.nextFloat() * 1.35f), ph = sr.nextFloat() * 6.2832f;
            RuletaColor sc = RuletaColor.values()[sr.nextInt(8)];
            float tw = 0.5f + 0.5f * (float) Math.sin(t * (0.12f + 0.1f * sr.nextFloat()) + ph);
            float drift = (float) Math.sin(t * 0.02f + ph) * base * 0.06f;
            CubeRenderer.spark(g, cx + (float) Math.cos(ang) * rad + drift, cy + (float) Math.sin(ang) * rad,
                    base * (0.05f + 0.07f * tw), sc.r() / 255f * 0.6f + 0.4f, sc.g() / 255f * 0.6f + 0.4f, sc.b() / 255f * 0.6f + 0.4f, tw * ambient);
        }

        // ---- el cubo
        CubeRollRenderer.draw(g, cx, cy, half, poses, faces, alpha, zombie);
        if (coreWhite > 0f) CubeRenderer.glow(g, cx, cy, base * 2.0f * Math.max(0.6f, scale), 1f, 1f, 1f, coreWhite);

        // ---- pin dorado con la gema del color que mira al frente (verde cuando ya es zombie)
        float pr = zombie >= 2.4f ? GREEN[0] : fr, pg = zombie >= 2.4f ? GREEN[1] : fg, pb = zombie >= 2.4f ? GREEN[2] : fb;
        CubeRollRenderer.pin(g, cx, cy - 1.62f * base * scale, 0.68f * base * scale, pr, pg, pb, Math.min(alpha, clamp01(t / 8f)));

        // ---- destellos grandes sobre las caras mientras esta quieto
        if (t >= 196f && t < T_SHRINK) {
            Random gr = new Random(color.ordinal() * 31L + 3);
            for (int i = 0; i < 6; i++) {
                float sx = cx + (gr.nextFloat() - 0.5f) * base * 1.5f, sy = cy + (gr.nextFloat() - 0.5f) * base * 1.5f;
                float start = 196f + i * 7f + gr.nextFloat() * 10f;
                float p = clamp01((t - start) / 22f);
                float tw = (float) Math.sin(p * Math.PI);
                CubeRenderer.spark(g, sx, sy, base * (0.10f + 0.20f * tw), 1f, 1f, 1f, tw);
            }
        }

        // ---- explosion: aro del color elegido y chispas que salen disparadas
        if (t >= T_BURST && t < T_BURST_END + 20f) {
            float p = clamp01((t - T_BURST) / (T_BURST_END - T_BURST));
            float rad = base * (1.3f + 2.4f * (1f - (1f - p) * (1f - p)));
            CubeRollRenderer.additive(g, CubeRollRenderer.RING, cx, cy, rad / 0.875f, 0f, rr * 0.5f + 0.5f, gg * 0.5f + 0.5f, bb * 0.5f + 0.5f, (1f - p) * 1.0f);
            Random br = new Random(color.ordinal() * 53L + 9);
            for (int i = 0; i < 64; i++) {
                float ang = br.nextFloat() * 6.2832f, sp = 0.7f + br.nextFloat() * 1.9f, life = 0.6f + br.nextFloat() * 0.4f;
                float q = clamp01((t - T_BURST - br.nextFloat() * 4f) / (30f * life));
                if (q <= 0f || q >= 1f) continue;
                float d = base * (0.9f + sp * (1f - (1f - q) * (1f - q)) * 1.3f);
                boolean white = br.nextFloat() < 0.35f;
                CubeRenderer.spark(g, cx + (float) Math.cos(ang) * d, cy + (float) Math.sin(ang) * d,
                        base * (0.05f + 0.10f * br.nextFloat()), white ? 1f : rr * 0.5f + 0.5f, white ? 1f : gg * 0.5f + 0.5f, white ? 1f : bb * 0.5f + 0.5f,
                        (float) Math.sin(q * Math.PI));
            }
        }

        // ---- cubo zombie: aro verde y trocitos de pixel que caen
        if (zombieRoll) {
            if (t >= T_RING2 && t < T_RING2_END) {
                float p = clamp01((t - T_RING2) / (T_RING2_END - T_RING2));
                float rad = base * (1.75f + 1.5f * p * p);
                CubeRollRenderer.additive(g, CubeRollRenderer.RING, cx, cy, rad / 0.875f, 0f, 0.35f, 1f, 0.25f, Math.min(1f, p * 6f) * (1f - p) * 1.1f);
            }
            if (t >= 262f && t < T_SHRINK_END) {
                Random dr = new Random(4242);
                float life = clamp01((t - 262f) / 20f) * (1f - smooth(t, T_SHRINK, T_SHRINK_END));
                for (int i = 0; i < 34; i++) {
                    float px = cx + (dr.nextFloat() - 0.5f) * base * 3.0f, py = cy + (dr.nextFloat() - 0.5f) * base * 2.2f;
                    float fall = (t - 262f) * (0.10f + dr.nextFloat() * 0.30f);
                    int sz = Math.max(1, Math.round(base * (0.025f + dr.nextFloat() * 0.035f)));
                    boolean red = dr.nextFloat() < 0.18f;
                    int a = (int) (255 * life * (0.35f + 0.65f * dr.nextFloat()));
                    int col = red ? 0xC8281E : (dr.nextBoolean() ? 0x3CBE3C : 0xA8F046);
                    int ix = Math.round(px), iy = Math.round(py + fall);
                    g.fill(ix, iy, ix + sz, iy + sz, (a << 24) | col);
                }
            }
        } else if (t >= 246f && t < T_SHRINK_END) {
            // nombre del color elegido
            float a = smooth(t, 246f, 258f) * (1f - smooth(t, T_SHRINK, T_SHRINK_END));
            if (a > 0.05f) {
                int ia = Math.max(4, (int) (a * 255));
                g.drawCenteredString(font, color.displayName(), (int) cx, (int) (cy + base * 1.75f), (ia << 24) | (color.rgb & 0xFFFFFF));
            }
        }

        // ---- flash final (lima si es el rojo, para entrar al Momento Revil)
        if (fl > 0f) {
            int rgb = zombieRoll ? 0x5CC030 : 0xFFFFFF;
            g.fill(0, 0, width, height, ((int) (fl * fl * 0.8f * 255) << 24) | rgb);
        }
    }
}
