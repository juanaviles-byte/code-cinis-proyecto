package com.codecinis.alchemy;

import com.codecinis.CodeCinis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/**
 * El matraz lanzado. Donde cae suelta su presión: golpea y empuja a lo que esté cerca, más cuanto más cargado iba. No rompe
 * ni quema nada, no toca a quien lo lanzó, a sus animales ni a los aldeanos, y no se guarda con el mundo.
 */
public final class FlaskEntity extends ThrowableItemProjectile {
    private int charged = Pressure.MIN_TICKS;

    public FlaskEntity(EntityType<? extends FlaskEntity> type, Level level) {
        super(type, level);
    }

    static void launch(ServerLevel level, Player owner, int charged) {
        FlaskEntity flask = new FlaskEntity(CodeCinis.FLASK_THROWN.get(), level);
        flask.setOwner(owner);
        flask.setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
        flask.charged = charged;
        flask.shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0, Pressure.speed(charged), 1);
        level.addFreshEntity(flask);
    }

    @Override
    protected Item getDefaultItem() {
        return CodeCinis.FLASK.get();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        float radius = Pressure.radius(charged);
        float damage = Pressure.damage(charged);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius))) {
            if (spares(target) || target.distanceToSqr(this) > radius * radius) {
                continue;
            }
            target.hurt(damageSources().thrown(this, getOwner()), damage);
            target.knockback(Pressure.knockback(charged), getX() - target.getX(), getZ() - target.getZ());
        }
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 6 + (int) (10 * Pressure.heat(charged)), radius * 0.3,
                0.2, radius * 0.3, 0.05);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8F, 0.9F);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5F, 1.2F);
        discard();
    }

    /** A quién no toca nunca: quien lo lanzó, los animales con dueño y la gente de las aldeas. */
    private boolean spares(LivingEntity target) {
        return target == getOwner() || target instanceof AbstractVillager
                || target instanceof OwnableEntity pet && pet.getOwnerUUID() != null;
    }
}
