package com.codecinis.ingeniero;

import com.codecinis.core.CodeCinisPlayerData;
import com.codecinis.core.PlayerDataEvents;

import java.util.*;
import net.minecraft.core.particles.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;

/**
 * Lo que se hace con la piel puesta y sin arma en el brazo: disparar con la palma, atrapar un golpe y devolverlo, tirar, plantar
 * la cupula y caer de pie. La piel, las armas y el calor siguen en {@link Ingeniero}. Todo gasta Brasa y todo lo decide el servidor.
 */
public final class Traje {
    public static final int VENTANA = 12, SUJETA = 22, DOMO = 160, CUNA = 150;
    public static final double RADIO = 3.2;
    /** Lo que se ve hacer. El orden viaja por la red. */
    public enum Accion { NADA, PALMA, DOMO, ATRAPA, SUJETA, GOLPE, TIRA, CAE, ABRE, CUNA }
    public enum Respuesta { SI, SIN_PIEL, OCUPADO, SIN_BRASA, NADIE, SIN_FRAGUA }

    public static final class E {
        /** Desde cuando se arma en la cuna; menos uno si no. */ long cuna = -1;
        public int ocupado, ventana, sujeta; LivingEntity presa; Domo domo;
    }
    public static final class Domo { final int id; final UUID de; final ServerLevel l; public final Vec3 c; public int t = DOMO, aguanta = 8; Domo(int id, ServerPlayer p, Vec3 c) { this.id = id; de = p.getUUID(); l = p.serverLevel(); this.c = c; } }

    private static final Map<UUID, E> DE = new HashMap<>();
    private static final List<Domo> DOMOS = new ArrayList<>();
    private static int cuenta;

    private Traje() { }
    public static E de(Player p) { return DE.computeIfAbsent(p.getUUID(), u -> new E()); }

    private static CodeCinisPlayerData datos(Player p) { return p.getCapability(PlayerDataEvents.DATA).orElse(null); }
    private static boolean lista(ServerPlayer p) { return Ingeniero.es(p) && Ingeniero.cubierto(p); }

    public static Respuesta pide(ServerPlayer p, Accion q) {
        if (!Ingeniero.es(p) || !p.isAlive() || p.isSpectator()) return Respuesta.SIN_PIEL;
        E e = de(p);
        if (q == Accion.CUNA) return cuna(p, e);
        if (!lista(p)) return Respuesta.SIN_PIEL;
        if (e.sujeta > 0 && (q == Accion.GOLPE || q == Accion.PALMA)) return golpe(p, e);
        if (e.ocupado > 0) return Respuesta.OCUPADO;
        return switch (q) { case PALMA -> palma(p, e); case DOMO -> domo(p, e); case ATRAPA -> atrapa(p, e); case TIRA -> tira(p, e); default -> Respuesta.NADIE; };
    }

    /** Bloques que sirven de cuna: donde ya se trabaja el metal. */
    private static boolean esFragua(net.minecraft.world.level.block.state.BlockState s) {
        var b = s.getBlock();
        return s.is(com.codecinis.CodeCinis.PEDESTAL.get()) || b instanceof net.minecraft.world.level.block.AnvilBlock || b instanceof net.minecraft.world.level.block.BlastFurnaceBlock || b instanceof net.minecraft.world.level.block.SmithingTableBlock || b instanceof net.minecraft.world.level.block.LavaCauldronBlock;
    }
    static boolean cercaDeFragua(ServerPlayer p) {
        for (var b : net.minecraft.core.BlockPos.betweenClosed(p.blockPosition().offset(-4, -2, -4), p.blockPosition().offset(4, 2, 4))) if (esFragua(p.level().getBlockState(b))) return true;
        return false;
    }

    /** Junto a una fragua el suelo se abre y el metal sube solo. Arma la piel completa de una vez. */
    private static Respuesta cuna(ServerPlayer p, E e) {
        if (e.cuna >= 0 || Ingeniero.cubierto(p)) return Respuesta.OCUPADO;
        if (!p.onGround() || !cercaDeFragua(p)) return Respuesta.SIN_FRAGUA;
        if (!Ingeniero.puedeCubrir(p)) return Respuesta.OCUPADO;
        e.cuna = p.level().getGameTime();
        suena(p, SoundEvents.PISTON_EXTEND, 1, .5F); suena(p, SoundEvents.LAVA_AMBIENT, 1, .7F);
        RedIngeniero.trajeHace(p, Accion.CUNA, -1, p.position());
        return Respuesta.SI;
    }

    private static boolean gasta(ServerPlayer p, int n) {
        CodeCinisPlayerData d = datos(p); long t = p.level().getGameTime();
        if (d == null || d.emberAt(t) < n) return false;
        d.spendEmber(n, t); com.codecinis.book.BookSync.send(p); return true;
    }

    private static Respuesta palma(ServerPlayer p, E e) {
        if (!gasta(p, 6)) return Respuesta.SIN_BRASA;
        e.ocupado = 8;
        Vec3 o = p.getEyePosition(), f = o.add(p.getLookAngle().scale(18));
        HitResult b = p.level().clip(new net.minecraft.world.level.ClipContext(o, f, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        if (b.getType() != HitResult.Type.MISS) f = b.getLocation();
        EntityHitResult x = ProjectileUtil.getEntityHitResult(p, o, f, new AABB(o, f).inflate(1), q -> q instanceof LivingEntity w && com.codecinis.soberano.Soberano.enemigo(w, p), o.distanceToSqr(f));
        if (x != null) { f = x.getLocation(); LivingEntity q = (LivingEntity) x.getEntity(); q.hurt(p.damageSources().playerAttack(p), 6); empuja(p, q, .40, .04); }
        suena(p, SoundEvents.FIRECHARGE_USE, .7F, 1.6F); suena(p, SoundEvents.ANVIL_PLACE, .25F, 1.9F);
        RedIngeniero.trajeHace(p, Accion.PALMA, x == null ? -1 : x.getEntity().getId(), f);
        return Respuesta.SI;
    }

    private static Respuesta domo(ServerPlayer p, E e) {
        if (!p.onGround()) return Respuesta.NADIE;
        if (!gasta(p, 35)) return Respuesta.SIN_BRASA;
        if (e.domo != null) termina(e.domo);
        Vec3 m = p.getLookAngle().multiply(1, 0, 1); m = m.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, p.getYRot()) : m.normalize();
        e.domo = new Domo(++cuenta, p, p.position().add(m.scale(.8))); DOMOS.add(e.domo); e.ocupado = 14;
        suena(p, SoundEvents.ANVIL_LAND, .5F, 1.5F); suena(p, SoundEvents.BEACON_ACTIVATE, 1, 1.7F);
        RedIngeniero.trajeHace(p, Accion.DOMO, e.domo.id, e.domo.c); RedIngeniero.domo(e.domo, null);
        return Respuesta.SI;
    }

    private static Respuesta atrapa(ServerPlayer p, E e) { if (!gasta(p, 8)) return Respuesta.SIN_BRASA; e.ventana = VENTANA; e.ocupado = 20; suena(p, SoundEvents.ARMOR_EQUIP_IRON, .7F, 1.4F); RedIngeniero.trajeHace(p, Accion.ATRAPA, -1, p.position()); return Respuesta.SI; }

    private static Respuesta golpe(ServerPlayer p, E e) {
        LivingEntity q = e.presa; suelta(e);
        if (q == null || !q.isAlive()) return Respuesta.NADIE;
        e.ocupado = 16; q.invulnerableTime = 0; q.hurt(p.damageSources().playerAttack(p), 11); empuja(p, q, 1.7, .42);
        p.serverLevel().sendParticles(ParticleTypes.LAVA, q.getX(), q.getY(.6), q.getZ(), 10, .2, .2, .2, 0);
        suena(p, SoundEvents.ANVIL_LAND, .9F, .8F); suena(p, SoundEvents.GENERIC_EXPLODE, .35F, 1.7F);
        RedIngeniero.trajeHace(p, Accion.GOLPE, q.getId(), q.position()); com.codecinis.terreno.Impacto.golpea(p.serverLevel(), q.position(), 3, p, 0xFF9632);
        return Respuesta.SI;
    }

    private static Respuesta tira(ServerPlayer p, E e) {
        Vec3 o = p.getEyePosition(), m = p.getLookAngle();
        LivingEntity q = p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10), w -> com.codecinis.soberano.Soberano.enemigo(w, p) && w.distanceTo(p) <= 10 && w.getBoundingBox().getCenter().subtract(o).normalize().dot(m) > .95 && p.hasLineOfSight(w)).stream().min(Comparator.comparingDouble(w -> w.distanceTo(p))).orElse(null);
        if (q == null) return Respuesta.NADIE;
        if (!gasta(p, 15)) return Respuesta.SIN_BRASA;
        e.ocupado = 14; double k = 1 - q.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE), d = Math.max(0, q.distanceTo(p) - 1.6);
        Vec3 v = p.position().subtract(q.position()).multiply(1, 0, 1).normalize();
        q.setDeltaMovement(v.x * d * .24 * k, .30 * k, v.z * d * .24 * k); q.hurtMarked = true; q.hasImpulse = true;
        suena(p, SoundEvents.CHAIN_BREAK, 1, .8F); RedIngeniero.trajeHace(p, Accion.TIRA, q.getId(), q.position());
        return Respuesta.SI;
    }

    private static void suelta(E e) { e.sujeta = 0; e.presa = null; }
    private static void termina(Domo d) { d.t = 0; DOMOS.remove(d); RedIngeniero.domo(d, null); }
    private static void empuja(Player p, LivingEntity q, double k, double y) { Vec3 v = q.position().subtract(p.position()).multiply(1, 0, 1).normalize(); q.push(v.x * k, y, v.z * k); q.hurtMarked = true; }
    private static void suena(ServerPlayer p, SoundEvent s, float v, float t) { p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, v, t); }

    // ------------------------------------------------------------------ lo que pasa solo

    @SubscribeEvent
    public static void alPasar(TickEvent.PlayerTickEvent x) {
        if (x.phase != TickEvent.Phase.END || !(x.player instanceof ServerPlayer p)) return;
        E e = DE.get(p.getUUID()); if (e == null) return;
        if (!Ingeniero.es(p)) { corta(p); return; }
        if (e.ocupado > 0) e.ocupado--; if (e.ventana > 0) e.ventana--;
        if (e.cuna >= 0) {
            long va = p.level().getGameTime() - e.cuna;
            p.setDeltaMovement(0, Math.min(0, p.getDeltaMovement().y), 0);
            if (va == CUNA - 30) Ingeniero.cubreDeUna(p);
            if (va >= CUNA) { e.cuna = -1; suena(p, SoundEvents.ARMOR_EQUIP_NETHERITE, 1, .7F); }
        }
        if (e.sujeta > 0) {
            LivingEntity q = e.presa;
            if (q == null || !q.isAlive() || q.level() != p.level() || --e.sujeta == 0) { if (q != null && q.isAlive() && q.level() == p.level()) empuja(p, q, .5, .15); suelta(e); }
            else { Vec3 m = Vec3.directionFromRotation(0, p.getYRot()), a = p.position().add(m.scale(1.55)); if (q.distanceToSqr(a) < 9 && q.level().noCollision(q, q.getBoundingBox().move(a.subtract(q.position())).deflate(.05))) q.setPos(a.x, p.getY(), a.z); q.setDeltaMovement(Vec3.ZERO); q.hurtMarked = true; }
        }
    }

    /** Antes de que nada se mueva: si el tramo de este tick cruza la cupula hacia adentro, el proyectil se queda ahi. */
    @SubscribeEvent
    public static void alMundo(TickEvent.LevelTickEvent x) {
        if (x.phase != TickEvent.Phase.START || !(x.level instanceof ServerLevel l) || DOMOS.isEmpty()) return;
        for (Domo d : List.copyOf(DOMOS)) {
            if (d.l != l) continue;
            if (--d.t <= 0 || d.aguanta <= 0) { termina(d); continue; }
            for (Projectile q : l.getEntitiesOfClass(Projectile.class, new AABB(d.c, d.c).inflate(RADIO + 6))) {
                double s = cruza(q.position(), q.getDeltaMovement(), d.c, RADIO);
                if (s < 0) continue;
                Vec3 en = q.position().add(q.getDeltaMovement().scale(s)), n = en.subtract(d.c).normalize(), v = q.getDeltaMovement();
                q.setPos(en.add(n.scale(.15))); q.setDeltaMovement(v.subtract(n.scale(2 * v.dot(n))).scale(.12)); q.hasImpulse = true; q.hurtMarked = true;
                if (q instanceof AbstractHurtingProjectile) q.discard();
                d.aguanta--; l.playSound(null, en.x, en.y, en.z, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.4F, .8F); RedIngeniero.domo(d, en);
            }
        }
    }

    /** Parte del tramo en que se entra a la esfera viniendo de afuera; -1 si no entra. */
    static double cruza(Vec3 p, Vec3 v, Vec3 c, double r) {
        Vec3 o = p.subtract(c); double a = v.lengthSqr(), b = o.dot(v), k = o.lengthSqr() - r * r;
        if (a < 1e-6 || k <= 0 || b >= 0) return -1;
        double q = b * b - a * k; if (q < 0) return -1;
        double s = (-b - Math.sqrt(q)) / a; return s >= 0 && s <= 1 ? s : -1;
    }

    @SubscribeEvent
    public static void alAtacar(LivingAttackEvent x) {
        if (!(x.getEntity() instanceof ServerPlayer p)) return;
        E e = DE.get(p.getUUID()); if (e == null || !lista(p)) return;
        if (e.sujeta > 0 && x.getSource().getDirectEntity() == e.presa) { x.setCanceled(true); return; }
        if (e.ventana <= 0 || !(x.getSource().getDirectEntity() instanceof LivingEntity q) || q.getBbWidth() > 1.4F) return;
        if (q.position().subtract(p.position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, p.getYRot())) < .3) return;
        x.setCanceled(true); e.ventana = 0; e.ocupado = 0; e.sujeta = SUJETA; e.presa = q;
        suena(p, SoundEvents.SHIELD_BLOCK, 1, .7F); RedIngeniero.trajeHace(p, Accion.SUJETA, q.getId(), q.position());
    }

    /** Un golpe corta la cuna: queda con lo que alcanzo a ponerse. */
    @SubscribeEvent
    public static void alHerir(LivingHurtEvent x) {
        if (!(x.getEntity() instanceof ServerPlayer p)) return;
        E e = DE.get(p.getUUID()); if (e == null || e.cuna < 0 || x.getAmount() <= 0) return;
        long va = p.level().getGameTime() - e.cuna; e.cuna = -1;
        if (va > 60) Ingeniero.cubreDeUna(p);
        RedIngeniero.trajeHace(p, Accion.NADA, -1, p.position());
    }

    @SubscribeEvent
    public static void alCaer(LivingFallEvent x) {
        if (!(x.getEntity() instanceof ServerPlayer p) || x.getDistance() < 4) return;
        if (!lista(p) || !gasta(p, 20)) return; E e = de(p);
        x.setDamageMultiplier(x.getDamageMultiplier() * .15F); e.ocupado = 16;
        for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(3.5, 1, 3.5), w -> com.codecinis.soberano.Soberano.enemigo(w, p))) { q.hurt(p.damageSources().playerAttack(p), 4); empuja(p, q, .9, .35); }
        p.serverLevel().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, p.getBlockStateOn()), p.getX(), p.getY() + .1, p.getZ(), 50, 1.3, .1, 1.3, .12);
        suena(p, SoundEvents.ANVIL_LAND, .8F, .6F); RedIngeniero.trajeHace(p, Accion.CAE, -1, p.position());
    }

    public static void corta(ServerPlayer p) { E e = DE.remove(p.getUUID()); if (e == null) return; if (e.domo != null) termina(e.domo); if (e.cuna >= 0) RedIngeniero.trajeHace(p, Accion.NADA, -1, p.position()); }
    @SubscribeEvent public static void alMorir(LivingDeathEvent x) { if (x.getEntity() instanceof ServerPlayer p) corta(p); }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent x) { if (x.getEntity() instanceof ServerPlayer p) corta(p); }
    @SubscribeEvent public static void alCruzar(PlayerEvent.PlayerChangedDimensionEvent x) { if (x.getEntity() instanceof ServerPlayer p) corta(p); }
}
