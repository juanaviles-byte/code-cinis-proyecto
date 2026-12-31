package com.codecinis.core.memoria;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.*;

/**
 * La memoria de un mundo: que paso, quien lo sabe, que siente cada uno y que cree cada libro. Sin nada del juego adentro, para poder
 * probarla sola. Todo entra por un suceso; nada se revisa cada cierto tiempo. Cabe en 64 KB: cuando no cabe, lo menor se resume por zona.
 */
public final class Cronica {
    public static final int HECHOS = 512, SABERES = 1536, LAZOS = 256, PAGINAS = 128, EFECTOS = 1024, HITOS = 220, FIJADAS = 32, SALTOS = 2, PESO = 65536, ZONAS = 64, VISITAS = 48, JUGADORES = 8, HOY = 12;
    /** Lo que cada jugador trae: sus paginas, cuando paso por cada lugar, si quiere que le recuerden, y lo que el libro anoto hoy. */
    public static final class Lector { public final List<Pagina> paginas = new ArrayList<>(); final LinkedHashMap<String, Integer> visitas = new LinkedHashMap<>(16, .75F, true); public boolean calla; int sigue = 1, diaHoy = -1; List<String> hoy = List.of(); }
    private record Par(UUID de, UUID hacia) { }

    private final TreeMap<Long, Hecho> hechos = new TreeMap<>(); private final Map<UUID, TreeMap<Long, Saber>> saberes = new HashMap<>(); private final Map<Par, Lazo> lazos = new HashMap<>(); private final LinkedHashSet<Efecto> efectos = new LinkedHashSet<>(); private final Map<UUID, Lector> lectores = new LinkedHashMap<>(); private final Map<String, int[]> resumen = new LinkedHashMap<>(); private final Map<String, Long> iguales = new HashMap<>(); private final Map<UUID, String> nombres = new HashMap<>();
    public final List<Escena> escenas = new ArrayList<>(); private long sigue = 1; private int cuantosSaberes, crudo, corre; private boolean sucio;
    /** Apagada no anota nada nuevo, pero no pierde lo que tenia. */ public boolean apagada;

    public void cambio() { sucio = true; }
    /** Verdadero una vez si algo cambio desde la ultima pregunta. */ public boolean toma() { boolean s = sucio; sucio = false; return s; }
    /** El dia del mundo. Si alguien devuelve la hora, la cuenta sigue de largo. */
    public int dia(int leido) { if (leido != crudo) { if (leido < crudo) corre += crudo - leido; crudo = leido; sucio = true; } return leido + corre; }

    // ------------------------------------------------------------------ hechos

    public Hecho hecho(long n) { return hechos.get(n); }
    public Collection<Hecho> hechos() { return Collections.unmodifiableCollection(hechos.values()); }
    public int cuantosSaberes() { return cuantosSaberes; } public int cuantosLazos() { return lazos.size(); } public int cuantosEfectos() { return efectos.size(); }
    /** Lo que ya no esta uno por uno, por zona: cuantos fueron, desde que dia y hasta cual. */ public int[] resumen(String zona) { return resumen.get(zona); }

    /** Anota lo que paso y quien lo vio. Si es lo mismo de hoy, suma a lo anotado y devuelve el mismo numero. */
    public long confirma(int dia, String tipo, UUID quien, List<UUID> sujetos, String zona, String dato, long causa, int marcas, Collection<UUID> testigos) {
        if (apagada || tipo.isEmpty() || quien == null) return 0; if (dato.length() > 80) dato = dato.substring(0, 80); if ((marcas & (Hecho.HITO | Hecho.PENDIENTE)) != 0 && hechos.values().stream().filter(Hecho::firme).count() >= HITOS) marcas &= ~(Hecho.HITO | Hecho.PENDIENTE);
        Hecho h = new Hecho(sigue, dia, tipo, quien, sujetos.size() > 4 ? sujetos.subList(0, 4) : sujetos, zona, dato, causa, marcas); Long ya = iguales.get(h.igual()); if (ya != null && hechos.containsKey(ya)) { h = hechos.get(ya); if (h.veces < 9999) h.veces++; } else { sigue++; hechos.put(h.n, h); iguales.put(h.igual(), h.n); if (hechos.size() > HECHOS) aprieta(HECHOS - 32); }
        ve(quien, h, dia); if (!h.es(Hecho.INTIMO)) for (UUID u : testigos) ve(u, h, dia); cambio(); return h.n;
    }
    /** Lo vio. Si antes solo se lo habian contado, ahora lo sabe de verdad. */
    private void ve(UUID u, Hecho h, int dia) { TreeMap<Long, Saber> t = saberes.computeIfAbsent(u, k -> new TreeMap<>()); Saber s = t.get(h.n); if (s != null) { if (!s.visto) { s.visto = true; s.fuente = null; s.origen = u; s.otro = null; s.saltos = 0; } return; } t.put(h.n, new Saber(h.n, true, null, u, 0, dia)); if (++cuantosSaberes > SABERES) olvida(SABERES - 64); }
    /** Uno se lo cuenta a otro. Falso si no lo sabe, si es intimo o si ya paso por demasiadas bocas. Verdadero aunque el otro ya lo supiera. */
    public boolean cuenta(UUID de, UUID a, long n, int dia) {
        Hecho h = hechos.get(n); Saber s = sabe(de, n); if (h == null || s == null || apagada || de.equals(a) || h.es(Hecho.INTIMO) || s.saltos >= SALTOS) return false; TreeMap<Long, Saber> t = saberes.computeIfAbsent(a, k -> new TreeMap<>()); Saber x = t.get(n);
        if (x == null) { t.put(n, new Saber(n, false, de, s.origen, s.saltos + 1, dia)); cambio(); if (++cuantosSaberes > SABERES) olvida(SABERES - 64); return true; }
        // Solo suma si viene de otro que lo vio: la misma historia contada dos veces es una.
        if (!x.visto && !s.origen.equals(x.origen) && !a.equals(s.origen) && x.otro == null) { x.otro = s.origen; cambio(); } return true;
    }
    /** Alguien se entero por su cuenta de algo que paso cerca de donde vive. */ public void oye(UUID quien, long n, int dia) { Hecho h = hechos.get(n); if (h != null && !h.es(Hecho.INTIMO) && !apagada) { ve(quien, h, dia); cambio(); } }
    public Saber sabe(UUID quien, long n) { TreeMap<Long, Saber> t = saberes.get(quien); return t == null ? null : t.get(n); }
    /** Cuantas veces sabe que ese alguien hizo eso. Las repeticiones de un mismo dia valen una. */
    public int sabe(UUID quien, UUID de, String tipo) { int k = 0; TreeMap<Long, Saber> t = saberes.get(quien); if (t != null) for (long n : t.keySet()) { Hecho h = hechos.get(n); if (h != null && h.quien.equals(de) && h.tipo.equals(tipo)) k++; } return k; }
    /** Lo que sabe alguien, lo ultimo primero. */
    public List<Hecho> sabidos(UUID quien) { TreeMap<Long, Saber> t = saberes.get(quien); List<Hecho> l = new ArrayList<>(); if (t != null) for (long n : t.descendingKeySet()) if (hechos.containsKey(n)) l.add(hechos.get(n)); return l; }

    /** La primera vez devuelve verdadero y queda marcado. Despues, nunca mas para ese hecho y ese alguien. */
    public boolean efecto(String regla, long hecho, UUID para) { if (apagada || !efectos.add(new Efecto(regla, hecho, para))) return false; if (efectos.size() > EFECTOS) { Efecto sale = null; for (Efecto e : efectos) { Hecho h = hechos.get(e.hecho()); if (h == null || !h.firme()) { sale = e; break; } if (sale == null && e.regla().startsWith("lazo")) sale = e; } if (sale != null) efectos.remove(sale); } cambio(); return true; }

    // ------------------------------------------------------------------ lazos

    public int lazo(UUID de, UUID hacia, int f) { Lazo l = lazos.get(new Par(de, hacia)); return l == null ? 0 : l.valor[f]; }
    public Lazo lazo(UUID de, UUID hacia) { return lazos.get(new Par(de, hacia)); }
    /** Un hecho mueve cada faceta una sola vez. Repetir lo mismo otros dias pesa cada vez menos, para bien y para mal. */
    public int siente(UUID de, UUID hacia, int f, int cuanto, long causa, int dia) {
        if (apagada || cuanto == 0 || f < 0 || f >= Lazo.FACETAS || de.equals(hacia)) return 0; Hecho h = hechos.get(causa); if (causa != 0) { if (h == null || sabe(de, causa) == null || !efecto("lazo" + f, causa, de)) return 0; cuanto /= Math.max(1, sabe(de, h.quien, h.tipo)); if (cuanto == 0) return 0; }
        Par k = new Par(de, hacia); Lazo l = lazos.get(k); if (l == null) { if (lazos.size() >= LAZOS) { Par sale = null; long peor = Long.MAX_VALUE; for (var e : lazos.entrySet()) { long v = e.getValue().peso() * 100L + e.getValue().ultimo(); if (v < peor) { peor = v; sale = e.getKey(); } } lazos.remove(sale); } lazos.put(k, l = new Lazo()); }
        int era = l.valor[f]; l.valor[f] = Math.max(-Lazo.TOPE, Math.min(Lazo.TOPE, era + cuanto)); l.dia[f] = dia; l.causa[f] = causa; l.porque[f] = h == null ? "" : h.tipo; cambio(); return l.valor[f] - era;
    }

    // ------------------------------------------------------------------ el libro

    /** El lector de un jugador. Se crea al entrar; un vecino no tiene libro. */
    public Lector lector(UUID u) { Lector l = lectores.get(u); if (l == null) { if (lectores.size() >= JUGADORES) { UUID sale = null; for (UUID x : lectores.keySet()) if (sale == null || lectores.get(x).paginas.size() < lectores.get(sale).paginas.size()) sale = x; lectores.remove(sale); } lectores.put(u, l = new Lector()); cambio(); } return l; }
    /** Sus paginas, o nulo si no es alguien con libro. */ public List<Pagina> paginas(UUID u) { Lector l = lectores.get(u); return l == null ? null : l.paginas; }
    public Pagina pagina(UUID u, int n) { List<Pagina> l = paginas(u); if (l != null) for (Pagina p : l) if (p.n == n) return p; return null; }
    /** Anota en su libro. Si ya habia una pagina de eso, lo de antes se conserva y esto va debajo. Solo apoya lo que ese jugador sabe. */
    public Pagina nota(UUID u, String asunto, String zona, Pagina.Nota x, long... en) {
        Lector l = lector(u); if (apagada) return new Pagina(0, asunto, zona); Pagina p = null; for (Pagina q : l.paginas) if (q.asunto.equals(asunto)) p = q;
        if (p == null) { if (l.paginas.size() >= PAGINAS) { Pagina sale = null; for (Pagina q : l.paginas) if (!q.fijada && !q.abierta && !firme(q) && (sale == null || q.dia() < sale.dia())) sale = q; if (sale == null) for (Pagina q : l.paginas) if (!q.fijada && (sale == null || q.dia() < sale.dia())) sale = q; l.paginas.remove(sale); } l.paginas.add(p = new Pagina(l.sigue++, asunto, zona)); }
        for (long n : en) if (n != 0 && sabe(u, n) != null) p.hechos.add(n); boolean ya = false; for (Pagina.Nota q : p.notas) ya |= q.igual(x); if (!ya) { p.suma(x); p.nueva = true; } cambio(); return p;
    }
    private boolean firme(Pagina p) { for (long n : p.hechos) { Hecho h = hechos.get(n); if (h != null && h.es(Hecho.PENDIENTE)) return true; } return false; }
    public boolean fija(UUID u, int n) { Pagina p = pagina(u, n); if (p == null) return false; if (!p.fijada && lector(u).paginas.stream().filter(q -> q.fijada).count() >= FIJADAS) return false; p.fijada = !p.fijada; cambio(); return true; }
    public void leyo(UUID u) { for (Pagina p : lector(u).paginas) if (p.nueva) { p.nueva = false; cambio(); } }

    /** Llega a un lugar. Si estuvo un dia o mas fuera, devuelve una sola pagina de ahi: primero lo pendiente, despues lo fijado, despues lo ultimo. */
    public Pagina vuelve(UUID u, String zona, int hoy) {
        Lector l = lector(u); Integer antes = l.visitas.put(zona, hoy); if (l.visitas.size() > VISITAS) l.visitas.remove(l.visitas.keySet().iterator().next()); if (antes == null || antes != hoy) cambio(); if (antes == null || hoy <= antes || l.calla) return null;
        Pagina m = null; int gana = -1; for (Pagina p : l.paginas) { if (!p.zona.equals(zona) || p.notas.isEmpty() || p.dia() >= hoy) continue; int v = (p.abierta ? 4000000 : firme(p) ? 2000000 : p.fijada ? 1000000 : 0) + Math.min(900000, p.dia()); if (v >= gana) { gana = v; m = p; } } return m;
    }
    /** Se va de un lugar: desde ahora corre la ausencia. */ public void sale(UUID u, String zona, int hoy) { Lector l = lector(u); if (l.visitas.containsKey(zona) && l.visitas.put(zona, hoy) != hoy) cambio(); }
    public List<String> hoy(UUID u, int dia) { Lector l = lectores.get(u); return l == null || l.diaHoy != dia ? List.of() : l.hoy; }
    /** Lo que el libro anoto hoy: solo el dia en curso. */ public void hoy(UUID u, int dia, List<String> son) { Lector l = lector(u); l.diaHoy = dia; List<String> q = son.stream().map(s -> s.length() > 280 ? s.substring(0, 280) : s).toList(); l.hoy = List.copyOf(q.subList(Math.max(0, q.size() - HOY), q.size())); cambio(); }

    /** Como se llama alguien, para decirlo despues aunque no este. */
    public void llama(UUID u, String nombre) { if (nombre.length() > 40) nombre = nombre.substring(0, 40); if (!nombre.equals(nombres.put(u, nombre))) cambio(); }
    public String nombre(UUID u) { return u == null ? "" : nombres.getOrDefault(u, ""); }
    public Escena escena(UUID vecino) { for (Escena e : escenas) if (!e.rol(vecino).isEmpty()) return e; return null; }

    // ------------------------------------------------------------------ cuando no cabe

    private Set<Long> fijos() { Set<Long> s = new HashSet<>(); for (Lector l : lectores.values()) for (Pagina p : l.paginas) if (p.fijada) s.addAll(p.hechos); for (Escena e : escenas) { s.add(e.ensena); s.add(e.deja); s.add(e.salva); } return s; }
    /** Saca los hechos menores mas viejos hasta dejar esa cantidad, y los suma al resumen de su zona. */
    private void aprieta(int quedan) {
        Set<Long> no = fijos(); for (var i = hechos.values().iterator(); i.hasNext() && hechos.size() > quedan; ) { Hecho h = i.next(); if (no.contains(h.n) || h.firme() || h.n == sigue - 1) continue; i.remove(); saca(h); }
    }
    private void saca(Hecho h) {
        iguales.remove(h.igual(), h.n); int[] r = resumen.get(h.zona); if (r == null) { if (resumen.size() >= ZONAS) resumen.remove(resumen.keySet().iterator().next()); resumen.put(h.zona, r = new int[] {0, h.dia, h.dia}); } r[0] += h.veces; r[1] = Math.min(r[1], h.dia); r[2] = Math.max(r[2], h.dia);
        for (var i = saberes.values().iterator(); i.hasNext(); ) { var t = i.next(); if (t.remove(h.n) != null) cuantosSaberes--; if (t.isEmpty()) i.remove(); } efectos.removeIf(e -> e.hecho() == h.n); for (Lazo l : lazos.values()) for (int f = 0; f < Lazo.FACETAS; f++) if (l.causa[f] == h.n) l.causa[f] = 0; for (Lector l : lectores.values()) for (Pagina p : l.paginas) p.hechos.remove(h.n);
    }
    /** Se olvidan primero los cuentos de cosas menores y viejas; lo que sabe alguien con libro, al final. Quien lo hizo no lo olvida. */
    private void olvida(int quedan) {
        Set<Long> no = fijos(); record Sale(UUID u, Saber s, long v) { } List<Sale> l = new ArrayList<>(); saberes.forEach((u, t) -> t.values().forEach(s -> { Hecho h = hechos.get(s.hecho); if (h == null || no.contains(s.hecho) || h.quien.equals(u)) return; l.add(new Sale(u, s, (lectores.containsKey(u) ? 4L : 0) + (h.firme() ? 2 : 0) + (s.visto ? 1 : 0) << 40 | s.hecho)); })); l.sort(Comparator.comparingLong(Sale::v));
        for (Sale x : l) { if (cuantosSaberes <= quedan) break; var t = saberes.get(x.u); t.remove(x.s.hecho); cuantosSaberes--; if (t.isEmpty()) saberes.remove(x.u); }
        if (cuantosSaberes > SABERES) aprieta(Math.max(64, hechos.size() - 64));
    }

    // ------------------------------------------------------------------ guardar

    /** Numeros chicos en un byte: casi todo lo de aqui lo es. */
    private static void w(DataOutputStream o, long v) throws IOException { v = v << 1 ^ v >> 63; while ((v & ~127L) != 0) { o.writeByte((int) (v & 127 | 128)); v >>>= 7; } o.writeByte((int) v); }
    private static long r(DataInputStream i) throws IOException { long v = 0; for (int k = 0; k < 64; k += 7) { int b = i.readUnsignedByte(); v |= (long) (b & 127) << k; if ((b & 128) == 0) break; } return v >>> 1 ^ -(v & 1); }
    private interface Escribe { void haz(DataOutputStream o) throws IOException; } private interface Lee { void haz(DataInputStream i) throws IOException; }
    private static byte[] trozo(Escribe e) { try { var b = new ByteArrayOutputStream(); var o = new DataOutputStream(b); e.haz(o); return b.toByteArray(); } catch (IOException x) { throw new UncheckedIOException(x); } }

    /** Todo, en pocos trozos con nombre. Si pesa mas de lo que cabe, resume lo menor hasta que quepa. */
    public Map<String, byte[]> guarda() {
        for (int i = 0; ; i++) { Map<String, byte[]> m = escribe(); if (pesa(m) <= PESO || i > 40) return m; int antes = hechos.size(); aprieta(Math.max(32, hechos.size() - 32)); if (hechos.size() == antes) { boolean menos = false; for (Lector l : lectores.values()) { Pagina sale = null; for (Pagina q : l.paginas) if (!q.fijada && !firme(q) && (sale == null || q.dia() < sale.dia())) sale = q; if (sale != null) menos |= l.paginas.remove(sale); } olvida(Math.max(64, cuantosSaberes - 64)); if (!menos && cuantosSaberes <= 64) return m; } }
    }
    public static int pesa(Map<String, byte[]> m) { int s = 0; for (var e : m.entrySet()) s += e.getValue().length + e.getKey().length() + 7; return s; }

    private Map<String, byte[]> escribe() {
        Map<UUID, Integer> gente = new LinkedHashMap<>(); Map<String, Integer> textos = new LinkedHashMap<>(); ToLongFunction<UUID> u = x -> x == null ? 0 : gente.computeIfAbsent(x, k -> gente.size() + 1); ToLongFunction<String> s = x -> textos.computeIfAbsent(x, k -> textos.size()); Map<String, byte[]> m = new LinkedHashMap<>();
        m.put("h", trozo(o -> { w(o, sigue); w(o, crudo); w(o, corre); w(o, hechos.size()); long va = 0; for (Hecho h : hechos.values()) { w(o, h.n - va); va = h.n; w(o, h.dia); w(o, s.applyAsLong(h.tipo)); w(o, u.applyAsLong(h.quien)); w(o, h.sujetos.size()); for (UUID x : h.sujetos) w(o, u.applyAsLong(x)); w(o, s.applyAsLong(h.zona)); w(o, s.applyAsLong(h.dato)); w(o, h.causa == 0 ? 0 : h.n - h.causa); o.writeByte(h.marcas); w(o, h.veces); } }));
        m.put("c", trozo(o -> { w(o, saberes.size()); for (var e : saberes.entrySet()) { w(o, u.applyAsLong(e.getKey())); w(o, e.getValue().size()); long va = 0; for (Saber x : e.getValue().values()) { w(o, x.hecho - va); va = x.hecho; Hecho h = hechos.get(x.hecho); boolean llano = x.visto && h != null && x.dia == h.dia; o.writeByte(llano ? 128 : (x.visto ? 1 : 0) | x.saltos << 1 | (x.otro != null ? 16 : 0)); if (llano) continue; w(o, x.dia); if (!x.visto) { w(o, u.applyAsLong(x.fuente)); w(o, u.applyAsLong(x.origen)); if (x.otro != null) w(o, u.applyAsLong(x.otro)); } } } }));
        m.put("l", trozo(o -> { w(o, lazos.size()); for (var e : lazos.entrySet()) { w(o, u.applyAsLong(e.getKey().de)); w(o, u.applyAsLong(e.getKey().hacia)); Lazo l = e.getValue(); int q = 0; for (int f = 0; f < Lazo.FACETAS; f++) if (l.valor[f] != 0 || l.dia[f] != 0) q |= 1 << f; o.writeByte(q); for (int f = 0; f < Lazo.FACETAS; f++) if ((q & 1 << f) != 0) { o.writeByte(l.valor[f]); w(o, l.dia[f]); w(o, l.causa[f]); w(o, s.applyAsLong(l.porque[f])); } } }));
        m.put("p", trozo(o -> { w(o, lectores.size()); for (var e : lectores.entrySet()) { Lector l = e.getValue(); w(o, u.applyAsLong(e.getKey())); o.writeBoolean(l.calla); w(o, l.sigue); w(o, l.visitas.size()); for (var v : l.visitas.entrySet()) { w(o, s.applyAsLong(v.getKey())); w(o, v.getValue()); } w(o, l.diaHoy); w(o, l.hoy.size()); for (String x : l.hoy) o.writeUTF(x); w(o, l.paginas.size()); for (Pagina p : l.paginas) { w(o, p.n); w(o, s.applyAsLong(p.asunto)); w(o, s.applyAsLong(p.zona)); o.writeByte((p.fijada ? 1 : 0) | (p.nueva ? 2 : 0) | (p.abierta ? 4 : 0)); w(o, p.hechos.size()); for (long n : p.hechos) w(o, n); w(o, p.notas.size()); for (Pagina.Nota q : p.notas) { w(o, q.dia()); w(o, s.applyAsLong(q.clave())); w(o, u.applyAsLong(q.de())); w(o, q.con().size()); for (String x : q.con()) w(o, s.applyAsLong(x)); } } } }));
        m.put("e", trozo(o -> { w(o, efectos.size()); for (Efecto e : efectos) { w(o, s.applyAsLong(e.regla())); w(o, e.hecho()); w(o, u.applyAsLong(e.para())); } }));
        m.put("z", trozo(o -> { w(o, resumen.size()); for (var e : resumen.entrySet()) { w(o, s.applyAsLong(e.getKey())); for (int v : e.getValue()) w(o, v); } }));
        m.put("x", trozo(o -> { w(o, escenas.size()); for (Escena e : escenas) { w(o, s.applyAsLong(e.lugar)); w(o, s.applyAsLong(e.mundo)); o.writeLong(e.puerta); for (UUID x : new UUID[] {e.aprendiz, e.guardia, e.viajera, e.maestro}) w(o, u.applyAsLong(x)); for (long v : new long[] {e.dia, e.orden, e.ultimo, e.ensena, e.deja, e.salva, (e.falta ? 1 : 0) | (e.alaVista ? 2 : 0) | (e.sinAprendiz ? 4 : 0)}) w(o, v); } }));
        // Al final, para que solo queden los nombres y textos que alguien usa.
        nombres.keySet().retainAll(gente.keySet()); m.put("g", trozo(o -> { w(o, gente.size()); for (UUID x : gente.keySet()) { o.writeLong(x.getMostSignificantBits()); o.writeLong(x.getLeastSignificantBits()); o.writeUTF(nombres.getOrDefault(x, "")); } })); m.put("s", trozo(o -> { w(o, textos.size()); for (String x : textos.keySet()) o.writeUTF(x); })); return m;
    }

    /** Lo guardado. Un trozo que falte o venga roto se salta: lo demas sigue. Nada queda apuntando a algo que no esta. */
    public static Cronica lee(Map<String, byte[]> m) {
        Cronica c = new Cronica(); List<UUID> gente = new ArrayList<>(); List<String> textos = new ArrayList<>(); gente.add(null);
        trozo(m, "g", i -> { for (long k = r(i); k > 0; k--) { UUID x = new UUID(i.readLong(), i.readLong()); gente.add(x); String q = i.readUTF(); if (!q.isEmpty()) c.nombres.put(x, q); } }); trozo(m, "s", i -> { for (long k = r(i); k > 0; k--) textos.add(i.readUTF()); });
        interface U { UUID de(DataInputStream i) throws IOException; } interface S { String de(DataInputStream i) throws IOException; } U u = i -> gente.get((int) r(i)); S s = i -> textos.get((int) r(i));
        trozo(m, "h", i -> { c.sigue = r(i); c.crudo = (int) r(i); c.corre = (int) r(i); long va = 0; for (long k = r(i); k > 0; k--) { long n = va += r(i); int dia = (int) r(i); String tipo = s.de(i); UUID q = u.de(i); List<UUID> l = new ArrayList<>(); for (long j = r(i); j > 0; j--) l.add(u.de(i)); String zona = s.de(i), dato = s.de(i); long causa = r(i); Hecho h = new Hecho(n, dia, tipo, q, l, zona, dato, causa == 0 ? 0 : n - causa, i.readByte()); h.veces = (int) r(i); c.hechos.put(n, h); c.iguales.put(h.igual(), n); c.sigue = Math.max(c.sigue, n + 1); } });
        trozo(m, "c", i -> { for (long k = r(i); k > 0; k--) { UUID q = u.de(i); long va = 0; TreeMap<Long, Saber> t = new TreeMap<>(); for (long j = r(i); j > 0; j--) { long n = va += r(i); int f = i.readByte(); Hecho h = c.hechos.get(n); Saber x; if (f < 0) x = new Saber(n, true, null, q, 0, h == null ? 0 : h.dia); else { int dia = (int) r(i); boolean visto = (f & 1) != 0; x = new Saber(n, visto, visto ? null : u.de(i), visto ? q : u.de(i), f >> 1 & 7, dia); if ((f & 16) != 0) x.otro = u.de(i); } if (h != null) { t.put(n, x); c.cuantosSaberes++; } } if (!t.isEmpty()) c.saberes.put(q, t); } });
        trozo(m, "l", i -> { for (long k = r(i); k > 0; k--) { Par p = new Par(u.de(i), u.de(i)); Lazo l = new Lazo(); int q = i.readByte(); for (int f = 0; f < Lazo.FACETAS; f++) if ((q & 1 << f) != 0) { l.valor[f] = i.readByte(); l.dia[f] = (int) r(i); l.causa[f] = r(i); l.porque[f] = s.de(i); if (!c.hechos.containsKey(l.causa[f])) l.causa[f] = 0; } c.lazos.put(p, l); } });
        trozo(m, "p", i -> { for (long k = r(i); k > 0; k--) { UUID q = u.de(i); Lector l = new Lector(); l.calla = i.readBoolean(); l.sigue = (int) r(i); for (long j = r(i); j > 0; j--) { String z = s.de(i); l.visitas.put(z, (int) r(i)); } l.diaHoy = (int) r(i); List<String> hoy = new ArrayList<>(); for (long j = r(i); j > 0; j--) hoy.add(i.readUTF()); l.hoy = List.copyOf(hoy); c.lectores.put(q, l); for (long j = r(i); j > 0; j--) { Pagina p = new Pagina((int) r(i), s.de(i), s.de(i)); int f = i.readByte(); p.fijada = (f & 1) != 0; p.nueva = (f & 2) != 0; p.abierta = (f & 4) != 0; for (long a = r(i); a > 0; a--) { long n = r(i); if (c.hechos.containsKey(n)) p.hechos.add(n); } for (long a = r(i); a > 0; a--) { int dia = (int) r(i); String clave = s.de(i); UUID de = u.de(i); List<String> con = new ArrayList<>(); for (long b = r(i); b > 0; b--) con.add(s.de(i)); p.notas.add(new Pagina.Nota(dia, clave, List.copyOf(con), de)); } l.paginas.add(p); } } });
        trozo(m, "e", i -> { for (long k = r(i); k > 0; k--) { Efecto e = new Efecto(s.de(i), r(i), u.de(i)); if (c.hechos.containsKey(e.hecho())) c.efectos.add(e); } }); trozo(m, "z", i -> { for (long k = r(i); k > 0; k--) c.resumen.put(s.de(i), new int[] {(int) r(i), (int) r(i), (int) r(i)}); });
        trozo(m, "x", i -> { for (long k = r(i); k > 0; k--) { String a = s.de(i), b = s.de(i); long p = i.readLong(); UUID x = u.de(i), g = u.de(i), v = u.de(i), t = u.de(i); Escena e = new Escena(a, b, p, x, g, v, t, (int) r(i)); e.orden = (int) r(i); e.ultimo = (int) r(i); e.ensena = r(i); e.deja = r(i); e.salva = r(i); long q = r(i); e.falta = (q & 1) != 0; e.alaVista = (q & 2) != 0; e.sinAprendiz = (q & 4) != 0; c.escenas.add(e); } });
        c.sucio = false; return c;
    }
    private static void trozo(Map<String, byte[]> m, String k, Lee l) { byte[] b = m.get(k); if (b == null || b.length == 0) return; try { l.haz(new DataInputStream(new ByteArrayInputStream(b))); } catch (IOException | RuntimeException x) { System.err.println("codecinis memoria: el trozo " + k + " venia roto y se leyo hasta donde se pudo"); } }
}
