package com.codecinis.soberano;

import com.codecinis.core.soberano.Especie;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Una invocación corrupta: sale del suelo, pelea unos segundos y se deshace. No se guarda, no suelta nada, no da experiencia
 * y nadie la domina. Una sola clase para todas las especies; cambian el dibujo, la caja y el puesto.
 */
public final class Corrupto extends PathfinderMob {
    private static final EntityDataAccessor<Byte> ESPECIE = SynchedEntityData.defineId(Corrupto.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> GOLPEA = SynchedEntityData.defineId(Corrupto.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> EXTRA = SynchedEntityData.defineId(Corrupto.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PIEZA = SynchedEntityData.defineId(Corrupto.class, EntityDataSerializers.INT);
    /** Ticks que tarda en salir del suelo. En ese rato no ataca. */
    public static final int SALE = 12;

    @Nullable private UUID dueno;
    private float fuerza = 1;
    private int descanso, golpe;
    /** Lo que copia de su dueño al salir, y los ticks de más que le dio la costra. No se guardan. */
    private int copia;
    /** De 0 a 1 mientras pega: lo usa el dibujo. */
    public float pega, pegaAntes;

    public Corrupto(EntityType<? extends Corrupto> tipo, Level nivel) {
        super(tipo, nivel);
        xpReward = 0;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder atributos() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 13).add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.ATTACK_DAMAGE, 1).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.KNOCKBACK_RESISTANCE, .4);
    }

    /** Lo hace salir donde le toca a su puesto. Nulo si no cabe. */
    @Nullable
    static Corrupto de(ServerPlayer p, Especie e, float fuerza) {
        ServerLevel l = (ServerLevel) p.level();
        Corrupto c = Formas.CORRUPTO.get().create(l);
        if (c == null) return null;
        c.entityData.set(ESPECIE, (byte) e.ordinal());
        c.refreshDimensions();
        Vec3 m = p.getViewVector(1).multiply(1, 0, 1).normalize(), lado = new Vec3(-m.z, 0, m.x);
        double s = p.getRandom().nextBoolean() ? 1 : -1;
        Vec3 pos = switch (e.puesto()) {
            case MURO -> p.position().add(m.scale(3));
            case FILO -> p.position().add(m.scale(2.2)).add(lado.scale(2 * s));
            case TIRADOR -> p.position().add(m.scale(-.5)).add(lado.scale(1.8 * s));
        };
        BlockPos b = Soberano.piso(l, pos, c.getDimensions(Pose.STANDING));
        if (b == null) b = Soberano.piso(l, p.position(), c.getDimensions(Pose.STANDING));
        if (b == null) return null;
        c.moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, p.getYRot(), 0);
        c.yBodyRot = c.yHeadRot = p.getYRot();
        c.dueno = p.getUUID();
        c.fuerza = fuerza;
        c.getAttribute(Attributes.MAX_HEALTH).setBaseValue(e.vida());
        c.setHealth(e.vida());
        c.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(e.puesto() == Especie.Puesto.FILO ? .38 : .28);
        l.addFreshEntity(c);
        Soberano.granos(l, c.position(), c.getBbWidth(), .6, 26);
        Soberano.suena(c, SoundEvents.SAND_BREAK, .8F, .6F);
        return c;
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ESPECIE, (byte) 0);
        entityData.define(GOLPEA, false);
        entityData.define(EXTRA, 0);
        entityData.define(PIEZA, 0);
    }

    /** Sale empuñando una pieza prestada: pega un poco más y se le ve la silueta. La pieza de verdad sigue guardada con su dueño. */
    void empuna(float cuanto, int silueta) {
        fuerza *= cuanto;
        entityData.set(PIEZA, silueta);
    }

    /** La silueta de lo que empuña, o cero. */
    public int pieza() { return entityData.get(PIEZA); }

    /** Los ticks de más que le dio la costra. Quien lo dibuja los necesita para no hundirlo antes de tiempo. */
    public int extra() { return entityData.get(EXTRA); }

    public Especie especie() { return Especie.de(entityData.get(ESPECIE)); }
    @Nullable public UUID dueno() { return dueno; }
    @Nullable ServerPlayer amo() { return dueno == null || level().getServer() == null ? null : level().getServer().getPlayerList().getPlayer(dueno); }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> d) {
        super.onSyncedDataUpdated(d);
        if (ESPECIE.equals(d)) refreshDimensions();
    }

    @Override public EntityDimensions getDimensions(Pose pose) {
        return switch (especie()) {
            case ZOMBI -> EntityDimensions.scalable(.9F, 1.95F);
            case ESQUELETO -> EntityDimensions.scalable(.6F, 1.99F);
            case ARANA -> EntityDimensions.scalable(1.3F, .9F);
        };
    }

    @Override protected float getStandingEyeHeight(Pose pose, EntityDimensions d) { return d.height * .85F; }

    /** 1 salta, 2 se agacha. */
    void copia(int gesto) { copia = gesto; }

    /** La costra lo blinda una sola vez: más vida, más golpe y más tiempo. Falso si ya la llevaba. */
    boolean blinda(int ticks) {
        if (extra() > 0) return false;
        entityData.set(EXTRA, ticks);
        fuerza *= com.codecinis.core.soberano.Propios.COSTRA_FUERZA;
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(getMaxHealth() + com.codecinis.core.soberano.Propios.COSTRA_VIDA);
        heal(com.codecinis.core.soberano.Propios.COSTRA_VIDA);
        return true;
    }

    void ordena(LivingEntity q) { if (Soberano.enemigo(q, amo())) setTarget(q); }

    @Override protected void registerGoals() {
        goalSelector.addGoal(1, new Pelea());
        goalSelector.addGoal(2, new Sigue());
    }

    @Override public void tick() {
        super.tick();
        pegaAntes = pega;
        if (level().isClientSide) {
            pega = entityData.get(GOLPEA) ? Math.min(1, pega + .25F) : Math.max(0, pega - .14F);
            return;
        }
        if (golpe > 0 && --golpe == 0) entityData.set(GOLPEA, false);
        if (descanso > 0) descanso--;
        ServerPlayer p = amo();
        // Sin su dueño, demasiado lejos o de más: se deshace. La cuenta exacta del tiempo la lleva la Corte.
        if (copia > 0 && tickCount > SALE) {
            // Recién llamado, a veces repite lo último que hizo su dueño antes de ponerse a trabajar.
            if (copia == 1 && tickCount == SALE + 2) getJumpControl().jump();
            if (copia == 2) setPose(tickCount < SALE + 18 ? Pose.CROUCHING : Pose.STANDING);
            if (tickCount >= SALE + 18) copia = 0;
        }
        if (p == null || p.level() != level() || distanceToSqr(p) > 40 * 40 || tickCount > especie().dura() + 40 + extra()) {
            deshace(null);
            return;
        }
        if (tickCount % 10 == 0 && tickCount > SALE && (getTarget() == null || !Soberano.enemigo(getTarget(), p))) {
            var c = Soberano.cerca(p, especie().puesto() == Especie.Puesto.MURO ? 7 : 14);
            setTarget(c.isEmpty() ? null : c.get(especie().puesto() == Especie.Puesto.FILO ? c.size() - 1 : 0));
        }
        // El Muro se hace notar: quien va por el jugador y pasa cerca, a veces cambia de idea.
        if (especie().puesto() == Especie.Puesto.MURO && tickCount % 20 == 0 && tickCount > SALE) {
            for (LivingEntity q : Soberano.cerca(p, 8)) if (q instanceof Mob m && m.getTarget() == p && m.distanceToSqr(this) < 16 && getRandom().nextFloat() < .58F) m.setTarget(this);
        }
    }

    private void pega(LivingEntity q) {
        Especie e = especie();
        descanso = e.cada();
        entityData.set(GOLPEA, true);
        golpe = 5;
        getLookControl().setLookAt(q);
        if (e.puesto() == Especie.Puesto.TIRADOR) {
            level().addFreshEntity(Dardo.costilla(this, q, e.dano() * fuerza));
            if (!com.codecinis.sonido.Sonidos.suena(this, "clase.soberano_de_la_sima.dardo")) Soberano.suena(this, SoundEvents.SKELETON_SHOOT, .7F, .7F);
            return;
        }
        q.hurt(damageSources().mobAttack(this), e.dano() * fuerza);
        if (e.puesto() == Especie.Puesto.MURO) {
            // Barre: alcanza también a los de al lado, por la mitad, y los empuja.
            for (LivingEntity o : Soberano.cerca(this, 2.6)) {
                if (o != q) o.hurt(damageSources().mobAttack(this), e.dano() * fuerza * .5F);
                o.knockback(.45, getX() - o.getX(), getZ() - o.getZ());
            }
        }
    }

    /** Vuelve a ser arena. Si se da un punto, los granos van hacia allá. */
    void deshace(@Nullable Vec3 hacia) {
        if (isRemoved()) return;
        if (level() instanceof ServerLevel l) {
            Soberano.granos(l, position(), getBbWidth(), getBbHeight(), 30);
            if (hacia != null) for (int i = 1; i < 6; i++) Soberano.granos(l, position().lerp(hacia, i / 6.0), .4, 1.2, 6);
            Soberano.suena(this, SoundEvents.SAND_FALL, .8F, .7F);
        }
        Soberano.cayo(dueno, getId());
        discard();
    }

    @Override public void die(DamageSource s) { if (!level().isClientSide) deshace(null); }
    @Override public boolean hurt(DamageSource s, float n) {
        Entity q = s.getEntity();
        return !(tickCount < SALE) && !(q instanceof Corrupto) && !(q != null && q.getUUID().equals(dueno)) && super.hurt(s, n);
    }

    @Override public boolean shouldBeSaved() { return false; }
    @Override public void addAdditionalSaveData(CompoundTag t) { }
    @Override protected boolean shouldDropLoot() { return false; }
    @Override public boolean shouldDropExperience() { return false; }
    @Override public boolean canBeLeashed(net.minecraft.world.entity.player.Player p) { return false; }
    @Override public boolean isPushable() { return tickCount > SALE; }
    @Override public boolean causeFallDamage(float a, float b, DamageSource s) { return false; }
    @Override protected boolean canRide(Entity e) { return false; }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.SAND_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SAND_BREAK; }

    private final class Pelea extends Goal {
        private int busca;
        Pelea() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return getTarget() != null && getTarget().isAlive() && tickCount > SALE && copia == 0; }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { getNavigation().stop(); }
        @Override public void tick() {
            LivingEntity q = getTarget();
            if (q == null) return;
            getLookControl().setLookAt(q, 30, 30);
            boolean lejos = especie().puesto() == Especie.Puesto.TIRADOR;
            double d = distanceToSqr(q), al = lejos ? 16 * 16 : Math.pow(getBbWidth() * 1.3 + q.getBbWidth() + .7, 2);
            boolean ve = getSensing().hasLineOfSight(q);
            if (d < al && ve) {
                getNavigation().stop();
                if (descanso <= 0) pega(q);
            } else if (--busca <= 0) {
                busca = 8;
                getNavigation().moveTo(q, 1.15);
            }
        }
    }

    /** Sin pelea, acompaña desde su puesto. */
    private final class Sigue extends Goal {
        private int busca;
        Sigue() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return getTarget() == null && tickCount > SALE && amo() != null && copia == 0; }
        @Override public void tick() {
            ServerPlayer p = amo();
            if (p == null) return;
            getLookControl().setLookAt(p, 10, 20);
            if (--busca <= 0) {
                busca = 10;
                if (distanceToSqr(p) > 16) getNavigation().moveTo(p, 1.1); else getNavigation().stop();
            }
        }
    }
}
