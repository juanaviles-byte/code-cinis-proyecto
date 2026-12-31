package com.codecinis.viva.clases.vigia_del_horizonte;

import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** La flecha del juego, con rumbo. Solo le pega a quien puede, no se recoge y no se guarda con el mundo. */
public final class Flecha extends Arrow {
    private final Predicate<Entity> vale;
    private final Consumer<LivingEntity> pega;
    @Nullable private final LivingEntity sigue;
    private int vive;

    public Flecha(ServerPlayer p, Vec3 rumbo, float rapidez, @Nullable LivingEntity sigue, Predicate<Entity> vale, Consumer<LivingEntity> pega) {
        super(p.level(), p);
        this.vale = vale;
        this.pega = pega;
        this.sigue = sigue;
        pickup = Pickup.DISALLOWED;
        shoot(rumbo.x, rumbo.y, rumbo.z, rapidez, 0);
        p.level().addFreshEntity(this);
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override protected boolean canHitEntity(Entity q) { return vale.test(q) && super.canHitEntity(q); }
    @Override protected ItemStack getPickupItem() { return ItemStack.EMPTY; }

    @Override
    public void tick() {
        if (++vive > 100) { discard(); return; }
        if (sigue != null && sigue.isAlive() && !inGround && sigue.level() == level()) {
            Vec3 v = getDeltaMovement(), a = sigue.getBoundingBox().getCenter().subtract(position()).normalize();
            double k = v.length();
            setDeltaMovement(v.normalize().scale(.7).add(a.scale(.45)).normalize().scale(k));
        }
        super.tick();
    }

    @Override
    protected void onHitEntity(EntityHitResult h) {
        if (!(h.getEntity() instanceof LivingEntity q)) return;
        pega.accept(q);
        discard();
    }
}
