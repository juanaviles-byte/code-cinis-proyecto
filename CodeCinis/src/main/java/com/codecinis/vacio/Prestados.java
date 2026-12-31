package com.codecinis.vacio;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.*;

/** Los dos bloques que dejan los Reversos. Se van solos, y su hora queda anotada en el mundo: tambien se van si el juego se cerro. */
final class Prestados {
    private Prestados() { }
    /** El puente: se pisa, no se rompe y no deja nada. */
    static final class Escarcha extends Block {
        Escarcha() { super(Properties.of().mapColor(MapColor.ICE).strength(-1, 3600000).noLootTable().friction(.8F).sound(SoundType.GLASS).noOcclusion().pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, b, t) -> false)); }
        @Override public void onPlace(BlockState s, Level l, BlockPos b, BlockState antes, boolean m) { l.scheduleTick(b, this, 200); }
        @Override public void tick(BlockState s, ServerLevel l, BlockPos b, RandomSource r) { l.removeBlock(b, false); l.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, Blocks.PACKED_ICE.defaultBlockState()), b.getX() + .5, b.getY() + .8, b.getZ() + .5, 8, .3, .1, .3, .02); }
    }
    /** La roca que se hizo a un lado. Guarda cual era y la devuelve cuando ya no hay nadie adentro. */
    static final class Apartada extends Block implements EntityBlock {
        Apartada() { super(Properties.of().mapColor(MapColor.NONE).strength(-1, 3600000).noLootTable().noCollission().forceSolidOn().noOcclusion().pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, b, t) -> false).isSuffocating((s, l, b) -> false).isViewBlocking((s, l, b) -> false)); }
        @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
        @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos b, CollisionContext c) { return Shapes.empty(); }
        @Override public BlockEntity newBlockEntity(BlockPos b, BlockState s) { return new Era(b, s); }
        @Override public void onPlace(BlockState s, Level l, BlockPos b, BlockState antes, boolean m) { l.scheduleTick(b, this, 100); }
        @Override public void tick(BlockState s, ServerLevel l, BlockPos b, RandomSource r) {
            if (!l.getEntitiesOfClass(LivingEntity.class, new AABB(b).inflate(.05)).isEmpty()) { l.scheduleTick(b, this, 10); return; }
            BlockState era = l.getBlockEntity(b) instanceof Era e ? e.era : Blocks.STONE.defaultBlockState(); l.setBlock(b, era, 3);
        }
    }
    static final class Era extends BlockEntity {
        BlockState era = Blocks.STONE.defaultBlockState();
        Era(BlockPos b, BlockState s) { super(ConectaVacio.ERA.get(), b, s); }
        @Override protected void saveAdditional(CompoundTag t) { super.saveAdditional(t); t.put("era", NbtUtils.writeBlockState(era)); }
        @Override public void load(CompoundTag t) { super.load(t); if (t.contains("era")) era = NbtUtils.readBlockState(net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(), t.getCompound("era")); }
    }
}
