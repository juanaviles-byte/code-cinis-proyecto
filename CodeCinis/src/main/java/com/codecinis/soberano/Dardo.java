package com.codecinis.soberano;

import java.util.Comparator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import org.jetbrains.annotations.Nullable;

/** Lo que vuela: el perno, que queda clavado y sirve de puerta, y la costilla del esqueleto corrupto. No se guarda. */
public final class Dardo extends Projectile {
    private static final EntityDataAccessor<Boolean> COSTILLA = SynchedEntityData.defineId(Dardo.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CLAVADO = SynchedEntityData.defineId(Dardo.class, EntityDataSerializers.BOOLEAN);
    public static final int DURA = 600, PERNOS = 3;
    private float dano;

    public Dardo(EntityType<? extends Dardo> tipo, Level nivel) { super(tipo, nivel); }

    static Dardo costilla(Corrupto c, LivingEntity q, float dano) {
        Dardo d = Formas.DARDO.get().create(c.level());
        d.entityData.set(COSTILLA, true);
        d.setOwner(c);
        d.dano = dano;
        d.setPos(c.getX(), c.getY(.65), c.getZ());
        d.dispara(q.getBoundingBox().getCenter().subtract(d.position()), 1.4);
        return d;
    }

    private void dispara(Vec3 v, double rapidez) {
        setDeltaMovement(v.normalize().scale(rapidez));
        apunta(v);
        yRotO = getYRot();
        xRotO = getXRot();
    }

    private void apunta(Vec3 v) {
        setYRot((float) Math.toDegrees(Math.atan2(v.x, v.z)));
        setXRot((float) Math.toDegrees(Math.atan2(v.y, v.horizontalDistance())));
    }

    @Override protected void defineSynchedData() {
        entityData.define(COSTILLA, false);
        entityData.define(CLAVADO, false);
    }

    public boolean costilla() { return entityData.get(COSTILLA); }
    public boolean clavado() { return entityData.get(CLAVADO); }

    @Override public void tick() {
        super.tick();
        if (!level().isClientSide && (tickCount > (costilla() ? 60 : DURA) || getOwner() == null)) {
            discard();
            return;
        }
        if (clavado()) return;
        Vec3 v = getDeltaMovement();
        HitResult h = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
        if (h.getType() != HitResult.Type.MISS && !level().isClientSide) onHit(h);
        if (isRemoved() || clavado()) return;
        setPos(position().add(v));
        setDeltaMovement(v.add(0, costilla() ? -.02 : -.03, 0));
        apunta(getDeltaMovement());
    }

    @Override protected boolean canHitEntity(Entity q) {
        Entity d = getOwner();
        return Soberano.enemigo(q, d instanceof Corrupto c ? c.amo() : d);
    }

    @Override protected void onHitEntity(EntityHitResult h) {
        Entity d = getOwner();
        h.getEntity().hurt(d instanceof Corrupto c ? damageSources().mobProjectile(this, c) : damageSources().thrown(this, d), dano);
        if (costilla()) discard();
        else {
            // Atraviesa al primero y se clava en el suelo, a sus pies.
            Vec3 a = h.getEntity().position().add(0, .3, 0);
            BlockHitResult b = level().clip(new net.minecraft.world.level.ClipContext(a, a.subtract(0, 4, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
            if (b.getType() == HitResult.Type.MISS) discard(); else clava(b.getLocation());
        }
    }

    @Override protected void onHitBlock(BlockHitResult h) {
        if (costilla()) discard(); else clava(h.getLocation());
    }

    private void clava(Vec3 p) {
        setPos(p);
        setDeltaMovement(Vec3.ZERO);
        entityData.set(CLAVADO, true);
        if (level() instanceof ServerLevel l) Soberano.granos(l, p, .6, .4, 10);
        Soberano.suena(this, SoundEvents.ANVIL_LAND, .25F, 1.7F);
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override protected void readAdditionalSaveData(CompoundTag t) { }
    @Override protected void addAdditionalSaveData(CompoundTag t) { }
}
