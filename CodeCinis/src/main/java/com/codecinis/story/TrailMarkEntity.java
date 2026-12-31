package com.codecinis.story;

import com.codecinis.CodeCinis;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Una marca del rastro: un punto del mundo que suelta un poco de polvo y espera a su jugador. No agrega bloques ni
 * estructuras. Cuando el jugador llega a tres bloques, el libro anota lo que encontró y la marca desaparece. Mira dos veces
 * por segundo, y solo a su jugador.
 */
public final class TrailMarkEntity extends Entity {
    /** 1 huellas con polvo gris, 2 la orilla revuelta de un arroyo, 3 un mechón de pelo en una corteza. */
    private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(TrailMarkEntity.class, EntityDataSerializers.BYTE);
    private static final double FOUND_AT = 3;
    @Nullable
    private UUID owner;

    public TrailMarkEntity(EntityType<? extends TrailMarkEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void place(ServerLevel level, ServerPlayer player, int kind, BlockPos pos) {
        TrailMarkEntity mark = new TrailMarkEntity(CodeCinis.TRAIL_MARK.get(), level);
        mark.owner = player.getUUID();
        mark.entityData.set(KIND, (byte) kind);
        mark.setPos(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5);
        level.addFreshEntity(mark);
    }

    public int kind() {
        return entityData.get(KIND);
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, (byte) 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (tickCount % 6 == 0) {
                dust();
            }
            return;
        }
        if ((tickCount + getId()) % 10 != 0) {
            return;
        }
        Player player = owner == null ? null : level().getPlayerByUUID(owner);
        if (owner == null || player instanceof ServerPlayer known && !Missions.followsTrail(known)) {
            discard();
        } else if (player instanceof ServerPlayer known && distanceTo(known) <= FOUND_AT) {
            Missions.onTrailMark(known, kind());
            discard();
        }
    }

    /** Polvo gris para las huellas y el pelo; gotas para la orilla. */
    private void dust() {
        double x = getX() + (random.nextDouble() - 0.5) * 0.9;
        double z = getZ() + (random.nextDouble() - 0.5) * 0.9;
        if (kind() == 2) {
            level().addParticle(ParticleTypes.SPLASH, x, getY() + 0.1, z, 0, 0.02, 0);
        } else {
            level().addParticle(ParticleTypes.ASH, x, getY() + (kind() == 3 ? 1.1 : 0.15), z, 0, 0, 0);
            level().addParticle(ParticleTypes.WHITE_ASH, x, getY() + (kind() == 3 ? 1.0 : 0.1), z, 0, 0, 0);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(KIND, tag.getByte("k"));
        owner = tag.hasUUID("o") ? tag.getUUID("o") : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putByte("k", (byte) kind());
        if (owner != null) {
            tag.putUUID("o", owner);
        }
    }
}
