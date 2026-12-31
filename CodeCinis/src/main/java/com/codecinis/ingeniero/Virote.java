package com.codecinis.ingeniero;

import com.codecinis.soberano.Soberano;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * El virote de la ballesta: un pedazo de piel que vuela derecho, hiere a uno y se deshace. No se recoge, no se guarda, no
 * toca los bloques y vive medio segundo.
 */
public final class Virote extends Projectile {
    static final double RAPIDEZ = 2.2;
    static final int VIDA = 10;

    /** Los virotes que salieron juntos: calientan el arma una sola vez, con el primero que acierta. */
    static final class Andanada {
        final int cada;
        final float calienta;
        private boolean conto;

        Andanada(int cada, float calienta) {
            this.cada = cada;
            this.calienta = calienta;
        }

        boolean primera() {
            boolean si = !conto;
            conto = true;
            return si;
        }
    }

    private float dano;
    private Andanada andanada;

    public Virote(EntityType<? extends Virote> tipo, Level nivel) {
        super(tipo, nivel);
        setNoGravity(true);
    }

    static void sale(ServerPlayer p, Vec3 desde, Vec3 hacia, float dano, Andanada andanada) {
        Virote v = FormasIngeniero.VIROTE.get().create(p.level());
        if (v == null) return;
        v.setOwner(p);
        v.dano = dano;
        v.andanada = andanada;
        v.setPos(desde);
        v.setDeltaMovement(hacia.normalize().scale(RAPIDEZ));
        v.apunta();
        v.yRotO = v.getYRot();
        v.xRotO = v.getXRot();
        p.level().addFreshEntity(v);
    }

    private void apunta() {
        Vec3 v = getDeltaMovement();
        setYRot((float) Math.toDegrees(Math.atan2(v.x, v.z)));
        setXRot((float) Math.toDegrees(Math.atan2(v.y, v.horizontalDistance())));
    }

    @Override protected void defineSynchedData() { }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide) {
            if (tickCount > VIDA || getOwner() == null) {
                discard();
                return;
            }
            // Alguien pegado al jugador queda dentro del punto de salida, y desde adentro la línea no lo encuentra.
            if (tickCount == 1) for (LivingEntity q : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(.3), this::canHitEntity)) {
                onHit(new EntityHitResult(q));
                return;
            }
            HitResult h = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
            if (h.getType() != HitResult.Type.MISS) {
                onHit(h);
                return;
            }
        }
        setPos(position().add(getDeltaMovement()));
        apunta();
    }

    @Override protected boolean canHitEntity(Entity q) { return Soberano.enemigo(q, getOwner()); }

    @Override protected void onHitEntity(EntityHitResult h) {
        Entity d = getOwner();
        if (h.getEntity().hurt(damageSources().thrown(this, d), dano) && d instanceof ServerPlayer p && andanada != null && andanada.primera()) Ingeniero.llego(p, andanada);
        deshace(h.getEntity().getBoundingBox().getCenter());
    }

    /** Sin avisarle al bloque: así no aprieta blancos ni rompe flores. */
    @Override protected void onHitBlock(BlockHitResult h) { deshace(h.getLocation()); }

    private void deshace(Vec3 p) {
        if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 3, .1, .1, .1, .1);
        level().playSound(null, p.x, p.y, p.z, SoundEvents.CROSSBOW_HIT, SoundSource.PLAYERS, .4F, 1.5F);
        discard();
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(CompoundTag t) { }
    @Override protected void addAdditionalSaveData(CompoundTag t) { }
}
