package com.codecinis.maestro;

import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** Uno de los suyos que echo raices. Es un bloque con dibujo, no una criatura. Al sacarlo, vuelve a andar. */
public final class AbueloBlock extends BaseEntityBlock {
    private static final VoxelShape FORMA = Block.box(2, 0, 2, 14, 24, 14);
    public AbueloBlock() { super(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(3, 1200).sound(SoundType.FUNGUS).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK).lightLevel(s -> 5)); }
    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return FORMA; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new AbueloEntidad(p, s); }
    @Override public InteractionResult use(BlockState s, Level l, BlockPos b, Player quien, InteractionHand mano, BlockHitResult h) {
        if (mano != InteractionHand.MAIN_HAND) return InteractionResult.PASS; if (l.isClientSide) return InteractionResult.SUCCESS; if (!(quien instanceof ServerPlayer p) || !Maestro.es(p) || !Red.suyo(p, b)) return InteractionResult.CONSUME;
        Red.cuenta(p); com.codecinis.lugares.Lugares.cuenta(p); net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag(); t.putString("cual", "red"); com.codecinis.hilo.Hilo.a(p, "abre", t); l.playSound(null, b, net.minecraft.sounds.SoundEvents.FUNGUS_HIT, net.minecraft.sounds.SoundSource.BLOCKS, 1, .7F); return InteractionResult.CONSUME;
    }
    /** Solo su jugador lo puede sacar. */
    @Override public float getDestroyProgress(BlockState s, Player p, BlockGetter l, BlockPos b) { return l.getBlockEntity(b) instanceof AbueloEntidad a && !a.es(p.getUUID()) ? 0 : super.getDestroyProgress(s, p, l, b); }
    @Override public void onRemove(BlockState s, Level l, BlockPos b, BlockState n, boolean mueve) { if (!s.is(n.getBlock()) && l instanceof ServerLevel w && l.getBlockEntity(b) instanceof AbueloEntidad a) a.suelta(w); super.onRemove(s, l, b, n, mueve); }
    @Override public void animateTick(BlockState s, Level l, BlockPos b, RandomSource r) { if (l.getBlockEntity(b) instanceof AbueloEntidad a) a.respira(r); }
}
