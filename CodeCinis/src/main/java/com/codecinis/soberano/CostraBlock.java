package com.codecinis.soberano;

import com.codecinis.core.soberano.Propios;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;

/**
 * La placa que deja la Costra sobre un bloque: sólida, no se rompe, no deja nada y se va sola. Su hora de irse queda anotada
 * en el mundo, así que también se va si el juego se cerró mientras tanto. Es terca: las cuatro placas no se van juntas.
 */
public final class CostraBlock extends Block {
    /** El lugar de esta placa entre las cuatro: las de más arriba aguantan un poco más. */
    public static final IntegerProperty TURNO = IntegerProperty.create("turno", 0, 3);
    private static final int ENTRE = 8;

    public CostraBlock() {
        super(Properties.of().strength(-1, 3600000).noLootTable().sound(SoundType.STONE).lightLevel(s -> 7).pushReaction(PushReaction.BLOCK)
                .isValidSpawn((s, l, p, t) -> false));
        registerDefaultState(stateDefinition.any().setValue(TURNO, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(TURNO); }

    @Override
    public void onPlace(BlockState s, Level l, BlockPos p, BlockState antes, boolean mueve) {
        l.scheduleTick(p, this, Propios.COSTRA_DURA + s.getValue(TURNO) * ENTRE);
    }

    @Override
    public void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
        l.removeBlock(p, false);
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACK_CONCRETE_POWDER.defaultBlockState()), p.getX() + .5, p.getY() + .5, p.getZ() + .5, 14, .3, .3, .3, .02);
        l.playSound(null, p, SoundEvents.SAND_FALL, SoundSource.BLOCKS, .6F, .6F);
    }
}
