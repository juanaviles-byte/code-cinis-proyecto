package com.codecinis.vacio;

import com.codecinis.core.vacio.*;
import com.codecinis.core.vacio.Escena.Reverso;
import com.codecinis.hilo.Hilo;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

/**
 * Todo lo que este camino sabe de un jugador. Las cosas que anota son ciertas: donde puso una antorcha, donde cayo, que cama es la suya.
 * Se guarda con el jugador, siempre antes de mostrar nada.
 */
final class Suyo {
    /** Un lugar de un mundo, con el dia en que se vio por ultima vez. */
    static final class Sitio {
        final String mundo; final BlockPos b; int dia;
        Sitio(String m, BlockPos b, int dia) { mundo = m; this.b = b; this.dia = dia; }
        Sitio(Level l, BlockPos b, int dia) { this(l.dimension().location().toString(), b.immutable(), dia); }
        boolean aqui(Level l) { return l.dimension().location().toString().equals(mundo); }
        boolean cerca(ServerPlayer p, double r) { return aqui(p.level()) && p.distanceToSqr(b.getX() + .5, b.getY() + .5, b.getZ() + .5) < r * r; }
        boolean es(Level l, BlockPos q) { return b.equals(q) && aqui(l); }
        CompoundTag nbt() { CompoundTag t = new CompoundTag(); t.putString("m", mundo); t.putLong("b", b.asLong()); t.putInt("d", dia); return t; }
        static Sitio lee(CompoundTag t) { return t.contains("m") ? new Sitio(t.getString("m"), BlockPos.of(t.getLong("b")), t.getInt("d")) : null; }
    }
    /** Un recuerdo de la Cronica. Entregado, queda la fecha y el espacio. */
    record Recuerdo(int dia, String clave, String con, boolean hueco) {
        Component dice() { return hueco ? Component.literal("[        ]") : con.isEmpty() ? Component.translatable(clave) : Component.translatable(clave, con.startsWith("{") ? Component.Serializer.fromJson(con) : Component.literal(con)); }
    }
    static final int RECUERDOS = 20; private static final int VERSION = 1;
    /** Las claves que pueden faltar: si ya no estan, no se quedan las de antes. */ private static final List<String> SUYAS = List.of("luces", "fines", "camas", "cofres", "casa", "otra", "puerta", "antorcha", "sendero", "obra", "vecino", "en");

    final Camino c = new Camino(); final Preguntas q = new Preguntas();
    final List<Recuerdo> cronica = new ArrayList<>(); final List<Sitio> luces = new ArrayList<>(), fines = new ArrayList<>(), camas = new ArrayList<>(), cofres = new ArrayList<>();
    Sitio casa, otra, puerta, antorcha, sendero, obra, vecino; int enObra;
    /** Como se llama el animal que lo acompana. */ String bestia = "";
    /** Lo que le mostro y lo que le pidio, para no cambiarlo a mitad de camino. */ String ultima = "", encargo = ""; Sitio encargoEn; int encargoVan, mision;
    int charlo = -99, uso = -99, guardian = -99, luna = -99, cuidado = -99, saludo = -99, sinLetra = -99, quietud; long frases, silencios;
    /** El Hueco: guardado en el libro, y cual de las copias es la buena. */ boolean guardado = true, suave; int copia;
    final List<Integer> leidos = new ArrayList<>(); final EnumSet<Escena> saberes = EnumSet.noneOf(Escena.class); String apagada = ""; int apagadaDia = -99;
    // De esta sesion, sin guardar.
    transient int quieto, ruido, vez; transient double x, y, z; transient boolean mapa, solo = true; transient Muestra muestra;
    /** Lo que esta viendo ahora, y que hacer con lo que conteste. */
    record Muestra(int vez, java.util.function.IntConsumer alContestar) { }

    private static final Map<UUID, Suyo> DE = new HashMap<>();
    static Suyo de(ServerPlayer p) { return DE.computeIfAbsent(p.getUUID(), u -> lee(Hilo.lee(p, "vacio"))); }
    static void olvida(UUID u) { DE.remove(u); }
    static void olvida() { DE.clear(); }
    void guarda(ServerPlayer p) { CompoundTag t = Hilo.lee(p, "vacio"); for (String k : SUYAS) t.remove(k); t.merge(nbt()); t.putInt("v", VERSION); Hilo.guarda(p, "vacio", t); }

    void recuerda(int dia, String clave, String con) {
        for (Recuerdo r : cronica) if (!r.hueco && r.clave.equals(clave) && r.con.equals(con)) return;
        cronica.add(new Recuerdo(dia, clave, con, false));
        // Si no caben, sale el mas viejo que no sea un hueco: lo entregado se queda con su fecha.
        while (cronica.size() > RECUERDOS) { int i = 1; while (i < cronica.size() - 1 && cronica.get(i).hueco) i++; cronica.remove(i); }
    }
    static void pone(List<Sitio> l, Sitio s, int caben) { l.removeIf(k -> k.mundo.equals(s.mundo) && k.b.equals(s.b)); l.add(s); while (l.size() > caben) l.remove(0); }

    private static void s(CompoundTag t, String k, Sitio s) { if (s != null) t.put(k, s.nbt()); }
    private static void s(CompoundTag t, String k, List<Sitio> l) { ListTag r = new ListTag(); for (Sitio x : l) r.add(x.nbt()); if (!r.isEmpty()) t.put(k, r); }
    private static void s(CompoundTag t, String k, List<Sitio> l, int nada) { for (Tag x : t.getList(k, Tag.TAG_COMPOUND)) { Sitio q = Sitio.lee((CompoundTag) x); if (q != null) l.add(q); } }
    private static int bits(Collection<? extends Enum<?>> l) { int n = 0; for (Enum<?> e : l) n |= 1 << e.ordinal(); return n; }
    private static <E extends Enum<E>> void bits(EnumSet<E> l, E[] v, int n) { for (E e : v) if ((n >> e.ordinal() & 1) != 0) l.add(e); }

    private CompoundTag nbt() {
        CompoundTag t = new CompoundTag(); t.putIntArray("c", new int[] {c.etapa, c.hecha ? 1 : 0, c.fin, c.ultimo, c.desde, c.cerrado ? 1 : 0, c.contacto ? 1 : 0, c.tonos[0], c.tonos[1], c.tonos[2]});
        t.putString("pegada", q.pegada == null ? "" : q.pegada.id()); t.putIntArray("q", new int[] {q.ofrecio, q.abrio, q.alguna, bits(q.vistas), bits(q.cerradas), bits(q.sabe), bits(saberes)});
        List<Integer> a = new ArrayList<>(), e = new ArrayList<>(); q.abiertas.forEach((k, v) -> { a.add(k.ordinal()); a.add(v); }); q.espera.forEach((k, v) -> { e.add(k.ordinal()); e.add(v); }); t.putIntArray("abiertas", a); t.putIntArray("espera", e); t.putIntArray("leidos", leidos);
        ListTag l = new ListTag(); for (Recuerdo r : cronica) { CompoundTag x = new CompoundTag(); x.putInt("d", r.dia); x.putString("k", r.clave); x.putString("c", r.con); x.putBoolean("h", r.hueco); l.add(x); } t.put("cronica", l);
        s(t, "luces", luces); s(t, "fines", fines); s(t, "camas", camas); s(t, "cofres", cofres); s(t, "casa", casa); s(t, "otra", otra); s(t, "puerta", puerta); s(t, "antorcha", antorcha); s(t, "sendero", sendero); s(t, "obra", obra); s(t, "vecino", vecino); s(t, "en", encargoEn);
        t.putString("bestia", bestia); t.putString("ultima", ultima); t.putString("encargo", encargo); t.putString("apagada", apagada); t.putLong("frases", frases); t.putLong("silencios", silencios); t.putBoolean("guardado", guardado); t.putBoolean("suave", suave);
        t.putIntArray("n", new int[] {enObra, encargoVan, mision, charlo, uso, guardian, luna, cuidado, saludo, sinLetra, quietud, copia, apagadaDia}); return t;
    }
    private static Suyo lee(CompoundTag t) {
        Suyo u = new Suyo(); if (t.isEmpty()) return u; int[] v = t.getIntArray("c"); if (v.length >= 10) { u.c.etapa = v[0]; u.c.hecha = v[1] != 0; u.c.fin = v[2]; u.c.ultimo = v[3]; u.c.desde = v[4]; u.c.cerrado = v[5] != 0; u.c.contacto = v[6] != 0; System.arraycopy(v, 7, u.c.tonos, 0, 3); }
        u.q.pegada = Escena.de(t.getString("pegada")); v = t.getIntArray("q"); if (v.length >= 7) { u.q.ofrecio = v[0]; u.q.abrio = v[1]; u.q.alguna = v[2]; bits(u.q.vistas, Escena.values(), v[3]); bits(u.q.cerradas, Escena.values(), v[4]); bits(u.q.sabe, Reverso.values(), v[5]); bits(u.saberes, Escena.values(), v[6]); }
        v = t.getIntArray("abiertas"); for (int i = 0; i + 1 < v.length; i += 2) u.q.abiertas.put(Escena.values()[v[i] % 12], v[i + 1]); v = t.getIntArray("espera"); for (int i = 0; i + 1 < v.length; i += 2) u.q.espera.put(Escena.values()[v[i] % 12], v[i + 1]); for (int i : t.getIntArray("leidos")) u.leidos.add(i);
        for (Tag x : t.getList("cronica", Tag.TAG_COMPOUND)) { CompoundTag r = (CompoundTag) x; u.cronica.add(new Recuerdo(r.getInt("d"), r.getString("k"), r.getString("c"), r.getBoolean("h"))); }
        s(t, "luces", u.luces, 0); s(t, "fines", u.fines, 0); s(t, "camas", u.camas, 0); s(t, "cofres", u.cofres, 0); u.casa = Sitio.lee(t.getCompound("casa")); u.otra = Sitio.lee(t.getCompound("otra")); u.puerta = Sitio.lee(t.getCompound("puerta")); u.antorcha = Sitio.lee(t.getCompound("antorcha")); u.sendero = Sitio.lee(t.getCompound("sendero")); u.obra = Sitio.lee(t.getCompound("obra")); u.vecino = Sitio.lee(t.getCompound("vecino")); u.encargoEn = Sitio.lee(t.getCompound("en"));
        u.bestia = t.getString("bestia"); u.ultima = t.getString("ultima"); u.encargo = t.getString("encargo"); u.apagada = t.getString("apagada"); u.frases = t.getLong("frases"); u.silencios = t.getLong("silencios"); u.guardado = t.getBoolean("guardado"); u.suave = t.getBoolean("suave");
        v = t.getIntArray("n"); if (v.length >= 13) { u.enObra = v[0]; u.encargoVan = v[1]; u.mision = v[2]; u.charlo = v[3]; u.uso = v[4]; u.guardian = v[5]; u.luna = v[6]; u.cuidado = v[7]; u.saludo = v[8]; u.sinLetra = v[9]; u.quietud = v[10]; u.copia = v[11]; u.apagadaDia = v[12]; } return u;
    }
}
