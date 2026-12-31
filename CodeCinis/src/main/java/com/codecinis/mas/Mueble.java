package com.codecinis.mas;

import com.codecinis.hilo.Hilo;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Un mueble que abre el libro en su capitulo. No guarda nada: todo es de quien lo usa. */
public final class Mueble extends HorizontalDirectionalBlock {
    private static final VoxelShape FORMA = Block.box(1, 0, 1, 15, 15, 15);
    /** A cuantos bloques sigue valiendo lo que solo se hace en el mueble. */
    private static final int CERCA = 6;
    public final String capitulo;

    Mueble(String capitulo, Properties p) { super(p); this.capitulo = capitulo; registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()); }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORMA; }

    @Override public InteractionResult use(BlockState s, Level l, BlockPos b, Player p, InteractionHand m, BlockHitResult h) {
        if (p instanceof ServerPlayer sp) {
            CompoundTag t = new CompoundTag(); t.putString("cual", capitulo); Hilo.a(sp, "abre", t);
            l.playSound(null, b, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1, .8F);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }

    /** Si tiene ese mueble al lado. */
    static boolean cerca(ServerPlayer p, Block cual) { for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-CERCA, -2, -CERCA), p.blockPosition().offset(CERCA, 3, CERCA))) if (com.codecinis.mas.Cargado.esta(p.level(), b) && p.level().getBlockState(b).is(cual)) return true; return false; }
}
