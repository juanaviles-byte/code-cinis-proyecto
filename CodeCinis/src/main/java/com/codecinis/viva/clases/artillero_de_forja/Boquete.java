package com.codecinis.viva.clases.artillero_de_forja;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * El hueco que abre el tiro. Guarda adentro el bloque que había y lo repone solo; la hora de cerrarse queda anotada en el mundo, así
 * que también se cierra si el juego se apagó mientras tanto. {@code forceSolidOn}: sin eso, el agua entra y se lleva lo guardado. No se rompe, no deja nada y nadie puede poner algo en su lugar.
 */
public final class Boquete extends BaseEntityBlock {
    public static final int DURA = 160;

    public Boquete() { super(Properties.of().strength(-1, 3600000).noLootTable().noCollission().forceSolidOn().noOcclusion().pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, t) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)); }

    @Override public RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Shapes.empty(); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new Guarda(p, s); }

    @Override
    public void tick(BlockState s, ServerLevel l, BlockPos p, RandomSource r) {
        // Con alguien adentro, espera: nunca encierra a nadie.
        if (!l.getEntitiesOfClass(LivingEntity.class, new AABB(p)).isEmpty()) {
            l.scheduleTick(p, this, 10);
            return;
        }
        BlockState antes = l.getBlockEntity(p) instanceof Guarda g ? g.antes : null;
        if (antes == null) l.removeBlock(p, false);
        else {
            l.setBlock(p, antes, 3);
            l.playSound(null, p, antes.getSoundType().getPlaceSound(), SoundSource.BLOCKS, .8F, .8F);
        }
    }

    public static final class Guarda extends BlockEntity {
        @Nullable BlockState antes;

        public Guarda(BlockPos p, BlockState s) { super(Piezas.GUARDA.get(), p, s); }

        public void guarda(BlockState s) { antes = s; setChanged(); }

        @Override protected void saveAdditional(CompoundTag t) { super.saveAdditional(t); if (antes != null) t.put("antes", NbtUtils.writeBlockState(antes)); }

        @Override
        public void load(CompoundTag t) {
            super.load(t);
            if (t.contains("antes")) antes = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), t.getCompound("antes"));
        }
    }
}
