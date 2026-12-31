package com.codecinis.magic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * La luz de Candil: ilumina, no estorba y se puede construir encima. {@link CandleLights} la quita; por si el juego se
 * cierra de golpe, el mundo guarda además su hora de apagarse.
 */
public final class CandleLightBlock extends Block implements net.minecraft.world.level.block.EntityBlock {
    public CandleLightBlock() {
        super(Properties.of().replaceable().noCollission().instabreak().noLootTable()
                .lightLevel(state -> state.getValue(CandleLights.WEAK) ? 8 : 14).pushReaction(PushReaction.DESTROY));
        registerDefaultState(stateDefinition.any().setValue(CandleLights.WEAK, false));
    }

    @Override
    protected void createBlockStateDefinition(
            net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CandleLights.WEAK);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        level.scheduleTick(pos, this, CandleLights.LIFETIME);
        if (level.getBlockEntity(pos) instanceof CandleLightBlockEntity light) {
            light.setBorn(level.getGameTime());
        }
    }

    @Override
    public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CandleLightBlockEntity(pos, state);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Puede ser el aviso de una luz anterior en este mismo lugar: la de ahora tiene su propio tiempo.
        long left = CandleLights.ticksLeft(level, pos);
        if (left > 0) {
            level.scheduleTick(pos, this, (int) left);
        } else {
            level.removeBlock(pos, false);
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1;
    }
}
