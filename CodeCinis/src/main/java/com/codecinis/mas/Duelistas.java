package com.codecinis.mas;

import com.codecinis.core.duelo.*;
import com.codecinis.core.duelo.Contienda.*;
import com.codecinis.hilo.Hilo;
import com.codecinis.magic.Fights;
import java.io.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * El duelo de invocadores entre dos personas. Uno invita estando frente al otro, el otro acepta, y desde ahi el servidor es quien
 * juzga: cada juego solo pide su jugada y recibe lo que le toca ver. Mientras dura, nada del mundo los toca.
 */
public final class Duelistas {
    private static final String QUE = "contienda"; static final int VENCE = 600, VUELVE = 2400; private static final double CERCA = 6;
    private record Invita(UUID de, String nombre, int hasta, boolean libros) { }
    private static final class Duelo { final UUID[] quien = new UUID[2]; final String[] nombre = new String[2]; Contienda c; int falta = -1, desde, cierra = -1; final Set<UUID> salio = new HashSet<>(); int de(UUID u) { return quien[0].equals(u) ? 0 : 1; } }
    private static final Map<UUID, Invita> INVITA = new HashMap<>(); private static final Map<UUID, Duelo> DUELOS = new HashMap<>();
    private Duelistas() { }
    static void conecta() { Hilo.atiende(QUE, Duelistas::haz); }
    private static CompoundTag t(String que) { CompoundTag t = new CompoundTag(); t.putString("que", que); return t; }
    private static void di(ServerPlayer p, String c, Object... con) { p.displayClientMessage(Component.translatable("codecinis.contienda." + c, con), true); }
    private static String nombre(ServerPlayer p) { return p.getGameProfile().getName(); }
    public static boolean jugando(UUID u) { return DUELOS.containsKey(u); }

    private static void haz(ServerPlayer p, CompoundTag q) {
        switch (q.getString("hace")) {
            case "invita" -> { if (!(p.serverLevel().getEntity(q.getInt("ser")) instanceof ServerPlayer r) || r == p || !pueden(p, r)) return; boolean libros = q.getString("modo").equals("grimorios"); if (!libros && !q.getString("modo").equals("invocadores")) return; Invita ya = INVITA.get(p.getUUID()); if (ya != null && ya.de.equals(r.getUUID()) && ya.libros == libros) { empieza(r, p, libros); return; } INVITA.put(r.getUUID(), new Invita(p.getUUID(), nombre(p), p.server.getTickCount() + VENCE, libros)); di(p, libros ? "mandada.libros" : "mandada", nombre(r)); CompoundTag t = t("llega"); t.putString("nombre", nombre(p)); t.putInt("ser", p.getId()); t.putInt("dura", VENCE); t.putBoolean("libros", libros); Hilo.a(r, QUE, t); }
            case "acepta" -> { Invita i = INVITA.get(p.getUUID()); if (i == null) return; ServerPlayer r = p.server.getPlayerList().getPlayer(i.de); if (r == null) { INVITA.remove(p.getUUID()); di(p, "noesta", i.nombre); return; } if (pueden(p, r)) empieza(r, p, i.libros); }
            case "juega" -> { Duelo d = DUELOS.get(p.getUUID()); if (d == null || d.c.fin != null || d.falta >= 0) return; int yo = d.de(p.getUUID()); if ((d.c.espera != null ? d.c.espera.quien : d.c.toca) != yo) return; Accion a; try { a = Contienda.accion(new DataInputStream(new ByteArrayInputStream(q.getByteArray("b")))); } catch (IOException e) { return; } Accion llana = new Accion(a.que(), a.carta(), a.de(), a.lado(), a.a(), false); if (!d.c.puede(yo).contains(a) && !(a.que() == Que.INVOCA && d.c.puede(yo).contains(llana))) return; cuenta(p.server, d, d.c.haz(yo, a)); }
            case "rinde" -> { Duelo d = DUELOS.get(p.getUUID()); if (d != null && d.c.fin == null) cuenta(p.server, d, d.c.rinde(d.de(p.getUUID()))); }
            case "sale" -> { Duelo d = DUELOS.get(p.getUUID()); if (d != null && d.c.fin != null) sale(d, p.getUUID()); }
            default -> { }
        }
    }
    /** Cerca, en calma y sin otro duelo. Si no se puede, se dice por que. */
    private static boolean pueden(ServerPlayer p, ServerPlayer r) {
        if (jugando(p.getUUID()) || com.codecinis.grimorios.Combate.jugando(p.getUUID())) return false; if (jugando(r.getUUID()) || com.codecinis.grimorios.Combate.jugando(r.getUUID())) { di(p, "ocupado", nombre(r)); return false; } if (p.level() != r.level() || p.distanceToSqr(r) > CERCA * CERCA) { di(p, "lejos"); return false; } if (!r.isAlive() || r.isSpectator() || p.isSpectator()) return false; if (Fights.inFight(p) || Fights.inFight(r)) { di(p, "pelea"); return false; } return true;
    }
    private static void empieza(ServerPlayer a, ServerPlayer b, boolean libros) {
        if (libros) { INVITA.remove(a.getUUID()); INVITA.remove(b.getUUID()); com.codecinis.grimorios.Encuentros.personas(a, b); return; }
        INVITA.remove(a.getUUID()); INVITA.remove(b.getUUID()); Duelo d = new Duelo(); ServerPlayer[] p = {a, b}; for (int i = 0; i < 2; i++) { d.quien[i] = p[i].getUUID(); d.nombre[i] = nombre(p[i]); p[i].stopRiding(); p[i].setDeltaMovement(Vec3.ZERO); DUELOS.put(p[i].getUUID(), d); }
        d.c = Contienda.nueva(Cartas.baraja(a), Cartas.baraja(b), a.getRandom().nextLong() >>> 5); List<Suceso> l = d.c.empieza(); for (int i = 0; i < 2; i++) abre(p[i], p[1 - i], d, i, l);
    }
    private static void abre(ServerPlayer p, ServerPlayer otro, Duelo d, int yo, List<Suceso> l) { CompoundTag t = t("empieza"); t.putInt("yo", yo); t.putString("nombre", d.nombre[1 - yo]); t.putInt("ser", otro == null ? -1 : otro.getId()); t.putByteArray("b", Contienda.cuenta(l, yo)); Hilo.a(p, QUE, t); }
    private static void cuenta(MinecraftServer s, Duelo d, List<Suceso> l) { if (l.isEmpty()) return; for (int i = 0; i < 2; i++) { ServerPlayer p = s.getPlayerList().getPlayer(d.quien[i]); if (p == null) continue; CompoundTag t = t("sigue"); t.putByteArray("b", Contienda.cuenta(l, i)); Hilo.a(p, QUE, t); } if (d.c.fin != null) { d.cierra = s.getTickCount() + 1200; if (d.c.fin >= 0) com.codecinis.memoria.Cruces.duelo(s.getPlayerList().getPlayer(d.quien[d.c.fin]), s.getPlayerList().getPlayer(d.quien[1 - d.c.fin])); } }
    private static void sale(Duelo d, UUID u) { DUELOS.remove(u, d); }
    private static void corta(MinecraftServer s, Duelo d, String por, String nombre) { for (UUID u : d.quien) { DUELOS.remove(u, d); ServerPlayer p = s.getPlayerList().getPlayer(u); if (p != null) { CompoundTag t = t("cierra"); t.putString("por", por); t.putString("nombre", nombre); Hilo.a(p, QUE, t); } } }

    @SubscribeEvent public static void pasa(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || DUELOS.isEmpty() && INVITA.isEmpty()) return; MinecraftServer s = e.getServer(); int ya = s.getTickCount();
        for (var i = INVITA.entrySet().iterator(); i.hasNext(); ) { var q = i.next(); if (ya < q.getValue().hasta) continue; i.remove(); ServerPlayer p = s.getPlayerList().getPlayer(q.getValue().de); if (p != null) { ServerPlayer r = s.getPlayerList().getPlayer(q.getKey()); if (r != null) Hilo.a(r, QUE, t("vence")); di(p, "vencio", nombre(p)); } }
        for (Duelo d : new HashSet<>(DUELOS.values())) { if (d.cierra >= 0 && ya > d.cierra) { for (UUID u : d.quien) sale(d, u); continue; } if (d.falta >= 0 && ya - d.desde > VUELVE) corta(s, d, "sefue", d.nombre[d.falta]); }
    }
    /** Si se corta la conexion, el duelo espera. Si vuelve a tiempo, sigue donde estaba. */
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; UUID u = p.getUUID(); INVITA.remove(u); INVITA.values().removeIf(i -> i.de.equals(u)); Duelo d = DUELOS.get(u); if (d == null) return; int yo = d.de(u); if (d.c.fin != null) { sale(d, u); return; } if (d.falta >= 0) { for (UUID q : d.quien) sale(d, q); return; } d.falta = yo; d.desde = p.server.getTickCount(); ServerPlayer o = p.server.getPlayerList().getPlayer(d.quien[1 - yo]); if (o != null) Hilo.a(o, QUE, t("espera"));
    }
    @SubscribeEvent public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; Duelo d = DUELOS.get(p.getUUID()); if (d == null) return; int yo = d.de(p.getUUID()); d.falta = -1; ServerPlayer o = p.server.getPlayerList().getPlayer(d.quien[1 - yo]); List<Suceso> l = List.of(new Suceso("listo", yo, -1, yo, -1, 0, "", d.c.copia())); abre(p, o, d, yo, l); if (o != null) abre(o, p, d, 1 - yo, l);
    }
    @SubscribeEvent public static void alParar(ServerStoppedEvent e) { INVITA.clear(); DUELOS.clear(); }
    // Mientras dura, el mundo no los toca.
    @SubscribeEvent public static void alPegar(LivingAttackEvent e) { if (!DUELOS.isEmpty() && !e.getEntity().level().isClientSide && jugando(e.getEntity().getUUID()) && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) e.setCanceled(true); }
    @SubscribeEvent public static void alApuntar(LivingChangeTargetEvent e) { if (!DUELOS.isEmpty() && e.getNewTarget() != null && jugando(e.getNewTarget().getUUID())) e.setCanceled(true); }
}
