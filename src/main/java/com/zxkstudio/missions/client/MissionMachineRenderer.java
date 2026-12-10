package com.zxkstudio.missions.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.zxkstudio.missions.MissionMachineBlock;
import com.zxkstudio.missions.MissionMachineBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Dibuja la maquina de informes animada: "reposo" en bucle y "procesando" (4 s) al canjear un informe. */
public class MissionMachineRenderer implements BlockEntityRenderer<MissionMachineBlockEntity> {
    private static final int FULL_BRIGHT = 0xF000F0;

    public MissionMachineRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(MissionMachineBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        Level level = be.getLevel();
        MachineModel model = MachineModel.get();
        if (level == null || model.roots.isEmpty()) return;

        long now = level.getGameTime();
        MachineModel.Anim anim;
        float t;
        float since = be.startTick < 0 ? -1f : (now - be.startTick + pt) / 20f;
        MachineModel.Anim proc = model.anims.get("procesando");
        if (since >= 0f && proc != null && since < proc.length) {
            anim = proc;
            t = since;
        } else {
            anim = model.anims.get("reposo");
            t = anim == null ? 0f : ((now % 80) + pt) / 20f % Math.max(0.01f, anim.length);
        }

        Direction dir = be.getBlockState().getValue(MissionMachineBlock.FACING);
        ps.pushPose();
        ps.translate(0.5, 0, 0.5);
        ps.mulPose(Axis.YP.rotationDegrees(180f - dir.toYRot()));      // el modelo mira al norte (-Z)
        ps.scale(1f / 16f, 1f / 16f, 1f / 16f);
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(MachineModel.TEXTURE));
        int lit = brightest(level, be.getBlockPos(), light);
        for (MachineModel.Node n : model.roots) node(model, anim, t, n, ps, vc, lit, overlay);
        ps.popPose();
    }

    /**
     * La luz en la propia posicion del bloque puede ser 0 (el bloque ocupa su celda) y el modelo, de 4x4 bloques,
     * salia todo negro salvo las partes con brillo. Se usa la luz mas clara entre el bloque y sus 6 vecinos.
     */
    private static int brightest(Level level, BlockPos pos, int own) {
        int sky = LightTexture.sky(own), blk = LightTexture.block(own);
        for (Direction d : Direction.values()) {
            int l = LevelRenderer.getLightColor(level, pos.relative(d));
            sky = Math.max(sky, LightTexture.sky(l));
            blk = Math.max(blk, LightTexture.block(l));
        }
        return LightTexture.pack(blk, sky);
    }

    private static void node(MachineModel m, MachineModel.Anim a, float t, MachineModel.Node n, PoseStack ps,
                             VertexConsumer vc, int light, int overlay) {
        float[] pos = MachineModel.sample(a, n.name, "position", t, 0f);
        float[] rot = MachineModel.sample(a, n.name, "rotation", t, 0f);
        float[] sc = MachineModel.sample(a, n.name, "scale", t, 1f);
        ps.pushPose();
        ps.translate(n.origin[0] + pos[0], n.origin[1] + pos[1], n.origin[2] + pos[2]);
        if (rot[2] != 0f) ps.mulPose(Axis.ZP.rotationDegrees(rot[2]));
        if (rot[1] != 0f) ps.mulPose(Axis.YP.rotationDegrees(rot[1]));
        if (rot[0] != 0f) ps.mulPose(Axis.XP.rotationDegrees(rot[0]));
        ps.scale(sc[0], sc[1], sc[2]);
        ps.translate(-n.origin[0], -n.origin[1], -n.origin[2]);

        int l = n.glow ? FULL_BRIGHT : light;
        if (sc[0] > 0.02f && sc[1] > 0.02f && sc[2] > 0.02f) {
            for (MachineModel.Cube c : n.cubes) cube(m, c, ps, vc, l, overlay);
        }
        for (MachineModel.Node ch : n.children) node(m, a, t, ch, ps, vc, light, overlay);
        ps.popPose();
    }

    private static void cube(MachineModel m, MachineModel.Cube c, PoseStack ps, VertexConsumer vc, int light, int overlay) {
        Matrix4f pose = ps.last().pose();
        Matrix3f nrm = ps.last().normal();
        float x1 = c.from[0], y1 = c.from[1], z1 = c.from[2], x2 = c.to[0], y2 = c.to[1], z2 = c.to[2];
        // cada cara: 4 esquinas (arriba-izq, arriba-der, abajo-der, abajo-izq) vistas desde fuera + normal
        face(m, c, "north", pose, nrm, vc, light, overlay, 0, 0, -1,
                x2, y2, z1, x1, y2, z1, x1, y1, z1, x2, y1, z1);
        face(m, c, "south", pose, nrm, vc, light, overlay, 0, 0, 1,
                x1, y2, z2, x2, y2, z2, x2, y1, z2, x1, y1, z2);
        face(m, c, "east", pose, nrm, vc, light, overlay, 1, 0, 0,
                x2, y2, z2, x2, y2, z1, x2, y1, z1, x2, y1, z2);
        face(m, c, "west", pose, nrm, vc, light, overlay, -1, 0, 0,
                x1, y2, z1, x1, y2, z2, x1, y1, z2, x1, y1, z1);
        face(m, c, "up", pose, nrm, vc, light, overlay, 0, 1, 0,
                x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2);
        face(m, c, "down", pose, nrm, vc, light, overlay, 0, -1, 0,
                x1, y1, z2, x2, y1, z2, x2, y1, z1, x1, y1, z1);
    }

    private static void face(MachineModel m, MachineModel.Cube c, String name, Matrix4f pose, Matrix3f nrm, VertexConsumer vc,
                             int light, int overlay, float nx, float ny, float nz, float... p) {
        float[] uv = c.uv.get(name);
        if (uv == null) return;
        float u1 = uv[0] / m.texW, v1 = uv[1] / m.texH, u2 = uv[2] / m.texW, v2 = uv[3] / m.texH;
        // orden antihorario visto desde fuera: arriba-izq, abajo-izq, abajo-der, arriba-der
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
