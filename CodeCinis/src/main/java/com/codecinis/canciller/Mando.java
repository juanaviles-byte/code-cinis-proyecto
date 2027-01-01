package com.codecinis.canciller;

import com.codecinis.CodeCinis;
import com.codecinis.core.canciller.*;
import com.codecinis.core.guerra.*;
import com.codecinis.core.guerra.Batalla.*;
import com.codecinis.core.mundo.Causas.Eje;
import com.codecinis.core.viva.Hecho;
import com.codecinis.hilo.Hilo;
import com.codecinis.memoria.Memoria;
import com.codecinis.mundo.Mundo;
import com.codecinis.viva.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/**
 * La mesa de mando: solo de la clase 3. Desde el tablero se estudia el lugar y se ordena a la gente; si hay alguien cerca, la gente se
 * mueve de verdad. Una banda viene porque el mundo le dio motivos, no porque toque. Y para practicar siempre hay con que.
 * Aqui no se rompe un bloque, no se pierde nada de nadie y nadie muere: el que cae vuelve a los dias.
 */
public final class Mando extends SavedData {
    static final String QUE = "guerra"; private static final int CERCA = 112, PELEA = 46; private static final double FACIL = 1.1;
    private static final DeferredRegister<EntityType<?>> SERES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, CodeCinis.ID);
    public static final RegistryObject<EntityType<Tropa>> TROPA = SERES.register("tropa", () -> EntityType.Builder.<Tropa>of(Tropa::new, MobCategory.MISC).sized(.9F, 1.9F).clientTrackingRange(7).updateInterval(3).noSave().build("tropa"));
    /** Algo que se vera un poco despues, cuando ya hayan llegado. */ record Falta(long cuando, Runnable que) { }
    /** Alguien que cayo y todavia no vuelve. */ private record Herido(int es, int dia) { }

    private final Map<UUID, Campo> reales = new LinkedHashMap<>(); private final Map<String, List<Herido>> heridos = new HashMap<>(); private static final Map<UUID, Campo> PRACTICA = new HashMap<>();
    private Mando() { }
    static void conecta(IEventBus bus) { SERES.register(bus); bus.addListener((EntityAttributeCreationEvent e) -> e.put(TROPA.get(), Tropa.atributos().build())); Hilo.atiende(QUE, Mando::pide); Memoria.tipo("batalla_ganada", Memoria.HITO); Memoria.tipo("batalla_perdida", Memoria.HITO); }
    static void olvida() { PRACTICA.clear(); }

    private static Mando de(MinecraftServer s) { return s.overworld().getDataStorage().computeIfAbsent(Mando::lee, Mando::new, "codecinis_guerra"); }
    private static Mando lee(CompoundTag t) { Mando m = new Mando(); for (Tag x : t.getList("campos", Tag.TAG_COMPOUND)) { Campo c = Campo.lee((CompoundTag) x); if (c != null) m.reales.put(c.quien, c); } for (Tag x : t.getList("heridos", Tag.TAG_COMPOUND)) { CompoundTag q = (CompoundTag) x; int[] v = q.getIntArray("v"); List<Herido> l = new ArrayList<>(); for (int i = 0; i + 1 < v.length; i += 2) l.add(new Herido(v[i], v[i + 1])); m.heridos.put(q.getString("a"), l); } return m; }
    @Override public CompoundTag save(CompoundTag t) { ListTag l = new ListTag(); for (Campo c : reales.values()) l.add(c.escribe()); t.put("campos", l); ListTag h = new ListTag(); heridos.forEach((a, v) -> { CompoundTag q = new CompoundTag(); q.putString("a", a); q.putIntArray("v", v.stream().flatMapToInt(x -> java.util.stream.IntStream.of(x.es, x.dia)).toArray()); h.add(q); }); t.put("heridos", h); return t; }

    // ------------------------------------------------------------------ lo que lleva cada uno

    private static CompoundTag suyo(ServerPlayer p) { return Hilo.lee(p, QUE); }
    /** Cuanto se equivoca el otro: mucho al principio, y menos con cada batalla ganada. Dos derrotas seguidas lo aflojan. */
    private static double torpe(ServerPlayer p) { CompoundTag t = suyo(p); return Math.max(0, Math.min(1.4, FACIL - .14 * t.getInt("ganadas") + .3 * t.getInt("seguidas"))); }
    private static Estratega.Manera manera(ServerPlayer p, Random r) { int n = suyo(p).getInt("ganadas"); /* primero, el que viene de frente */ return n == 0 ? Estratega.Manera.DIRECTA : Estratega.Manera.values()[r.nextInt(n < 3 ? 2 : 4)]; }
    private List<Cual> malos(String aldea, int hoy) { List<Herido> l = heridos.get(aldea); if (l == null) return List.of(); if (l.removeIf(h -> h.dia <= hoy)) setDirty(); return l.stream().map(h -> Cual.values()[h.es]).toList(); }
    /** La gente que saldria hoy por esa aldea. Con un trato que lo diga, dos mas. */
    private static List<Cual> leva(ServerPlayer p, String aldea) {
        Cuentas c = Cancilleria.de(p); Consejo q = Aldea.consejo(p, aldea); int hoy = Memoria.dia(p.server), rango = Cancilleria.rango(p); List<Cual> l = new ArrayList<>(Estratega.leva(rango, c == null ? 0 : Cuentas.grado(c.respaldo(aldea)), q == null ? 0 : q.nivel(3), de(p.server).malos(aldea, hoy)));
        if (jurados(c, aldea)) { if (l.size() < 9) l.add(l.contains(Cual.CABALLO) ? Cual.PEON : Cual.CABALLO); if (l.size() < 9) l.add(l.contains(Cual.DAMA) ? Cual.ALFIL : Cual.DAMA); } return l;
    }
    private static boolean jurados(Cuentas c, String aldea) { if (c != null) for (Acuerdo a : c.acuerdos) if (a.pueblo() && a.aldea.equals(aldea) && a.estado == Acuerdo.Estado.ACTIVO && a.pideHace().equals("leva")) return true; return false; }

    // ------------------------------------------------------------------ una vez por segundo, por cada Canciller

    static void segundo(ServerPlayer p) { if (com.codecinis.aprende.Aprende.es(p.server)) return;
        Mando m = de(p.server); int hoy = Memoria.dia(p.server); Campo c = m.reales.get(p.getUUID());
        // Llego el dia y nadie mando: la aldea se arregla sola, bien o mal.
        if (c != null) { if (hoy > c.dia) solos(p, m, c); return; } if (!Cancilleria.suya(p) || p.tickCount < 1200) return; CompoundTag t = suyo(p); if (t.contains("dia") && t.getInt("dia") == hoy) return; long h = p.serverLevel().getDayTime() % 24000; if (h > 9000) return; BlockPos b = Cancilleria.campana(p.serverLevel(), p.blockPosition()); if (b == null) return;
        t.putInt("dia", hoy); boolean viene = p.getRandom().nextDouble() < probable(p, t, hoy, Cancilleria.clave(p.serverLevel(), b)); Hilo.guarda(p, QUE, t); if (viene) amenaza(p, b, hoy);
    }
    /**
     * Que tan probable es que hoy venga una banda. Sale de como esta el mundo: donde se rompio la palabra, se lastimo gente o nadie
     * cuida la noche, vienen mas. La primera llega pronto, para que se conozca la mesa; despues siempre hay tres dias de descanso.
     */
    static double probable(ServerPlayer p, CompoundTag t, int hoy, String aldea) {
        if (!t.contains("ultima")) return .75; if (hoy - t.getInt("ultima") < 3) return 0; var c = Mundo.de(p.server).c; Consejo q = Aldea.consejo(p, aldea); int cuidada = q == null ? 1 : q.nivel(3); double v = .14 + .03 * Math.max(0, -c.reciente(Eje.LEY)) + .02 * Math.max(0, -c.reciente(Eje.GENTE)) + .02 * Math.max(0, c.reciente(Eje.FRAGUA)) + .06 * (2 - cuidada) - .02 * Math.max(0, c.reciente(Eje.LEY)); return Math.max(.04, Math.min(.6, v));
    }
    private static void amenaza(ServerPlayer p, BlockPos campana, int hoy) {
        Mando m = de(p.server); ServerLevel l = p.serverLevel(); Random r = new Random(p.getRandom().nextLong()); String al = Cancilleria.clave(l, campana); Campo c = new Campo(); c.real = true; c.quien = p.getUUID(); c.mundo = l.dimension().location().toString(); c.aldea = al; c.dia = hoy; c.centro = campana;
        List<Direction> d = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList()); Collections.shuffle(d, r); d.sort(Comparator.comparingInt(x -> Campo.moja(l, campana, x) / 9)); c.hacia = d.get(0); arma(p, c, l, leva(p, al), 1, r); m.reales.put(p.getUUID(), c); m.setDirty(); CompoundTag t = suyo(p); t.putInt("ultima", hoy); Hilo.guarda(p, QUE, t);
        Cancilleria.di(p, "guerra.aviso", "@" + Cancilleria.rumbo(c.hacia.getStepX(), c.hacia.getStepZ())); p.playNotifySound(SoundEvents.RAID_HORN.value(), SoundSource.NEUTRAL, 24, .9F); cuenta(p);
    }
    private static void arma(ServerPlayer p, Campo c, ServerLevel l, List<Cual> mia, double cuanto, Random r) { c.lee(l, r); c.b.pon(Batalla.MIO, mia, r); c.b.pon(Batalla.SUYO, Estratega.vienen(mia, cuanto, r), r); c.b.manera = manera(p, r); c.b.torpe = torpe(p); c.b.empieza(); }
    private static void solos(ServerPlayer p, Mando m, Campo c) { Random r = new Random(p.getRandom().nextLong()); while (c.b.gano < 0) { Estratega.ordena(c.b, Batalla.MIO, Estratega.Manera.CAUTA, .5, r); Estratega.ordena(c.b, Batalla.SUYO, c.b.manera, c.b.torpe, r); c.b.pasa(r); } termina(p, m, c, true); }

    // ------------------------------------------------------------------ lo que pide la mesa

    static Campo suyo(ServerPlayer p, boolean practica) { return practica ? PRACTICA.get(p.getUUID()) : de(p.server).reales.get(p.getUUID()); }
    static void pide(ServerPlayer p, CompoundTag t) {
        String que = t.getString("hace"); if (que.equals("ve")) { cuenta(p); return; } if (!Cancilleria.suya(p)) return; boolean pr = t.getBoolean("p");
        switch (que) {
            case "practica" -> practica(p); case "abre" -> { Campo c = suyo(p, pr); if (c == null) { if (pr) practica(p); return; } abre(p, c); }
            case "orden" -> { Campo c = suyo(p, pr); if (c != null) orden(p, c, t); }
            case "rinde" -> { Campo c = suyo(p, pr); if (c == null || c.b.gano >= 0) return; if (pr) { PRACTICA.remove(p.getUUID()); return; } c.b.gano = Batalla.SUYO; c.b.por = "deja"; manda(p, c, List.of()); termina(p, de(p.server), c, false); }
            default -> { }
        }
    }
    /** En la mesa, con el lugar donde esta parado y sin nadie de verdad. */
    private static void practica(ServerPlayer p) {
        Campo c = new Campo(); c.quien = p.getUUID(); c.mundo = p.level().dimension().location().toString(); c.centro = com.codecinis.aprende.Aprende.medio(p); c.hacia = p.getDirection(); Random r = new Random(p.getRandom().nextLong()); int n = Math.min(4, suyo(p).getInt("practicas") / 2); arma(p, c, p.serverLevel(), Estratega.leva(Math.max(Cancilleria.rango(p), n), Math.min(4, n), 1, List.of()), 1, r); c.empezo = true; PRACTICA.put(p.getUUID(), c); com.codecinis.aprende.Aprende.hizo(p, "maniobra"); abre(p, c);
    }
    private static void abre(ServerPlayer p, Campo c) { c.visto = true; CompoundTag t = pinta(c, List.of()); t.putString("que", "abre"); t.putByteArray("mapa", c.mapa); t.putInt("hacia", c.hacia.get2DDataValue()); t.putInt("rango", Cancilleria.rango(p)); Hilo.a(p, QUE, t); }
    private static void manda(ServerPlayer p, Campo c, List<Suceso> l) { CompoundTag t = pinta(c, l); t.putString("que", "pasa"); Hilo.a(p, QUE, t); }
    /** Solo lo que su gente alcanza a ver. Lo demas no viaja. */
    private static CompoundTag pinta(Campo c, List<Suceso> l) {
        CompoundTag t = new CompoundTag(); t.putBoolean("p", !c.real); t.putByteArray("b", c.b.paraVer(Batalla.MIO).escribe()); List<Suceso> v = c.b.paraVer(Batalla.MIO, l); int[] s = new int[v.size() * 5]; for (int i = 0; i < v.size(); i++) { Suceso x = v.get(i); s[i * 5] = x.que().ordinal(); s[i * 5 + 1] = x.a(); s[i * 5 + 2] = x.b(); s[i * 5 + 3] = x.x(); s[i * 5 + 4] = x.y(); } t.putIntArray("s", s);
        ListTag o = new ListTag(); if (c.b.gano < 0) for (Sospecha x : c.b.sospecha(Batalla.MIO)) { CompoundTag q = new CompoundTag(); q.putString("q", x.que()); q.putInt("a", x.a()); q.putInt("b", x.b()); q.putBoolean("c", x.clara()); o.add(q); } t.put("o", o); return t;
    }
    private static void orden(ServerPlayer p, Campo c, CompoundTag t) {
        long ya = p.server.getTickCount(); if (c.b.gano >= 0 || t.getInt("j") != c.b.jornada || ya - c.desde < 12) return; c.desde = ya; com.codecinis.aprende.Aprende.hizo(p, "orden"); Batalla b = c.b; int[] v = t.getIntArray("o"); int cede = Cancilleria.rango(p) >= 1 ? 2 : 1; for (Pieza q : b.son) if (q.lado == Batalla.MIO) { q.ax = q.x; q.ay = q.y; }
        // Una puede entrar donde otra se va: se intenta hasta que ninguna mas pueda.
        boolean[] dada = new boolean[v.length / 4]; for (int vez = 0; vez < 9; vez++) { boolean alguna = false; for (int i = 0; i < dada.length; i++) if (!dada[i]) { Pieza q = b.de(v[i * 4]); if (q == null || q.lado != Batalla.MIO) { dada[i] = true; continue; } Postura w = Postura.values()[Math.max(0, Math.min(cede, v[i * 4 + 3]))]; q.postura = w; if (b.ordena(q, v[i * 4 + 1], v[i * 4 + 2], w)) dada[i] = alguna = true; } if (!alguna) break; }
        Random r = new Random(p.getRandom().nextLong()); c.empezo = true; Estratega.ordena(b, Batalla.SUYO, b.manera, b.torpe, r); List<Suceso> l = b.pasa(r); manda(p, c, l); muestra(p.server, c, l); p.playNotifySound(SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.PLAYERS, 1, .6F);
        if (!c.real) { if (b.gano >= 0) { com.codecinis.aprende.Aprende.hizo(p, "batalla"); CompoundTag s = suyo(p); s.putInt("practicas", s.getInt("practicas") + 1); Hilo.guarda(p, QUE, s); PRACTICA.remove(p.getUUID()); cuenta(p); } return; } de(p.server).setDirty(); if (b.gano >= 0) termina(p, de(p.server), c, false);
    }

    // ------------------------------------------------------------------ como queda

    private static void termina(ServerPlayer p, Mando m, Campo c, boolean solos) {
        m.reales.remove(p.getUUID()); m.setDirty(); Batalla b = c.b; boolean gana = b.gano == Batalla.MIO; int hoy = Memoria.dia(p.server), caidos = 0; List<Herido> h = m.heridos.computeIfAbsent(c.aldea, x -> new ArrayList<>()); for (Pieza q : b.son) if (q.lado == Batalla.MIO && !q.vive() && q.es != Cual.REY) { caidos++; h.add(new Herido(q.es.ordinal(), hoy + (gana ? 2 : 3))); }
        CompoundTag t = suyo(p); if (!solos) { t.putInt(gana ? "ganadas" : "perdidas", t.getInt(gana ? "ganadas" : "perdidas") + 1); t.putInt("seguidas", gana ? 0 : t.getInt("seguidas") + 1); } t.putInt("ultima", hoy); Hilo.guarda(p, QUE, t);
        Cuentas k = Cancilleria.de(p); int sube = solos ? gana ? 0 : -3 : gana ? Math.max(3, 9 - caidos) : b.por.equals("deja") ? -5 : -2; if (k != null && sube != 0) { k.suma(c.aldea, "g" + hoy, sube); Cancilleria.guarda(p, k); } Consejo q = Aldea.consejo(p, c.aldea); if (gana && !solos && q != null) { q.aporta(p, 3, 5); q.aporta(p, 4, 4); }
        // Defender a la gente pesa en el mundo; que la dejen sola, tambien.
        Mundo.acto(p.server, Eje.LEY, gana ? 3 : -2); Mundo.acto(p.server, Eje.GENTE, gana ? 2 : -1); if (!solos) { Memoria.confirma(p, gana ? "batalla_ganada" : "batalla_perdida", null, ""); if (gana) { com.codecinis.magic.Pago.acto(p, com.codecinis.magic.Pago.PALABRA); Portador j = Vivas.de(p); if (j != null && j.clase.numero == Cancilleria.CLASE) j.avisa(Hecho.PROPIO_A, 2, null); int n = 0; for (String s : q == null ? List.<String>of() : q.sobran()) { Item i = Cancilleria.objeto(s); if (i != Items.AIR && n++ < 2) Cancilleria.da(p, new ItemStack(i, Math.min(6, i.getMaxStackSize()))); } if (n == 0) Cancilleria.da(p, new ItemStack(Items.EMERALD, 3)); } }
        Cancilleria.di(p, "guerra." + (solos ? "solos." : "fin.") + (gana ? "gana" : solos && caidos == 0 ? "pierde.sin" : "pierde"), caidos); ServerLevel l = nivel(p.server, c); if (l != null) for (Tropa x : c.gente.values()) { x.campo = null; x.seVa = true; int y = x.lado() == Batalla.MIO ? -1 : Batalla.N; Vec3 v = c.pie(l, x.lado() == Batalla.MIO ? 4 : Math.max(0, Math.min(8, x.pieza % 9)), y); x.ve(v == null ? x.position() : v); } c.gente.clear(); c.cola.clear(); cuenta(p);
    }
    /** Alguien peleo a pie contra uno de los otros. Vale una vez por jornada, venga de quien venga: la batalla la sigue mandando el tablero. */
    static void desdeAfuera(Campo c, Tropa x, ServerPlayer p) {
        Pieza q = c.b.de(x.pieza); if (q == null || !c.empezo || c.mano == c.b.jornada || !c.b.desdeAfuera(q)) { p.displayClientMessage(net.minecraft.network.chat.Component.translatable("codecinis.canciller.guerra.ya_ayudaste"), true); return; } c.mano = c.b.jornada; Mando m = de(p.server); m.setDirty(); if (!q.vive()) { c.gente.remove(q.id); x.deshace(); } else x.queda(q.vida, q.postura.ordinal());
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable("codecinis.canciller.guerra.ayudaste"), true); ServerPlayer d = p.server.getPlayerList().getPlayer(c.quien); if (d != null) { manda(d, c, List.of()); if (c.b.gano >= 0) termina(d, m, c, false); }
    }

    // ------------------------------------------------------------------ la gente, si hay alguien para verla

    private static ServerLevel nivel(MinecraftServer s, Campo c) { for (ServerLevel l : s.getAllLevels()) if (l.dimension().location().toString().equals(c.mundo)) return l; return null; }
    static void mundo(MinecraftServer s) {
        Mando m = de(s); if (m.reales.isEmpty()) return; for (Campo c : m.reales.values()) {
            for (Iterator<Falta> i = c.cola.iterator(); i.hasNext(); ) { Falta f = i.next(); if (f.cuando <= s.getTickCount()) { i.remove(); f.que.run(); } } if (s.getTickCount() % 20 != 3 || !c.empezo && !c.visto) continue; ServerLevel l = nivel(s, c); if (l == null) continue; Vec3 medio = new Vec3(c.bx(4, 4), 0, c.bz(4, 4)); boolean cerca = false; for (ServerPlayer p : l.players()) if (p.position().multiply(1, 0, 1).distanceTo(medio) < CERCA) cerca = true;
            if (!cerca) { c.gente.values().forEach(Entity::discard); c.gente.clear(); continue; } if (c.cola.isEmpty()) for (Pieza q : c.b.son) pon(l, c, q);
        }
    }
    private static void pon(ServerLevel l, Campo c, Pieza q) {
        Tropa x = c.gente.get(q.id); if (x != null && x.isRemoved()) { c.gente.remove(q.id); x = null; } if (!q.vive()) { if (x != null) { x.deshace(); c.gente.remove(q.id); } return; } Vec3 v = c.pie(l, q.x, q.y); if (v == null) { if (x != null) { x.discard(); c.gente.remove(q.id); } return; }
        if (x == null) { x = TROPA.get().create(l); if (x == null) return; x.campo = c; x.pieza = q.id; x.es(q.es.ordinal(), q.lado); Direction d = q.lado == Batalla.MIO ? c.hacia : c.hacia.getOpposite(); x.moveTo(v.x, v.y, v.z, d.toYRot(), 0); x.setYBodyRot(d.toYRot()); x.setYHeadRot(d.toYRot()); l.addFreshEntity(x); c.gente.put(q.id, x); } x.queda(q.vida, q.postura.ordinal()); x.ve(v);
    }
    /** Primero caminan, despues se encuentran. */
    private static void muestra(MinecraftServer s, Campo c, List<Suceso> son) {
        ServerLevel l = c.real ? nivel(s, c) : null; if (l == null || c.gente.isEmpty()) return; long ya = s.getTickCount(); for (Suceso x : son) if (x.que() == Que.MUEVE) { Tropa q = c.gente.get(x.a()); Vec3 v = c.pie(l, x.x(), x.y()); if (q != null && v != null) q.ve(v); } int n = 0;
        for (Suceso x : son) { Tropa a = c.gente.get(x.a()), b = c.gente.get(x.b()); switch (x.que()) {
            case CEDE -> c.cola.add(new Falta(ya + PELEA - 10, () -> { Vec3 v = c.pie(l, x.x(), x.y()); if (a != null && v != null) a.ve(v); }));
            case HIERE, RESISTE -> { long t = ya + PELEA + 5L * n++; c.cola.add(new Falta(t, () -> { if (a == null || b == null || a.isRemoved() || b.isRemoved()) return; a.mira(b); a.pega(); if (a.es() == Cual.ALFIL.ordinal()) flecha(l, a, b); if (x.que() == Que.HIERE) b.duele(); else b.playSound(SoundEvents.SHIELD_BLOCK, .8F, 1); })); }
            case CAE -> c.cola.add(new Falta(ya + PELEA + 24 + 5L * n, () -> { Tropa q = c.gente.remove(x.a()); if (q != null) { q.campo = null; q.seVa = true; q.queda(1, 2); Vec3 v = c.pie(l, x.x(), q.lado() == Batalla.MIO ? Math.max(0, x.y() - 2) : Math.min(8, x.y() + 2)); q.ve(v == null ? q.position() : v); } }));
            case TOMA -> c.cola.add(new Falta(ya + PELEA - 6, () -> { Vec3 v = c.pie(l, x.x(), x.y()); if (v != null) l.playSound(null, BlockPos.containing(v), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.NEUTRAL, 1.4F, a != null && a.lado() == Batalla.MIO ? 1.2F : .7F); })); default -> { } } }
        c.cola.add(new Falta(ya + PELEA + 30 + 5L * n, () -> { }));
    }
    private static void flecha(ServerLevel l, Tropa a, Tropa b) { Vec3 u = a.getEyePosition(), v = b.getEyePosition(); for (int i = 1; i < 12; i++) { Vec3 q = u.lerp(v, i / 12.0).add(0, Math.sin(i / 12.0 * Math.PI) * 1.2, 0); l.sendParticles(ParticleTypes.CRIT, q.x, q.y, q.z, 1, 0, 0, 0, 0); } }

    // ------------------------------------------------------------------ lo que ve su libro

    static void cuenta(ServerPlayer p) {
        CompoundTag t = new CompoundTag(), s = suyo(p); t.putString("que", "son"); Mando m = de(p.server); int hoy = Memoria.dia(p.server); Campo c = m.reales.get(p.getUUID()); if (c != null) { t.putBoolean("viene", true); t.putInt("rumbo", Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(c.hacia.getStepX(), -c.hacia.getStepZ())) / 45), 8)); t.putInt("j", c.b.jornada); t.putBoolean("empezo", c.empezo); }
        t.putInt("ganadas", s.getInt("ganadas")); t.putInt("perdidas", s.getInt("perdidas")); t.putBoolean("practica", PRACTICA.containsKey(p.getUUID())); BlockPos b = Cancilleria.campana(p.serverLevel(), p.blockPosition()); if (b != null && Cancilleria.suya(p)) { String al = Cancilleria.clave(p.serverLevel(), b); t.putBoolean("aqui", true); t.putIntArray("leva", leva(p, al).stream().mapToInt(Enum::ordinal).toArray()); t.putIntArray("malos", m.malos(al, hoy).stream().mapToInt(Enum::ordinal).toArray()); t.putBoolean("jurados", jurados(Cancilleria.de(p), al)); } Hilo.a(p, QUE, t);
    }
    /** Para el banco de pruebas: que venga una banda ahora, o como va la mesa. */
    public static boolean prueba(ServerPlayer p) { BlockPos b = Cancilleria.campana(p.serverLevel(), p.blockPosition()); if (b == null) return false; de(p.server).reales.remove(p.getUUID()); amenaza(p, b, Memoria.dia(p.server)); return true; }
    public static String estado(ServerPlayer p) { Campo c = suyo(p, false); boolean pr = c == null; if (pr) c = suyo(p, true); if (c == null) return "sin batalla"; StringBuilder s = new StringBuilder((pr ? "practica" : "de verdad") + " jornada " + c.b.jornada + " lleva " + c.b.lleva[0] + "-" + c.b.lleva[1] + " manera " + c.b.manera + " gente " + c.gente.size() + " hacia " + c.hacia + " suelo "); for (int y = 8; y >= 0; y--) { for (int x = 0; x < 9; x++) s.append("·BR=^C".charAt(c.b.suelo[y][x].ordinal())); s.append('/'); } int lejos = 0; for (Tropa q : c.gente.values()) if (!q.llego()) lejos++; return s + " en camino " + lejos; }
}
