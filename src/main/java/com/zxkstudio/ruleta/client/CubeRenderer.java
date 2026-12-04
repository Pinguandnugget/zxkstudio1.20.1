package com.zxkstudio.ruleta.client;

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
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * Dibuja en 3D (dentro de un Screen) un cubo de cristal con un nucleo de color que se "rellena".
 * fill = 0 -> nucleo pequeno y apagado, fill = 1 -> nucleo llena todo el cubo.
 */
public final class CubeRenderer {
    private static final float[] SHADE = {0.70f, 0.55f, 1.00f, 0.50f, 0.85f, 0.65f};

    private CubeRenderer() {}

    public static void draw(GuiGraphics g, float cx, float cy, float half, float yaw, float pitch,
                            RuletaColor color, float fill) {
        g.flush();
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 200);
        ps.mulPose(Axis.XP.rotationDegrees(pitch));
        ps.mulPose(Axis.YP.rotationDegrees(yaw));
        ps.scale(half, half, half);
        Matrix4f m = ps.last().pose();

        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        // nucleo de color (crece con "fill"); apagado cuando fill es 0
        float core = 0.22f + 0.70f * fill;
        float bright = 0.35f + 0.65f * fill;
        quads(m, core, color, bright, 1.0f);

        // cascara de cristal translucida
        RenderSystem.depthMask(false);
        quads(m, 1.0f, color, 1.0f, 0.22f + 0.10f * fill);
        RenderSystem.depthMask(true);

        ps.popPose();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    private static void quads(Matrix4f m, float s, RuletaColor c, float bright, float alpha) {
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int a = (int) (alpha * 255);
        for (int axis = 0; axis < 3; axis++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                float sh = SHADE[axis * 2 + (sign > 0 ? 1 : 0)] * bright;
                int r = Math.min(255, (int) (c.r() * sh));
                int gg = Math.min(255, (int) (c.g() * sh));
                int bb = Math.min(255, (int) (c.b() * sh));
                int u = (axis + 1) % 3, v = (axis + 2) % 3;
                float[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
                for (float[] cn : corners) {
                    float[] p = new float[3];
                    p[axis] = sign;
                    p[u] = cn[0];
                    p[v] = cn[1];
                    b.vertex(m, p[0] * s, p[1] * s, p[2] * s).color(r, gg, bb, a).endVertex();
                }
            }
        }
        BufferUploader.drawWithShader(b.end());
    }
}
