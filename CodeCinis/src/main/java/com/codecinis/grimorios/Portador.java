package com.codecinis.grimorios;

import com.codecinis.core.grimorios.*;
import com.codecinis.viva.Lista;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Alguien con su propio grimorio. Hay uno por clase en todo el mundo, siempre el mismo, y por eso lleva un numero fijo: asi la memoria
 * sabe de quien habla. Fuera de un duelo no hiere ni recibe dano. En un duelo lo mueve {@link Combate}.
 */
public final class Portador extends PathfinderMob {
    public static final int NADA = 0, CONJURA = 1, GUARDA = 2, RODILLAS = 3, SALUDA = 4;
    private static final EntityDataAccessor<Integer> CLASE = SynchedEntityData.defineId(Portador.class, EntityDataSerializers.INT), NIVEL = SynchedEntityData.defineId(Portador.class, EntityDataSerializers.INT), HACE = SynchedEntityData.defineId(Portador.class, EntityDataSerializers.INT);
    /** Hasta que dia se queda. */ int seVa = Integer.MAX_VALUE; @Nullable UUID busca, sigue; boolean tratado, reta; private int quieto, yendose, plantado;
    /** En el juego de quien mira: desde cuando hace lo que hace. */ public int desde; private int antes = -1;

    public Portador(EntityType<? extends Portador> t, Level l) { super(t, l); setMaxUpStep(1); setPathfindingMalus(BlockPathTypes.LAVA, -1); setPathfindingMalus(BlockPathTypes.DANGER_FIRE, 16); setPathfindingMalus(BlockPathTypes.WATER, 8); }
    static AttributeSupplier.Builder atributos() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, .35); }
    static UUID numero(int clase) { return UUID.nameUUIDFromBytes(("codecinis:portador:" + clase).getBytes(java.nio.charset.StandardCharsets.UTF_8)); }
    static Portador de(ServerLevel l, int clase, int nivel) { Portador p = new Portador(ConectaGrimorios.PORTADOR.get(), l); p.setUUID(numero(clase)); p.entityData.set(CLASE, clase); p.entityData.set(NIVEL, nivel); p.setItemSlot(EquipmentSlot.MAINHAND, com.codecinis.manos.Manos.suyo(clase)); p.setDropChance(EquipmentSlot.MAINHAND, 0); return p; }
    /** Sus magias, como bits. */
    public static int magias(int clase) { Lista l = Lista.de(clase); return l != null ? l.pilares : clase == 43 ? Magia.OFICIO.bit() | Magia.ALQUIMIA.bit() : 0; }
    public static Component titulo(int clase) { Lista l = Lista.de(clase); return l != null ? Component.literal(l.titulo) : Component.translatable("codecinis.clases.ingeniero"); }
    public int clase() { return entityData.get(CLASE); } public int nivel() { return entityData.get(NIVEL); } public int hace() { return entityData.get(HACE); } public void hace(int q) { if (hace() != q) entityData.set(HACE, q); }

    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(CLASE, 0); entityData.define(NIVEL, 0); entityData.define(HACE, 0); }
    @Override protected Component getTypeName() { return titulo(clase()); }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new RandomStrollGoal(this, .55, 400) { @Override public boolean canUse() { return libre() && plantado <= 0 && busca == null && sigue == null && super.canUse(); } @Override public boolean canContinueToUse() { return libre() && super.canContinueToUse(); } });
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12) { @Override public boolean canUse() { return libre() && super.canUse(); } }); goalSelector.addGoal(8, new RandomLookAroundGoal(this) { @Override public boolean canUse() { return libre() && super.canUse(); } });
    }
    /** Mientras alguien decide que decirle, no se pasea. */ void espera(int n) { plantado = Math.max(plantado, n); getNavigation().stop(); }
    boolean libre() { return !Combate.jugando(getUUID()) && hace() != RODILLAS; }
    /** Despues de un duelo se queda un momento como quedo. */ void descansa(int n) { quieto = n; }

    @Override public void tick() {
        super.tick(); if (level().isClientSide) { if (hace() != antes) { antes = hace(); desde = tickCount; } return; }
        if (Combate.jugando(getUUID())) return; if (plantado > 0) plantado--; if (quieto > 0 && --quieto == 0) hace(NADA); if (hace() == RODILLAS) { if (quieto == 0) hace(NADA); return; }
        if (tickCount % 10 == 0) anda((ServerLevel) level());
    }
    /** Dos veces por segundo: llega hasta quien vino a ver, acompana a su amigo, o se va. */
    private void anda(ServerLevel l) {
        if (getHealth() < getMaxHealth()) heal(4); ServerPlayer s = sigue == null ? null : l.getServer().getPlayerList().getPlayer(sigue);
        if (s != null && s.level() == l && s.isAlive()) { double d = distanceToSqr(s); if (d > 900) alLado(s); else if (d > 16) getNavigation().moveTo(s, d > 100 ? 1.25 : .95); else getNavigation().stop(); }
        else if (busca != null) { ServerPlayer p = l.getServer().getPlayerList().getPlayer(busca); if (p == null || p.level() != l) busca = null; else { double d = distanceToSqr(p); if (d > 30) { if (d < 50 * 50) getNavigation().moveTo(p, .75); } else { getNavigation().stop(); getLookControl().setLookAt(p, 30, 30); if (hasLineOfSight(p)) { busca = null; quieto = 60; hace(SALUDA); espera(1200); Encuentros.llega(this, p); } } } }
        if (com.codecinis.memoria.Memoria.dia(l.getServer()) >= seVa) { sigue = null; seVa(l); }
    }
    private void alLado(ServerPlayer p) { for (int i = 0; i < 10; i++) { double x = p.getX() + random.nextInt(7) - 3, z = p.getZ() + random.nextInt(7) - 3; if (Encuentros.cabe(level(), x, p.getY(), z)) { teleportTo(x, p.getY(), z); getNavigation().stop(); return; } } }
    /** Camina hasta perderse de vista. Si nadie lo mira, o si pasa medio minuto, ya no esta. */
    private void seVa(ServerLevel l) {
        Player p = l.getNearestPlayer(this, 64); if (p == null) { discard(); return; } yendose += 10; Vec3 v = position().subtract(p.position()).multiply(1, 0, 1).normalize(); if (getNavigation().isDone()) { Vec3 d = position().add(v.scale(12)); getNavigation().moveTo(d.x, getY(), d.z, .8); }
        boolean mira = p.getViewVector(1).dot(getEyePosition().subtract(p.getEyePosition()).normalize()) > .55 && p.hasLineOfSight(this); if (yendose > 60 && !mira || yendose > 600) { Encuentros.pixeles(l, position().add(0, 1, 0), 30, clase()); discard(); }
    }

    /** En un duelo hacia donde ir, sin pasarse del borde. */
    void ve(Vec3 a, double rapidez) { getNavigation().moveTo(a.x, a.y, a.z, rapidez); }

    @Override public boolean hurt(DamageSource s, float n) {
        if (s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(s, n); if (!Combate.jugando(getUUID())) return false; return super.hurt(s, n);
    }
    @Override public void die(DamageSource s) { super.die(s); }
    @Override public void addAdditionalSaveData(CompoundTag t) { super.addAdditionalSaveData(t); t.putInt("clase", clase()); t.putInt("nivel", nivel()); t.putInt("seVa", seVa); t.putBoolean("tratado", tratado); if (sigue != null) t.putUUID("sigue", sigue); }
    @Override public void readAdditionalSaveData(CompoundTag t) { super.readAdditionalSaveData(t); entityData.set(CLASE, t.getInt("clase")); entityData.set(NIVEL, t.getInt("nivel")); seVa = t.contains("seVa") ? t.getInt("seVa") : 0; tratado = t.getBoolean("tratado"); if (t.hasUUID("sigue")) sigue = t.getUUID("sigue"); }
    @Override public boolean removeWhenFarAway(double d) { return false; }
    @Override public boolean canBeLeashed(Player p) { return false; }
    @Override public boolean canChangeDimensions() { return false; }
    @Override public boolean fireImmune() { return true; }
    @Override protected boolean shouldDropLoot() { return false; }
    @Override public boolean shouldShowName() { return false; }
    @Override public boolean isPushable() { return libre() && super.isPushable(); }
    @Override protected SoundEvent getHurtSound(DamageSource s) { return SoundEvents.PLAYER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.BOOK_PUT; }
}
