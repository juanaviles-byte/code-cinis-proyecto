package com.codecinis.aldeas;

import com.codecinis.core.aldeas.*;
import com.codecinis.memoria.Memoria;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.*;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;

/**
 * El dia de cada persona, en cuerpo: a donde va, que hace al llegar, con quien, y como camina segun como esta. Las cuentas viven en
 * {@code core/aldeas}; aqui se camina. Solo pasa cerca de un jugador, cada quien piensa una vez por segundo, y mas lejos, menos.
 */
public final class Vida {
    /** Lo que alguien hace ahora. {@code urgente}: no lo cambia la hora, solo su plazo. */
    static final class Plan { Hace hace; BlockPos a, bloque; Vec3 mira; double prisa = .5; Item mano; Tareas.Tarea t; int queda = 200, sin, quieto, falla; double mejor = 1e9; long vez, hasta = Long.MAX_VALUE; boolean llego, urgente, sienta, fila; Entity asiento; UUID con; String por = ""; }
    private static final int CERCA = 48, VE = 80, ALDEAS = 3; static final String SENA = "cc_asiento";
    private static final Map<UUID, Plan> PLAN = new HashMap<>(); private static final Map<String, LinkedHashSet<UUID>> FILA = new HashMap<>(); private static final List<Pueblo> VIVAS = new ArrayList<>(); private static final Map<Integer, Schedule> HORARIOS = new HashMap<>(); private static final Map<UUID, Integer> TRABADO = new HashMap<>(); private static final List<Entity> SOBRAN = new ArrayList<>();
    /** Para probar: tareas terminadas por aldea, y lo que cuesta. */ public static final Map<String, Integer> HECHAS = new TreeMap<>(); public static long nanos, ticks, peor; /** Solo para medir cuanto cuesta tenerla. */ static boolean apagada;
    private Vida() { }
    public static void conecta() { MinecraftForge.EVENT_BUS.register(Vida.class); ConectaAldeas.conecta(); }

    private static long caminoEn = -1;
    /** Buscar por donde ir es lo mas caro que hace la gente: a lo mas uno por tick, y los demas esperan el siguiente. */
    private static boolean turnoDeCamino(ServerLevel l) { long t = l.getGameTime(); if (caminoEn == t) return false; caminoEn = t; return true; }
    static int trabado(UUID u) { return TRABADO.getOrDefault(u, 0); } static boolean ocupada(Villager v) { return quieto(v); }
    static Plan plan(UUID u) { return PLAN.get(u); } static Collection<Pueblo> vivas() { return VIVAS; }
    static void rolNuevo(Pueblo p, List<Comunidad.Cambio> son) { for (Comunidad.Cambio q : son) if (q.que().equals("rol")) { PLAN.remove(q.quien()); for (Villager v : p.estan) if (v.getUUID().equals(q.quien())) ConectaAldeas.cuenta(v, null); } }

    // ------------------------------------------------------------------ las aldeas que alguien mira

    @SubscribeEvent public static void alPasar(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return; MinecraftServer s = e.getServer(); int t = s.getTickCount(); if (t % 20 == 3) busca(s); if (apagada) return; if (!SOBRAN.isEmpty()) { for (Entity x : SOBRAN) x.discard(); SOBRAN.clear(); } if (VIVAS.isEmpty()) return; long de = reloj(); int hoy = Memoria.dia(s);
        for (Pueblo p : List.copyOf(VIVAS)) { ServerLevel l = p.mundo(s); if (l != null) try { corre(l, p, t, hoy); } catch (RuntimeException x) { if (t % 200 == 0) com.mojang.logging.LogUtils.getLogger().error("Vida: fallo una aldea", x); } }
        Faenas.pasa(s, t); de = reloj() - de; nanos += de; ticks++; peor = Math.max(peor, de);
    }
    /** En el banco de pruebas cuenta solo lo que trabajo este hilo; con la maquina ocupada, el reloj de pared miente. */ private static long reloj() { return Tratos.ECO == null ? System.nanoTime() : java.lang.management.ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime(); }
    private static void busca(MinecraftServer s) {
        Set<Pueblo> ve = new LinkedHashSet<>(); for (ServerPlayer j : s.getPlayerList().getPlayers()) if (!j.isSpectator()) { Pueblo p = Aldeas.alcanza(j.serverLevel(), j.blockPosition(), true); if (p == null && VIVAS.stream().anyMatch(q -> cerca(j, q, VE + 24))) for (Pueblo q : VIVAS) if (cerca(j, q, VE + 24)) p = q; if (p != null) ve.add(p); }
        for (Pueblo p : List.copyOf(VIVAS)) if (!ve.contains(p)) { p.viva = false; VIVAS.remove(p); for (Villager v : p.estan) suelta(v); p.estan = List.of(); FILA.remove(p.clave); Semblante.deja(p); }
        for (Pueblo p : ve) if (!VIVAS.contains(p) && VIVAS.size() < ALDEAS) { p.viva = true; p.desde = s.getTickCount(); p.censo = -999; if (p.sitios == null) p.sitios = new Sitios(); VIVAS.add(p); }
    }
    private static boolean cerca(ServerPlayer j, Pueblo p, int r) { return p.clave.startsWith(j.level().dimension().location() + "|") && Aldeas.lejos(p.campana, j.blockPosition()) < (double) r * r; }

    private static void corre(ServerLevel l, Pueblo p, int t, int hoy) {
        // Primero se mira que hay; despues quien vive; recien entonces pasan los dias que faltaban.
        if (p.medida != hoy) { if (p.sitios.mide(l, p)) { p.medida = hoy; if (p.sitios.entera) p.sitios.cuenta(l, p); if (p.c.dia >= hoy) Semblante.dia(l, p); } else if (!p.sitios.lista) return; } if (t - p.desde < 40) return;
        if (t - p.censo >= 100) { p.censo = t; Censo.pasa(l, p, hoy); if (p.c.gente.isEmpty()) return; if (p.c.dia < hoy) { p.avisa(l, p.c.pasa(hoy)); p.avisa(l.getServer()); Semblante.dia(l, p); Llegadas.pasa(l, p, hoy); Viajes.pasa(l, p, hoy); } }
        int n = p.estan.size(); for (int i = 0; i < n; i++) { if ((t + i * 7) % 10 != 0) continue; Villager v = p.estan.get(i); if (v.isRemoved() || !v.isAlive()) continue; ServerPlayer j = (ServerPlayer) l.getNearestPlayer(v.getX(), v.getY(), v.getZ(), 200, q -> !q.isSpectator()); double d = j == null ? 1e9 : j.distanceToSqr(v); int cada = d < 100 ? 10 : d < CERCA * CERCA ? 20 : 80; if ((t + i * 7) % cada != 0) continue; piensa(l, p, v, j, d, hoy, t); } Semblante.pasa(l, p, t);
    }

    // ------------------------------------------------------------------ una persona

    private static final long LUZ = 24000;
    private static boolean quieto(Villager v) { var b = v.getBrain(); return v.isTrading() || v.isSleeping() || v.isPassenger() && (PLAN.get(v.getUUID()) == null || v.getVehicle() != PLAN.get(v.getUUID()).asiento) || b.hasMemoryValue(MemoryModuleType.HURT_BY_ENTITY) || b.hasMemoryValue(MemoryModuleType.NEAREST_HOSTILE) || v.getVillagerXp() == 0 && b.hasMemoryValue(MemoryModuleType.POTENTIAL_JOB_SITE) && !deLasNuestras(v) || Censo.mandado(v); }
    /** En una aldea con construcciones propias el oficio ya sale del rol: no hace falta que corran tras cada barrica. */ private static boolean deLasNuestras(Villager v) { Pueblo p = Aldeas.vive(v.getServer(), v.getUUID()); return p != null && p.sitios != null && !p.sitios.piezas.isEmpty(); }
    static String porque(Villager v) { var b = v.getBrain(); return (v.isTrading() ? "comercia " : "") + (v.isPassenger() ? "montada " : "") + (b.hasMemoryValue(MemoryModuleType.HURT_BY_ENTITY) ? "golpe " : "") + b.getMemory(MemoryModuleType.NEAREST_HOSTILE).map(x -> "enemigo:" + EntityType.getKey(x.getType()).getPath() + " ").orElse("") + (b.hasMemoryValue(MemoryModuleType.POTENTIAL_JOB_SITE) ? "puesto " : "") + (Censo.mandado(v) ? "mandada" : ""); }
    private static void piensa(ServerLevel l, Pueblo p, Villager v, ServerPlayer j, double d, int hoy, int t) {
        Alguien a = p.de(v); if (a == null) return; UUID u = v.getUUID(); long ya = l.getGameTime(); reloj(v, a, p.c); Plan q = PLAN.get(u); if (quieto(v)) { if (q != null) suelta(v); return; } int hasta = q != null && q.llego && q.hace == Hace.TRABAJA ? 24 : 3; if (l.isDay() && v.shouldRestock() && v.getBrain().getMemory(MemoryModuleType.JOB_SITE).filter(g -> g.dimension() == l.dimension() && g.pos().closerThan(v.blockPosition(), hasta)).isPresent()) v.restock();
        if (v.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.getGoal() instanceof Camina)) { v.goalSelector.addGoal(3, new Camina(v)); /* el juego no les deja cruzar rieles, y en una aldea de mina eso es no poder ir a ninguna parte */ v.setPathfindingMalus(net.minecraft.world.level.pathfinder.BlockPathTypes.UNPASSABLE_RAIL, 0); } if (Faenas.manda(l, p, v, a, q)) return;
        if (j != null && d < 49 && a.aparta(j.getUUID()) && (q == null || !q.por.equals("aparta"))) { aparta(l, v, a, j); return; } if (j != null && d < 81 && ya % 20 < 10) Tratos.cerca(l, p, v, a, j, d, hoy);
        if (q != null && q.urgente) { if (ya >= q.hasta) suelta(v); else if (q.llego) actua(l, p, v, a, q, t); return; } Hace h = Hace.a(a, p.c, (int) (l.getDayTime() % LUZ), l.isRaining(), hoy); if (h == Hace.DUERME && a.cama == Long.MIN_VALUE) { if (q != null) suelta(v); return; }
        if (q == null || q.hace != h) { Integer x = TRABADO.get(u); if (x != null && x > 3) { /* no pudo llegar a varias partes: se queda por ahi, y en un rato prueba de nuevo */ if (l.random.nextInt(4) != 0) return; Vec3 c = DefaultRandomPos.getPos(v, 8, 4); if (c != null) { TRABADO.put(u, x > 9 ? 1 : x + 1); manda(v, ir(BlockPos.containing(c), null, .45, Items.AIR, ya + 200 + l.random.nextInt(200), "cerca")); } return; } if (q != null) suelta(v); q = nuevo(l, p, v, a, h, hoy); if (q != null) PLAN.put(u, q); return; }
        if (q.llego) actua(l, p, v, a, q, t);
    }
    /** El reloj del cuerpo: a que hora se acuesta y a que hora se levanta. El juego se encarga del resto. */
    private static void reloj(Villager v, Alguien a, Comunidad c) { int[] h = Hace.cama(a, c); int d = h[0] / 500 * 500, s = h[1] / 250 * 250; Schedule x = HORARIOS.computeIfAbsent(d << 16 | s, k -> { ScheduleBuilder b = new ScheduleBuilder(new Schedule()); if (s < d) b.changeActivityAt(s, Activity.IDLE).changeActivityAt(d, Activity.REST); else b.changeActivityAt(d, Activity.REST).changeActivityAt(s, Activity.IDLE); return b.build(); }); if (v.getBrain().getSchedule() != x) v.getBrain().setSchedule(x); }

    static Plan ir(BlockPos a, Vec3 mira, double prisa, Item mano, long hasta, String por) { Plan q = new Plan(); q.a = a; q.mira = mira; q.prisa = prisa; q.mano = mano; q.hasta = hasta; q.urgente = true; q.por = por; q.hace = Hace.ESTAR; q.queda = 9999; return q; }
    static void manda(Villager v, Plan q) { Plan x = PLAN.get(v.getUUID()); if (x != null && x.urgente && q.por.equals(x.por) && x.a != null && x.a.equals(q.a)) { x.hasta = q.hasta; return; } suelta(v); if (v.isSleeping()) v.stopSleeping(); PLAN.put(v.getUUID(), q); }
    private static void aparta(ServerLevel l, Villager v, Alguien a, ServerPlayer j) { Vec3 x = DefaultRandomPos.getPosAway(v, 12, 5, j.position()); if (x == null) return; manda(v, ir(BlockPos.containing(x), j.getEyePosition(), .72, Items.AIR, l.getGameTime() + 70, "aparta")); if (l.random.nextInt(3) == 0) v.playSound(SoundEvents.VILLAGER_NO, .5F, v.getVoicePitch()); }

    private static int suyo(Alguien a, int cual, int hoy, int cuantos) { return Math.floorMod(a.suyo(cual, 9973) + hoy * 17, cuantos); }
    /** Alrededor de un punto, cada uno en su lugar y mirando al medio. */
    private static BlockPos ronda(ServerLevel l, BlockPos c, int cual, double r) { for (int i = 0; i < 6; i++) { double x = (cual + i * 5) * 2.399; BlockPos b = Sitios.pisa(l, BlockPos.containing(c.getX() + .5 + Math.cos(x) * r, c.getY(), c.getZ() + .5 + Math.sin(x) * r)); if (b != null && Math.abs(b.getY() - c.getY()) < 3) return b; } return c; }

    private static Plan nuevo(ServerLevel l, Pueblo p, Villager v, Alguien a, Hace h, int hoy) {
        Plan q = new Plan(); q.hace = h; Sitios s = p.sitios; Tipo t = p.t(); boolean triste = a.animo < -35; q.prisa = triste ? .4 : a.mayor() ? .42 : a.chico() ? .62 : a.animo > 40 ? .56 : .5; q.queda = 400 + l.random.nextInt(500); BlockPos cama = a.cama == Long.MIN_VALUE ? null : BlockPos.of(a.cama);
        switch (h) {
            case DUERME -> { if (cama == null || !com.codecinis.mas.Cargado.esta(l, cama)) return null; q.a = Sitios.junto(l, cama); if (q.a == null) q.a = cama.above(); q.mira = Vec3.atCenterOf(cama); q.mano = Items.AIR; q.queda = 6000; }
            case CASA, TECHO -> { q.a = cama != null && com.codecinis.mas.Cargado.esta(l, cama) ? Sitios.junto(l, cama) : s.uno(l, p, "casa", a.suyo(5, 50)); q.mira = null; q.sienta = l.random.nextInt(2) == 0; q.mano = Items.AIR; if (q.a == null) q.a = v.blockPosition(); }
            case AGUA -> { BlockPos b = pozo(l, p); q.fila = true; q.a = b; q.mira = Vec3.atCenterOf(b); q.mano = Items.BUCKET; q.queda = 5000; FILA.computeIfAbsent(p.clave, k -> new LinkedHashSet<>()).add(a.id); }
            case DESAYUNA, MESA -> { BlockPos b = h == Hace.DESAYUNA ? s.cerca(l, p, "comida", v.blockPosition(), 0) : s.cerca(l, p, "comida", v.distanceToSqr(p.campana.getCenter()) > 1600 ? v.blockPosition() : p.campana, hoy); /* el pan de la manana se come en casa, salvo que la cocina quede al lado */ if (h == Hace.DESAYUNA && cama != null && com.codecinis.mas.Cargado.esta(l, cama) && b.distSqr(v.blockPosition()) > 400) { q.a = Sitios.lado(l, cama); q.sienta = true; q.mano = p.c.nivel[1] == 0 ? Items.BOWL : Tareas.come(t, a.suyo(10, 30) + hoy); if (q.a != null) break; } q.a = ronda(l, b, a.suyo(9, 12), 1.8 + a.suyo(8, 3) * .5); q.mira = Vec3.atCenterOf(b); q.sienta = true; q.mano = p.c.nivel[1] == 0 ? Items.BOWL : Tareas.come(t, a.suyo(10, 30) + hoy); }
            case TRABAJA -> { trabaja(l, p, v, a, q, hoy); }
            case PLAZA, FIESTA -> { BlockPos b = s.uno(l, p, "plaza", hoy); Alguien o = p.c.de(p.c.amigo(a)); int k = o != null && a.id.compareTo(o.id) > 0 ? o.suyo(9, 12) + 1 : a.suyo(9, 12); q.a = ronda(l, b, k, h == Hace.FIESTA ? 2.5 + a.suyo(8, 3) : 3 + o_(o, a) * 1.5); q.con = o == null ? null : o.id; q.mira = Vec3.atCenterOf(b); q.sienta = h == Hace.PLAZA && (a.mayor() || l.random.nextInt(3) == 0); q.mano = a.rol == Rol.MUSICA || a.rol == Rol.ALCALDE || a.rol == Rol.ABUELO ? Tareas.lleva(t, a.rol) : Items.AIR; }
            case ESTAR, SOLO -> { q.a = s.cerca(l, p, "estar", v.blockPosition(), h == Hace.SOLO ? 2 : a.suyo(12, 40) + hoy); q.sienta = true; q.mano = h == Hace.ESTAR && a.es(Rasgo.CURIOSA) ? Items.BOOK : Items.AIR; q.queda += 500; }
            case VISITA -> { UUID o = p.c.amigo(a); if (o == null && !a.familia.isEmpty()) o = a.familia.get(0); Villager x = o != null && l.getEntity(o) instanceof Villager y && y.isAlive() && !y.isSleeping() ? y : null; if (x == null) { q.a = s.uno(l, p, "plaza", hoy); q.mira = Vec3.atCenterOf(q.a); } else { q.con = o; q.a = ronda(l, x.blockPosition(), a.suyo(9, 12), 1.6); q.mira = x.getEyePosition(); } q.mano = Items.AIR; }
            case JUEGA -> { BlockPos b = s.uno(l, p, "plaza", hoy); q.a = null; for (int i = 0; i < 5 && q.a == null; i++) q.a = Sitios.afuera(l, p, b.getX() + l.random.nextInt(19) - 9, b.getZ() + l.random.nextInt(19) - 9); if (q.a == null) q.a = b; q.prisa = triste ? .5 : .75 + l.random.nextFloat() * .15; q.queda = 40 + l.random.nextInt(80); q.mano = Items.AIR; for (Villager x : p.estan) if (x != v && x.isBaby() && x.distanceToSqr(v) < 200) { q.con = x.getUUID(); if (l.random.nextBoolean()) q.a = x.blockPosition(); break; } }
            case TABERNA -> { BlockPos b = s.uno(l, p, "taberna", 0); q.a = ronda(l, b, a.suyo(9, 12), 1.6 + a.suyo(8, 4) * .5); q.mira = Vec3.atCenterOf(b); q.sienta = true; q.mano = l.random.nextBoolean() ? Items.GLASS_BOTTLE : Tareas.come(t, a.suyo(10, 30)); }
            case RONDA -> { List<BlockPos> r = s.de(l, p, "guardia"); int k = (int) (l.getGameTime() / 700) + a.suyo(14, 12); q.a = s.uno(l, p, "guardia", k); Vec3 c = Vec3.atCenterOf(q.a); q.mira = c.add(c.subtract(Vec3.atCenterOf(p.campana)).multiply(1, 0, 1).normalize().scale(8)); q.mano = p.c.nivel[3] <= 1 ? Items.TORCH : Tareas.lleva(t, Rol.GUARDIA); q.queda = 160 + l.random.nextInt(200); if (r.size() < 2) q.queda = 1200; }
            default -> { return null; }
        }
        if (q.a == null) return null; if (q.mano == null) q.mano = Items.AIR; if (q.mira == null && !q.sienta) q.mira = null; return q;
    }
    private static double o_(Alguien o, Alguien a) { return o == null ? a.suyo(8, 3) : Math.min(o.suyo(8, 3), a.suyo(8, 3)); }
    private static void trabaja(ServerLevel l, Pueblo p, Villager v, Alguien a, Plan q, int hoy) {
        BlockPos b = p.sitios.uno(l, p, Hace.taller(a.rol), a.suyo(15, 40) + (a.rol == Rol.SIEMBRA || a.rol == Rol.PESCA ? hoy : 0)); q.a = b; q.mano = Tareas.lleva(p.t(), a.rol); q.queda = 200 + l.random.nextInt(200); List<Tareas.Tarea> ts = Tareas.de(p.t(), a.rol); if (ts.isEmpty()) return; int o = l.random.nextInt(ts.size()); for (int i = 0; i < Math.min(2, ts.size()); i++) { Tareas.Tarea t = ts.get((o + i) % ts.size()); BlockPos m = mira(l, b, t, a.rol == Rol.SIEMBRA ? 6 : 5); if (m == null) continue; BlockPos z = Sitios.lado(l, m); if (z == null) continue; q.t = t; q.bloque = m; q.a = z; q.mira = Vec3.atCenterOf(m); q.mano = t.mano()[l.random.nextInt(t.mano().length)]; q.queda = t.dura() * 2 + l.random.nextInt(120); return; }
    }
    /** Muestras al azar: barato, y no van todos al mismo lugar. */
    private static BlockPos mira(ServerLevel l, BlockPos o, Tareas.Tarea t, int r) { BlockPos.MutableBlockPos b = new BlockPos.MutableBlockPos(); for (int i = 0; i < 140; i++) { b.set(o.getX() + l.random.nextInt(2 * r + 1) - r, o.getY() + l.random.nextInt(5) - 2, o.getZ() + l.random.nextInt(2 * r + 1) - r); if (com.codecinis.mas.Cargado.esta(l, b) && t.donde().test(l.getBlockState(b)) && Sitios.lado(l, b) != null) return b.immutable(); } return null; }
    /** Donde se junta agua hoy: el punto mas cercano a la plaza. */ static BlockPos pozo(ServerLevel l, Pueblo p) { return p.sitios.uno(l, p, "agua", 0); }

    /** Ya esta donde iba: lo hace. */
    private static void actua(ServerLevel l, Pueblo p, Villager v, Alguien a, Plan q, int t) { int hoy = Memoria.dia(l.getServer());
        q.queda -= 20; long ya = l.getGameTime(); if (ya - q.vez < 15) return; q.vez = ya; if (q.queda <= 0) { if (q.t != null) { HECHAS.merge(p.tipo, 1, Integer::sum); hecho(l, p, v, a, q); } if (q.fila) sigueLaFila(p, a.id); suelta(v); return; } var r = l.random; boolean triste = a.animo < -35;
        if (q.t != null) { if (r.nextInt(5) < 3) { Vec3 c = Vec3.atBottomCenterOf(q.bloque); l.sendParticles(q.t.sale(), c.x, c.y + (q.t.arriba() ? 1.05 : .5), c.z, 4, .25, .15, .25, .02); l.playSound(null, q.bloque, q.t.suena(), SoundSource.NEUTRAL, .26F, .85F + r.nextFloat() * .3F); } if (r.nextInt(3) == 0) v.swing(InteractionHand.MAIN_HAND); return; }
        switch (q.hace) {
            case AGUA -> { LinkedHashSet<UUID> f = FILA.get(p.clave); if (f == null || !f.contains(a.id)) { q.queda = 0; return; } if (f.iterator().next().equals(a.id)) { BlockPos b = pozo(l, p); if (v.distanceToSqr(Vec3.atBottomCenterOf(b)) < 6 && ++q.quieto > 3 + (p.c.nivel[0] == 0 ? 4 : 0)) { v.playSound(SoundEvents.BUCKET_FILL, .6F, 1); l.sendParticles(ParticleTypes.SPLASH, v.getX(), v.getY() + .8, v.getZ(), 6, .3, .1, .3, .05); sigueLaFila(p, a.id); lleva(v, Items.WATER_BUCKET); Plan c = new Plan(); c.hace = Hace.AGUA; c.urgente = true; c.hasta = ya + 500; c.a = a.cama != Long.MIN_VALUE ? Sitios.lado(l, BlockPos.of(a.cama)) : p.sitios.uno(l, p, "bodega", a.suyo(5, 20)); c.mano = Items.WATER_BUCKET; c.queda = 60; c.por = "agua"; if (c.a != null) PLAN.put(a.id, c); else q.queda = 0; } } }
            case DESAYUNA, MESA -> { if (q.mano != null && q.mano.isEdible() && r.nextInt(3) == 0) { v.playSound(SoundEvents.GENERIC_EAT, .35F, .9F + r.nextFloat() * .2F); l.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(q.mano)), v.getX(), v.getY() + 1.3, v.getZ(), 3, .12, .08, .12, .02); } charla(l, p, v, a, q); }
            case PLAZA, TABERNA, VISITA -> { if (q.hace == Hace.PLAZA && !a.chico()) campana(l, p, v, hoy); charla(l, p, v, a, q); if (a.rol == Rol.MUSICA && q.hace == Hace.PLAZA || q.hace == Hace.TABERNA && a.rol == Rol.MUSICA) toca(l, p, v, a); }
            case FIESTA -> { if (a.rol == Rol.MUSICA) toca(l, p, v, a); else if (r.nextInt(2) == 0 && v.onGround() && !a.mayor()) { v.getJumpControl().jump(); if (r.nextInt(3) == 0) l.sendParticles(ParticleTypes.NOTE, v.getX(), v.getY() + 2.2, v.getZ(), 1, .2, .1, .2, 1); } }
            /* El juego solo los acuesta si llegan por su cuenta, y desde lejos muchas veces no llegan. */
            case DUERME -> { BlockPos b = BlockPos.of(a.cama); BlockState s = l.getBlockState(b); if (s.getBlock() instanceof BedBlock && !s.getValue(BedBlock.OCCUPIED) && b.closerThan(v.blockPosition(), 4)) { suelta(v); v.startSleeping(b); } else if (!(s.getBlock() instanceof BedBlock)) { a.cama = Long.MIN_VALUE; suelta(v); } }
            case SOLO -> { q.mira = v.position().add(v.getLookAngle().multiply(1, 0, 1).normalize().scale(2)).add(0, .2, 0); if (r.nextInt(14) == 0) v.playSound(SoundEvents.VILLAGER_AMBIENT, .25F, v.getVoicePitch() * .8F); }
            case CASA -> { if (triste) q.mira = v.position().add(v.getLookAngle().multiply(1, 0, 1).normalize().scale(2)); }
            case JUEGA -> { if (r.nextInt(3) == 0 && v.onGround()) v.getJumpControl().jump(); if (r.nextInt(6) == 0) v.playSound(SoundEvents.VILLAGER_YES, .5F, v.getVoicePitch() * 1.1F); }
            case TRABAJA -> { if (a.rol == Rol.MUSICA && r.nextInt(3) == 0) toca(l, p, v, a); else if (a.rol == Rol.ABUELO || a.rol == Rol.ALCALDE) charla(l, p, v, a, q); }
            default -> { }
        }
    }
    private static final Map<String, Integer> SONO = new HashMap<>();
    /** Al atardecer alguien toca la campana, una vez, y los que quieren se juntan. */
    private static void campana(ServerLevel l, Pueblo p, Villager v, int hoy) { long h = l.getDayTime() % LUZ; if (h < 11300 || h > 11900 || v.distanceToSqr(p.campana.getCenter()) > 60 || Objects.equals(SONO.put(p.clave, hoy), hoy)) return; if (l.getBlockState(p.campana).getBlock() instanceof BellBlock b && b.attemptToRing(l, p.campana, null)) { v.swing(InteractionHand.MAIN_HAND); com.codecinis.senales.Senales.emite(l, com.codecinis.senales.Senal.Que.LLAMADO, com.codecinis.senales.Senal.Medio.AIRE, p.campana, .8F, "campana", v); } }
    static void sigueLaFila(Pueblo p, UUID u) { LinkedHashSet<UUID> f = FILA.get(p.clave); if (f != null) f.remove(u); }
    /** El lugar de cada uno en la fila: uno detras de otro, saliendo del pozo hacia donde se pueda pisar. */
    private static BlockPos enFila(ServerLevel l, Pueblo p, UUID u) { LinkedHashSet<UUID> f = FILA.get(p.clave); if (f == null) return null; f.removeIf(x -> { Plan q = PLAN.get(x); return q == null || q.hace != Hace.AGUA || q.urgente || !(l.getEntity(x) instanceof Villager); }); int n = 0; for (UUID x : f) { if (x.equals(u)) break; n++; } BlockPos b = pozo(l, p); if (n == 0) return b; Vec3 d = Vec3.atCenterOf(p.campana).subtract(Vec3.atCenterOf(b)).multiply(1, 0, 1); if (d.lengthSqr() < 9) d = new Vec3(1, 0, 0); d = d.normalize(); for (int g = 0; g < 8; g++) { double x = Math.toRadians(g % 2 == 0 ? g * 22.5 : -(g + 1) * 22.5); Vec3 e = new Vec3(d.x * Math.cos(x) - d.z * Math.sin(x), 0, d.x * Math.sin(x) + d.z * Math.cos(x)); BlockPos m = Sitios.pisa(l, BlockPos.containing(b.getX() + .5 + e.x * n * 1.3, b.getY(), b.getZ() + .5 + e.z * n * 1.3)); BlockPos fin = Sitios.pisa(l, BlockPos.containing(b.getX() + .5 + e.x * 4, b.getY(), b.getZ() + .5 + e.z * 4)); if (m != null && fin != null) return m; } return b; }
    /** Lo que de verdad queda hecho al terminar una tarea. */
    private static void hecho(ServerLevel l, Pueblo p, Villager v, Alguien a, Plan q) {
        if (!l.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING) || !p.sitios.deLaAldea(q.bloque) && !p.sitios.piezas.isEmpty()) return; BlockState s = l.getBlockState(q.bloque); if (a.rol == Rol.SIEMBRA) { if (s.getBlock() instanceof CropBlock c && c.isMaxAge(s)) l.setBlock(q.bloque, c.getStateForAge(0), 2); else if (s.getBlock() instanceof CropBlock c && p.c.nivel[0] > 0 && l.random.nextInt(3) == 0) l.setBlock(q.bloque, c.getStateForAge(Math.min(c.getMaxAge(), c.getAge(s) + 1)), 2); } else if (a.rol == Rol.COCINA && s.getBlock() instanceof CampfireBlock && !s.getValue(CampfireBlock.LIT) && !s.getValue(CampfireBlock.WATERLOGGED) && p.c.nivel[1] > 0) l.setBlock(q.bloque, s.setValue(CampfireBlock.LIT, true), 3);
    }
    /** Dos que se juntan se miran, y uno le cuenta al otro lo que sabe. */
    private static void charla(ServerLevel l, Pueblo p, Villager v, Alguien a, Plan q) {
        Villager o = q.con != null && l.getEntity(q.con) instanceof Villager x && x.isAlive() && x.distanceToSqr(v) < 25 ? x : null; if (o == null && l.random.nextInt(4) == 0) for (Villager x : p.estan) if (x != v && !x.isSleeping() && x.distanceToSqr(v) < 16 && p.de(x) != null && p.c.lazo(a.id, x.getUUID()) > -25) { q.con = x.getUUID(); o = x; break; } if (o == null || o.isSleeping()) return; q.mira = o.getEyePosition(); if (l.random.nextInt(a.es(Rasgo.CALLADA) ? 9 : 4) != 0) return; v.playSound(l.random.nextBoolean() ? SoundEvents.VILLAGER_AMBIENT : SoundEvents.VILLAGER_YES, .4F, v.getVoicePitch()); Memoria.charlan(v, o);
    }
    private static final int[] TONOS = {0, 2, 4, 7, 9, 12, 9, 7};
    static void toca(ServerLevel l, Pueblo p, Villager v, Alguien a) { int k = (int) (l.getGameTime() / 20); float n = (float) Math.pow(2, (TONOS[Math.floorMod(k * (1 + a.suyo(20, 3)), 8)] - 6) / 12.0); var s = switch (p.t()) { case HERREROS, SOCAVON -> SoundEvents.NOTE_BLOCK_IRON_XYLOPHONE; case NIEVE, CASCADA -> SoundEvents.NOTE_BLOCK_CHIME; case SABANA, DESIERTO -> SoundEvents.NOTE_BLOCK_DIDGERIDOO; case COPAS, HONGAL -> SoundEvents.NOTE_BLOCK_XYLOPHONE; case ISLAS, CALETA, PALAFITOS -> SoundEvents.NOTE_BLOCK_HARP; default -> SoundEvents.NOTE_BLOCK_FLUTE; }; l.playSound(null, v.blockPosition(), s.value(), SoundSource.NEUTRAL, 1.1F, n); l.sendParticles(ParticleTypes.NOTE, v.getX(), v.getY() + 2.2, v.getZ(), 1, .2, .1, .2, 1); if (k % 10 == 0) com.codecinis.senales.Senales.emite(l, com.codecinis.senales.Senal.Que.MUSICA, com.codecinis.senales.Senal.Medio.AIRE, v.blockPosition(), .6F, "", v); }

    // ------------------------------------------------------------------ las manos y el asiento

    private static final Map<UUID, Item> MANO = new HashMap<>(); static Item enMano(UUID u) { return MANO.get(u); }
    /** El mod que les cambia el cuerpo les vacia la mano en cada tick y deja tomarles lo que llevan: con el, lo de la mano solo se dibuja. */
    private static boolean dibuja(Villager v, Item i) { if (v.getClass() == Villager.class) return false; if (!v.getMainHandItem().isEmpty()) i = Items.AIR; Item antes = i == Items.AIR ? MANO.remove(v.getUUID()) : MANO.put(v.getUUID(), i); if ((antes == null ? Items.AIR : antes) != i) ConectaAldeas.cuenta(v, null); return true; }
    static void lleva(Villager v, Item i) { if (dibuja(v, i)) return; if (v.getMainHandItem().is(i) || !v.getMainHandItem().isEmpty() && !v.getPersistentData().getBoolean("cc_mano")) return; v.setItemSlot(EquipmentSlot.MAINHAND, i == Items.AIR ? ItemStack.EMPTY : new ItemStack(i)); v.setDropChance(EquipmentSlot.MAINHAND, 0); v.getPersistentData().putBoolean("cc_mano", i != Items.AIR); }
    /** Lo mismo, para quien le encarga algo desde afuera. */ public static void mano(Villager v, Item i) { lleva(v, i); }
    static void suelta(Villager v) { Plan q = PLAN.remove(v.getUUID()); limpia(v); if (q != null) { v.getNavigation().stop(); v.getBrain().eraseMemory(MemoryModuleType.PATH); if (q.asiento != null) { v.stopRiding(); q.asiento.discard(); } } }
    private static void limpia(Villager v) { if (MANO.containsKey(v.getUUID())) dibuja(v, Items.AIR); if (v.getPersistentData().getBoolean("cc_mano")) { v.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY); v.getPersistentData().remove("cc_mano"); } }
    private static boolean ocupado(BlockPos b) { for (Plan q : PLAN.values()) if (q.asiento != null && q.asiento.blockPosition().equals(b)) return true; return false; }
    /** Se sienta en una escalera de verdad, si hay una cerca. El asiento es algo que no se ve ni pesa, y se va con quien lo usa. */
    private static void sienta(ServerLevel l, Pueblo p, Villager v, Plan q) { q.sienta = false; BlockPos b = p.sitios.asiento(l, v.blockPosition(), Vida::ocupado); if (b == null) return; Direction f = l.getBlockState(b).getValue(StairBlock.FACING).getOpposite(); Entity s = EntityType.BLOCK_DISPLAY.create(l); if (s == null) return; s.addTag(SENA); s.moveTo(b.getX() + .5 + f.getStepX() * .12, b.getY() + .28, b.getZ() + .5 + f.getStepZ() * .12, f.toYRot(), 0); if (!l.addFreshEntity(s)) return; v.setYRot(f.toYRot()); v.setYBodyRot(f.toYRot()); if (v.startRiding(s, true)) q.asiento = s; else s.discard(); if (q.mira == null) q.mira = Vec3.atCenterOf(b.relative(f, 4)).add(0, .6, 0); }

    /** Camina hasta donde iba y se queda. Mientras tiene un plan manda sobre las costumbres del juego; si aparece un peligro, no esta. */
    private static final class Camina extends Goal {
        private final Villager v; private Plan mio; Camina(Villager v) { this.v = v; setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK)); }
        @Override public boolean canUse() { Plan q = PLAN.get(v.getUUID()); return !apagada && q != null && q.a != null && !quieto(v); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { v.getNavigation().stop(); v.getBrain().eraseMemory(MemoryModuleType.PATH); mio = null; }
        @Override public void tick() {
            Plan q = PLAN.get(v.getUUID()); if (q == null) return; var b = v.getBrain(); b.eraseMemory(MemoryModuleType.WALK_TARGET); ServerLevel l = (ServerLevel) v.level(); if (mio != q) { mio = q; if (q.mano != null) lleva(v, q.mano); }
            if (q.asiento != null) { if (v.getVehicle() != q.asiento) { q.asiento.discard(); q.asiento = null; } mira(b, q); return; } if (q.fila && v.tickCount % 20 == 0) { Pueblo p = Aldeas.vive(l.getServer(), v.getUUID()); BlockPos m = p == null || p.sitios == null ? null : enFila(l, p, v.getUUID()); if (m != null && !m.equals(q.a)) { q.a = m; q.llego = false; q.mejor = 1e9; } }
            double x = q.a.getX() + .5 - v.getX(), z = q.a.getZ() + .5 - v.getZ(), y = q.a.getY() - v.getY(), d = x * x + z * z; if (d < (q.llego ? 3 : .8) && Math.abs(y) < 1.6) { if (!q.llego) { q.llego = true; TRABADO.remove(v.getUUID()); v.getNavigation().stop(); b.eraseMemory(MemoryModuleType.PATH); if (q.sienta) { Pueblo p = Aldeas.vive(l.getServer(), v.getUUID()); if (p != null && p.sitios != null) sienta(l, p, v, q); } } mira(b, q); return; }
            q.llego = false; if (d < q.mejor - .5) { q.mejor = d; q.quieto = q.falla = 0; } else if ((v.getNavigation().isDone() || (v.tickCount & 3) == 0 ? ++q.quieto : q.quieto) > (q.urgente ? 130 : 240)) /* mientras camina se le da mas tiempo: una escalera de caracol se aleja antes de llegar */ { Pueblo p = Aldeas.vive(l.getServer(), v.getUUID()); if (p != null && p.sitios != null && !q.urgente) p.sitios.malo(q.a); if (q.fila && p != null) sigueLaFila(p, v.getUUID()); TRABADO.merge(v.getUUID(), 1, Integer::sum); suelta(v); return; }
            if ((--q.sin <= 0 || v.getNavigation().isDone() && q.sin < 100) && turnoDeCamino(l)) { q.sin = 120 + v.getRandom().nextInt(40); Vec3 a = Vec3.atBottomCenterOf(q.a); if (d > 26 * 26 && Math.abs(y) < 9) { Vec3 m = DefaultRandomPos.getPosTowards(v, 16, 7, a, Math.PI / 3); if (m != null) a = m; else { q.sin = 110; } } v.getNavigation().setMaxVisitedNodesMultiplier(Math.abs(y) > 4 ? 3 : 1.5F); v.getNavigation().moveTo(a.x, a.y, a.z, d > 24 * 24 && !q.urgente ? q.prisa * 1.2 : q.prisa); } v.getNavigation().resetMaxVisitedNodesMultiplier(); var c = v.getNavigation().getPath(); if (q.sin > 110 && c != null && !c.canReach() && d <= 26 * 26 && c.getDistToTarget() > 3 && ++q.falla > 1) q.quieto = 999; if (c != null && !c.isDone()) b.setMemory(MemoryModuleType.PATH, c);
        }
        private void mira(Brain<Villager> b, Plan q) { if (q.mira != null && (v.tickCount & 7) == 0) b.setMemory(MemoryModuleType.LOOK_TARGET, new BlockPosTracker(q.mira)); }
    }

    // ------------------------------------------------------------------ entrar, salir, faltar

    /** A quien nadie ve no le hace falta pensar tan seguido: lejos de todos, o quieto y a cierta distancia, vive uno de cada cuatro ticks. Las granjas de alguien no son una aldea nuestra y siguen igual. */
    @SubscribeEvent public static void alVivir(LivingEvent.LivingTickEvent e) { if (e.getEntity() instanceof Villager v && !v.level().isClientSide && lejos(v)) e.setCanceled(true); }
    private static boolean turno(Villager v) { return (v.level().getGameTime() + v.getId()) % 4 == 0; }
    private static boolean lejos(Villager v) { if (VIVAS.isEmpty() || turno(v) || v.hurtTime > 0) return false; Pueblo p = Aldeas.vive(v.getServer(), v.getUUID()); if (p == null || !p.viva || p.sitios == null || p.sitios.piezas.isEmpty()) return false; double d = 1e9; for (var j : v.level().players()) d = Math.min(d, j.distanceToSqr(v)); if (d > 48 * 48) return !v.isPassenger(); Plan q = PLAN.get(v.getUUID()); return d > 18 * 18 && (v.isSleeping() || v.isPassenger() || q != null && q.llego && v.onGround()); }
    @SubscribeEvent public static void alCerrar(ServerStoppedEvent e) { PLAN.clear(); MANO.clear(); FILA.clear(); VIVAS.clear(); TRABADO.clear(); SONO.clear(); SOBRAN.clear(); Aldeas.olvida(); Sitios.olvida(); Semblante.olvida(); Faenas.olvida(); Tratos.olvida(); }
    /** Lo que quedo guardado de antes, un asiento o algo servido en una mesa, no vuelve; quien estaba sentado, si. */
    @SubscribeEvent public static void alLlegar(EntityJoinLevelEvent e) { if (e.getLevel().isClientSide) return; if (e.getEntity() instanceof Villager v) { PLAN.remove(v.getUUID()); limpia(v); } else if (e.loadedFromDisk() && e.getEntity().getTags().contains(SENA)) SOBRAN.add(e.getEntity()); }
    @SubscribeEvent public static void alIrse(EntityLeaveLevelEvent e) { if (!e.getLevel().isClientSide && e.getEntity() instanceof Villager v) { Plan q = PLAN.remove(v.getUUID()); limpia(v); if (q != null && q.asiento != null && v.getRemovalReason() != null && v.getRemovalReason().shouldDestroy()) q.asiento.discard(); } }
    @SubscribeEvent public static void alMorir(LivingDeathEvent e) { if (e.getEntity() instanceof Villager v && v.level() instanceof ServerLevel l && !e.isCanceled()) { suelta(v); Pueblo p = Aldeas.vive(l.getServer(), v.getUUID()); if (p == null) return; List<Comunidad.Cambio> son = p.c.pierde(v.getUUID(), true, e.getSource().getEntity() instanceof ServerPlayer j ? j.getUUID() : null, Memoria.dia(l.getServer())); Aldeas.vive(v.getUUID(), null); p.avisa(l, son); com.codecinis.senales.Senales.emite(l, com.codecinis.senales.Senal.Que.PENA, com.codecinis.senales.Senal.Medio.GENTE, v.blockPosition(), 1, "muerte", v); } }
    /** Lo que cuesta, en una linea: promedio y peor caso desde la ultima vez que se pregunto. */
    public static String costo() { String s = String.format(Locale.ROOT, "vida %.3f ms por tick, peor %.2f, en %d ticks; aldeas %s; planes %d; hechas %s", ticks == 0 ? 0 : nanos / 1e6 / ticks, peor / 1e6, ticks, VIVAS.stream().map(p -> p.tipo + ":" + p.estan.size()).toList(), PLAN.size(), HECHAS); nanos = ticks = peor = 0; return s; }
}
