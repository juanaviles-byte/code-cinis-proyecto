package com.codecinis.aprende;

import com.codecinis.hilo.Hilo;
import com.codecinis.manos.Manos;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.*;
import org.jetbrains.annotations.Nullable;

/**
 * Los mundos para aprender. Lo decide un dato del mundo, {@code data/codecinis_aprende.dat}: sin el, nada de esto existe y no se
 * mira nada. Con el, la primera vez se levanta el lugar y quien entra sigue sus lecciones, a su ritmo. Nadie se muere, nada se
 * pierde y todo se puede repetir o saltar.
 */
public final class Aprende extends SavedData {
    static final String ARCHIVO = "codecinis_aprende", QUE = "aprende"; private static final int PISTA = 500, SIGUE = 14, FESTEJA = 34;
    private static final Map<UUID, Ses> DE = new HashMap<>();
    /** «clase», el recorrido de la clase, o «mecanicas», la sala con puertas. */
    final String cual; boolean armado, claustro; BlockPos origen = BlockPos.ZERO;

    private Aprende(String cual) { this.cual = cual; }
    private static Aprende lee(CompoundTag t) { Aprende a = new Aprende(t.getString("cual")); a.armado = t.getBoolean("armado"); a.claustro = t.getBoolean("claustro"); a.origen = BlockPos.of(t.getLong("origen")); return a; }
    @Override public CompoundTag save(CompoundTag t) { t.putString("cual", cual); t.putBoolean("armado", armado); t.putBoolean("claustro", claustro); t.putLong("origen", origen.asLong()); return t; }
    @Nullable static Aprende en(MinecraftServer s) { return s.overworld().getDataStorage().get(Aprende::lee, ARCHIVO); }
    /** Este mundo es para aprender. */
    public static boolean es(MinecraftServer s) { return en(s) != null; }

    /** El medio del lugar donde se aprende; en cualquier otro mundo, donde esta parado. */ public static BlockPos medio(ServerPlayer p) { Aprende a = en(p.server); return a == null ? p.blockPosition() : a.origen; }

    public static void conecta() {
        MinecraftForge.EVENT_BUS.register(Aprende.class);
        Hilo.atiende(QUE, (p, t) -> {
            Ses s = DE.get(p.getUUID()); if (s == null) return;
            switch (t.getString("hace")) {
                case "ve" -> { s.ve.clear(); for (Tag x : t.getList("ve", Tag.TAG_STRING)) { s.ve.add(x.getAsString()); /* con el libro de paginas abierto el juego esta en pausa: se anota ahora */ if (x.getAsString().startsWith("pagina:")) s.suma("ve:" + x.getAsString(), 1); } }
                /* con el libro abierto no pasan los ticks: su juego pide que se mire si ya esta */ case "revisa" -> { if (s.lec != null && p.isAlive()) { revisa(s); cuenta(s); } }
                case "va" -> { Leccion l = s.m.busca(s, t.getString("id")); if (l != null) { p.closeContainer(); empieza(s, l, true); } }
                case "salta" -> { Leccion l = s.m.busca(s, t.getString("id")); if (l != null) { if (s.lec == l) deja(s); marca(s, l); cuenta(s); } }
                case "otra" -> { if (s.lec != null) empieza(s, s.lec, true); }
                default -> { }
            }
        });
    }

    // ------------------------------------------------------------------ las lecciones de este mundo

    List<Leccion> son(Ses s) { return cual.equals("mecanicas") ? Lecciones.mecanicas() : Lecciones.deClase(s.clase()); }
    @Nullable private Leccion busca(Ses s, String id) { for (Leccion l : son(s)) if (l.id.equals(id)) return l; return null; }
    private static Set<String> hechas(Ses s) { Set<String> h = new LinkedHashSet<>(); for (Tag x : Hilo.lee(s.p, QUE).getList("ya", Tag.TAG_STRING)) h.add(x.getAsString()); return h; }
    private static void marca(Ses s, Leccion l) {
        Set<String> h = hechas(s); if (!h.add(l.id)) return; ListTag t = new ListTag(); h.forEach(x -> t.add(StringTag.valueOf(x))); CompoundTag g = Hilo.lee(s.p, QUE); g.put("ya", t); Hilo.guarda(s.p, QUE, g);
        int i = s.m.son(s).indexOf(l); if (i >= 0) s.m.lugar().enciende(s.l(), s.m.origen, i, s.m.son(s).size());
    }
    private Lugar lugar() { return claustro || cual.equals("mecanicas") ? Lugar.CLAUSTRO : Lugar.CAMINO; }
    /** La que toca: la primera sin hacer. */
    @Nullable private static Leccion toca(Ses s) { Set<String> h = hechas(s); for (Leccion l : s.m.son(s)) if (!h.contains(l.id)) return l; return null; }

    // ------------------------------------------------------------------ entrar

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alEntrar(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return; Aprende m = en(p.server); if (m == null) return; ServerLevel l = p.server.overworld(); Ses s = new Ses(p, m); DE.put(p.getUUID(), s);
        if (!m.armado) {
            m.claustro = s.clase() == 3; m.origen = new BlockPos(0, 64, 0); GameRules r = p.server.getGameRules();
            for (var k : List.of(GameRules.RULE_DAYLIGHT, GameRules.RULE_WEATHER_CYCLE, GameRules.RULE_DOMOBSPAWNING, GameRules.RULE_MOBGRIEFING, GameRules.RULE_DOINSOMNIA, GameRules.RULE_DO_PATROL_SPAWNING, GameRules.RULE_DO_TRADER_SPAWNING, GameRules.RULE_DOFIRETICK, GameRules.RULE_ANNOUNCE_ADVANCEMENTS)) r.getRule(k).set(false, p.server);
            r.getRule(GameRules.RULE_KEEPINVENTORY).set(true, p.server); l.setDayTime(m.lugar() == Lugar.CLAUSTRO ? 5000 : s.clase() == 42 ? 12950 : 12750);
            m.lugar().levanta(l, m.origen, m.son(s), s.clase()); m.armado = true; m.setDirty(); l.setDefaultSpawnPos(BlockPos.containing(m.lugar().llegada(m.origen)), m.lugar().miraAlLlegar());
        }
        // Lo que quedo de otra vez no pelea.
        for (Entity q : l.getAllEntities()) if (q.getPersistentData().getBoolean(Ses.DE_PRACTICA)) q.discard();
        CompoundTag g = Hilo.lee(p, QUE); if (!g.getBoolean("llego")) { g.putBoolean("llego", true); Hilo.guarda(p, QUE, g); Vec3 v = m.lugar().llegada(m.origen); p.teleportTo(l, v.x, v.y, v.z, m.lugar().miraAlLlegar(), 4); p.setRespawnPosition(l.dimension(), BlockPos.containing(v), m.lugar().miraAlLlegar(), true, false); }
        s.manoLibre(); s.lleno(); cuenta(s);
    }
    @SubscribeEvent public static void alSalir(PlayerEvent.PlayerLoggedOutEvent e) { Ses s = DE.remove(e.getEntity().getUUID()); if (s != null) { s.limpia(); s.repone(); s.devuelve(); } }
    @SubscribeEvent public static void alCerrar(ServerStoppedEvent e) { DE.clear(); }
    @SubscribeEvent public static void alVolver(PlayerEvent.PlayerRespawnEvent e) { Ses v = DE.get(e.getEntity().getUUID()); if (v == null || !(e.getEntity() instanceof ServerPlayer p)) return; v.limpia(); v.repone(); v.devuelve(); Ses s = new Ses(p, v.m); s.solto = false; DE.put(p.getUUID(), s); cuenta(s); }

    // ------------------------------------------------------------------ cada momento

    @SubscribeEvent public static void alPasar(TickEvent.PlayerTickEvent e) {
        if (DE.isEmpty() || e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return; Ses s = DE.get(p.getUUID()); if (s == null || s.p != p || !p.isAlive() || p.isSpectator()) return;
        if (p.getY() < 40) { s.aSuLugar(); return; }
        if (s.lec == null) { camina(s); return; }
        if (p.position().distanceTo(s.centro) > s.lec.lejos) { deja(s); cuenta(s); return; }
        Leccion.Paso q = s.lec.pasos.get(s.paso); long ahora = s.l().getGameTime();
        if (s.listo) { if (ahora >= s.listoEn) sigue(s); return; }
        q.cada().accept(s);
        if (q.meta() == 0) { if (s.t() >= q.dura() && confirma(s)) sigue(s); else if (s.t() == q.dura()) cuenta(s); }
        else revisa(s);
        if (p.tickCount % 4 == 0) cuenta(s);
        if (p.tickCount % 100 == 0 && p.getHealth() < p.getMaxHealth()) p.heal(2);
    }
    private static void revisa(Ses s) {
        Leccion.Paso q = s.lec.pasos.get(s.paso); if (s.listo || q.meta() == 0 || Math.min(q.meta(), q.va().applyAsInt(s)) < q.meta()) return;
        s.listo = true; s.listoEn = s.l().getGameTime() + FESTEJA; s.p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, 1.2F); brillo(s.l(), s.p.position().add(0, 1, 0), 0);
    }
    /** Entre una y otra: una luz donde sigue y, al llegar, empieza. */
    private static void camina(Ses s) {
        ServerPlayer p = s.p; List<Leccion> l = s.m.son(s); if (p.tickCount % 10 != 0) return; Lugar u = s.m.lugar(); Leccion q = toca(s);
        for (int i = 0; i < l.size(); i++) { Vec3 v = u.centro(s.m.origen, i, l.size()); boolean suya = l.get(i) == q || u == Lugar.CLAUSTRO; if (suya && p.position().distanceTo(v) < u.llega()) { if (s.solto) empieza(s, l.get(i), false); return; } }
        s.solto = true; if (q != null) { Vec3 v = u.centro(s.m.origen, l.indexOf(q), l.size()); for (int k = 0; k < 5; k++) brillo(s.l(), v.add(0, k * .9 + .3, 0), 2); }
        cuenta(s);
    }
    /** Para pasar lo que se lee: mantener agachado un momento, y soltarlo entre una y otra. */
    private static boolean confirma(Ses s) { boolean b = s.p.isShiftKeyDown(); if (!b) { s.solto = true; s.mantiene = 0; return false; } if (!s.solto) return false; if (++s.mantiene < SIGUE) return false; s.mantiene = 0; s.solto = false; return true; }

    private static void empieza(Ses s, Leccion l, boolean lleva) {
        if (s.lec != null) deja(s); List<Leccion> t = s.m.son(s); int i = t.indexOf(l); Lugar u = s.m.lugar(); s.lec = l; s.centro = u.centro(s.m.origen, i, t.size()); s.yaw = u.yaw(i, t.size()); s.guarda.clear();
        if (lleva) s.aSuLugar(); s.p.setRespawnPosition(s.l().dimension(), BlockPos.containing(s.centro), s.yaw, true, false); s.manoLibre(); s.p.playNotifySound(SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, .8F); abre(s, 0);
    }
    private static void abre(Ses s, int paso) { s.paso = paso; s.desde = s.l().getGameTime(); s.listo = false; s.mantiene = 0; s.borraCuenta(); s.lleno(); s.lec.pasos.get(paso).abre().accept(s); cuenta(s); }
    private static void sigue(Ses s) {
        if (s.paso + 1 < s.lec.pasos.size()) { abre(s, s.paso + 1); return; } Leccion l = s.lec; Vec3 v = s.centro; deja(s); marca(s, l); s.solto = false;
        s.p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .6F, 1.3F); for (int k = 0; k < 12; k++) brillo(s.l(), v.add(Math.cos(k * .52) * 1.6, .4 + k * .12, Math.sin(k * .52) * 1.6), k % 3);
        CompoundTag t = new CompoundTag(); t.putString("que", toca(s) == null ? "todo" : "hecha"); t.putString("id", l.id); Hilo.a(s.p, QUE, t); cuenta(s);
    }
    /** Se fue, o termino: el lugar queda como estaba. */
    private static void deja(Ses s) { Leccion l = s.lec; if (l == null) return; s.limpia(); s.repone(); s.devuelve(); l.cierra.accept(s); s.lec = null; s.listo = false; }

    // ------------------------------------------------------------------ lo que se le cuenta a su juego

    private static void cuenta(Ses s) {
        CompoundTag t = new CompoundTag(); List<Leccion> l = s.m.son(s); Set<String> h = hechas(s); t.putString("que", "va"); t.putString("mundo", s.m.cual); ListTag ids = new ListTag(); for (Leccion x : l) ids.add(StringTag.valueOf(x.id)); t.put("son", ids);
        ListTag ya = new ListTag(); int n = 0; for (Leccion x : l) if (h.contains(x.id)) { ya.add(StringTag.valueOf(x.id)); n++; } t.put("ya", ya); t.putInt("van", n);
        if (s.lec != null) { Leccion.Paso q = s.lec.pasos.get(s.paso); t.putString("lec", s.lec.id); t.putInt("paso", s.paso); t.putInt("pasos", s.lec.pasos.size()); t.putString("fase", q.fase().name().toLowerCase(Locale.ROOT)); t.putInt("meta", q.meta()); t.putInt("va", s.listo ? q.meta() : Math.min(q.meta(), q.va().applyAsInt(s))); t.putBoolean("listo", s.listo); t.putBoolean("sigue", q.meta() == 0 && s.t() >= q.dura()); t.putInt("mantiene", s.mantiene * 100 / SIGUE); t.putBoolean("pista", q.meta() > 0 && s.t() > PISTA); }
        else { Leccion q = toca(s); if (q != null) { Vec3 v = s.m.lugar().centro(s.m.origen, l.indexOf(q), l.size()); t.putString("toca", q.id); t.putDouble("x", v.x); t.putDouble("z", v.z); } }
        // Solo viaja lo que cambio.
        String d = t.toString(); if (d.equals(s.dicho)) return; s.dicho = d; Hilo.a(s.p, QUE, t);
    }

    // ------------------------------------------------------------------ lo que hacen los sistemas

    /** Algo que hizo un jugador, contado por el sistema que lo cumplio. Fuera de estos mundos no hace nada. */
    public static void hizo(@Nullable Entity q, String que) { if (DE.isEmpty() || q == null) return; Ses s = DE.get(q.getUUID()); if (s != null && s.lec != null && !s.listo) s.suma(que, 1); }
    @SubscribeEvent public static void alMorir(LivingDeathEvent e) { if (DE.isEmpty() || !e.getEntity().getPersistentData().getBoolean(Ses.DE_PRACTICA)) return; for (Ses s : DE.values()) if (s.seres.contains(e.getEntity()) && !s.listo) s.suma("vence", 1); }
    @SubscribeEvent public static void alSoltar(LivingDropsEvent e) { if (!DE.isEmpty() && e.getEntity().getPersistentData().getBoolean(Ses.DE_PRACTICA)) e.setCanceled(true); }
    /** Aqui se aprende: duele, pero no mata. */
    @SubscribeEvent(priority = EventPriority.LOWEST) public static void alHerir(LivingDamageEvent e) { if (DE.isEmpty() || !(e.getEntity() instanceof ServerPlayer p) || !DE.containsKey(p.getUUID())) return; float deja = p.getHealth() - e.getAmount() * .6F; e.setAmount(deja < 4 ? Math.max(0, p.getHealth() - 4) : e.getAmount() * .6F); }
    @SubscribeEvent public static void alPoner(BlockEvent.EntityPlaceEvent e) { if (!DE.isEmpty() && e.getEntity() instanceof ServerPlayer p) { hizo(p, "pone"); Ses s = DE.get(p.getUUID()); if (s != null && s.lec != null) s.puse.putIfAbsent(e.getPos().immutable(), e.getBlockSnapshot().getReplacedBlock()); } }

    /** Pixeles planos: 0 verde de listo, 1 brasa, 2 la luz que guia. */
    static void brillo(ServerLevel l, Vec3 v, int cual) { var c = cual == 0 ? new org.joml.Vector3f(.45F, .9F, .45F) : cual == 1 ? new org.joml.Vector3f(1, .55F, .2F) : new org.joml.Vector3f(1, .82F, .4F); l.sendParticles(new DustParticleOptions(c, 1.2F), v.x, v.y, v.z, cual == 2 ? 2 : 14, cual == 2 ? .08 : .35, cual == 2 ? .15 : .5, cual == 2 ? .08 : .35, 0); }
}
