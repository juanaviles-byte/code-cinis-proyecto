package com.codecinis.metal.vivo;

import com.codecinis.metal.core.Cuerpo6;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** El traje, cuando pelea solo. Con receta es una criatura; sin ella, el traje de pie. No se guarda en el mundo. */
public final class Doble extends PathfinderMob {
    private static final EntityDataAccessor<String> RECETA = SynchedEntityData.defineId(Doble.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(Doble.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> GRANDE = SynchedEntityData.defineId(Doble.class, EntityDataSerializers.BOOLEAN);
    private UUID dueno; private Cuerpo6 cuerpo; private int queda;
    public Doble(EntityType<? extends Doble> t, Level l) { super(t, l); setPersistenceRequired(); xpReward = 0; }
    public static AttributeSupplier.Builder numeros() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.MOVEMENT_SPEED, .30).add(Attributes.ARMOR, 8).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.KNOCKBACK_RESISTANCE, .4); }
    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(RECETA, ""); entityData.define(COLOR, 0xE8E4DA); entityData.define(GRANDE, false); }
    public UUID dueno() { return dueno; } public String receta() { return entityData.get(RECETA); } public int color() { return entityData.get(COLOR); }
    private Player amo() { return dueno == null ? null : level().getPlayerByUUID(dueno); }

    /** Crece por un rato: el doble de alto, mas vida y mas golpe. */
    void crece(int ticks) { queda = ticks; entityData.set(GRANDE, true); refreshDimensions(); getAttribute(Attributes.MAX_HEALTH).setBaseValue(getMaxHealth() * 2.2); setHealth(getMaxHealth()); getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(getAttributeValue(Attributes.ATTACK_DAMAGE) + 5); getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1); setMaxUpStep(1.1F); }
    public float escala() { return entityData.get(GRANDE) ? 2 : 1; }
    @Override public EntityDimensions getDimensions(Pose q) { return super.getDimensions(q).scale(escala()); }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> d) { super.onSyncedDataUpdated(d); if (GRANDE.equals(d)) refreshDimensions(); }
    int nivel = 1; public String especie = "";
    void nace(ServerPlayer p, String r) { dueno = p.getUUID(); entityData.set(COLOR, Enjambre.de(p).color); viste(r); setHealth(getMaxHealth()); }
    void viste(String r) { float k = getHealth() / getMaxHealth(); entityData.set(RECETA, r); cuerpo = Cuerpo6.de(r); boolean si = cuerpo != null && cuerpo.existe(); getAttribute(Attributes.MAX_HEALTH).setBaseValue((si ? cuerpo.vida() : 24) * (1 + .15 * (nivel - 1))); getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(si ? cuerpo.dano() : 6); getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(si ? cuerpo.paso() : .30); setHealth(getMaxHealth() * k); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this)); goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        // Acompaña al costado, nunca pegado: asi no le tapa la vista a su amo.
        goalSelector.addGoal(4, new Goal() { { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); } @Override public boolean canUse() { Player p = amo(); return p != null && getTarget() == null && (distanceToSqr(p) > 49 || distanceToSqr(p) < 5); } @Override public boolean canContinueToUse() { Player p = amo(); return p != null && getTarget() == null && !getNavigation().isDone(); } @Override public void start() { va(); } @Override public void tick() { if (tickCount % 10 == 0) va(); } private void va() { Player p = amo(); if (p == null) return; var v = p.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, p.getYRot() + 100).scale(3.5)); if (!getNavigation().moveTo(v.x, v.y, v.z, 1.15)) getNavigation().moveTo(p, 1.15); } });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8)); goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) { @Override public boolean canUse() { return super.canUse() && bueno(getLastHurtByMob()); } });
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false, q -> q instanceof Enemy && bueno(q)));
    }
    private boolean bueno(LivingEntity q) { return q != null && q.isAlive() && !(q instanceof Player) && !(q instanceof Doble) && !(q instanceof TamableAnimal t && t.isTame()); }
    @Override public void aiStep() {
        updateSwingTime(); super.aiStep(); if (level().isClientSide) return; Player p = amo();
        if (p == null || !p.isAlive() || p.level() != level()) { discard(); return; }
        if (queda > 0 && --queda == 0) { Enjambre.pide((ServerPlayer) p, "vuelve"); return; }
        // Pelea contra quien pelea su amo.
        LivingEntity q = p.getLastHurtMob(); if (tickCount % 5 == 0 && bueno(q) && p.tickCount - p.getLastHurtMobTimestamp() < 100 && distanceToSqr(q) < 400 && !(q instanceof net.minecraft.world.entity.animal.Animal && !(q instanceof Enemy) && getTarget() != null)) setTarget(q);
        if (distanceToSqr(p) > 24 * 24) { moveTo(p.getX(), p.getY(), p.getZ(), getYRot(), 0); getNavigation().stop(); setTarget(null); }
        if (tickCount % 20 == 0) entityData.set(COLOR, Enjambre.de(p).color);
    }
    @Override public boolean onClimbable() { return cuerpo != null && cuerpo.trepa() && horizontalCollision || super.onClimbable(); }
    @Override public boolean causeFallDamage(float a, float b, DamageSource c) { return !(cuerpo != null && cuerpo.vuela()) && super.causeFallDamage(a * .5F, b, c); }
    @Override public boolean hurt(DamageSource s, float n) { return !(s.getEntity() instanceof Player p && p.getUUID().equals(dueno)) && super.hurt(s, n); }
    @Override public boolean isAlliedTo(Entity q) { return q instanceof Player p && p.getUUID().equals(dueno) || super.isAlliedTo(q); }
    @Override public void die(DamageSource s) { super.die(s); if (amo() instanceof ServerPlayer p) Enjambre.cayo(p, especie); }
    @Override public boolean shouldBeSaved() { return false; } @Override public boolean canBeLeashed(Player p) { return false; } @Override protected boolean shouldDropLoot() { return false; } @Override public boolean isPushable() { return true; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.IRON_GOLEM_HURT; } @Override protected SoundEvent getDeathSound() { return SoundEvents.CHAIN_BREAK; }
}
