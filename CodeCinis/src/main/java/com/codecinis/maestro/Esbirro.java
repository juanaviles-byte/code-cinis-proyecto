package com.codecinis.maestro;

import com.codecinis.core.micelio.Ramas;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * El cuerpo de un esbirro. No se guarda nunca: lo que vale es su {@link Ficha}. Si el cuerpo desaparece por lo que sea, otro
 * mod, un trozo de mundo que se descarga, {@link Maestro} pone otro. Si alguna vez sobrara uno, se va solo.
 *
 * <p>Un solo tipo para todos los esbirros, ahora y después: la etapa, el hongo y lo que hace son datos.
 */
public final class Esbirro extends PathfinderMob {
    /** Cómo está. Viaja al dibujo. */
    public static final int DE_PIE = 0, ESCONDIDO = 1, CAIDO = 2;
    private static final EntityDataAccessor<Byte> ESTADO = SynchedEntityData.defineId(Esbirro.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> ETAPA = SynchedEntityData.defineId(Esbirro.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> HONGO = SynchedEntityData.defineId(Esbirro.class, EntityDataSerializers.BYTE);
    /** Cuánto se ve de grande. Viaja al dibujo. */
    private static final EntityDataAccessor<Byte> PORTE = SynchedEntityData.defineId(Esbirro.class, EntityDataSerializers.BYTE);
    /** Lo más lejos de su jugador que pelea o espera. Pasado eso aparece a su lado. */
    static final double LEJOS = 20, LEJOS_ESPERANDO = 48;

    @Nullable private UUID dueno;
    private int ficha;
    private int descanso, sinLlegar;
    /** A quién no pudo alcanzar: no insiste hasta que le manden otra cosa. */
    private int inalcanzable = -1;
    /** Cuándo se escondió, y si ya lo hizo en esta pelea. */
    long escondidoDesde;
    boolean yaSeEscondio;
    /** Cuándo pegó o le pegaron por última vez. */
    long pelea = -Maestro.PELEA;
    /** Donde le dijeron que esperara. No se guarda: al volver a entrar, sigue a su jugador. */
    @Nullable BlockPos puesto;

    public Esbirro(EntityType<? extends Esbirro> tipo, Level nivel) {
        super(tipo, nivel);
        xpReward = 0;
        setPersistenceRequired();
        setMaxUpStep(1);
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, .32).add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.FOLLOW_RANGE, 32);
    }

    /** Le da el cuerpo que dice su ficha. */
    void viste(ServerPlayer p, Ficha f) {
        dueno = p.getUUID();
        ficha = f.id;
        entityData.set(HONGO, (byte) Hongo.junta(f.hongo, f.otro));
        crece(f);
        setHealth(f.caido() ? 1 : f.vida);
        estado(f.caido() ? CAIDO : DE_PIE);
    }

    void crece(Ficha f) {
        entityData.set(ETAPA, (byte) f.etapa);
        entityData.set(PORTE, (byte) f.porte);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(f.vidaEntera());
        refreshDimensions();
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ESTADO, (byte) 0);
        entityData.define(ETAPA, (byte) 0);
        entityData.define(HONGO, (byte) 0);
        entityData.define(PORTE, (byte) 0);
    }

    public int estado() { return entityData.get(ESTADO); }
    public int etapa() { return entityData.get(ETAPA); }
    public int hongo() { return Hongo.manda(entityData.get(HONGO)); }
    /** Con su compañía, si es una mezcla: lo que mira el dibujo. */
    public int mezcla() { return entityData.get(HONGO); }
    public int porte() { return entityData.get(PORTE); }
    int ficha() { return ficha; }
    @Nullable public UUID dueno() { return dueno; }

    void estado(int e) {
        entityData.set(ESTADO, (byte) e);
        if (e != DE_PIE) {
            setTarget(null);
            getNavigation().stop();
        }
        refreshDimensions();
    }

    @Nullable ServerPlayer amo() { return dueno == null || level().getServer() == null ? null : level().getServer().getPlayerList().getPlayer(dueno); }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> d) {
        super.onSyncedDataUpdated(d);
        if (ESTADO.equals(d) || ETAPA.equals(d) || PORTE.equals(d)) refreshDimensions();
    }

    @Override public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions d = HongosGrandes.cuerpo(etapa(), porte());
        return estado() == DE_PIE ? d : EntityDimensions.scalable(d.width, d.height * .5F);
    }

    @Override protected float getStandingEyeHeight(Pose pose, EntityDimensions d) { return d.height * .6F; }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Pelea());
        goalSelector.addGoal(2, new Trae());
        goalSelector.addGoal(3, new Sigue());
    }

    @Override public void tick() {
        // Un cuerpo que su Maestro no reconoce sobra: se va antes de hacer nada.
        if (!level().isClientSide && !Maestro.reconoce(this)) {
            discard();
            return;
        }
        super.tick();
        if (level().isClientSide || isRemoved()) return;
        // La lava y el fuego no se lo llevan: sale y vuelve donde estaba parado, o junto a su jugador.
        if (isInLava() && tickCount % 5 == 0) { clearFire(); ServerPlayer q = amo(); if (puesto != null) teleportTo(puesto.getX() + .5, puesto.getY(), puesto.getZ() + .5); else if (q != null) Maestro.alLado(q, this); }
        if (descanso > 0) descanso--;
        if (estado() != DE_PIE) return;
        ServerPlayer p = amo();
        if (p != null && (tickCount + getId()) % 10 == 0) {
            LivingEntity q = Maestro.objetivo(p, this);
            if (q != null && q.getId() == inalcanzable) q = null;
            if (q != getTarget()) {
                setTarget(q);
                sinLlegar = 0;
            }
        }
    }

    /** Le mandaron algo: vuelve a intentar con todos. */
    void olvidaLoInalcanzable() { inalcanzable = -1; }

    private void pega(LivingEntity q) {
        ServerPlayer p = amo();
        if (p == null || !Maestro.enemigo(q, p)) {
            setTarget(null);
            return;
        }
        Ficha f = Maestro.ficha(this);
        if (f == null) return;
        float[] n = f.numeros();
        descanso = Math.round(n[2] * 20);
        swing(InteractionHand.MAIN_HAND);
        float dano = n[1] * Maestro.fuerza(p);
        // Las esporas de los golpes de su jugador: con una pega la mitad más y sana medio corazón.
        if (Maestro.come(p, this, q)) {
            dano *= 1.5F;
            heal(1);
            playSound(SoundEvents.GENERIC_EAT, .4F, 1.7F);
            // Verde: sanar. Tres puntos, una vez.
            if (level() instanceof ServerLevel l) l.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight(), getZ(), 3, .2, .1, .2, 0);
        }
        // Su golpe vale completo, y no le quita el suyo al jugador: Minecraft ignora los golpes seguidos más débiles.
        int antes = q.invulnerableTime;
        LivingEntity ofendia = q.getLastHurtByMob();
        q.invulnerableTime = 0;
        q.hurt(damageSources().mobAttack(this), dano);
        q.invulnerableTime = antes;
        pelea = level().getGameTime();
        Maestro.pego(p, this, q);
        // Atrae cerca de la mitad de los golpes; un Brote, menos.
        if (q instanceof Mob m && q.isAlive()) {
            if (random.nextFloat() < n[3] * .5F) {
                // A un jefe no se le cambia el blanco.
                if (q.canChangeDimensions()) m.setTarget(this);
            } else {
                // Si no, sigue con quien estaba: Minecraft lo haría volverse contra el último que le pegó.
                q.setLastHurtByMob(ofendia == this || ofendia == null && m.getTarget() == p ? p : ofendia);
            }
        }
    }

    // ---------------------------------------------------------------- lo que le pasa

    /** Nada de su jugador ni de otro jugador lo hiere, ni las caídas, ni quedar dentro de un bloque. Caído, nada. */
    @Override public boolean isInvulnerableTo(DamageSource s) {
        return estado() == CAIDO || s.is(net.minecraft.tags.DamageTypeTags.IS_FIRE) || s.getEntity() instanceof Player || s.getEntity() instanceof Esbirro || s.is(net.minecraft.tags.DamageTypeTags.IS_FALL)
                || s.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || s.is(net.minecraft.world.damagesource.DamageTypes.CRAMMING) || super.isInvulnerableTo(s);
    }

    @Override public void die(DamageSource s) { if (!level().isClientSide) Maestro.cae(this); }
    /** Otro mod pudo dejarlo sin vida sin golpearlo: cae igual que siempre. */
    @Override protected void tickDeath() { if (!level().isClientSide) Maestro.cae(this); }
    @Override protected void onBelowWorld() { if (!level().isClientSide) Maestro.alVacio(this); }

    @Override public boolean canAttack(LivingEntity q) {
        ServerPlayer p = amo();
        return p != null && Maestro.enemigo(q, p) && super.canAttack(q);
    }
    /** Escondido o caído, los enemigos no lo buscan. */
    @Override public boolean canBeSeenAsEnemy() { return estado() == DE_PIE && super.canBeSeenAsEnemy(); }

    // ---------------------------------------------------------------- lo que no hace

    @Override public boolean shouldBeSaved() { return false; }
    @Override public void addAdditionalSaveData(CompoundTag t) { }
    @Override protected boolean shouldDropLoot() { return false; }
    @Override public boolean shouldDropExperience() { return false; }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canBeLeashed(Player p) { return false; }
    @Override protected boolean canRide(Entity e) { return false; }
    @Override public boolean canChangeDimensions() { return false; }
    @Override public boolean canPickUpLoot() { return false; }
    /** No estorba: ni empuja, ni tapa la mira de quien juega. Las flechas sí le llegan. */
    @Override public boolean isPushable() { return false; }
    @Override protected void pushEntities() { }
    @Override public boolean isPickable() { return level().isClientSide && estado() == DE_PIE && SE_TOCA.getAsBoolean(); }
    /** Con comida o un brebaje en la mano, el que juega si le puede apuntar: es para darselo. Lo contesta su propio juego. */
    public static java.util.function.BooleanSupplier SE_TOCA = () -> false;
    @Override public boolean canBeHitByProjectile() { return isAlive() && estado() == DE_PIE; }
    /** No come de la barra: el hambre que pega un monstruo no le hace nada y solo dejaría puntos girando. */
    @Override public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance e) { return e.getEffect() != net.minecraft.world.effect.MobEffects.HUNGER && super.canBeAffected(e); }
    @Override public boolean canBreatheUnderwater() { return true; }
    @Override public boolean causeFallDamage(float a, float b, DamageSource s) { return false; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.FUNGUS_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.FUNGUS_BREAK; }
    @Override protected void playStepSound(BlockPos b, net.minecraft.world.level.block.state.BlockState s) { playSound(SoundEvents.FUNGUS_STEP, .1F, 1.6F); }

    // ---------------------------------------------------------------- lo que hace solo

    private final class Pelea extends Goal {
        private int busca;
        Pelea() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return estado() == DE_PIE && getTarget() != null && getTarget().isAlive(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            LivingEntity q = getTarget();
            if (q == null) return;
            getLookControl().setLookAt(q, 30, 30);
            double al = getBbWidth() + q.getBbWidth() / 2 + .9, d = distanceToSqr(q.getX(), Math.max(q.getY(), Math.min(getY(), q.getY() + q.getBbHeight())), q.getZ());
            if (d < al * al && getSensing().hasLineOfSight(q)) {
                sinLlegar = 0;
                getNavigation().stop();
                if (descanso <= 0) pega(q);
            } else {
                if (--busca <= 0) {
                    busca = 8;
                    getNavigation().moveTo(q, 1.25);
                }
                // Vuela o está donde no llega: a los seis segundos lo deja.
                if (++sinLlegar > 120) {
                    inalcanzable = q.getId();
                    sinLlegar = 0;
                    setTarget(null);
                }
            }
        }
    }

    /** Busca: trae a los pies de su jugador lo que quedó en el suelo. Lo mueve; no lo toma ni lo copia. */
    private final class Trae extends Goal {
        private static final double RADIO = 12;
        private static final int RINDE = 600, INTENTA = 100;
        /** A los que no pudo llegar esta vez. */
        private final java.util.Set<Integer> deja = new java.util.HashSet<>();
        @Nullable private ItemEntity va;
        private int busca, lleva, desde;
        Trae() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() {
            Ficha f = Maestro.ficha(Esbirro.this);
            return estado() == DE_PIE && getTarget() == null && f != null && f.orden == Ficha.BUSCA;
        }
        @Override public void start() { busca = lleva = 0; va = null; deja.clear(); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void tick() {
            ServerPlayer p = amo();
            Ficha f = Maestro.ficha(Esbirro.this);
            if (p == null || f == null) return;
            lleva++;
            if (va != null && (!va.isAlive() || va.level() != level() || va.distanceToSqr(p) < 6)) va = null;
            if (va != null && lleva - desde > INTENTA) {
                deja.add(va.getId());
                va = null;
                busca = 0;
            }
            if (--busca <= 0) {
                busca = 20;
                if (va == null) {
                    List<ItemEntity> l = level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(RADIO, 4, RADIO), o -> o.isAlive() && !deja.contains(o.getId()) && !o.hasPickUpDelay() && o.distanceToSqr(p) >= 6 && !o.getItem().isEmpty());
                    double mejor = Double.MAX_VALUE;
                    for (ItemEntity o : l) if (distanceToSqr(o) < mejor) {
                        mejor = distanceToSqr(o);
                        va = o;
                        desde = lleva;
                    }
                }
                if (va == null || lleva > RINDE) {
                    // No queda nada, o tardó demasiado: vuelve a lo de siempre.
                    f.orden = Ficha.SIGUE;
                    return;
                }
                getNavigation().moveTo(va, 1.3);
            }
            if (va == null) return;
            getLookControl().setLookAt(va, 30, 30);
            if (distanceToSqr(va) < 1.7) {
                va.teleportTo(p.getX(), p.getY() + .2, p.getZ());
                va.setDeltaMovement(0, 0, 0);
                playSound(SoundEvents.ITEM_PICKUP, .3F, 1.6F);
                va = null;
                busca = 5;
            }
        }
    }

    private final class Sigue extends Goal {
        private int busca;
        Sigue() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return estado() == DE_PIE && getTarget() == null && amo() != null; }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            ServerPlayer p = amo();
            if (p == null) return;
            getLookControl().setLookAt(p, 10, 20);
            // Las metas corren un tick de cada dos.
            if (--busca > 0) return;
            busca = 5;
            if (puesto != null) {
                if (distanceToSqr(puesto.getX() + .5, puesto.getY(), puesto.getZ() + .5) > 2) getNavigation().moveTo(puesto.getX() + .5, puesto.getY(), puesto.getZ() + .5, 1.15);
                else getNavigation().stop();
            } else {
                // Cada uno a su lado: así no caminan uno dentro del otro.
                double a = ficha * 2.1, x = p.getX() + Math.cos(a) * 1.8, z = p.getZ() + Math.sin(a) * 1.8, d = distanceToSqr(p);
                if (d > 100) getNavigation().moveTo(p, 1.45);
                else if (d > 9) { if (!getNavigation().moveTo(x, p.getY(), z, d > 64 ? 1.45 : 1.15)) getNavigation().moveTo(p, 1.15); }
                else if (distanceToSqr(x, getY(), z) < .6) getNavigation().stop();
            }
        }
    }
}
