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
 * Cubo con la misma textura de la ruleta (marco dorado, gema, sectores brillantes).
 * Las 6 caras usan la textura arcoiris; al "rellenar", los 8 sectores de cada cara se tinen uno a uno
 * del color elegido (igual que la ruleta se llenaba de rojo sector por sector).
 */
public final class CubeRenderer {
    private static final String NS = "zxkstudio";
    public static final ResourceLocation GLOW = new ResourceLocation(NS, "textures/gui/cubo/glow.png");
    public static final ResourceLocation SPARK = new ResourceLocation(NS, "textures/gui/cubo/spark.png");
    private static final Map<RuletaColor, ResourceLocation> RAINBOW = new EnumMap<>(RuletaColor.class);
    private static final Map<RuletaColor, ResourceLocation> SOLID = new EnumMap<>(RuletaColor.class);

    static {
        for (RuletaColor c : RuletaColor.values()) {
            String n = c.name().toLowerCase();
            RAINBOW.put(c, new ResourceLocation(NS, "textures/gui/cubo/face_rainbow_" + n + ".png"));
            SOLID.put(c, new ResourceLocation(NS, "textures/gui/cubo/face_" + n + ".png"));
        }
    }

    // normal, derecha y "arriba" de cada cara (en coordenadas de GUI, y hacia abajo)
    private static final float[][] N = {{0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
    private static final float[][] R = {{1, 0, 0}, {-1, 0, 0}, {0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {1, 0, 0}};
    private static final float[][] U = {{0, -1, 0}, {0, -1, 0}, {0, -1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final float[] SHADE = {0.95f, 0.66f, 0.82f, 0.72f, 0.55f, 1.00f};

    private CubeRenderer() {}

    /**
     * @param fill  0..8: cuantos sectores ya se tineron del color elegido
     * @param alpha opacidad general del cubo
     * @param blur  grados de desenfoque de movimiento (0 = nitido)
     */
    public static void draw(GuiGraphics g, float cx, float cy, float half, float yaw, float pitch,
                            RuletaColor color, float fill, float alpha, float blur) {
        if (alpha <= 0.01f || half <= 0.5f) return;
        g.flush();
        if (blur > 0.8f) {
            for (int j = 3; j >= 1; j--) {
                pass(g, cx, cy, half, yaw - blur * j / 3f, pitch, color, fill, alpha * 0.24f, false);
            }
        }
        pass(g, cx, cy, half, yaw, pitch, color, fill, alpha, true);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    private static void pass(GuiGraphics g, float cx, float cy, float half, float yaw, float pitch,
                             RuletaColor color, float fill, float alpha, boolean depth) {
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 200);
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.scale(half, half, half);
        Matrix4f m = ps.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        if (depth) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);

        int a = Math.round(Mth01(alpha) * 255);

        // base: caras arcoiris
        RenderSystem.setShaderTexture(0, RAINBOW.get(color));
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int f = 0; f < 6; f++) {
            int sh = Math.round(SHADE[f] * 255);
            float[][] c = {{-1, 1}, {1, 1}, {1, -1}, {-1, -1}};
            for (float[] p : c) vtx(b, m, f, p[0], p[1], (p[0] + 1) / 2, (1 - p[1]) / 2, sh, a, 1.0f);
        }
        BufferUploader.drawWithShader(b.end());

        // sobrecapa: sectores tenidos del color elegido
        if (fill > 0f) {
            RenderSystem.setShaderTexture(0, SOLID.get(color));
            b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            for (int f = 0; f < 6; f++) {
                int sh = Math.round(SHADE[f] * 255);
                for (int k = 0; k < 8; k++) {
                    float p = Math.max(0f, Math.min(1f, fill - k));
                    if (p <= 0f) continue;
                    int sa = Math.round(Mth01(alpha * p) * 255);
                    float[] p0 = perim(k), p1 = perim(k + 1);
                    vtx(b, m, f, 0, 0, 0.5f, 0.5f, sh, sa, 1.004f);
                    vtx(b, m, f, p0[0], -p0[1], (p0[0] + 1) / 2, (p0[1] + 1) / 2, sh, sa, 1.004f);
                    vtx(b, m, f, p1[0], -p1[1], (p1[0] + 1) / 2, (p1[1] + 1) / 2, sh, sa, 1.004f);
                    vtx(b, m, f, p1[0], -p1[1], (p1[0] + 1) / 2, (p1[1] + 1) / 2, sh, sa, 1.004f);
                }
            }
            BufferUploader.drawWithShader(b.end());
        }

        ps.popPose();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private static float Mth01(float v) { return v < 0 ? 0 : Math.min(1f, v); }

    /** Punto del perimetro del cuadrado (en espacio de textura, y hacia abajo) para el angulo k*45 grados. */
    private static float[] perim(int k) {
        double th = Math.toRadians(k * 45.0);
        float c = (float) Math.cos(th), s = (float) Math.sin(th);
        float sc = 1f / Math.max(Math.abs(c), Math.abs(s));
        return new float[]{c * sc, s * sc};
    }

    private static void vtx(BufferBuilder b, Matrix4f m, int f, float a, float up, float u, float v,
                            int shade, int alpha, float off) {
        float x = N[f][0] * off + a * R[f][0] + up * U[f][0];
        float y = N[f][1] * off + a * R[f][1] + up * U[f][1];
        float z = N[f][2] * off + a * R[f][2] + up * U[f][2];
        b.vertex(m, x, y, z).uv(u, v).color(shade, shade, shade, alpha).endVertex();
    }

    /** Halo suave (blanco por defecto) con mezcla aditiva: destellos de aparicion / estallido. */
    public static void glow(GuiGraphics g, float cx, float cy, float radius, float r, float gr, float bl, float alpha) {
        blobTex(g, GLOW, cx, cy, radius, r, gr, bl, alpha, 128);
    }

    /** Estrellita de 4 puntas con mezcla aditiva. */
    public static void spark(GuiGraphics g, float cx, float cy, float radius, float r, float gr, float bl, float alpha) {
        blobTex(g, SPARK, cx, cy, radius, r, gr, bl, alpha, 64);
    }

    private static void blobTex(GuiGraphics g, ResourceLocation tex, float cx, float cy, float radius,
                                float r, float gr, float bl, float alpha, int size) {
        if (alpha <= 0.01f || radius <= 0.5f) return;
        g.flush();
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 0);
        float sc = radius * 2f / size;
        ps.scale(sc, sc, 1f);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        g.setColor(r, gr, bl, Mth01(alpha));
        g.blit(tex, -size / 2, -size / 2, 0, 0, size, size, size, size);
        g.setColor(1f, 1f, 1f, 1f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        ps.popPose();
    }
}
