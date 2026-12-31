package com.codecinis.mas;

import com.codecinis.core.partes.Partes;
import com.codecinis.maestro.Maestro;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.navigation.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Un cuerpo armado. Sigue y pelea por quien lo levanto. Uno por jugador. No se guarda con el mundo: vive en los datos de su dueño. */
public final class Levantado extends PathfinderMob implements OwnableEntity {
    private static final EntityDataAccessor<String> RECETA = SynchedEntityData.defineId(Levantado.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> HECHO = SynchedEntityData.defineId(Levantado.class, EntityDataSerializers.INT), RAYO = SynchedEntityData.defineId(Levantado.class, EntityDataSerializers.INT); private static final EntityDataAccessor<Float> ESCALA = SynchedEntityData.defineId(Levantado.class, EntityDataSerializers.FLOAT); private boolean prestado;
    private static final EntityDataAccessor<Boolean> QUIETO = SynchedEntityData.defineId(Levantado.class, EntityDataSerializers.BOOLEAN), CIERRA = SynchedEntityData.defineId(Levantado.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> BLOQUE = SynchedEntityData.defineId(Levantado.class, EntityDataSerializers.STRING);
    @Nullable UUID dueno; boolean pelea = true; private String[] r = new String[6]; private int lanza, embiste, rayo, cierra, muerde; private Vec3 puesto;
    /** Cuando se armo, para el dibujo. */
    public int nacio = -1;

    public Levantado(EntityType<? extends Levantado> t, Level l) { super(t, l); Arrays.fill(r, ""); setMaxUpStep(1); }
    static AttributeSupplier.Builder atributos() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, .24).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, 0); }
    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(RECETA, ""); entityData.define(HECHO, 0); entityData.define(RAYO, 0); entityData.define(QUIETO, false); entityData.define(CIERRA, false); entityData.define(BLOQUE, ""); entityData.define(ESCALA, 1F); }

    void arma(ServerPlayer p, String[] receta, Partes.Hecho h, String bloque, float vida) {
        dueno = p.getUUID(); r = receta.clone(); entityData.set(RECETA, Partes.junta(r)); entityData.set(HECHO, h.ordinal()); entityData.set(BLOQUE, bloque);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Partes.vida(r)); getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(Partes.dano(r)); getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Partes.velocidad(r)); getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(Partes.rasgo(r, "firme") ? .9 : 0);
        setHealth(Math.max(1, vida)); if (Partes.rasgo(r, "trepa")) navigation = new WallClimberNavigation(this, level()); setPathfindingMalus(net.minecraft.world.level.pathfinder.BlockPathTypes.LAVA, -1); setPathfindingMalus(net.minecraft.world.level.pathfinder.BlockPathTypes.DANGER_FIRE, 16); setPersistenceRequired(); setCustomNameVisible(false);
    }
    /** El traje de alguien, afuera por un rato. No es un cuerpo de la mesa: no presta corazones ni se guarda. */
    public void prestado(ServerPlayer p, String[] receta, float vida, float dano, float escala, Partes.Hecho h) { arma(p, receta, h, "", vida); prestado = true; entityData.set(ESCALA, escala); refreshDimensions(); getAttribute(Attributes.MAX_HEALTH).setBaseValue(vida); getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(dano); getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(Partes.velocidad(receta)); getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(.2); setHealth(vida); }
    public float escala() { return entityData.get(ESCALA); }
    @Override public EntityDimensions getDimensions(Pose q) { return super.getDimensions(q).scale(escala()); }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> d) { super.onSyncedDataUpdated(d); if (ESCALA.equals(d)) refreshDimensions(); }
    public String[] receta() { return Partes.separa(entityData.get(RECETA)); }
    public Partes.Hecho hecho() { return Partes.Hecho.values()[Math.floorMod(entityData.get(HECHO), Partes.Hecho.values().length)]; }
    public String bloque() { return entityData.get(BLOQUE); }
    public boolean quieto() { return entityData.get(QUIETO); }
    public boolean cerrado() { return entityData.get(CIERRA); }
    public int apunta() { return entityData.get(RAYO); }
    public void quieto(boolean q) { entityData.set(QUIETO, q); puesto = q ? position() : null; getNavigation().stop(); }
    @Override @Nullable public UUID getOwnerUUID() { return dueno; }
    @Nullable private ServerPlayer suyo() { return dueno != null && level() instanceof ServerLevel l ? l.getServer().getPlayerList().getPlayer(dueno) : null; }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this) { @Override public boolean canUse() { return !tiene("nada") && super.canUse(); } });
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true) {
            @Override protected double getAttackReachSqr(LivingEntity v) { return tiene("largo") ? 12 : super.getAttackReachSqr(v) + 1; }
            @Override public boolean canUse() { return !quieto() || getTarget() != null && distanceToSqr(getTarget()) < 12 ? super.canUse() : false; }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, .7) { @Override public boolean canUse() { return !quieto() && getTarget() == null && super.canUse(); } });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8)); goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }
    private boolean tiene(String q) { return Partes.rasgo(r, q); }

    @Override public void tick() {
        super.tick(); if (level().isClientSide) { if (nacio < 0) nacio = tickCount; return; }
        ServerPlayer p = suyo(); if (p == null || p.level() != level() || !p.isAlive()) return;
        double lejos = distanceToSqr(p); LivingEntity q = getTarget();
        if (q != null && (!q.isAlive() || !pelea || q.distanceToSqr(p) > 900 || !Maestro.enemigo(q, p))) setTarget(q = null);
        // A quien ataca su dueño, a quien lo ataca, o lo primero que se ve.
        if (pelea && tickCount % 10 == 0 && q == null) {
            LivingEntity a = p.getLastHurtMob(), b = p.getLastHurtByMob(); if (Maestro.enemigo(b, p) && b.distanceToSqr(this) < 576) setTarget(b); else if (Maestro.enemigo(a, p) && a.distanceToSqr(this) < 576 && p.tickCount - p.getLastHurtMobTimestamp() < 200) setTarget(a);
            else { double radio = tiene("mira") ? 24 : 9; LivingEntity m = null; double d = radio * radio; for (LivingEntity x : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radio, 6, radio), x -> Maestro.enemigo(x, p) && !(x instanceof NeutralMob n && x instanceof Mob k && k.getTarget() == null) && x.distanceToSqr(p) < 400)) if (distanceToSqr(x) < d && hasLineOfSight(x)) { d = distanceToSqr(x); m = x; } setTarget(m); }
        }
        if (quieto()) { if (q == null && puesto != null && distanceToSqr(puesto) > 3 && tickCount % 20 == 0) getNavigation().moveTo(puesto.x, puesto.y, puesto.z, 1); }
        else if (q == null) {
            if (lejos > (tiene("aparece") ? 100 : 576) && p.onGround()) { salta(p); lejos = 0; }
            else if (lejos > 20 && tickCount % 8 == 0) getNavigation().moveTo(p, lejos > 100 ? 1.35 : 1.1);
        } else if (lejos > 1600) { setTarget(null); salta(p); }
        // La lava no se lo lleva: sale y aparece al lado de su dueño.
        if (isInLava() && tickCount % 10 == 0) { clearFire(); salta(p); }
        if (tiene("nada")) { setAirSupply(getMaxAirSupply()); if (isInWater() && q != null) setDeltaMovement(getDeltaMovement().add(q.position().subtract(position()).normalize().scale(.045))); else if (isInWater() && lejos > 16) setDeltaMovement(getDeltaMovement().add(p.position().subtract(position()).normalize().scale(.04))); }
        if (tiene("vuela")) { resetFallDistance(); if (!onGround() && getDeltaMovement().y < -.12) setDeltaMovement(getDeltaMovement().multiply(1, .7, 1)); if (q != null && onGround() && distanceToSqr(q) > 20 && random.nextInt(20) == 0) { Vec3 v = q.position().subtract(position()).normalize(); setDeltaMovement(v.x * .8, .62, v.z * .8); suena(SoundEvents.PHANTOM_FLAP, 1); } }
        if (tiene("carga") && tickCount % 10 == 0 && !Partes.rasgo(r, Partes.ESPALDA).isEmpty() && !tiene("vuela")) for (ItemEntity i : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(6), i -> !i.hasPickUpDelay())) { i.setPos(p.getX(), p.getY() + .3, p.getZ()); break; }
        if (q != null) conLaCabeza((ServerLevel) level(), p, q); else entityData.set(RAYO, 0);
        if (cierra > 0 && --cierra == 0) entityData.set(CIERRA, false);
        if (tickCount % 100 == 0 && q == null && getHealth() < getMaxHealth()) heal(1);
        if (tickCount % 20 == 0 && !prestado) Costura.anota(p, this);
    }
    private void salta(ServerPlayer p) { for (int i = 0; i < 10; i++) { BlockPos b = p.blockPosition().offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2); if (level().noCollision(this, getDimensions(getPose()).makeBoundingBox(b.getX() + .5, b.getY(), b.getZ() + .5)) && level().getBlockState(b.below()).isSolidRender(level(), b.below())) { pixeles(30); teleportTo(b.getX() + .5, b.getY(), b.getZ() + .5); getNavigation().stop(); pixeles(30); suena(SoundEvents.ENDERMAN_TELEPORT, 1.4F); return; } } }
    public void pixeles(int n) { if (level() instanceof ServerLevel l) l.sendParticles(new DustParticleOptions(color(hecho()), 1), getX(), getY() + 1, getZ(), n, .3, .6, .3, 0); }
    static org.joml.Vector3f color(Partes.Hecho h) { return switch (h) { case CARNE -> new org.joml.Vector3f(.62F, .22F, .24F); case BLOQUE -> new org.joml.Vector3f(.6F, .6F, .62F); case SOMBRA -> new org.joml.Vector3f(.35F, .22F, .5F); case LUZ -> new org.joml.Vector3f(.8F, .95F, 1); case METAL -> new org.joml.Vector3f(1, .6F, .2F); case HONGO -> new org.joml.Vector3f(.85F, .7F, .4F); }; }
    private void suena(SoundEvent e, float t) { level().playSound(null, blockPosition(), e, SoundSource.NEUTRAL, .7F, t); }

    private void conLaCabeza(ServerLevel l, ServerPlayer p, LivingEntity q) {
        double d = distanceToSqr(q); boolean ve = hasLineOfSight(q); String c = Partes.rasgo(r, Partes.CABEZA);
        if (c.equals("embiste") && --embiste <= 0 && d > 6 && d < 80 && onGround() && ve) { embiste = 90; Vec3 v = q.position().subtract(position()).normalize(); setDeltaMovement(v.x * 1.15, .25, v.z * 1.15); suena(SoundEvents.RAVAGER_ROAR, 1.6F); }
        if (c.equals("embiste") && embiste > 72 && d < 6) { embiste = 72; dana(q, 4); q.knockback(1.1, getX() - q.getX(), getZ() - q.getZ()); suena(SoundEvents.PLAYER_ATTACK_KNOCKBACK, .8F); }
        if (c.equals("fuego") && --rayo <= 0 && ve && d < 200) { rayo = 60; suena(SoundEvents.BLAZE_SHOOT, 1); Vec3 a = getEyePosition(), b = q.getEyePosition(); for (int i = 0; i < 12; i++) { Vec3 v = a.lerp(b, i / 12.0); l.sendParticles(ParticleTypes.SMALL_FLAME, v.x, v.y, v.z, 2, .06, .06, .06, 0); } dana(q, 4); q.setSecondsOnFire(3); }
        if (c.equals("rayo")) { if (ve && d < 260) { if (--rayo <= 0) { rayo = 110; entityData.set(RAYO, 0); Vec3 a = getEyePosition(), b = q.getEyePosition(); for (int i = 0; i < 24; i++) { Vec3 v = a.lerp(b, i / 24.0); l.sendParticles(new DustParticleOptions(new org.joml.Vector3f(.6F, .95F, .9F), 1), v.x, v.y, v.z, 1, 0, 0, 0, 0); } dana(q, 6); suena(SoundEvents.GUARDIAN_ATTACK, 1.4F); } else if (rayo == 40) { entityData.set(RAYO, q.getId()); suena(SoundEvents.BEACON_POWER_SELECT, 1.8F); } } else entityData.set(RAYO, 0); }
        if (tiene("lanza") && --lanza <= 0 && ve && d > 9 && d < 260) { lanza = 30; suena(SoundEvents.SKELETON_AMBIENT, 1.5F); swing(InteractionHand.MAIN_HAND); Vec3 a = getEyePosition(), b = q.getEyePosition(); for (int i = 0; i < 10; i++) { Vec3 v = a.lerp(b, i / 10.0); l.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BONE)), v.x, v.y, v.z, 1, 0, 0, 0, 0); } dana(q, 2.5F); }
    }
    private boolean dana(LivingEntity q, float n) { ServerPlayer p = suyo(); q.invulnerableTime = 0; return q.hurt(damageSources().mobAttack(this), n) && p != null; }

    @Override public boolean doHurtTarget(Entity e) {
        boolean si = super.doHurtTarget(e); swing(random.nextBoolean() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND); if (!si || !(e instanceof LivingEntity q)) return si;
        suena(SoundEvents.PLAYER_ATTACK_STRONG, .7F); if (tiene("frena")) q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1)); if (tiene("marchita")) q.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0)); if (tiene("levanta") && tickCount - muerde > 70) { muerde = tickCount; q.setDeltaMovement(q.getDeltaMovement().add(0, .5, 0)); q.hurtMarked = true; } if (tiene("veneno")) q.addEffect(new MobEffectInstance(MobEffects.POISON, 70, 0));
        if (tiene("come") && !q.isAlive()) { heal(4); suena(SoundEvents.GENERIC_EAT, .7F); } return true;
    }
    @Override public boolean hurt(DamageSource s, float n) {
        ServerPlayer p = suyo(); Entity a = s.getEntity();
        // Ni su dueño ni lo que dispara lo lastima.
        if (a != null && a.getUUID().equals(dueno) || a instanceof Player && p != null && a.isAlliedTo(p)) return false;
        if (s.is(DamageTypeTags.IS_FIRE) && s.getEntity() == null && isInLava()) return false; if (tiene("vuela") && s.is(DamageTypeTags.IS_FALL)) return false;
        String t = Partes.rasgo(r, Partes.TORSO); if (t.equals("husk") && s.is(DamageTypeTags.IS_FIRE)) n *= .5F; if (cierra > 0) n *= .3F;
        boolean si = super.hurt(s, n); if (si && level() instanceof ServerLevel l) { pixeles(8); if (a instanceof LivingEntity q && q != this) { if (t.equals("slime")) q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1)); if (t.equals("magma_cube")) q.setSecondsOnFire(3); if (q instanceof Mob m && (t.equals("iron_golem") || t.equals("ravager") || t.equals("hoglin"))) m.setTarget(this); } if (t.equals("shulker") && cierra == 0 && getHealth() < getMaxHealth() * .35F && isAlive()) { cierra = 80; entityData.set(CIERRA, true); suena(SoundEvents.SHULKER_CLOSE, .8F); } }
        return si;
    }
    @Override public void die(DamageSource s) {
        ServerPlayer p = suyo(); if (level() instanceof ServerLevel l) { pixeles(60); if (Partes.rasgo(r, Partes.TORSO).equals("creeper")) { l.explode(this, getX(), getY() + .5, getZ(), 2, Level.ExplosionInteraction.NONE); com.codecinis.terreno.Impacto.golpea(l, position(), 4, p, 0xFF5A2C); } if (p != null) { if (prestado) com.codecinis.metal.cartas.Baraja.cae(p, this); else Costura.cae(p, this); } }
        super.die(s);
    }
    @Override public boolean isAlliedTo(Entity e) { ServerPlayer p = suyo(); return e.getUUID().equals(dueno) || e instanceof OwnableEntity o && dueno != null && dueno.equals(o.getOwnerUUID()) || super.isAlliedTo(e) || p != null && p.isAlliedTo(e); }
    @Override public boolean onClimbable() { return tiene("trepa") && horizontalCollision || super.onClimbable(); }
    @Override public boolean canBreatheUnderwater() { return tiene("nada"); }
    @Override protected InteractionResult mobInteract(Player p, InteractionHand m) {
        if (!p.getUUID().equals(dueno) || prestado) return InteractionResult.PASS;
        if (!level().isClientSide && m == InteractionHand.MAIN_HAND && p instanceof ServerPlayer s) { if (tiene("carga") && Partes.rasgo(r, Partes.PATAS).equals("carga") && !p.isShiftKeyDown()) p.startRiding(this); else { CompoundTag t = new CompoundTag(); t.putString("cual", "rueda_cuerpo"); com.codecinis.hilo.Hilo.a(s, "abre", t); } }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    @Override @Nullable public LivingEntity getControllingPassenger() { return getFirstPassenger() instanceof Player p && p.getUUID().equals(dueno) ? p : null; }
    @Override protected Vec3 getRiddenInput(Player p, Vec3 v) { return new Vec3(p.xxa * .5, 0, p.zza > 0 ? p.zza : p.zza * .3); }
    @Override protected float getRiddenSpeed(Player p) { return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * .8F; }
    @Override protected void tickRidden(Player p, Vec3 v) { super.tickRidden(p, v); setRot(p.getYRot(), p.getXRot() * .5F); yRotO = yBodyRot = yHeadRot = getYRot(); }
    @Override public double getPassengersRidingOffset() { return 1.35; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override protected boolean shouldDropLoot() { return false; }
    @Override public boolean shouldBeSaved() { return false; }
    @Override protected SoundEvent getAmbientSound() { return switch (hecho()) { case METAL -> SoundEvents.CHAIN_STEP; case SOMBRA -> SoundEvents.SOUL_ESCAPE; case LUZ -> SoundEvents.AMETHYST_BLOCK_CHIME; case BLOQUE -> SoundEvents.STONE_STEP; default -> SoundEvents.SKELETON_STEP; }; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return hecho() == Partes.Hecho.METAL ? SoundEvents.IRON_GOLEM_HURT : SoundEvents.ZOMBIE_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SKELETON_DEATH; }
}
