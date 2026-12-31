package com.codecinis.canciller;

import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Un grupo de gente de una batalla, de pie en el terreno. Es la misma pieza que esta en el tablero: va donde la mandan y muestra lo que
 * le pasa. No decide nada, no se guarda con el mundo y nadie la puede herir, salvo un jugador que se meta a pelear contra los otros.
 */
public final class Tropa extends PathfinderMob {
    private static final EntityDataAccessor<Byte> ES = SynchedEntityData.defineId(Tropa.class, EntityDataSerializers.BYTE), LADO = SynchedEntityData.defineId(Tropa.class, EntityDataSerializers.BYTE), VIDA = SynchedEntityData.defineId(Tropa.class, EntityDataSerializers.BYTE), POSTURA = SynchedEntityData.defineId(Tropa.class, EntityDataSerializers.BYTE);
    private static final byte GOLPE = 70, DUELE = 71, POLVO = 72; private static final float AGUANTA = 14;
    /** De que batalla y que pieza es. */ @Nullable Campo campo; int pieza = -1; /** Se va: camina hasta ahi y desaparece. */ boolean seVa; private Vec3 a; private int terco, vive; private float lleva; private int enojo; @Nullable private Player con;
    /** Para dibujar: desde cuando pega y desde cuando le duele. */ public int pego = -99, dolio = -99;

    public Tropa(EntityType<? extends Tropa> t, Level l) { super(t, l); setPersistenceRequired(); setMaxUpStep(1.1F); }
    public static AttributeSupplier.Builder atributos() { return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, .3).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.KNOCKBACK_RESISTANCE, .8); }
    @Override protected void defineSynchedData() { super.defineSynchedData(); entityData.define(ES, (byte) 0); entityData.define(LADO, (byte) 0); entityData.define(VIDA, (byte) 3); entityData.define(POSTURA, (byte) 0); }
    public int es() { return entityData.get(ES); } public int lado() { return entityData.get(LADO); } public int vida() { return entityData.get(VIDA); } public int postura() { return entityData.get(POSTURA); }
    private static final net.minecraft.world.item.Item[] MANO = {net.minecraft.world.item.Items.IRON_SWORD, net.minecraft.world.item.Items.IRON_AXE, net.minecraft.world.item.Items.BOW, net.minecraft.world.item.Items.IRON_SWORD, net.minecraft.world.item.Items.GOLDEN_SWORD, net.minecraft.world.item.Items.AIR};
    void es(int es, int lado) { entityData.set(ES, (byte) es); entityData.set(LADO, (byte) lado); setItemSlot(EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(MANO[es])); if (es <= 1) setItemSlot(EquipmentSlot.OFFHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD)); } void queda(int vida, int postura) { entityData.set(VIDA, (byte) Math.max(1, vida)); entityData.set(POSTURA, (byte) postura); }

    void ve(Vec3 v) { if (a == null || a.distanceToSqr(v) > .5) { a = v; terco = 0; getNavigation().stop(); } }
    /** De los que vinieron contra la aldea. */ public static boolean contra(@Nullable Entity q) { return q instanceof Tropa t && t.lado() == 1; }
    /** Ni venenos ni ataduras: la manda el tablero. */ @Override public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance e) { return false; }
    boolean llego() { return a == null || position().multiply(1, 0, 1).distanceToSqr(a.multiply(1, 0, 1)) < 3.2; }
    void mira(Entity q) { getLookControl().setLookAt(q, 60, 40); setYRot(yBodyRot = (float) Math.toDegrees(Math.atan2(-(q.getX() - getX()), q.getZ() - getZ()))); }
    void pega() { level().broadcastEntityEvent(this, GOLPE); playSound(es() == 2 ? SoundEvents.ARROW_SHOOT : es() == 1 ? SoundEvents.SHIELD_BLOCK : SoundEvents.PLAYER_ATTACK_STRONG, .7F, .85F + random.nextFloat() * .3F); }
    void duele() { level().broadcastEntityEvent(this, DUELE); playSound(SoundEvents.ARMOR_EQUIP_CHAIN, 1, .7F); }
    void deshace() { if (level() instanceof ServerLevel l) l.broadcastEntityEvent(this, POLVO); discard(); }

    @Override protected void customServerAiStep() {
        // Suelta de su batalla, no tiene nada que hacer aqui.
        if (campo == null && !seVa || ++vive > 20 * 60 * 40) { discard(); return; } if (enojo > 0 && --enojo % 26 == 0 && con != null && con.isAlive() && con.distanceToSqr(this) < 9 && !con.isSpectator()) { mira(con); pega(); con.hurt(damageSources().mobAttack(this), 3); } if (enojo == 0) con = null;
        if (a == null) return; if (llego()) { getNavigation().stop(); terco = 0; if (seVa) deshace(); return; } terco++; if (terco % 15 == 1 || getNavigation().isDone() && terco % 5 == 0) getNavigation().moveTo(a.x, a.y, a.z, es() == 3 ? 1.35 : 1.1);
        // Si no encuentra por donde, llega igual: la batalla no espera a nadie.
        if (terco > (seVa ? 120 : 170)) { if (seVa) { deshace(); return; } level().broadcastEntityEvent(this, POLVO); moveTo(a.x, a.y, a.z, getYRot(), 0); terco = 0; }
    }
    @Override public void handleEntityEvent(byte q) { switch (q) { case GOLPE -> pego = tickCount; case DUELE -> { dolio = tickCount; hurtTime = hurtDuration = 9; } case POLVO -> { for (int i = 0; i < 14; i++) level().addParticle(net.minecraft.core.particles.ParticleTypes.POOF, getRandomX(1.4), getY() + random.nextDouble() * 1.6, getRandomZ(1.4), 0, .02, 0); } default -> super.handleEntityEvent(q); } }

    /** Solo la hiere un jugador, y solo si es de los otros. Lo que logra vale en el tablero una vez por jornada. */
    @Override public boolean hurt(DamageSource s, float n) {
        if (s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) { discard(); return true; } if (level().isClientSide || !(s.getEntity() instanceof ServerPlayer p) || campo == null || seVa || lado() == 0 || invulnerableTime > 10) return false; invulnerableTime = 20; duele(); lleva += n; con = p; enojo = 160; if (lleva < AGUANTA) return true; lleva = 0; Mando.desdeAfuera(campo, this, p); return true;
    }
    @Override public boolean removeWhenFarAway(double d) { return false; } @Override public boolean shouldBeSaved() { return false; }
    @Override public boolean isPushable() { return false; } @Override protected void doPush(Entity e) { } @Override public boolean canBeLeashed(Player p) { return false; } @Override public boolean fireImmune() { return true; } @Override public boolean canBreatheUnderwater() { return true; } @Override public boolean causeFallDamage(float a, float b, DamageSource s) { return false; } @Override protected void playStepSound(net.minecraft.core.BlockPos b, net.minecraft.world.level.block.state.BlockState s) { if (random.nextInt(3) == 0) super.playStepSound(b, s); }
}
