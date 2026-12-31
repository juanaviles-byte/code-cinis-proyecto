package com.codecinis.canciller;

import com.codecinis.core.canciller.*;
import com.codecinis.core.canciller.Acuerdo.*;
import com.codecinis.core.canciller.Puente.*;
import com.codecinis.memoria.Memoria;
import com.codecinis.viva.Portador;
import com.codecinis.viva.Vivas;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.horse.Mule;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * El puente y la posta, en una aldea que ya existe y con gente que ya vive ahi. Una carga detenida, un paso que alguien tiene que
 * cuidar y un aviso que puede ser viejo. No pone ni saca un solo bloque. Lo unico que nace es la mula y los que vienen, con su sena.
 * Es para cualquiera, lleve la clase que lleve o ninguna. La escena es del mundo y la mueve el mundo, una vez por segundo aunque
 * haya varios mirando; lo que cada uno averigua, promete y recibe es suyo.
 */
final class PuenteYPosta {
    static final String SENA = "cc_canciller"; private static final int LEJOS = 96, PASO = 26, POSTA = 44, REMEDIOS = 3, /* segundos tranquilo en la aldea antes de que algo ocurra */ CALMA = 45; private static final UUID NADIE = new UUID(0, 0);
    /** Donde ya se busco hoy y no se pudo. */ private static final Map<String, Integer> NO = new HashMap<>();
    private static final Map<UUID, Integer> QUIETO = new HashMap<>(); /* cuanto lleva alguien esperando a la mula */ private static final Map<UUID, Integer> TRABA = new HashMap<>();
    private PuenteYPosta() { }
    static void olvida() { NO.clear(); QUIETO.clear(); TRABA.clear(); }

    private static Collection<Puente> todos(net.minecraft.server.MinecraftServer s) { Episodios e = Puentes.de(s).son; return e == null ? List.of() : e.todos(); }
    static Puente de(ServerPlayer p, String aldea) { Episodios e = Puentes.de(p.server).son; return e == null ? null : e.de(aldea); }
    static boolean ocupada(ServerPlayer p, String aldea, int hoy) { Episodios e = Puentes.de(p.server).son; return e == null || e.ocupada(aldea, p.getUUID(), hoy); }
    static void ocupa(ServerPlayer p, String aldea, int hasta) { Episodios e = Puentes.de(p.server).son; if (e != null) { e.ocupa(aldea, p.getUUID(), hasta); cambio(p.server); } }
    static void desocupa(ServerPlayer p, String aldea) { Episodios e = Puentes.de(p.server).son; if (e != null && e.desocupa(aldea, p.getUUID())) cambio(p.server); }
    /** Quienes estan en medio de una escena. */
    static Set<UUID> ocupados(net.minecraft.server.MinecraftServer s) { Set<UUID> r = new HashSet<>(); for (Puente z : todos(s)) if (z.fase != Fase.CERRADO) r.addAll(List.of(z.jefa, z.guardia, z.viajera, z.mensajero, z.reten)); return r; }
    private static void cambio(net.minecraft.server.MinecraftServer s) { Puentes.de(s).setDirty(); }
    private static boolean cerca(ServerPlayer p, Puente z) { return z.mundo.equals(p.level().dimension().location().toString()) && BlockPos.of(z.campana).closerThan(p.blockPosition(), LEJOS); }
    /** El que esta pasando donde esta el, o nulo. */
    private static Puente aqui(ServerPlayer p) { for (Puente z : todos(p.server)) if (z.fase != Fase.CERRADO && cerca(p, z)) return z; return null; }
    /** Lo que venia guardado con el jugador pasa a ser de la aldea. */
    static void adopta(ServerPlayer p, Cuentas c) { if (c.viejo == null) return; Puente z = c.viejo; c.viejo = null; Episodios e = Puentes.de(p.server).son; if (e != null && e.adopta(z, p.getUUID())) cambio(p.server); if (z.entrega == Entrega.RECUPERADA) c.corrige(z.aldea); c.cambio(); }

    // ------------------------------------------------------------------ armar la escena

    private static boolean pasable(ServerLevel l, BlockPos c, double a) { int antes = c.getY(); for (int r = 8; r <= POSTA + 2; r += 3) { BlockPos b = Gente.bajo(l, c.getX() + Math.sin(a) * r, c.getZ() - Math.cos(a) * r); if (b == null || Math.abs(b.getY() - antes) > (r > 14 ? 4 : 7) || !l.getFluidState(b.below()).isEmpty()) return false; antes = b.getY(); } return true; }
    /** Tablas con agua o vacio debajo valen mas que un camino, y un camino mas que el pasto. */
    private static int vale(ServerLevel l, BlockPos c, double a) { int n = 0; for (int r = 12; r <= 38; r += 2) for (int k = -1; k <= 1; k++) { BlockPos b = Gente.suelo(l, c.getX() + Math.sin(a) * r + Math.cos(a) * k * 2, c.getZ() - Math.cos(a) * r + Math.sin(a) * k * 2); if (b == null) continue; BlockState s = l.getBlockState(b.below()); if (s.is(Blocks.DIRT_PATH)) n += 2; else if (s.is(BlockTags.PLANKS) && (!l.getFluidState(b.below(2)).isEmpty() || l.getBlockState(b.below(2)).isAir())) n += 12; } return n; }
    private static long punto(ServerLevel l, BlockPos c, double a, int r) { return Gente.bajo(l, c.getX() + Math.sin(a) * r, c.getZ() - Math.cos(a) * r).asLong(); }

    private static void arma(ServerPlayer p, Cuentas c, BlockPos b, int hoy) {
        ServerLevel l = p.serverLevel(); String k = Cancilleria.clave(l, b); Episodios todos = Puentes.de(p.server).son; if (todos == null || !todos.cabe(k, hoy) || NO.getOrDefault(k, -1) == hoy) return; Set<UUID> ocupa = new HashSet<>(); for (String r : new String[] {"aprendiz", "guardia", "viajera"}) ocupa.add(Memoria.vecino(p, r)); for (Acuerdo a : c.acuerdos) ocupa.add(a.con);
        List<Villager> g = new ArrayList<>(l.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(b).inflate(48, 20, 48), v -> v.isAlive() && !v.isBaby() && !ocupa.contains(v.getUUID()))); if (g.size() < 4) return; NO.put(k, hoy);
        double mejor = -1, otro = -1; int va = -1; for (int i = 0; i < 24; i++) { double a = i * Math.PI / 12; if (!pasable(l, b, a)) continue; int n = vale(l, b, a); if (n > va) { va = n; mejor = a; } } if (mejor < 0) return; double lejos = 1.2; for (int i = 0; i < 24; i++) { double a = i * Math.PI / 12, d = Math.abs(Math.atan2(Math.sin(a - mejor), Math.cos(a - mejor))); if (d > lejos && pasable(l, b, a)) { lejos = d; otro = a; } } if (otro < 0) return;
        Puente z = new Puente(); z.aldea = k; z.mundo = l.dimension().location().toString(); z.dia = hoy; z.campana = b.asLong(); z.puente = punto(l, b, mejor, PASO); z.sendero = punto(l, b, otro, PASO); z.posta = punto(l, b, mejor, POSTA); z.agua = va >= 24; z.porPuente = p.getRandom().nextInt(5) < 2;
        Vec3 pa = Vec3.atBottomCenterOf(BlockPos.of(z.puente)), ca = Vec3.atBottomCenterOf(b), ja = enSuelo(l, juntoA(z));
        // Solo quien puede llegar caminando: nadie sale de un pozo por un encargo. Se mira una vez, al armar la escena.
        g.removeIf(v -> { if (v.isPassenger()) return true; var r = v.getNavigation().createPath(BlockPos.containing(Gente.paso(l, v.position(), ja)), 2); return r == null || !r.canReach(); }); if (g.size() < 4) return; /* decide quien decide en la aldea; si no hay, quien este mas cerca de la campana */ Consejo q = Consejo.de(l, b); Villager manda = q == null ? null : q.alcalde(l); g.sort(Comparator.comparingDouble(v -> v == manda ? -1 : v.distanceToSqr(ca))); z.jefa = g.remove(0).getUUID(); g.sort(Comparator.comparingDouble(v -> v.distanceToSqr(pa))); z.guardia = g.remove(0).getUUID(); z.viajera = g.remove(g.size() - 1).getUUID(); z.mensajero = g.remove(0).getUUID();
        if (!todos.nace(z, hoy)) return; mula(l, z, true); cambio(p.server);
    }
    /** Al lado de la campana, hacia la salida. */
    private static Vec3 juntoA(Puente z) { Vec3 c = Vec3.atBottomCenterOf(BlockPos.of(z.campana)), d = Vec3.atBottomCenterOf(BlockPos.of(z.puente)).subtract(c).multiply(1, 0, 1).normalize(); return c.add(d.scale(6)); }
    private static Vec3 enSuelo(ServerLevel l, Vec3 v) { BlockPos b = Gente.suelo(l, v.x, v.z); return b == null ? v : Vec3.atBottomCenterOf(b); }

    private static String paso(Puente z) { return z.agua ? "@codecinis.canciller.puente" : "@codecinis.canciller.paso"; }
    private static CompoundTag sena(Puente z) { CompoundTag t = new CompoundTag(); t.putString("aldea", z.aldea); t.putInt("dia", z.dia); return t; }
    private static Mule mula(ServerLevel l, Puente z, boolean nace) {
        if (l.getEntity(z.mula) instanceof Mule m && m.isAlive()) return m; if (!nace) return null; Mule m = EntityType.MULE.create(l); if (m == null) return null; Vec3 v = enSuelo(l, juntoA(z)); m.moveTo(v.x, v.y, v.z, 0, 0); m.setPersistenceRequired(); m.setInvulnerable(true); m.setAge(0); carga(m, z.entrega != Entrega.PERDIDA);
        m.getPersistentData().put(SENA, sena(z)); z.mula = m.getUUID(); cambio(l.getServer()); l.addFreshEntity(m); return m;
    }
    private static void carga(Mule m, boolean si) { SlotAccess s = m.getSlot(499); if (m.hasChest() != si) s.set(si ? new ItemStack(Items.CHEST) : ItemStack.EMPTY); }
    /** Una mula de un episodio que ya no esta, o repetida: no vuelve a entrar al mundo. */
    static boolean sobra(Entity e) { if (!(e instanceof Mule) || !e.getPersistentData().contains(SENA) || e.getServer() == null) return false; String k = e.getPersistentData().getCompound(SENA).getString("aldea"); Episodios q = Puentes.de(e.getServer()).son; if (k.isEmpty() || q == null) return false; Puente z = q.de(k); return z == null || z.fase == Fase.CERRADO || !z.mula.equals(e.getUUID()); }

    // ------------------------------------------------------------------ hablar

    private static String rol(Puente z, UUID u) { return z == null || z.fase == Fase.CERRADO ? "" : u.equals(z.jefa) ? "jefa" : u.equals(z.guardia) ? "guardia" : u.equals(z.viajera) ? "viajera" : u.equals(z.mensajero) ? "mensajero" : u.equals(z.reten) ? "reten" : ""; }
    static String rol(ServerPlayer p, UUID u) { return rol(suyo(p, u), u); }
    /** El episodio de esa persona, o el que pasa donde esta el jugador. */
    private static Puente suyo(ServerPlayer p, UUID u) { for (Puente z : todos(p.server)) if (!rol(z, u).isEmpty()) return z; return aqui(p); }
    static void opciones(ServerPlayer p, Cuentas c, Villager v, ListTag l) {
        UUID u = v.getUUID(), yo = p.getUUID(); Puente z = suyo(p, u); if (z == null) return; boolean espera = z.fase == Fase.ESPERA, jefa = u.equals(z.jefa); Acuerdo a = c.con(u); if (espera && !rol(z, u).isEmpty()) l.add(StringTag.valueOf("cuenta")); if (espera && jefa && (a == null || a.estado != Estado.ACEPTADO)) for (String s : new String[] {"escolta", "releva", "retira"}) l.add(StringTag.valueOf(s));
        if (jefa && z.cabeOtro(yo) && (a == null || a.estado != Estado.ACEPTADO)) l.add(StringTag.valueOf("sumar"));
        if (espera && !z.reserva && !jefa && !u.equals(z.guardia) && !u.equals(z.viajera) && (a == null || !a.corre())) l.add(StringTag.valueOf("reten")); if (z.fase == Fase.CAMINO && z.manos.containsKey(yo) && z.promesa(yo) == Promesa.NINGUNA && z.salida != Salida.RETIRA && (jefa || u.equals(z.guardia) || u.equals(z.viajera))) l.add(StringTag.valueOf("nopuedo")); if (z.fase == Fase.RESUELTO && z.entrega == Entrega.PERDIDA && u.equals(z.viajera)) l.add(StringTag.valueOf("bulto"));
    }
    private static void sabe(ServerPlayer p, Cuentas c, Puente z, int indicio) { if (c.parte(z.aldea).anota(indicio)) c.cambio(); if (!z.supieron) { z.supieron = true; cambio(p.server); } }
    static void pide(ServerPlayer p, Cuentas c, Villager v, String que) {
        UUID u = v.getUUID(), yo = p.getUUID(); Puente z = suyo(p, u); if (z == null) return; String paso = paso(z), r = rol(z, u); Parte q = c.parte(z.aldea);
        switch (que) {
            case "cuenta" -> { if (z.fase != Fase.ESPERA || r.isEmpty()) return; v.getLookControl().setLookAt(p); switch (r) { case "mensajero" -> { sabe(p, c, z, Puente.MENSAJERO); Cancilleria.di(p, "dice.mensajero", paso); } case "jefa" -> { sabe(p, c, z, Puente.ECO); Cancilleria.di(p, "dice.jefa", paso); } case "guardia" -> { sabe(p, c, z, Puente.GUARDIA); Cancilleria.di(p, "dice.guardia", hacia(z, z.porPuente ? z.puente : z.sendero)); } default -> Cancilleria.di(p, "dice.viajera", paso); } Cancilleria.suena(v, SoundEvents.VILLAGER_AMBIENT, v.getVoicePitch()); }
            case "reten" -> { if (z.fase != Fase.ESPERA || z.reserva || u.equals(z.jefa) || u.equals(z.guardia) || u.equals(z.viajera)) return; z.reserva = true; z.reten = u; z.supieron = true; cambio(p.server); Cancilleria.di(p, "reten", Cancilleria.nombre(v), hacia(z, z.sendero)); Cancilleria.suena(v, SoundEvents.VILLAGER_YES, 1); }
            case "escolta", "releva", "retira" -> {
                if (!u.equals(z.jefa) || z.fase != Fase.ESPERA) return; Salida s = Salida.valueOf(que.toUpperCase(Locale.ROOT)); if (z.pide(s, q.sabe) == Falta.RESERVA) { Cancilleria.di(p, "falta.reserva", hacia(z, z.sendero)); Cancilleria.suena(v, SoundEvents.VILLAGER_NO, 1); return; } acuerda(p, c, z, q, v, s);
            }
            case "sumar" -> { if (u.equals(z.jefa) && z.cabeOtro(yo)) acuerda(p, c, z, q, v, z.salida); }
            case "nopuedo" -> { if (!z.avisa(yo)) return; cambio(p.server); Acuerdo a = c.de(q.acuerdo); if (a != null) a.rescinde(); c.ordena(); c.cambio(); Cancilleria.di(p, "nopuedo"); Cancilleria.suena(v, SoundEvents.VILLAGER_AMBIENT, 1); }
            case "bulto" -> { if (z.fase != Fase.RESUELTO || z.entrega != Entrega.PERDIDA || !u.equals(z.viajera)) return; int n = p.getInventory().countItem(Items.HONEY_BOTTLE); if (n < REMEDIOS) { Cancilleria.di(p, "bulto.falta", hacia(z, z.bulto), n, REMEDIOS); return; } if (!z.recupera()) return; cambio(p.server); p.getInventory().clearOrCountMatchingItems(s -> s.is(Items.HONEY_BOTTLE), REMEDIOS, p.inventoryMenu.getCraftSlots()); q.toma(Parte.TRAJO); c.suma(z.aldea, "bulto", 5); c.cambio(); hecho(p, "posta_recuperada", v, 8); Mule m = mula(p.serverLevel(), z, false); if (m != null) carga(m, true); Cancilleria.suena(v, SoundEvents.VILLAGER_CELEBRATE, 1); Cancilleria.di(p, "bulto.listo"); mira(p, c, z); Posta.termina(p, "recupera", "recuperada", min(z.paso)); }
            default -> { }
        }
    }
    private static String min(Enum<?> e) { return e.name().toLowerCase(Locale.ROOT); }
    private static String terminos(Salida s) { return s == Salida.ESCOLTA ? "sale_carga" : s == Salida.RELEVA ? "sale_guardia" : "espera_carga"; }
    private static void acuerda(ServerPlayer p, Cuentas c, Puente z, Parte q, Villager v, Salida s) { int hoy = Memoria.dia(p.server); Acuerdo a = c.propone("jefe", v.getUUID(), Cancilleria.nombre(v), z.aldea, z.puente, terminos(s), s == Salida.ESCOLTA ? "escolta" : s == Salida.RELEVA ? "cubre_paso" : "nada", hoy, hoy); if (a == null) { Cancilleria.di(p, "ya"); return; } a.responde(true, "si"); q.acuerdo = a.id; Cancilleria.muestra(p, v, a); }
    private static String hacia(Puente z, long a) { BlockPos c = BlockPos.of(z.campana), b = BlockPos.of(a); return "@" + Cancilleria.rumbo(b.getX() - c.getX(), b.getZ() - c.getZ()); }
    private static boolean vale(ServerPlayer p, Puente z, Acuerdo a) { return z != null && (z.fase == Fase.ESPERA && z.dia == Memoria.dia(p.server) || z.cabeOtro(p.getUUID()) && a.pide.equals(terminos(z.salida))); }
    static boolean puede(ServerPlayer p, Cuentas c, Acuerdo a) { if (vale(p, de(p, a.aldea), a)) return true; Cancilleria.di(p, "tarde"); return false; }
    static void parte(ServerPlayer p, Cuentas c, Acuerdo a) {
        Puente z = de(p, a.aldea); if (z == null) return; Parte q = c.parte(z.aldea); q.acuerdo = a.id; c.cambio(); cambio(p.server); z.supieron = true;
        if (z.fase == Fase.CAMINO) { if (z.suma(p.getUUID())) Cancilleria.di(p, "suma." + min(z.salida), paso(z)); mira(p, c, z); return; }
        if (!z.parte(a.pide.equals("sale_carga") ? Salida.ESCOLTA : a.pide.equals("sale_guardia") ? Salida.RELEVA : Salida.RETIRA, p.getUUID(), q.sabe)) { a.rescinde(); c.ordena(); return; }
        Villager w = Gente.vive(p.serverLevel(), z.viajera); Vec3 j = enSuelo(p.serverLevel(), juntoA(z)); /* si algo la retuvo, sale desde donde estaba la carga, siempre que nadie la vea aparecer */ if (w != null && w.distanceToSqr(j) > 144 && !p.hasLineOfSight(w) && p.distanceToSqr(j) > 36) w.teleportTo(j.x + 1.5, j.y, j.z + 1);
        Cancilleria.di(p, "parte." + min(z.salida), paso(z)); p.level().playSound(null, BlockPos.of(z.campana), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 1.4F, 1); mira(p, c, z);
    }

    // ------------------------------------------------------------------ una vez por segundo: la escena

    static void mundo(net.minecraft.server.MinecraftServer s) {
        if (todos(s).isEmpty()) return; int hoy = Memoria.dia(s); for (Puente z : List.copyOf(todos(s))) {
            if (z.fase == Fase.CERRADO) continue; ServerLevel l = s.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, new net.minecraft.resources.ResourceLocation(z.mundo))); if (l == null) continue; long h = l.getDayTime() % 24000;
            List<ServerPlayer> hay = new ArrayList<>(); for (ServerPlayer p : l.players()) if (p.isAlive() && !p.isSpectator() && cerca(p, z)) hay.add(p); boolean lista = !hay.isEmpty(); for (long b : new long[] {z.campana, z.puente, z.sendero, z.posta}) if (com.codecinis.mas.Cargado.esta(l, BlockPos.of(b)) && !l.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(BlockPos.of(b)))) lista = false;
            switch (z.fase) {
                case ESPERA -> { if (hoy > z.dia || h > 12000) { if (z.pasoElDia(Math.max(hoy, z.dia + 1))) { cambio(s); for (ServerPlayer p : hay) { Cuentas c = Cancilleria.de(p); if (c != null && c.parteSi(z.aldea) != null) Cancilleria.di(p, "ajeno"); } } } else if (lista) espera(l, z); }
                case CAMINO -> { if (hay.isEmpty()) { /* si se fueron, nada camina: solo corre lo prometido. Y si nadie que prometio esta jugando, espera */ if (z.manos.keySet().stream().noneMatch(u -> s.getPlayerList().getPlayer(u) != null)) continue; z.seg++; z.termina(); cambio(s); } else if (lista) camino(l, z, hay, hoy); if (z.fase == Fase.RESUELTO) z.dia = hoy; }
                case RESUELTO, AJENO -> { if (z.cierra(hoy)) { if (l.getEntity(z.mula) instanceof Mule m) m.discard(); cambio(s); } else if (lista && h < 11500) { if (hay.stream().anyMatch(p -> z.manos.containsKey(p.getUUID()))) { int n = z.vueltas; z.miraron(hoy); if (n != z.vueltas) { cambio(s); for (ServerPlayer p : hay) Cancilleria.cuenta(p); } } vuelta(l, z, hay, hoy); } }
                default -> { }
            }
        }
    }

    // ------------------------------------------------------------------ una vez por segundo: cada jugador

    static void segundo(ServerPlayer p, Cuentas c, int hoy) {
        Puente z = aqui(p); for (Parte q : List.copyOf(c.partes())) if ((q.marcas & Parte.CONTADO) != 0) { if (q.fase != Fase.CERRADO && p.tickCount % 200 < 20) { Puente x = de(p, q.aldea); if (x == null || x.fase == Fase.CERRADO) { q.fase = Fase.CERRADO; c.cambio(); Cancilleria.cuenta(p); } } } else { Puente x = de(p, q.aldea); if (x == null) continue; if (x != z && x.manos.containsKey(p.getUUID())) mira(p, c, x); } if (z != null) mira(p, c, z); else calma(p, c, hoy);
    }
    /** Aparece con calma: despues de un rato tranquilo en la aldea, de manana, nunca el primer dia ni con otro andando. */
    private static void calma(ServerPlayer p, Cuentas c, int hoy) {
        UUID yo = p.getUUID(); long h = p.serverLevel().getDayTime() % 24000; if (p.tickCount % 100 < 20) { BlockPos b = hoy < 1 || h < 500 || h > 6000 || p.getLastHurtByMob() != null && p.tickCount - p.getLastHurtByMobTimestamp() < 400 ? null : Cancilleria.campana(p.serverLevel(), p.blockPosition()); if (b == null || b.distSqr(p.blockPosition()) > 40 * 40) { QUIETO.remove(yo); return; } int n = QUIETO.merge(yo, 5, Integer::sum); if (n <= CALMA) return;
            for (Puente x : todos(p.server)) if (x.manos.containsKey(yo) && (x.fase == Fase.CAMINO || x.fase == Fase.RESUELTO && hoy < x.dia + 2)) return; QUIETO.remove(yo); arma(p, c, b, hoy); }
    }
    /** Lo que ve, lo que averigua y lo que le toca. */
    private static void mira(ServerPlayer p, Cuentas c, Puente z) {
        UUID yo = p.getUUID(); boolean aqui = cerca(p, z), mano = z.manos.containsKey(yo); Parte q = c.parteSi(z.aldea); BlockPos campana = BlockPos.of(z.campana); boolean nuevo = false;
        if (q == null) { if (!aqui || !campana.closerThan(p.blockPosition(), 48) || z.fase != Fase.ESPERA && !z.cabeOtro(yo)) return; q = c.parte(z.aldea); nuevo = true; Cancilleria.di(p, z.fase == Fase.ESPERA ? "puente.llega" : "puente.sale", paso(z), "#usa"); }
        for (Acuerdo a : List.copyOf(c.acuerdos)) if (a.episodio() && a.abierto() && a.aldea.equals(z.aldea) && !vale(p, z, a)) { c.acuerdos.remove(a); c.cambio(); nuevo = true; }
        if (aqui && z.fase == Fase.ESPERA) nuevo |= huellas(p, c, z, q); if (z.fase == Fase.CAMINO) nuevo |= cumple(p, c, z, q, aqui);
        if ((aqui || mano) && q.ve(z)) { nuevo = true; c.cambio(); if (z.entrega == Entrega.RECUPERADA) c.corrige(z.aldea); }
        if (q.fase == Fase.RESUELTO || q.fase == Fase.AJENO || q.fase == Fase.CERRADO) { if (mano) nuevo |= salda(p, c, z, q); else if (q.toma(Parte.CONTADO)) { if (q.sabe != 0) c.anota(new Cuentas.Precedente(z.dia, z.aldea, "", z.salida == Salida.NINGUNA ? "puente_nadie" : "puente_otro", min(z.entrega) + "_" + min(z.salida == Salida.NINGUNA ? Paso.NADIE : z.paso))); nuevo = true; c.cambio(); } }
        if (nuevo) { Cancilleria.guarda(p, c); Cancilleria.cuenta(p); }
    }
    /** Las huellas estan en el suelo para quien vaya a mirarlas. */
    private static boolean huellas(ServerPlayer p, Cuentas c, Puente z, Parte q) {
        boolean nuevo = false; if (p.tickCount % 100 >= 20) return false; for (boolean puente : new boolean[] {true, false}) {
            Vec3 v = en(puente ? z.puente : z.sendero); if (v.distanceToSqr(p.position()) > 18 * 18) continue; boolean nuevas = puente == z.porPuente; if (nuevas || puente) { Vec3 d = en(z.campana).subtract(v); Cancilleria.rastro(p, v, d, nuevas); Portador j = Vivas.de(p); if (j != null && Cancilleria.suya(p)) j.gesto(nuevas ? 9 : 10, v); }
            int que = puente ? Puente.HUELLA_PUENTE : Puente.HUELLA_SENDERO; if (v.distanceToSqr(p.position()) < 49 && (q.sabe & que) == 0) { sabe(p, c, z, que); Cancilleria.di(p, nuevas ? "huellas.nuevas" : puente ? "huellas.viejas" : "huellas.nada"); nuevo = true; }
        } return nuevo;
    }
    /** Mientras la carga va en camino: donde esta el que prometio, y si ya vio a los que vienen. */
    private static boolean cumple(ServerPlayer p, Cuentas c, Puente z, Parte q, boolean aqui) {
        ServerLevel l = p.serverLevel(); boolean nuevo = false; List<Husk> v = aqui ? vienen(l, z) : List.of(); Mule m = aqui && l.getEntity(z.mula) instanceof Mule x ? x : null;
        boolean lejos = !aqui || z.salida == Salida.RELEVA && p.distanceToSqr(en(z.puente)) > 40 * 40 && v.stream().noneMatch(h -> h.distanceToSqr(p) < 24 * 24) || z.salida == Salida.ESCOLTA && z.entrega == Entrega.PENDIENTE && m != null && m.distanceToSqr(p) > 28 * 28;
        int a = z.seAleja(p.getUUID(), lejos); if (a > 0) cambio(p.server); if (a == 1) Cancilleria.di(p, "te_alejas", 20); if (a == 2) { Acuerdo x = c.de(q.acuerdo); if (x != null) Cancilleria.rompe(p, c, x, "lejos", l.getEntity(z.jefa)); nuevo = true; }
        if ((q.sabe & Puente.VISTOS) == 0) for (Husk h : v) if (h.distanceToSqr(p) < 32 * 32 && p.hasLineOfSight(h)) { sabe(p, c, z, Puente.VISTOS); Cancilleria.di(p, "vienen", hacia(z, z.porPuente ? z.puente : z.sendero)); nuevo = true; break; } return nuevo;
    }
    /** Se acabo para el que prometio. Entrega, paso y promesa se anotan por separado, cada uno con quien lo vivio. Una vez, aunque llegue tarde a enterarse. */
    private static boolean salda(ServerPlayer p, Cuentas c, Puente z, Parte q) {
        if (z.fase != Fase.RESUELTO && z.fase != Fase.CERRADO || !q.toma(Parte.HECHO)) return false; q.toma(Parte.CONTADO); ServerLevel l = p.serverLevel(); UUID yo = p.getUUID(); Promesa mia = z.promesa(yo); boolean cumplida = mia == Promesa.CUMPLIDA; Acuerdo a = c.de(q.acuerdo); Entity w = l.getEntity(z.viajera), g = l.getEntity(z.guardia); if (a != null && mia != Promesa.ROTA) Cancilleria.cumple(p, c, a, l.getEntity(z.jefa)); boolean llego = z.entrega == Entrega.LLEGO;
        if (q.toma(Parte.RESPALDO) && mia != Promesa.ROTA) { int n = (llego ? 6 : 0) + (z.paso == Paso.TENIDO || z.paso == Paso.NADIE ? 6 : 0) + (z.salida == Salida.RETIRA && z.paso != Paso.PASARON ? 3 : 0); if (n > 0) c.suma(z.aldea, "puente", n); }
        hecho(p, "posta_" + (llego ? "llego" : z.entrega == Entrega.TARDE ? "tarde" : "perdida"), w, llego && cumplida ? 10 : 0); hecho(p, z.paso == Paso.PASARON ? "paso_abierto" : "paso_tenido", g, z.paso == Paso.TENIDO && mia != Promesa.ROTA ? 10 : 0); c.anota(new Cuentas.Precedente(z.dia, z.aldea, "", "puente_" + Parte.manera(z, yo), min(z.entrega) + "_" + min(z.paso)));
        Portador j = Vivas.de(p); if (j != null && Cancilleria.suya(p)) j.avisa(com.codecinis.core.viva.Hecho.PROPIO_A, 1, null); c.cambio(); Cancilleria.di(p, "resuelto"); Posta.termina(p, Parte.manera(z, yo), min(z.entrega), min(z.paso)); return true;
    }

    private static Vec3 en(long b) { return Vec3.atBottomCenterOf(BlockPos.of(b)); }
    private static Vec3 afuera(Puente z, long b) { Vec3 v = en(b); return v.add(v.subtract(en(z.campana)).multiply(1, 0, 1).normalize().scale(10)).add(0, 1.5, 0); }
    private static void quieta(Mule m, Vec3 v) { if (m.distanceToSqr(v) > 9) m.getNavigation().moveTo(v.x, v.y, v.z, 1.1); else m.getNavigation().stop(); }

    /** La carga detenida junto a la campana, el guardia en el paso y las huellas en el suelo para quien vaya a mirarlas. */
    private static void espera(ServerLevel l, Puente z) {
        Vec3 j = enSuelo(l, juntoA(z)); Mule m = mula(l, z, true); if (m != null) quieta(m, j); Villager w = Gente.vive(l, z.viajera), g = Gente.vive(l, z.guardia), e = Gente.vive(l, z.jefa), t = Gente.vive(l, z.reten), k = Gente.vive(l, z.mensajero);
        if (w != null) Gente.manda(w, j.add(1.5, 0, 1), en(z.puente).add(0, 1.5, 0), .5); if (g != null) Gente.manda(g, en(z.puente), afuera(z, z.puente), .5); if (e != null) Gente.manda(e, enSuelo(l, j.add(-2, 0, -1)), j.add(0, 1.4, 0), .5); if (k != null && k != t) Gente.manda(k, enSuelo(l, j.add(0, 0, -3)), j.add(0, 1.4, 0), .5); if (t != null) Gente.manda(t, en(z.sendero), afuera(z, z.sendero), .55);
    }

    private static List<Husk> vienen(ServerLevel l, Puente z) { return l.getEntitiesOfClass(Husk.class, new net.minecraft.world.phys.AABB(BlockPos.of(z.campana)).inflate(LEJOS, 40, LEJOS), q -> { if (!q.isAlive()) return false; CompoundTag t = q.getPersistentData().getCompound(SENA); return t.getInt("dia") == z.dia && t.getString("aldea").equals(z.aldea); }); }
    private static void nacen(ServerLevel l, Puente z) {
        Vec3 c = en(z.campana), d = en(z.porPuente ? z.puente : z.sendero).subtract(c).multiply(1, 0, 1).normalize(); for (int i = 0; i < 3; i++) { Vec3 v = c.add(d.scale(POSTA + (z.porPuente ? 8 : 2))).add(d.yRot(1.57F).scale(2 * (i - 1))); BlockPos b = Gente.suelo(l, v.x, v.z); if (b == null) continue; Husk h = EntityType.HUSK.create(l); if (h == null) continue; h.moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, 0, 0); h.setPersistenceRequired(); h.setCanPickUpLoot(false); h.getPersistentData().put(SENA, sena(z)); l.addFreshEntity(h); }
    }
    /** A los que estan ahi. */
    private static void dice(List<ServerPlayer> hay, String clave, Object... con) { for (ServerPlayer p : hay) Cancilleria.di(p, clave, con); }
    private static void camino(ServerLevel l, Puente z, List<ServerPlayer> hay, int hoy) {
        var s = l.getServer(); boolean relevo = z.salida == Salida.RELEVA; Mule m = mula(l, z, true); List<Husk> v = vienen(l, z);
        z.seg++; if (z.seg % 5 == 0) cambio(s); Villager w = Gente.vive(l, z.viajera), g = Gente.vive(l, z.guardia), t = Gente.vive(l, z.reten); Vec3 j = enSuelo(l, juntoA(z)); boolean camina = !z.salida.equals(Salida.RETIRA) && z.entrega == Entrega.PENDIENTE;
        if (w != null) { Gente.aguanta(w); Vec3 meta = !camina ? j.add(1.5, 0, 1) : w.distanceToSqr(en(z.puente)) < 36 || (z.marcas & Puente.VUELTA) != 0 ? en(z.posta) : en(z.puente); if (camina && meta.equals(en(z.posta)) && z.toma(Puente.VUELTA)) cambio(s); /* no deja atras a la mula */ boolean aguarda = camina && m != null && m.distanceToSqr(w) > 64 && w.distanceToSqr(en(z.campana)) > m.distanceToSqr(en(z.campana)); Gente.manda(w, aguarda ? w.position() : Gente.paso(l, w.position(), meta), aguarda ? m.position() : null, .6);
            // Cayo en un hoyo y no sale: vuelve a su lado cuando nadie mira, y si no hay caso, igual.
            if (!aguarda) TRABA.remove(z.mula); else { int n = TRABA.merge(z.mula, 1, Integer::sum); if (n > 40 || n > 15 && hay.stream().noneMatch(p -> p.hasLineOfSight(m) || p.hasLineOfSight(w))) { TRABA.remove(z.mula); m.getNavigation().stop(); m.teleportTo(w.getX(), w.getY(), w.getZ()); } } }
        if (m != null) { Vec3 q = w == null || !camina ? j : w.position(); if (m.distanceToSqr(q) > 7) { Vec3 x = Gente.paso(l, m.position(), q); m.getNavigation().moveTo(x.x, x.y, x.z, 1.3); } }
        if (g != null) { Gente.aguanta(g); boolean con = relevo && camina && z.confian(); Gente.manda(g, con && w != null ? Gente.paso(l, g.position(), w.position().add(1.5, 0, 0)) : Gente.paso(l, g.position(), en(z.puente)), con ? null : afuera(z, z.puente), .6); }
        if (t != null) { Gente.aguanta(t); Gente.manda(t, en(z.sendero), afuera(z, z.sendero), .55); }
        // La guardia tambien pega: por eso importa donde esta.
        if (g != null) for (Husk h : v) if (h.distanceToSqr(g) < 9) { g.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); h.hurt(g.damageSources().mobAttack(g), 5); h.knockback(.5, g.getX() - h.getX(), g.getZ() - h.getZ()); Cancilleria.suena(g, SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1); break; }
        if (z.seg >= 12 && z.toma(Puente.BULTO)) { nacen(l, z); cambio(s); return; }
        if (camina && m != null && m.distanceToSqr(en(z.posta)) < 30 && z.llega()) { dice(hay, "carga.llega"); m.playSound(SoundEvents.MULE_AMBIENT, 1, 1); cambio(s); }
        for (Husk h : v) {
            if (h.getTarget() == null || !h.getTarget().isAlive()) { Vec3 q = camina && m != null && h.distanceToSqr(m) < 400 ? m.position() : en(z.campana); Vec3 x = Gente.paso(l, h.position(), h.distanceToSqr(en(z.campana)) > 34 * 34 && q.equals(en(z.campana)) ? en(z.porPuente ? z.puente : z.sendero) : q); h.getNavigation().moveTo(x.x, x.y, x.z, 1); }
            if (t != null && h.distanceToSqr(t) < 24 * 24 && t.hasLineOfSight(h) && z.seg % 8 == 0) { l.playSound(null, BlockPos.of(z.campana), SoundEvents.BELL_BLOCK, SoundSource.NEUTRAL, 2, 1.1F); for (ServerPlayer p : hay) { Cuentas c = Cancilleria.de(p); if (c == null || c.parteSi(z.aldea) == null || (c.parteSi(z.aldea).sabe & Puente.VISTOS) != 0) continue; sabe(p, c, z, Puente.VISTOS); Cancilleria.di(p, "campana", hacia(z, z.sendero)); Cancilleria.cuenta(p); } }
        }
        if (camina && m != null) for (Husk h : v) if (h.distanceToSqr(m) < 7) { if (z.alcanzan()) { carga(m, false); z.bulto = m.blockPosition().asLong(); ItemEntity i = new ItemEntity(l, m.getX(), m.getY() + .6, m.getZ(), new ItemStack(Items.HONEY_BOTTLE, REMEDIOS)); i.setUnlimitedLifetime(); l.addFreshEntity(i); m.playSound(SoundEvents.CHEST_LOCKED, 1, .7F); dice(hay, "carga.cae"); } cambio(s); break; }
        if (v.stream().anyMatch(h -> h.distanceToSqr(en(z.campana)) < 100) && z.entran()) { dice(hay, "entran"); cambio(s); } if (z.seg > 14 && v.isEmpty() && z.frenan()) { dice(hay, "frenan"); cambio(s); }
        if (z.termina()) cambio(s);
    }
    private static void hecho(ServerPlayer p, String tipo, Entity v, int cuanto) { long n = Memoria.confirma(p, tipo, v, ""); if (n != 0 && v != null && cuanto != 0) { Memoria.cambia(v, p, Memoria.Faceta.CONFIANZA, cuanto, n); Memoria.cambia(v, p, Memoria.Faceta.RESPETO, cuanto / 2, n); } }
    /** Los dias siguientes: cada uno esta donde lo dejo lo que paso. No se explica. */
    private static void vuelta(ServerLevel l, Puente z, List<ServerPlayer> hay, int hoy) {
        List<String> s = z.seVe(); if (s.isEmpty()) return; Vec3 j = enSuelo(l, juntoA(z)); Mule m = mula(l, z, z.fase == Fase.AJENO || hoy > z.dia); Villager w = Gente.vive(l, z.viajera), g = Gente.vive(l, z.guardia), k = Gente.vive(l, z.mensajero);
        if (m != null) { carga(m, !s.contains("sin_carga")); quieta(m, j); } boolean sola = s.contains("paso_solo"), dos = s.contains("dos_en_el_paso");
        if (g != null) { Gente.mano(g, sola ? ItemStack.EMPTY : new ItemStack(Items.SHIELD)); Vec3 q = sola ? enSuelo(l, j.add(-3, 0, 0)) : en(z.puente); Gente.manda(g, Gente.paso(l, g.position(), q), sola ? j : afuera(z, z.puente), .5); } if (k != null && dos) { Gente.mano(k, new ItemStack(Items.BELL)); Gente.manda(k, Gente.paso(l, k.position(), enSuelo(l, en(z.puente).add(1.6, 0, 1.6))), afuera(z, z.puente), .5); }
        if (w == null) return; if (s.contains("sin_carga")) { Gente.mano(w, ItemStack.EMPTY); Gente.manda(w, Gente.paso(l, w.position(), en(z.puente)), en(z.bulto).add(0, 1, 0), .5); return; } if (!s.contains("remedios")) { Gente.mano(w, new ItemStack(Items.LEAD)); Gente.manda(w, j.add(1.5, 0, 1), m == null ? null : m.getEyePosition(), .5); return; }
        // A quien la acompaño se le acerca y le da algo. Una vez, y se guarda en el mismo momento.
        Gente.mano(w, new ItemStack(Items.HONEY_BOTTLE)); ServerPlayer p = null; Cuentas c = null; if (hoy > z.dia) for (ServerPlayer x : hay) { Cuentas k2 = Cancilleria.de(x); Parte q = k2 == null ? null : k2.parteSi(z.aldea); if (q == null || z.promesa(x.getUUID()) != Promesa.CUMPLIDA && (q.marcas & Parte.TRAJO) == 0 || (q.marcas & Parte.REGALO) != 0 || x.distanceToSqr(w) > 14 * 14) continue; if (p == null || x.distanceToSqr(w) < p.distanceToSqr(w)) { p = x; c = k2; } }
        if (p == null) { ServerPlayer x = l.getNearestPlayer(w, 10) instanceof ServerPlayer y ? y : null; Gente.manda(w, j.add(1.5, 0, 1), x == null ? null : x.getEyePosition(), .5); return; }
        if (p.distanceToSqr(w) > 9) { Gente.manda(w, p.position(), p.getEyePosition(), .6); return; } if (c.parte(z.aldea).toma(Parte.REGALO)) { Cancilleria.da(p, new ItemStack(Items.HONEY_BOTTLE, 2)); p.giveExperiencePoints(20); w.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true); Cancilleria.suena(w, SoundEvents.VILLAGER_YES, 1.1F); c.cambio(); Cancilleria.guarda(p, c); }
    }

    static void muere(Villager v) { var s = v.getServer(); for (Puente z : todos(s)) { if (rol(z, v.getUUID()).isEmpty()) continue; if (z.fase == Fase.ESPERA) z.pasoElDia(z.dia + 1); else if (v.getUUID().equals(z.reten)) z.reten = NADIE; else continue; cambio(s); } }
    /** Cayo peleando: eso no es dejar el puesto. */
    static void cae(ServerPlayer p, Cuentas c) { for (Puente z : todos(p.server)) { Mano m = z.manos.get(p.getUUID()); if (m == null || z.fase != Fase.CAMINO) continue; m.lejos = 0; if (z.avisa(p.getUUID())) { Acuerdo a = c.parteSi(z.aldea) == null ? null : c.de(c.parteSi(z.aldea).acuerdo); if (a != null) a.rescinde(); c.ordena(); } cambio(p.server); } }

    // ------------------------------------------------------------------ lo que ve su libro

    /** Los lados se nombran por su rumbo. Por donde vienen de verdad no viaja hasta que se ve. */
    static void cuenta(ServerPlayer p, Cuentas c, String aldea, CompoundTag t) {
        boolean supo = false; for (Parte x : c.partes()) supo |= x.sabe != 0 || x.acuerdo != 0 || x.marcas != 0 && x.marcas != Parte.CONTADO; t.putBoolean("supo", supo); Parte k = c.cuenta(aldea); Puente z = k == null ? null : de(p, k.aldea); if (z == null) return; UUID yo = p.getUUID(); CompoundTag q = new CompoundTag(); boolean mano = z.manos.containsKey(yo);
        /* no estaba, y algo cambio: eso no lo sabe */ q.putString("fase", k.fase == z.fase || z.fase == Fase.CERRADO && (k.marcas & Parte.CONTADO) != 0 ? min(z.fase) : "sin_ver"); q.putBoolean("aqui", z.aldea.equals(aldea)); q.putBoolean("agua", z.agua); q.putString("salida", min(k.salida)); q.putString("entrega", min(k.entrega)); q.putString("paso", min(k.paso)); q.putString("promesa", min(z.promesa(yo))); q.putBoolean("mano", mano); q.putBoolean("suma", z.cabeOtro(yo)); q.putBoolean("reserva", k.reserva); q.putBoolean("supo", k.sabe != 0 || mano || k.marcas != 0); /* todavia no volvio a mirar, o alguien quiere darle algo */ q.putBoolean("vuelve", mano && (z.vueltas == 0 || z.promesa(yo) == Promesa.CUMPLIDA && (k.entrega == Entrega.LLEGO || k.entrega == Entrega.RECUPERADA) && (k.marcas & Parte.REGALO) == 0)); q.putInt("sabe", k.sabe); q.putInt("claro", z.claro(k.sabe)); q.putString("alpuente", hacia(z, z.puente).substring(1)); q.putString("alsendero", hacia(z, z.sendero).substring(1)); if (k.entrega == Entrega.PERDIDA) q.putString("albulto", hacia(z, z.bulto).substring(1));
        if ((k.sabe & Puente.GUARDIA) != 0) q.putString("oyo", hacia(z, z.porPuente ? z.puente : z.sendero).substring(1)); if ((k.sabe & Puente.HUELLA_PUENTE) != 0) q.putBoolean("huella_puente", z.porPuente); if ((k.sabe & Puente.HUELLA_SENDERO) != 0) q.putBoolean("huella_sendero", !z.porPuente);
        boolean ensaya = Cancilleria.suya(p) && Tablero.puede(z, k.sabe); q.putBoolean("ensaya", ensaya); if (ensaya) { q.putBoolean("porpuente", z.porPuente); ListTag l = new ListTag(); for (Tablero.Pieza pi : Tablero.Pieza.values()) for (Tablero.Lugar lu : Tablero.Lugar.values()) { Tablero.Ensayo e = Tablero.mueve(z, k.sabe, pi, lu); CompoundTag x = new CompoundTag(); x.putInt("s", e.sabido()); x.putInt("a", e.abre()); x.putString("c", e.clave()); l.add(x); } q.put("ensayo", l); int[] es = new int[3]; for (int i = 0; i < 3; i++) es[i] = Tablero.estuvo(z, Tablero.Pieza.values()[i]).ordinal(); q.putIntArray("estuvo", es); } t.put("puente", q);
    }
    /** Para probar: la escena en una linea. */
    static Puente prueba(ServerPlayer p) { Puente z = aqui(p); if (z != null) return z; Parte q = Cancilleria.de(p).cuenta(""); return q == null ? null : de(p, q.aldea); }
    static String estado(ServerPlayer p) { Cuentas c = Cancilleria.de(p); Puente z = prueba(p); Parte q = z == null ? null : c.parteSi(z.aldea); ServerLevel l = p.serverLevel(); if (z == null) { BlockPos b = Cancilleria.campana(l, p.blockPosition()); if (b == null) return "sin puente ni campana"; int n = 0; for (int i = 0; i < 24; i++) if (pasable(l, b, i * Math.PI / 12)) n++; return "sin puente; campana " + b.toShortString() + ", gente " + l.getEntitiesOfClass(Villager.class, new net.minecraft.world.phys.AABB(b).inflate(48, 20, 48), v -> !v.isBaby()).size() + ", lados pasables " + n + ", ya se busco " + NO + ", quieto " + QUIETO + ", episodios " + todos(p.server).size(); } return z.fase + " " + z.salida + " " + z.entrega + " " + z.paso + " " + z.promesa(p.getUUID()) + " manos " + z.manos.size() + " de " + todos(p.server).size() + " dia " + z.dia + " vueltas " + z.vueltas + " seg " + z.seg + " porPuente " + z.porPuente + " agua " + z.agua + " reserva " + z.reserva + " sabe " + (q == null ? "-" : q.sabe + " vio " + q.fase + " marcas " + q.marcas) + " suyas " + z.marcas + " campana " + BlockPos.of(z.campana).toShortString() + " paso " + BlockPos.of(z.puente).toShortString() + " sendero " + BlockPos.of(z.sendero).toShortString() + " posta " + BlockPos.of(z.posta).toShortString() + " mula " + (l.getEntity(z.mula) instanceof Mule m ? m.blockPosition().toShortString() + (m.hasChest() ? " con carga" : " sin carga") : "no esta") + " guardia " + pos(l, z.guardia) + " viajera " + pos(l, z.viajera) + " vienen " + vienen(l, z).size(); }
    private static String pos(ServerLevel l, UUID u) { Villager v = Gente.vive(l, u); return v == null ? "no esta" : v.blockPosition().toShortString() + " " + v.getMainHandItem().getItem(); }
}
