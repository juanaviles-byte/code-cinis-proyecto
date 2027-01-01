package com.codecinis.libros;

import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Dos rumores ciertos. Un zorro insiste en escarbar donde abajo hay umbrio, y una abeja pasa de largo frente a las flores donde hay ambar de
 * raiz. El animal va por su cuenta y lo hace una vez al dia: no rompe ni pone nada, y quien mira decide si cava. Solo mira terreno cargado.
 */
public final class Rastros {
    private static final String DIA = "codecinis_rastro"; private static final int LADO = 10, DURA = 200;
    private static Block umbrio, ambar;
    private record Va(Animal a, BlockPos veta, BlockPos suelo, int hasta) { }
    private static final Map<UUID, Va> VAN = new HashMap<>();
    private Rastros() { }

    private static Block bloque(String n) { return ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath("codecinis", n)); }
    /** La veta mas cercana a ese punto. Primero pregunta a cada tramo si tiene alguna: casi siempre dice que no y no se mira nada mas. */
    public static BlockPos veta(ServerLevel l, BlockPos b, Block q, int lado, int abajo, int arriba) {
        BlockPos mejor = null; double d = Double.MAX_VALUE; BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); abajo = Math.max(abajo, l.getMinBuildHeight()); arriba = Math.min(arriba, l.getMaxBuildHeight() - 1);
        for (int cx = b.getX() - lado >> 4; cx <= b.getX() + lado >> 4; cx++) for (int cz = b.getZ() - lado >> 4; cz <= b.getZ() + lado >> 4; cz++) {
            LevelChunk c = l.getChunkSource().getChunkNow(cx, cz); if (c == null) continue;
            for (int s = l.getSectionIndex(abajo); s <= l.getSectionIndex(arriba); s++) {
                LevelChunkSection t = c.getSection(s); if (t.hasOnlyAir() || !t.maybeHas(x -> x.is(q))) continue; int y0 = l.getSectionYFromSectionIndex(s) << 4;
                for (int i = 0; i < 4096; i++) { int x = (cx << 4) + (i & 15), y = y0 + (i >> 8), z = (cz << 4) + (i >> 4 & 15); if (y < abajo || y > arriba || Math.abs(x - b.getX()) > lado || Math.abs(z - b.getZ()) > lado || !t.getBlockState(i & 15, i >> 8, i >> 4 & 15).is(q)) continue; double e = Math.pow(x - b.getX(), 2) + Math.pow(z - b.getZ(), 2); if (e < d) { d = e; mejor = p.set(x, y, z).immutable(); } }
            }
        } return mejor;
    }

    /** Cada dos segundos, un animal cerca de alguien. */
    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 40 != 21 || p.isSpectator()) return; ServerLevel l = p.serverLevel(); if (l.dimension() != net.minecraft.world.level.Level.OVERWORLD) return; int hoy = Memoria.dia(p.server);
        for (Animal a : l.getEntitiesOfClass(Animal.class, p.getBoundingBox().inflate(30, 12, 30), x -> (x instanceof Fox || x instanceof Bee) && !x.isBaby() && !x.isLeashed() && !VAN.containsKey(x.getUUID()) && x.getPersistentData().getInt(DIA) != hoy + 1)) {
            if (a instanceof Fox f && (susto(f) || f.isSleeping() || f.isInterested() || f.getTarget() != null) || a instanceof Bee b && (b.isAngry() || b.hasNectar() || l.isRaining())) continue;
            if (l.random.nextInt(4) != 0) continue; a.getPersistentData().putInt(DIA, hoy + 1); empieza(l, a); return;
        }
    }
    /** Busca y parte. Verdadero si habia que mostrar. */
    public static boolean empieza(ServerLevel l, Animal a) {
        if (umbrio == null) { umbrio = bloque("veta_de_umbrio"); ambar = bloque("veta_de_ambar_de_raiz"); } BlockPos b = a.blockPosition(), v = a instanceof Fox ? veta(l, b, umbrio, LADO, l.getMinBuildHeight(), -8) : veta(l, b, ambar, LADO, b.getY() - 12, b.getY() + 6); if (v == null) return false;
        BlockPos s = suelo(l, v.getX(), b.getY(), v.getZ()); if (s == null) return false; VAN.put(a.getUUID(), new Va(a, v, s, a.tickCount + DURA)); return true;
    }
    /** Un zorro arranca de quien camina cerca. De lejos o agachado, sigue en lo suyo. */ private static boolean susto(Fox f) { for (ServerPlayer p : ((ServerLevel) f.level()).players()) if (!p.isCreative() && !p.isSpectator() && !p.isDiscrete() && p.distanceToSqr(f) < 17 * 17) return true; return false; }
    /** Donde se para en esa columna, sin subir ni bajar mas de seis. */
    private static BlockPos suelo(ServerLevel l, int x, int y, int z) { BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); for (int i = 0; i <= 12; i++) { int k = y + (i % 2 == 0 ? -i / 2 : i / 2 + 1); p.set(x, k, z); if (l.getBlockState(p).getCollisionShape(l, p).isEmpty() && l.getFluidState(p).isEmpty() && l.getBlockState(p.move(0, -1, 0)).isFaceSturdy(l, p, net.minecraft.core.Direction.UP)) return new BlockPos(x, k, z); } return null; }
    @SubscribeEvent public static void alCorrer(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || VAN.isEmpty()) return;
        VAN.values().removeIf(v -> { Animal a = v.a; if (a instanceof Fox f && susto(f)) { /* lo intenta otro rato */ a.getPersistentData().remove(DIA); return true; } if (a.isRemoved() || !a.isAlive() || a.tickCount > v.hasta || a.hurtTime > 0 || a.getTarget() != null || a.isInLove() || a.isPassenger()) return true; sigue((ServerLevel) a.level(), v); return false; });
    }
    private static void sigue(ServerLevel l, Va v) {
        Animal a = v.a; double x = v.suelo.getX() + .5, y = v.suelo.getY(), z = v.suelo.getZ() + .5, d = a.distanceToSqr(x, a.getY(), z); boolean zorro = a instanceof Fox;
        if (d > (zorro ? 1.6 : 4)) { if (a.tickCount % 10 == 0) a.getNavigation().moveTo(x, zorro ? y : y + 1.6, z, zorro ? 1.1 : 1); return; }
        a.getNavigation().stop(); a.getLookControl().setLookAt(x, y - .6, z); if (a.tickCount % 8 != 0) return; BlockState s = l.getBlockState(v.suelo.below()); if (s.isAir()) return;
        if (zorro) { l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), x, y + .1, z, 6, .2, .05, .2, .05); l.playSound(null, v.suelo, s.getSoundType().getHitSound(), SoundSource.NEUTRAL, .5F, .9F); if (a.tickCount % 64 == 0) a.playSound(SoundEvents.FOX_SNIFF, 1, 1); }
        else l.sendParticles(ParticleTypes.FALLING_HONEY, a.getX(), a.getY() - .1, a.getZ(), 1, .15, 0, .15, 0);
    }
    /** Para las pruebas: hacia donde va ese animal. */ public static BlockPos va(Entity a) { Va v = VAN.get(a.getUUID()); return v == null ? null : v.veta; }
    @SubscribeEvent public static void alParar(net.minecraftforge.event.server.ServerStoppedEvent e) { VAN.clear(); }
}
