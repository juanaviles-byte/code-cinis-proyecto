package com.codecinis.senales;

import com.codecinis.hilo.Hilo;
import com.mojang.logging.LogUtils;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.tags.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Alguien emite, el medio la lleva y la gasta, y quien la recibe decide si contesta. Nada corre si nadie emite, y hay un tope de
 * trabajo por tick: una señal que no cabe se atrasa o se pierde, como en la vida.
 */
public final class Senales {
    /** Un ser la recibio. {@code queda}: la fuerza con que llego. */ @FunctionalInterface public interface Oye { void oye(ServerLevel l, LivingEntity quien, Senal s, float queda); }
    /** Paso por ahi, para lo que no es un ser: un lugar, una aldea. Una vez por señal, al salir. */ @FunctionalInterface public interface Pasa { void pasa(ServerLevel l, Senal s); }
    public static final List<Oye> SERES = new CopyOnWriteArrayList<>(); public static final List<Pasa> LUGARES = new CopyOnWriteArrayList<>();
    public static final String QUE = "senal"; private static final int CABEN = 256, POR_TICK = 24, SALTOS = 3;
    private record Llega(ServerLevel l, UUID a, Senal s, float queda) { }
    private static final TreeMap<Long, List<Llega>> COLA = new TreeMap<>(); private static int hay; private static final Map<Long, Long> HACE = new HashMap<>();
    private Senales() { }
    public static void conecta() { MinecraftForge.EVENT_BUS.register(Senales.class); }

    /** Por donde viajaria algo que pasa en ese bloque. */
    public static Senal.Medio medio(ServerLevel l, BlockPos b) {
        BlockState s = l.getBlockState(b), a = s.isAir() ? l.getBlockState(b.below()) : s; if (!a.getFluidState().isEmpty()) return Senal.Medio.AGUA; if (a.is(BlockTags.LOGS) || a.is(BlockTags.LEAVES) || a.is(BlockTags.DIRT) || a.is(BlockTags.CROPS) || a.is(BlockTags.FLOWERS) || a.is(BlockTags.SAPLINGS)) return Senal.Medio.RAIZ;
        return a.is(BlockTags.MINEABLE_WITH_PICKAXE) ? Senal.Medio.PIEDRA : Senal.Medio.AIRE;
    }
    public static void emite(ServerLevel l, Senal.Que que, @Nullable Senal.Medio por, BlockPos b, float fuerza, String dato, @Nullable Entity quien) { manda(l, new Senal(que, por == null ? medio(l, b) : por, b.immutable(), Math.max(0, Math.min(1, fuerza)), dato == null ? "" : dato, quien == null ? null : quien.getUUID(), l.getGameTime(), 0)); }
    /** Quien la recibio la repite desde donde esta, mas debil. Tres saltos como mucho. */
    public static void repite(ServerLevel l, Senal s, BlockPos b, float fuerza) { if (s.saltos() < SALTOS) manda(l, new Senal(s.que(), s.medio(), b.immutable(), Math.min(fuerza, s.fuerza() * .8F), s.dato(), s.quien(), l.getGameTime(), s.saltos() + 1)); }
    private static void manda(ServerLevel l, Senal s) {
        if (s.radio() < 2) return; long ya = l.getGameTime(), clave = s.donde().asLong() >> 2 ^ (long) s.que().ordinal() << 58 ^ (long) l.dimension().location().hashCode() << 20; Long antes = HACE.get(clave); if (antes != null && ya - antes < 10 && ya >= antes) return; if (HACE.size() > 512) HACE.clear(); HACE.put(clave, ya);
        for (Pasa p : LUGARES) try { p.pasa(l, s); } catch (RuntimeException e) { LogUtils.getLogger().error("Senales: un lugar fallo al oir", e); }
        double r = s.radio(); if (!SERES.isEmpty()) for (LivingEntity q : l.getEntitiesOfClass(LivingEntity.class, new AABB(s.donde()).inflate(r, Math.min(r, 24), r), q -> q instanceof net.minecraft.world.entity.npc.AbstractVillager || q instanceof net.minecraft.world.entity.animal.Animal)) {
            double d = Math.sqrt(q.distanceToSqr(s.donde().getCenter())); float k = s.queda(d); if (k <= .02F || hay >= CABEN || q.getUUID().equals(s.quien())) continue; COLA.computeIfAbsent(ya + 1 + (long) (d / s.medio().paso), x -> new ArrayList<>()).add(new Llega(l, q.getUUID(), s, k)); hay++;
        }
        CompoundTag t = new CompoundTag(); t.putInt("q", s.que().ordinal()); t.putInt("m", s.medio().ordinal()); t.putLong("b", s.donde().asLong()); t.putFloat("f", s.fuerza()); t.putString("d", s.dato()); for (ServerPlayer p : l.players()) if (p.distanceToSqr(s.donde().getCenter()) < (r + 48) * (r + 48)) Hilo.a(p, QUE, t);
    }
    @SubscribeEvent public static void alPasar(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || COLA.isEmpty()) return; int van = 0; long ya = e.getServer().overworld().getGameTime();
        while (!COLA.isEmpty() && COLA.firstKey() <= ya && van < POR_TICK) { List<Llega> x = COLA.firstEntry().getValue(); while (!x.isEmpty() && van < POR_TICK) { Llega q = x.remove(x.size() - 1); hay--; van++; if (q.l.getEntity(q.a) instanceof LivingEntity v && v.isAlive()) for (Oye o : SERES) try { o.oye(q.l, v, q.s, q.queda); } catch (RuntimeException f) { LogUtils.getLogger().error("Senales: alguien fallo al oir", f); } } if (x.isEmpty()) COLA.pollFirstEntry(); }
    }
    @SubscribeEvent public static void alParar(ServerStoppedEvent e) { COLA.clear(); HACE.clear(); hay = 0; }
}
