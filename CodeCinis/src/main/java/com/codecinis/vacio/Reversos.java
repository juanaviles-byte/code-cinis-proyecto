package com.codecinis.vacio;

import com.codecinis.core.vacio.Escena.Reverso;
import com.codecinis.hilo.Hilo;
import com.codecinis.lugares.Ajeno;
import com.codecinis.magic.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;

/**
 * Lo contrario de lo esperado, con la misma fuerza. Los numeros son los aprobados. Ninguno toca minerales, cofres ni nada que alguien
 * haya puesto. Lo que dura se mira una vez por segundo, y solo para quien lo lanzo.
 */
public final class Reversos {
    private static final class Va { final long[] hasta = new long[8]; float abrigo; boolean ardio; }
    private static final Map<UUID, Va> DE = new HashMap<>();
    private Reversos() { }
    private static boolean va(ServerPlayer p, Reverso r) { Va v = DE.get(p.getUUID()); return v != null && v.hasta[r.ordinal()] > p.level().getGameTime(); }
    static void olvida(UUID u) { DE.remove(u); }
    static void olvida() { DE.clear(); }

    /** Falso si no pudo hacer nada: entonces no gasta. {@code fuerza}: 0 debil, 1 normal, 2 entera. */
    public static boolean lanza(ServerPlayer p, Reverso r, int fuerza) {
        int dura = fuerza == 0 ? r.dura / 2 : r.dura; boolean sale = switch (r) {
            case FUEGO -> { boolean luz = ConjurosDelReves.alumbra(p); p.clearFire(); yield luz || p.isOnFire() || !va(p, r); }
            case HIELO -> puente(p); case PIEDRA -> paso(p); case RAIZ -> suelta(p); case LUZ -> { pesa(p, dura); yield true; } default -> true; };
        if (!sale) return false; Va v = DE.computeIfAbsent(p.getUUID(), u -> new Va()); v.hasta[r.ordinal()] = p.level().getGameTime() + dura; if (r == Reverso.SOMBRA) v.abrigo = fuerza == 0 ? 2 : 4; if (r == Reverso.FUEGO) v.ardio = false;
        CompoundTag t = new CompoundTag(); t.putString("que", "reverso"); t.putString("r", r.id()); t.putInt("dura", dura); t.putInt("ser", p.getId()); Hilo.aTodos(p, "vacio", t); return true;
    }

    /** Une los dos lados: solo si hay otro lado, a cuatro bloques o menos. */
    private static boolean puente(ServerPlayer p) {
        ServerLevel l = p.serverLevel(); Direction d = p.getDirection(); BlockPos b = p.getOnPos().atY(Mth(p.getY()) - 1); if (!p.onGround()) return false; List<BlockPos> son = new ArrayList<>(); BlockPos q = b.relative(d);
        // Desde el borde: se avanza hasta dos bloques de suelo antes de encontrar el hueco.
        for (int i = 0; i < 2 && firme(l, q); i++) q = q.relative(d); if (firme(l, q)) return false;
        while (son.size() < 5 && com.codecinis.mas.Cargado.esta(l, q) && !firme(l, q)) { if (!l.getBlockState(q).isAir() || !l.mayInteract(p, q)) return false; son.add(q); q = q.relative(d); }
        if (son.size() > 4 || !firme(l, q)) return false; for (BlockPos x : son) { l.setBlock(x, ConectaVacio.ESCARCHA.get().defaultBlockState(), 3); l.sendParticles(ParticleTypes.SNOWFLAKE, x.getX() + .5, x.getY() + 1.05, x.getZ() + .5, 3, .3, 0, .3, .01); } return true;
    }
    private static int Mth(double y) { return (int) Math.floor(y + .01); }
    private static boolean firme(ServerLevel l, BlockPos b) { return l.getBlockState(b).isFaceSturdy(l, b, Direction.UP); }

    /** Un paso de tres bloques en la roca, de dos de alto. Nada que alguien haya puesto cerca, y ningun mineral. */
    private static boolean paso(ServerPlayer p) {
        ServerLevel l = p.serverLevel(); Direction d = p.getDirection(); BlockPos b = p.blockPosition().relative(d); List<BlockPos> son = new ArrayList<>(); for (int i = 0; i < 3; i++) for (int y = 0; y < 2; y++) { BlockPos q = b.relative(d, i).above(y); BlockState s = l.getBlockState(q); if (s.getCollisionShape(l, q).isEmpty() && s.getFluidState().isEmpty()) continue; if (!roca(s) || l.getBlockEntity(q) != null || !l.mayInteract(p, q) || !Ajeno.delMundo(l, q, 1)) return !son.isEmpty() && aparta(l, son); son.add(q); }
        return !son.isEmpty() && aparta(l, son);
    }
    private static boolean roca(BlockState s) { return (s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.BASE_STONE_NETHER)) && !s.is(net.minecraftforge.common.Tags.Blocks.ORES); }
    private static boolean aparta(ServerLevel l, List<BlockPos> son) { for (BlockPos q : son) { BlockState era = l.getBlockState(q); l.setBlock(q, ConectaVacio.APARTADA.get().defaultBlockState(), 3); if (l.getBlockEntity(q) instanceof Prestados.Era e) { e.era = era; e.setChanged(); } l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, era), q.getX() + .5, q.getY() + .5, q.getZ() + .5, 6, .3, .3, .3, .02); } return true; }

    private static void pesa(ServerPlayer p, int dura) { for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(4), q -> q instanceof Enemy && !ConjurosDelReves.perdona(p, q) && !q.getType().is(net.minecraftforge.common.Tags.EntityTypes.BOSSES) && q.distanceToSqr(p) <= 16)) q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Math.min(30, dura), 3, false, false), p); }

    /** Lo suelta a el, o al animal que mira. */
    private static boolean suelta(ServerPlayer p) {
        ServerLevel l = p.serverLevel(); boolean algo = p.removeEffect(MobEffects.MOVEMENT_SLOWDOWN) | telas(l, p); if (p.getTicksFrozen() > 0) { p.setTicksFrozen(0); algo = true; } if (algo || sale(l, p)) return true;
        for (Animal a : l.getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(6), a -> p.hasLineOfSight(a) || a.distanceToSqr(p) < 9)) { boolean x = telas(l, a) | a.removeEffect(MobEffects.MOVEMENT_SLOWDOWN); if (a.getVehicle() instanceof net.minecraft.world.entity.vehicle.Boat && !(a instanceof OwnableEntity o && o.getOwnerUUID() != null && !o.getOwnerUUID().equals(p.getUUID()))) { a.stopRiding(); x = true; }
            if (l.getBlockState(a.blockPosition()).is(Blocks.POWDER_SNOW)) { BlockPos b = a.blockPosition(); for (int i = 0; i < 6 && !l.getBlockState(b).isAir(); i++) b = b.above(); if (l.getBlockState(b).isAir()) { a.teleportTo(b.getX() + .5, b.getY(), b.getZ() + .5); a.setTicksFrozen(0); x = true; } } if (x) return true; }
        return false;
    }
    /** Si la tela la puso alguien, se queda donde esta: el que sale es el, al lugar libre mas cercano. */
    private static boolean sale(ServerLevel l, ServerPlayer p) {
        if (!l.getBlockState(p.blockPosition()).is(Blocks.COBWEB) && !l.getBlockState(p.blockPosition().above()).is(Blocks.COBWEB)) return false;
        for (BlockPos b : BlockPos.withinManhattan(p.blockPosition(), 3, 1, 3)) { if (!firme(l, b.below()) || l.getBlockState(b).is(Blocks.COBWEB) || l.getBlockState(b.above()).is(Blocks.COBWEB) || !l.getFluidState(b).isEmpty()) continue; Vec3 v = Vec3.atBottomCenterOf(b); if (!l.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(v))) continue; p.teleportTo(v.x, v.y, v.z); return true; } return false;
    }
    /** Las telas que lo tienen agarrado, si no las puso nadie. */
    private static boolean telas(ServerLevel l, LivingEntity e) { boolean a = false; for (BlockPos b : BlockPos.betweenClosed(BlockPos.containing(e.getBoundingBox().minX, e.getBoundingBox().minY, e.getBoundingBox().minZ), BlockPos.containing(e.getBoundingBox().maxX, e.getBoundingBox().maxY, e.getBoundingBox().maxZ))) if (l.getBlockState(b).is(Blocks.COBWEB) && !Ajeno.puesto(l, b)) { l.destroyBlock(b.immutable(), true); a = true; } return a; }

    /** Una vez por segundo, y solo mientras algo dura. */
    static void pasa(ServerPlayer p) {
        Va v = DE.get(p.getUUID()); if (v == null) return; long t = p.level().getGameTime(); boolean queda = false; for (long h : v.hasta) queda |= h > t; if (!queda) { DE.remove(p.getUUID()); return; }
        if (v.hasta[Reverso.LUZ.ordinal()] > t) pesa(p, (int) (v.hasta[Reverso.LUZ.ordinal()] - t) + 10);
        if (v.hasta[Reverso.RAYO.ordinal()] > t) { Vec3 m = Vec3.directionFromRotation(0, p.getYRot()); LivingEntity peor = null; double cerca = 196; for (LivingEntity q : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(14, 6, 14), q -> q instanceof Enemy && q.isAlive())) { Vec3 a = q.position().subtract(p.position()); if (a.normalize().dot(m) < .2 && a.lengthSqr() < cerca) { cerca = a.lengthSqr(); peor = q; } } CompoundTag n = new CompoundTag(); n.putString("que", "rayo"); n.putInt("ser", peor == null ? -1 : peor.getId()); Hilo.a(p, "vacio", n); }
    }

    // El fuego cercano no quema; la lava si, y se lleva el abrigo del fuego con ella.
    @SubscribeEvent public static void alArder(LivingAttackEvent e) { if (!(e.getEntity() instanceof ServerPlayer p) || !DE.containsKey(p.getUUID())) return; if (e.getSource().is(DamageTypes.LAVA)) DE.get(p.getUUID()).ardio = true; if ((e.getSource().is(DamageTypes.IN_FIRE) || e.getSource().is(DamageTypes.ON_FIRE)) && va(p, Reverso.FUEGO) && !DE.get(p.getUUID()).ardio) { p.clearFire(); e.setCanceled(true); } }
    @SubscribeEvent(priority = EventPriority.LOW) public static void alDoler(LivingDamageEvent e) { if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer p) || !va(p, Reverso.SOMBRA) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return; Va v = DE.get(p.getUUID()); float a = Math.min(v.abrigo, e.getAmount()); if (a <= 0) return; v.abrigo -= a; e.setAmount(e.getAmount() - a); }
}
