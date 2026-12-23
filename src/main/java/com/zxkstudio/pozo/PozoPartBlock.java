package com.zxkstudio.pozo;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Uno de los 8 bloques invisibles que rodean al centro del pozo (el pozo ocupa 3x3). */
public class PozoPartBlock extends Block {
    /** Posicion de esta parte respecto al centro: dx-1, dz-1 (0..2, el centro seria 1,1). */
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 2);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 2);

    public PozoPartBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.GOLD)
                .strength(3.0f, 6.0f)
                .sound(SoundType.METAL)
                .noOcclusion()
                .noLootTable()
                .pushReaction(PushReaction.BLOCK)
                .lightLevel(s -> 8));
        registerDefaultState(stateDefinition.any().setValue(DX, 1).setValue(DZ, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DZ);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return PozoBlock.SHAPE;
    }

    public static BlockPos centerOf(BlockState state, BlockPos pos) {
        return pos.offset(1 - state.getValue(DX), 0, 1 - state.getValue(DZ));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        BlockPos center = centerOf(state, pos);
        BlockState cs = level.getBlockState(center);
        if (cs.getBlock() instanceof PozoBlock) {
            return cs.use(level, player, hand, new BlockHitResult(hit.getLocation(), hit.getDirection(), center, hit.isInside()));
        }
        return InteractionResult.PASS;
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos center = centerOf(state, pos);
        if (!level.isClientSide && level.getBlockState(center).getBlock() instanceof PozoBlock) {
            level.destroyBlock(center, !player.isCreative(), player);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            BlockPos center = centerOf(state, pos);
            if (level.getBlockState(center).getBlock() instanceof PozoBlock) {
                level.destroyBlock(center, true);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
