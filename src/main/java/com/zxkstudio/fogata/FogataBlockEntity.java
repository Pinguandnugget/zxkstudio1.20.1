package com.zxkstudio.fogata;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Solo existe para dibujar el modelo animado. */
public class FogataBlockEntity extends BlockEntity {
    /** Solo cliente: si en el ultimo dibujado estaba encendida, y en que tick se apago (-1 = no se vio apagarse). */
    public boolean wasLit;
    public long dowsedAt = -1;

    public FogataBlockEntity(BlockPos pos, BlockState state) {
        super(FogataRegistry.BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public AABB getRenderBoundingBox() {
        // el campamento mide unos 19x6x19 bloques alrededor del bloque central
        return new AABB(worldPosition).inflate(10.0, 0.0, 10.0).expandTowards(0, 6.0, 0);
    }
}
