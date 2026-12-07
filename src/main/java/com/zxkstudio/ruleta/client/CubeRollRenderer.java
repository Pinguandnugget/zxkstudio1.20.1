package com.zxkstudio.ruleta.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import com.zxkstudio.ruleta.RuletaColor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.EnumMap;
import java.util.Map;

/**
 * Cubo de la animacion de tirada: 6 caras lisas de colores distintos que giran en los 3 ejes, y para el cubo rojo
 * las caras se agrietan (venas verdes) y se cubren de pixeles hasta quedar como cubo zombie.
 * Texturas en assets/zxkstudio/textures/gui/roll (generadas con tools/gen_roll_textures.py).
 * El menu sigue usando {@link CubeRenderer}.
 */
public final class CubeRollRenderer {
    private static final String NS = "zxkstudio";
    private static final Map<RuletaColor, ResourceLocation> FACE = new EnumMap<>(RuletaColor.class);
    /** [variante f/s/t][etapa 0..3]: 0 = venas, 1..3 = parches de pixeles verdes. */
    private static final ResourceLocation[][] ZOMBIE = new ResourceLocation[3][4];
    /** variante de cada cara del cubo (indices de CubeRenderer: 0 frente, 1 atras, 2 der, 3 izq, 4 abajo, 5 arriba). */
    private static final int[] VARIANT = {0, 1, 1, 1, 2, 2};
    public static final ResourceLocation PIN = tex("pin");
    public static final ResourceLocation GEM = tex("gem");
    public static final ResourceLocation RING = tex("ring");
    public static final ResourceLocation RAYS = tex("rays");

    static {
        for (RuletaColor c : RuletaColor.values()) FACE.put(c, tex("face_" + c.name().toLowerCase()));
        String[] v = {"f", "s", "t"};
        for (int i = 0; i < 3; i++) for (int s = 0; s < 4; s++) ZOMBIE[i][s] = tex("zombie_" + v[i] + "_" + s);
    }

    private CubeRollRenderer() {}

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(NS, "textures/gui/roll/" + name + ".png");
    }

    /** Rota el vector (x,y,z) igual que el PoseStack: Rx(pitch) * Ry(yaw) * Rz(roll). */
    public static float[] rotate(float[] pose, float x, float y, float z) {
        double rz = Math.toRadians(pose[2]), ry = Math.toRadians(pose[1]), rx = Math.toRadians(pose[0]);
        float x1 = (float) (x * Math.cos(rz) - y * Math.sin(rz)), y1 = (float) (x * Math.sin(rz) + y * Math.cos(rz)), z1 = z;
        float x2 = (float) (x1 * Math.cos(ry) + z1 * Math.sin(ry)), z2 = (float) (-x1 * Math.sin(ry) + z1 * Math.cos(ry)), y2 = y1;
        float y3 = (float) (y2 * Math.cos(rx) - z2 * Math.sin(rx)), z3 = (float) (y2 * Math.sin(rx) + z2 * Math.cos(rx));
        return new float[]{x2, y3, z3};
    }

    /** Indice de la cara que mira mas hacia el jugador con esa pose. */
    public static int facing(float[] pose) {
        int best = 0;
        float bz = -2f;
        for (int f = 0; f < 6; f++) {
            float z = rotate(pose, CubeRenderer.N[f][0], CubeRenderer.N[f][1], CubeRenderer.N[f][2])[2];
            if (z > bz) { bz = z; best = f; }
        }
        return best;
    }

    /**
     * @param poses  {pitch, yaw, roll} en grados; la ultima es la actual y las anteriores son "fantasmas" (desenfoque)
     * @param faces  color de cada una de las 6 caras
     * @param zombie 0 = nada; 0..1 crecen las venas; 1..2 / 2..3 / 3..4 los parches de pixeles se van sumando
     */
    public static void draw(GuiGraphics g, float cx, float cy, float half, float[][] poses, RuletaColor[] faces,
                            float alpha, float zombie) {
        if (alpha <= 0.01f || half <= 0.5f) return;
        g.flush();
        for (int i = 0; i < poses.length - 1; i++) pass(g, cx, cy, half, poses[i], faces, alpha * 0.22f, 0f, false);
        pass(g, cx, cy, half, poses[poses.length - 1], faces, alpha, zombie, true);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    private static void pass(GuiGraphics g, float cx, float cy, float half, float[] pose, RuletaColor[] faces,
                             float alpha, float zombie, boolean depth) {
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 200);
        ps.mulPose(Axis.XP.rotationDegrees(pose[0]));
        ps.mulPose(Axis.YP.rotationDegrees(pose[1]));
        ps.mulPose(Axis.ZP.rotationDegrees(pose[2]));
        ps.scale(half, half, half);
        Matrix4f m = ps.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        if (depth) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);

        int a = Math.round(CubeRenderer.Mth01(alpha) * 255);
        for (int f = 0; f < 6; f++) {
            int sh = Math.round(CubeRenderer.SHADE[f] * 255);
            quad(m, FACE.get(faces[f]), f, 1.0f, sh, a, 1.0f);
            if (zombie > 0f) {
                ResourceLocation[] z = ZOMBIE[VARIANT[f]];
                for (int s = 1; s <= 3; s++) {                                  // parches de pixeles, uno tras otro
                    float p = CubeRenderer.Mth01(zombie - s + 1f);
                    if (p > 0f) quad(m, z[s], f, 1.0f, sh, Math.round(CubeRenderer.Mth01(alpha * p) * 255), 1.0f + 0.004f * s);
                }
                float vp = CubeRenderer.Mth01(zombie);                         // las venas crecen desde el centro
                if (vp > 0f) quad(m, z[0], f, 0.3f + 0.7f * vp, sh, Math.round(CubeRenderer.Mth01(alpha * Math.min(1f, vp * 2f)) * 255), 1.02f);
            }
        }

        ps.popPose();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private static void quad(Matrix4f m, ResourceLocation tex, int f, float grow, int shade, int alpha, float off) {
        if (alpha <= 0) return;
        RenderSystem.setShaderTexture(0, tex);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        float[][] c = {{-1, 1}, {1, 1}, {1, -1}, {-1, -1}};
        for (float[] p : c) CubeRenderer.vtx(b, m, f, p[0] * grow, p[1] * grow, (p[0] + 1) / 2, (1 - p[1]) / 2, shade, alpha, off);
        BufferUploader.drawWithShader(b.end());
    }

    /** Pin dorado con gema del color indicado. (x, y) = centro; h = alto. */
    public static void pin(GuiGraphics g, float x, float y, float h, float r, float gr, float b, float alpha) {
        if (alpha <= 0.01f || h <= 0.5f) return;
        g.flush();
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(x, y, 0);
        float sc = h / 80f;
        ps.scale(sc, sc, 1f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.setColor(1f, 1f, 1f, CubeRenderer.Mth01(alpha));
        g.blit(PIN, -32, -40, 64, 80, 0f, 0f, 256, 320, 256, 320);
        g.setColor(r, gr, b, CubeRenderer.Mth01(alpha));
        g.blit(GEM, -16, -40 + 12, 32, 32, 0f, 0f, 128, 128, 128, 128);          // gema centrada en el engaste (32, 28)
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
        ps.popPose();
    }

    /** Textura blanca (aro / rayos) con mezcla aditiva, tenida y girada. radius = radio de la imagen completa. */
    public static void additive(GuiGraphics g, ResourceLocation tex, float cx, float cy, float radius, float rotDeg,
                                float r, float gr, float b, float alpha) {
        if (alpha <= 0.01f || radius <= 0.5f) return;
        g.flush();
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 0);
        ps.mulPose(Axis.ZP.rotationDegrees(rotDeg));
        float sc = radius * 2f / 256f;
        ps.scale(sc, sc, 1f);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        g.setColor(r, gr, b, CubeRenderer.Mth01(alpha));
        g.blit(tex, -128, -128, 256, 256, 0f, 0f, 512, 512, 512, 512);
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        ps.popPose();
    }
}
