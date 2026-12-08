package com.zxkstudio.fogata;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * Fogata del campamento militar. Es una {@link CampfireBlock} vanilla (mismas propiedades lit / waterlogged,
 * luz 15, quema al pisarla, se apaga con pala o agua y se enciende con mechero), asi que los mods de
 * temperatura que reconocen hogueras la tratan igual. No cocina comida.
 */
public class FogataBlock extends CampfireBlock {
    public FogataBlock() {
        super(true, 1, BlockBehaviour.Properties.of()
                .mapColor(MapColor.PODZOL)
                .strength(2.0f)
                .sound(SoundType.WOOD)
                .lightLevel(s -> s.getValue(CampfireBlock.LIT) ? 15 : 0)
                .noOcclusion()
                .ignitedByLava());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FogataBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return null; // el humo y las llamas son parte del modelo
    }
}
