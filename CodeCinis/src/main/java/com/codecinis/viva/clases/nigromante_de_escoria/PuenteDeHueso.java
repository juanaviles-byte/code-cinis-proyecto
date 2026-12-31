package com.codecinis.viva.clases.nigromante_de_escoria;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;

/** Restos que cierran un hueco: no se rompe, no deja nada y se va solo. Su hora queda anotada en el mundo, aunque se cierre el juego. */
public final class PuenteDeHueso extends Block {
    /** Su lugar en la fila: se cae primero el que se puso primero. */
    public static final IntegerProperty TURNO = IntegerProperty.create("turno", 0, 7);
    private static final int DURA = 160, ENTRE = 5;

    public PuenteDeHueso() {
        super(Properties.of().strength(-1, 3600000).noLootTable().sound(SoundType.BONE_BLOCK).pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, t) -> false));
        registerDefaultState(stateDefinition.any().setValue(TURNO, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(TURNO); }

    @Override
    public void onPlace(BlockState s, Level l, BlockPos p, BlockState antes, boolean mueve) { l.scheduleTick(p, this, DURA + s.getValue(TURNO) * ENTRE); }

    @Override
    public void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
        l.removeBlock(p, false);
        l.playSound(null, p, SoundEvents.BONE_BLOCK_BREAK, SoundSource.BLOCKS, .7F, .8F + s.getValue(TURNO) * .05F);
    }
}
