package com.zxkstudio.pozo.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.zxkstudio.pozo.Pozo;
import com.zxkstudio.pozo.PozoBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.Level;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Dibuja la fogata: "fuego" en bucle mientras esta encendida y "apagar" una vez al apagarse. */
public class PozoRenderer implements BlockEntityRenderer<PozoBlockEntity> {
    private static final int FULL_BRIGHT = 0xF000F0;

    public PozoRenderer(BlockEntityRendererProvider.Context ctx) {}

    private static final java.util.Set<String> SOLID = java.util.Set.of("base", "pedestal", "pilares");
    /** Duracion de "revivir" en ticks. */
    private static final int REVIVE_TICKS = Pozo.RITUAL_TICKS;

    @Override
    public void render(PozoBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        Level level = be.getLevel();
        PozoModel model = PozoModel.get();
        if (level == null || model.nodes.isEmpty()) return;

        long now = level.getGameTime();
        PozoModel.Anim anim;
        float t;
        float elapsed = be.animStart < 0 ? -1f : (now - be.animStart) + pt;
        if (elapsed >= 0f && elapsed < REVIVE_TICKS) {
            anim = model.anims.get("revivir");
            t = elapsed / 20f;
        } else {
            anim = model.anims.get("idle");
            int len = anim == null ? 120 : Math.max(1, Math.round(anim.length * 20));
            t = ((now % len) + pt) / 20f;
        }

        float k = Pozo.SCALE / 16f;
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.scale(k, k, k);
        // pasada 1: piedra y metal (iluminacion normal). pasada 2: todo lo que brilla, a luz maxima y con transparencia.
        VertexConsumer solid = buf.getBuffer(RenderType.entityCutoutNoCull(PozoModel.TEXTURE));
        for (PozoModel.Node n : model.nodes) node(model, anim, t, n, ps, solid, light, overlay, true, false);
        VertexConsumer glow = buf.getBuffer(RenderType.entityTranslucentEmissive(PozoModel.TEXTURE));
        for (PozoModel.Node n : model.nodes) node(model, anim, t, n, ps, glow, FULL_BRIGHT, overlay, false, false);
        ps.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(PozoBlockEntity be) {
        return true;
    }

    /** Gira alrededor de un pivote en el orden Z, Y, X (el de Blockbench). */
    private static void rotateAround(PoseStack ps, float[] o, float x, float y, float z) {
        ps.translate(o[0], o[1], o[2]);
        if (z != 0f) ps.mulPose(Axis.ZP.rotationDegrees(z));
        if (y != 0f) ps.mulPose(Axis.YP.rotationDegrees(y));
        if (x != 0f) ps.mulPose(Axis.XP.rotationDegrees(x));
        ps.translate(-o[0], -o[1], -o[2]);
    }

    private static void node(PozoModel m, PozoModel.Anim a, float t, PozoModel.Node n, PoseStack ps,
                             VertexConsumer vc, int light, int overlay, boolean pass, boolean inSolid) {
        boolean isSolid = inSolid || SOLID.contains(n.name);
        float[] pos = PozoModel.sample(a, n.name, "position", t, 0f);
        float[] rot = PozoModel.sample(a, n.name, "rotation", t, 0f);
        float[] sc = PozoModel.sample(a, n.name, "scale", t, 1f);
        if (Math.abs(sc[0]) < 0.02f && Math.abs(sc[1]) < 0.02f && Math.abs(sc[2]) < 0.02f) return;

        ps.pushPose();
        // en las animaciones de Blockbench la X de la posicion y la X/Y de la rotacion van invertidas
        ps.translate(-pos[0], pos[1], pos[2]);
        rotateAround(ps, n.origin, n.rotation[0] - rot[0], n.rotation[1] - rot[1], n.rotation[2] + rot[2]);
        ps.translate(n.origin[0], n.origin[1], n.origin[2]);
        ps.scale(sc[0], sc[1], sc[2]);
        ps.translate(-n.origin[0], -n.origin[1], -n.origin[2]);

        if (isSolid == pass) {
            for (PozoModel.Cube c : n.cubes) {
                ps.pushPose();
                if (c.rotation != null) rotateAround(ps, c.origin, c.rotation[0], c.rotation[1], c.rotation[2]);
                cube(m, c, ps, vc, light, overlay);
                ps.popPose();
            }
        }
        for (PozoModel.Node ch : n.children) node(m, a, t, ch, ps, vc, light, overlay, pass, isSolid);
        ps.popPose();
    }

    private static void cube(PozoModel m, PozoModel.Cube c, PoseStack ps, VertexConsumer vc, int light, int overlay) {
        Matrix4f pose = ps.last().pose();
        Matrix3f nrm = ps.last().normal();
        float x1 = c.from[0], y1 = c.from[1], z1 = c.from[2], x2 = c.to[0], y2 = c.to[1], z2 = c.to[2];
        // cada cara: arriba-izq, arriba-der, abajo-der, abajo-izq vistas desde fuera
        face(m, c, "north", pose, nrm, vc, light, overlay, 0, 0, -1, x2, y2, z1, x1, y2, z1, x1, y1, z1, x2, y1, z1);
        face(m, c, "south", pose, nrm, vc, light, overlay, 0, 0, 1, x1, y2, z2, x2, y2, z2, x2, y1, z2, x1, y1, z2);
        face(m, c, "east", pose, nrm, vc, light, overlay, 1, 0, 0, x2, y2, z2, x2, y2, z1, x2, y1, z1, x2, y1, z2);
        face(m, c, "west", pose, nrm, vc, light, overlay, -1, 0, 0, x1, y2, z1, x1, y2, z2, x1, y1, z2, x1, y1, z1);
        face(m, c, "up", pose, nrm, vc, light, overlay, 0, 1, 0, x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2);
        face(m, c, "down", pose, nrm, vc, light, overlay, 0, -1, 0, x1, y1, z2, x2, y1, z2, x2, y1, z1, x1, y1, z1);
    }

    private static void face(PozoModel m, PozoModel.Cube c, String name, Matrix4f pose, Matrix3f nrm, VertexConsumer vc,
                             int light, int overlay, float nx, float ny, float nz, float... p) {
        float[] uv = c.uv.get(name);
        if (uv == null) return;
        float u1 = uv[0] / m.texW, v1 = uv[1] / m.texH, u2 = uv[2] / m.texW, v2 = uv[3] / m.texH;
        vtx(vc, pose, nrm, p[0], p[1], p[2], u1, v1, light, overlay, nx, ny, nz);
        vtx(vc, pose, nrm, p[9], p[10], p[11], u1, v2, light, overlay, nx, ny, nz);
        vtx(vc, pose, nrm, p[6], p[7], p[8], u2, v2, light, overlay, nx, ny, nz);
        vtx(vc, pose, nrm, p[3], p[4], p[5], u2, v1, light, overlay, nx, ny, nz);
    }

    private static void vtx(VertexConsumer vc, Matrix4f pose, Matrix3f nrm, float x, float y, float z, float u, float v,
                            int light, int overlay, float nx, float ny, float nz) {
        vc.vertex(pose, x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(overlay).uv2(light).normal(nrm, nx, ny, nz).endVertex();
    }
}
