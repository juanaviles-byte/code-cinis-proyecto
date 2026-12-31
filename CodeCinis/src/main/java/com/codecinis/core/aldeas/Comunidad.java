package com.codecinis.core.aldeas;

import java.io.*;
import java.util.*;

/**
 * Una aldea por dentro, sin nada del juego: como esta, quien vive ahi, quien se lleva con quien y que paso. Avanza de a un dia. Si nadie
 * la mira no corre: al volver se cuentan de una vez los dias que faltaron, con el mismo azar que habrian tenido.
 */
public final class Comunidad {
    public static final int GENTE = 24, NOTICIAS = 16, LAZOS = 72, JUGADORES = 6, DE_UNA = 14; private static final int VERSION = 1; private static final int[] PASA = {20, 45, 72};
    public record Cambio(UUID quien, String que) { }
    private record Par(UUID a, UUID b) { static Par de(UUID a, UUID b) { return a.compareTo(b) < 0 ? new Par(a, b) : new Par(b, a); } boolean es(UUID u) { return a.equals(u) || b.equals(u); } }
    /** Lo que la aldea entera siente por un jugador, y cuanto aporto hoy a cada cosa: aportar mucho de una vez pesa cada vez menos. */
    private static final class Aprecio { int valor, dia = -1; float hoy; }

    public final String clave, tipo; /** De 0 a 100: agua, comida, abrigo, seguridad, animo. */ public final int[] val = {50, 50, 50, 50, 50}, /** lo ultimo que se midio */ meta = {50, 50, 50, 50, 50}, /** de 0 a 3 */ nivel = {2, 2, 2, 2, 2}, /** dias que lleva en un extremo */ racha = new int[5];
    public int dia = -1, diaAlcalde = -1, fiesta = -1, ataques; public UUID alcalde; public final Map<UUID, Alguien> gente = new LinkedHashMap<>(); private final Map<Par, Integer> lazos = new LinkedHashMap<>(); private final Map<UUID, Aprecio> aprecio = new LinkedHashMap<>();
    public final List<Suceso> noticias = new ArrayList<>(); /** Lo que se esta levantando: que, donde y por que paso va. */ public String obra = ""; public long lugar; public int paso; public int ultimaObra = -99, nacio = -99, nacida = -99; /** el dia en que se la conocio */ /** Lo que la aldea puso para alegrarse, y puede sacar. */ public final List<Long> adornos = new ArrayList<>(); /** Lo ultimo que se supo de otra aldea: su clave, que y que dia. */ public String deOtra = "";
    /** Para el que mira desde el juego: a quien le toca nacer, y si alguien quiere venirse a vivir. Se piden y se borran. */ public UUID nacera; public boolean llegara;
    private boolean sucio;

    public Comunidad(String clave, String tipo) { this.clave = clave; this.tipo = tipo; }
    public void cambio() { sucio = true; } public boolean toma() { boolean s = sucio; sucio = false; return s; } public boolean sucia() { return sucio; }
    private int fase() { return Math.floorMod(clave.hashCode() * 31, 97); }
    public boolean fiesta(int hoy) { return fiesta == hoy || nivel[4] >= 2 && nivel[1] >= 2 && Math.floorMod(hoy + fase(), 7) == 0; }
    public Alguien de(UUID u) { return u == null ? null : gente.get(u); }
    public String nombre(UUID u) { Alguien a = de(u); return a == null ? "" : a.nombre; }
    public List<Alguien> conRol(Rol r) { List<Alguien> l = new ArrayList<>(); for (Alguien a : gente.values()) if (a.rol == r) l.add(a); return l; }
    public void anota(String que, String dato, int hoy, int peso) { noticias.removeIf(n -> n.clave().equals(que) && n.dato().equals(dato)); noticias.add(new Suceso(que, dato, hoy, peso)); if (noticias.size() > NOTICIAS) { Suceso sale = noticias.get(0); for (Suceso s : noticias) if (s.dia() < hoy && s.peso() * 3 + s.dia() < sale.peso() * 3 + sale.dia()) sale = s; noticias.remove(sale); } cambio(); }
    /** Lo que mas falta, o -1 si nada anda mal. A igual falta, gana lo que mas preocupa en ese lugar. */
    public int falta() { int f = -1, cuida = Tipo.de(tipo).cuida; for (int i = 0; i < 5; i++) if (nivel[i] < 2 && (f < 0 || val[i] - (i == cuida ? 12 : 0) < val[f] - (f == cuida ? 12 : 0))) f = i; return f; }

    // ------------------------------------------------------------------ quien es quien

    public int lazo(UUID a, UUID b) { return a.equals(b) ? 0 : lazos.getOrDefault(Par.de(a, b), 0); }
    private void lazo(UUID a, UUID b, int v) { Par p = Par.de(a, b); v = Math.max(-100, Math.min(100, v)); if (v == 0) lazos.remove(p); else { if (lazos.size() >= LAZOS && !lazos.containsKey(p)) { Par sale = null; for (var e : lazos.entrySet()) if (sale == null || Math.abs(e.getValue()) < Math.abs(lazos.get(sale))) sale = e.getKey(); if (Math.abs(lazos.get(sale)) >= Math.abs(v)) return; lazos.remove(sale); } lazos.put(p, v); } }
    public boolean familia(Alguien a, UUID b) { return b.equals(a.pareja) || a.familia.contains(b); }
    /** A quien quiere mas y a quien evita, fuera de su casa. Nulo si no hay nadie asi. */
    public UUID amigo(Alguien a) { UUID m = null; int v = 24; for (var e : lazos.entrySet()) if (e.getKey().es(a.id) && e.getValue() > v) { UUID o = e.getKey().a.equals(a.id) ? e.getKey().b : e.getKey().a; if (!familia(a, o) && gente.containsKey(o)) { v = e.getValue(); m = o; } } return m; }
    public UUID evita(Alguien a) { UUID m = null; int v = -24; for (var e : lazos.entrySet()) if (e.getKey().es(a.id) && e.getValue() < v) { UUID o = e.getKey().a.equals(a.id) ? e.getKey().b : e.getKey().a; if (gente.containsKey(o)) { v = e.getValue(); m = o; } } return m; }

    /**
     * Entran los que se ven y no estaban. Los que llegan juntos la primera vez forman familias; despues, cada nuevo busca donde calza.
     * @param chicos cuales son ninos hoy @param padres lo que el juego ya sabe de cada familia: hijo, y quien lo cria; pareja con pareja
     */
    public List<Alguien> entran(Collection<Alguien> nuevos, Set<UUID> chicos, Map<UUID, UUID> padres, Map<UUID, UUID> parejas, int hoy) {
        List<Alguien> l = new ArrayList<>(); boolean primera = gente.isEmpty(); if (primera) { dia = hoy; nacida = hoy; } for (Alguien a : nuevos) { if (gente.containsKey(a.id) || gente.size() >= GENTE) continue; if (chicos.contains(a.id)) a.edad = 5 + a.suyo(3, 8); a.visto = hoy; gente.put(a.id, a); l.add(a); } if (l.isEmpty()) return l; cambio(); Random r = new Random(l.get(0).semilla ^ clave.hashCode());
        // Uno o dos mayores por aldea, y siempre alguno si hay gente suficiente: alguien tiene que acordarse.
        List<Alguien> may = new ArrayList<>(); for (Alguien a : gente.values()) if (a.mayor()) may.add(a); int caben = gente.size() >= 13 ? 3 : gente.size() >= 7 ? 2 : 1; for (int i = caben; i < may.size(); i++) if (l.contains(may.get(i))) may.get(i).edad = 46 + may.get(i).suyo(4, 15); if (may.isEmpty() && gente.size() >= 7) { Alguien v = null; for (Alguien a : l) if (!a.chico() && (v == null || a.edad > v.edad)) v = a; if (v != null) v.edad = 63 + v.suyo(4, 12); }
        for (var e : parejas.entrySet()) { Alguien a = de(e.getKey()), b = de(e.getValue()); if (a != null && b != null && a.pareja == null && b.pareja == null) une(a, b); } for (var e : padres.entrySet()) { Alguien a = de(e.getKey()), b = de(e.getValue()); if (a != null && b != null && a.edad < b.edad) cria(b, a); }
        List<Alguien> solos = new ArrayList<>(); for (Alguien a : l) if (!a.chico() && a.pareja == null) solos.add(a); Collections.shuffle(solos, r); if (primera) for (int i = 0; i < solos.size(); i++) for (int j = i + 1; j < solos.size(); j++) { Alguien a = solos.get(i), b = solos.get(j); if (a.pareja == null && b.pareja == null && Math.abs(a.edad - b.edad) < 13 && r.nextInt(100) < 42) une(a, b); }
        for (Alguien a : l) if (a.chico() && a.familia.isEmpty()) { Alguien m = null; int gana = -999; for (Alguien b : gente.values()) if (!b.chico() && b.edad - a.edad >= 18 && b.edad - a.edad < 46) { int v = (b.pareja != null ? 30 : 0) - b.familia.size() * 11 + r.nextInt(30); if (v > gana) { gana = v; m = b; } } if (m != null) cria(m, a); }
        // Algunos mayores viven con un hijo ya grande.
        for (Alguien a : l) if (a.mayor() && a.familia.isEmpty() && r.nextInt(100) < 55) for (Alguien b : gente.values()) if (!b.chico() && a.edad - b.edad >= 20 && a.edad - b.edad < 42 && b.familia.size() < 4) { junta(a, b); break; }
        reparte(hoy); for (Alguien a : l) { Pasado.arma(a, Tipo.de(tipo), hoy, !primera && hoy > nacida); if (!a.chico() && !a.mayor() && a.suyo(31, 3) == 0) for (UUID u : a.familia) if (de(u) != null && de(u).chico()) { a.vive("tuvo_hijo", "", hoy - 40, 5); break; } if (!primera && hoy > nacida) { anota(a.chico() ? "nace" : "llega", a.nombre, hoy, 5); if (a.chico()) a.edad = 5; } a.lento = a.chico() && (hoy == nacida || hoy == nacio); }
        List<Alguien> todos = new ArrayList<>(gente.values()); for (Alguien a : l) for (Alguien b : todos) if (a != b && lazo(a.id, b.id) == 0) { if (familia(a, b.id)) lazo(a.id, b.id, 55 + r.nextInt(35)); else if (r.nextInt(100) < 30) lazo(a.id, b.id, juntos(a, b) * 5 + r.nextInt(41) - 16); } return l;
    }
    private static int juntos(Alguien a, Alguien b) { return Rasgo.juntos(a.uno, b.uno) + Rasgo.juntos(a.uno, b.otro) + Rasgo.juntos(a.otro, b.uno) + Rasgo.juntos(a.otro, b.otro); }
    private void une(Alguien a, Alguien b) { a.pareja = b.id; b.pareja = a.id; for (UUID h : List.copyOf(a.familia)) if (de(h) != null && de(h).chico()) cria(b, de(h)); for (UUID h : List.copyOf(b.familia)) if (de(h) != null && de(h).chico()) cria(a, de(h)); }
    private static void junta(Alguien a, Alguien b) { if (!a.familia.contains(b.id)) a.familia.add(b.id); if (!b.familia.contains(a.id)) b.familia.add(a.id); }
    private void cria(Alguien m, Alguien h) { junta(m, h); Alguien o = de(m.pareja); if (o != null) junta(o, h); for (UUID x : List.copyOf(m.familia)) { Alguien q = de(x); if (q != null && q != h && q.chico()) junta(q, h); } }

    /** Le da un rol a quien no tiene. El que ya tiene lo conserva; si queda vacio uno que no puede faltar, alguien repetido lo toma. */
    public List<Cambio> reparte(int hoy) {
        List<Cambio> son = new ArrayList<>(); Tipo t = Tipo.de(tipo); List<Alguien> libres = new ArrayList<>(); EnumMap<Rol, Integer> hay = new EnumMap<>(Rol.class); int abuelos = 0; for (Alguien a : gente.values()) { if (a.chico()) { a.rol = Rol.NINO; continue; } if (a.rol == Rol.NINO) a.rol = null; if (a.rol == null && a.mayor() && abuelos < 2 && a.oficio.isEmpty() | a.suyo(19, 3) > 0) a.rol = Rol.ABUELO; if (a.rol == Rol.ABUELO) abuelos++; if (a.rol == null) libres.add(a); else hay.merge(a.rol, 1, Integer::sum); }
        if (abuelos == 0) { Alguien v = null; for (Alguien a : libres) if (a.mayor() && (v == null || a.edad > v.edad)) v = a; if (v != null) { v.rol = Rol.ABUELO; libres.remove(v); } }
        if (de(alcalde) == null || de(alcalde).chico()) { UUID antes = alcalde; alcalde = null; Alguien m = null; int gana = -9999; for (Alguien a : gente.values()) if (!a.chico() && a.edad >= 25 || gente.size() < 4 && !a.chico()) { int v = respeto(a); if (v > gana) { gana = v; m = a; } } if (m != null) { alcalde = m.id; diaAlcalde = hoy; if (m.rol != null && !libres.contains(m)) hay.merge(m.rol, -1, Integer::sum); m.rol = Rol.ALCALDE; libres.remove(m); son.add(new Cambio(m.id, "rol")); if (antes != null) anota("alcalde", m.nombre, hoy, 8); } }
        while (!libres.isEmpty()) { // el rol mas necesario que falta, y quien mejor calza con el
            Rol r = null; for (Rol q : t.orden) if (hay.getOrDefault(q, 0) <= 0) { r = q; break; } if (r == null) for (int i = 0; i < t.orden.size() && r == null; i++) for (Rol q : i < 1 ? t.orden.subList(0, 6) : t.orden) if (hay.getOrDefault(q, 0) <= i + 1) { r = q; break; } if (r == null) r = Rol.TALLER; Alguien m = null; int gana = -999; for (Alguien a : libres) { int v = va(a, r); if (v > gana) { gana = v; m = a; } } m.rol = r; hay.merge(r, 1, Integer::sum); libres.remove(m); son.add(new Cambio(m.id, "rol")); }
        for (Rol r : List.of(Rol.AGUADOR, Rol.COCINA, Rol.GUARDIA)) if (hay.getOrDefault(r, 0) <= 0) { Alguien m = null; int gana = -999; for (Alguien a : gente.values()) if (!a.chico() && a.rol != Rol.ALCALDE && a.rol != Rol.AGUADOR && a.rol != Rol.COCINA && a.rol != Rol.GUARDIA && a.rol != Rol.ABUELO) { int v = va(a, r) + hay.getOrDefault(a.rol, 0) * 12 + t.orden.indexOf(a.rol); if (v > gana) { gana = v; m = a; } } if (m == null) break; hay.merge(m.rol, -1, Integer::sum); m.rol = r; hay.merge(r, 1, Integer::sum); son.add(new Cambio(m.id, "rol")); }
        if (!son.isEmpty()) cambio(); return son;
    }
    private static int va(Alguien a, Rol r) { return r.calza(a.oficio) * 5 + a.suyo(40 + r.ordinal(), 12) + (r == Rol.GUARDIA ? (a.es(Rasgo.MIEDOSA) ? -14 : 0) - Math.max(0, a.edad - 50) : 0) + (r == Rol.TABERNA && a.es(Rasgo.BROMISTA) || r == Rol.VIAJA && a.es(Rasgo.CURIOSA) || r == Rol.CURA && a.es(Rasgo.TIERNA) || r == Rol.MUSICA && a.es(Rasgo.SONADORA) || r == Rol.COCINA && a.es(Rasgo.GOLOSA) ? 9 : 0) - (r == Rol.TABERNA && a.es(Rasgo.CALLADA) ? 9 : 0); }
    private int respeto(Alguien a) { int v = 0, n = 0; for (var e : lazos.entrySet()) if (e.getKey().es(a.id)) { v += e.getValue(); n++; } return (n == 0 ? 0 : v / n) + Math.min(a.edad, 60) / 2 + (a.es(Rasgo.ORGULLOSA) ? 6 : 0) - (a.es(Rasgo.CALLADA) ? 8 : 0) - (a.es(Rasgo.MIEDOSA) ? 8 : 0) + Rol.ALCALDE.calza(a.oficio) * 4 + a.suyo(23, 15) - (a.mayor() ? 28 : 0) - Math.min(40, a.pena); }

    /** Alguien murio o se fue. Los suyos lo sienten, y a algunos les queda para siempre. @param mato quien lo hizo, si fue un jugador */
    public List<Cambio> pierde(UUID u, boolean murio, UUID mato, int hoy) {
        Alguien x = gente.remove(u); List<Cambio> son = new ArrayList<>(); if (x == null) return son; anota(murio ? "muere" : "sefue", x.nombre, hoy, murio ? 10 : 5);
        for (Alguien a : gente.values()) {
            int l = lazo(a.id, u); boolean suyo = familia(a, u); if (suyo && murio) { boolean hijo = x.edad < a.edad - 15, pareja = u.equals(a.pareja); a.vive(pareja ? "perdio_pareja" : hijo ? "perdio_hijo" : x.edad > a.edad + 15 ? "perdio_padres" : "perdio_hermano", x.nombre, hoy, 10); a.pena = Math.min(100, a.pena + (hijo || pareja ? 85 : 60)); a.siente(-60); } else if (l > 24) { a.pena = Math.min(100, a.pena + l / 3); a.siente(-l / 2); if (murio && l > 45) a.vive("perdio_amigo", x.nombre, hoy, 7); } else if (murio) a.siente(-10);
            if (u.equals(a.pareja)) a.pareja = null; a.familia.remove(u); if (u.equals(a.maestro)) a.maestro = null; if (mato != null && murio) { a.hazTrato(mato).duele(a, suyo ? 1000 : l > 24 ? 600 : 330, "muerte"); if (a.trato(mato).conoce == 0) a.trato(mato).conoce = 1; } if (suyo || l > 24) son.add(new Cambio(a.id, "perdida"));
        }
        lazos.keySet().removeIf(p -> p.es(u)); if (murio) val[4] = Math.max(4, val[4] - 14); if (mato != null) quiere(mato, -30); cambio(); return son;
    }

    // ------------------------------------------------------------------ un jugador

    public int aprecio(UUID p) { Aprecio a = aprecio.get(p); return a == null ? 0 : a.valor; } public Set<UUID> conocen() { return aprecio.keySet(); }
    private Aprecio ap(UUID p) { Aprecio a = aprecio.get(p); if (a == null) { if (aprecio.size() >= JUGADORES) { UUID sale = null; for (UUID u : aprecio.keySet()) if (sale == null || Math.abs(aprecio(u)) < Math.abs(aprecio(sale))) sale = u; aprecio.remove(sale); } aprecio.put(p, a = new Aprecio()); } return a; }
    public void quiere(UUID p, int cuanto) { Aprecio a = ap(p); a.valor = Math.max(-100, Math.min(100, a.valor + cuanto)); cambio(); }
    /** Alguien hizo algo por la aldea. Lo primero del dia vale entero; seguir sumando rinde cada vez menos. @return si cambio de nivel */
    public boolean aporta(UUID p, int cosa, int cuanto, int hoy) { float k = 1; if (p != null) { Aprecio a = ap(p); if (a.dia != hoy) { a.dia = hoy; a.hoy = 0; } k = 1 / (1 + a.hoy / 6F); a.hoy += cuanto; a.valor = Math.min(100, a.valor + Math.max(a.hoy < 24 ? 1 : 0, Math.round(cuanto * k * .7F))); } val[cosa] = Math.max(3, Math.min(97, val[cosa] + Math.round(cuanto * k * 1.35F))); cambio(); return niveles(); }

    /** Le pego. Se lo cuentan a los suyos en el momento los que lo vieron; el resto se entera despues. @return quienes cambiaron */
    public List<Cambio> golpe(UUID victima, UUID p, float fuerza, Collection<UUID> vieron, int hoy) {
        Alguien v = de(victima); List<Cambio> son = new ArrayList<>(); if (v == null) return son; Trato t = v.hazTrato(p); int n = t.duele(v, Math.round(125 + Math.min(12, fuerza) * 9), "golpe"); t.conoce = 2; t.fresco = true; v.siente(-14); v.vive("golpe_jugador", "", hoy, 6); son.add(new Cambio(v.id, "golpe")); quiere(p, -4);
        for (Alguien a : gente.values()) if (a != v) { boolean suyo = familia(a, v.id); int l = lazo(a.id, v.id); if (vieron.contains(a.id)) { a.hazTrato(p).duele(a, suyo ? n / 2 : l > 24 ? n / 3 : l < -24 ? n / 12 : n / 6, suyo ? "familia" : l > 24 ? "amigo" : "vio"); a.siente(-4); if (suyo) son.add(new Cambio(a.id, "golpe")); } } cambio(); return son;
    }
    /** Uno le conto al otro lo que ese jugador le hizo a alguien. Pesa segun cuanto quiere a quien le paso. */
    public void supo(UUID quien, UUID victima, UUID p, boolean bueno, int hoy) { Alguien a = de(quien); if (a == null || quien.equals(victima)) return; boolean suyo = victima != null && familia(a, victima); int l = victima == null ? 0 : lazo(quien, victima); Trato t = a.hazTrato(p); if (t.conoce == 0) t.conoce = 1; if (bueno) t.gesto(a, suyo ? 2 : 1, hoy, suyo ? "familia" : "oidas"); else t.duele(a, suyo ? 90 : l > 24 ? 55 : l < -24 ? 5 : 22, suyo ? "familia" : l > 24 ? "amigo" : "oidas"); cambio(); }
    public boolean gesto(UUID quien, UUID p, int cuanto, String por, int hoy) { Alguien a = de(quien); if (a == null) return false; Trato t = a.hazTrato(p); t.conoce = 2; boolean si = t.gesto(a, cuanto, hoy, por); if (si) { a.siente(cuanto * 2); if (cuanto >= 3) a.vive("lo_ayudo_jugador", "", hoy, 6); cambio(); } return si; }
    /** Un desaire: dejarlo hablando solo o decirle que no. Duele poco y se va luego. */
    public void rechazo(UUID quien, UUID p, int cuanto, int hoy) { Alguien a = de(quien); if (a == null) return; a.hazTrato(p).duele(a, cuanto * 10, "rechazo"); a.siente(-cuanto); a.trato(p).conoce = 2; cambio(); }
    public void conoce(UUID quien, UUID p) { Alguien a = de(quien); if (a != null && a.hazTrato(p).conoce < 2) { a.trato(p).conoce = 2; cambio(); } }

    // ------------------------------------------------------------------ pasan los dias

    private boolean niveles() { boolean c = false; for (int i = 0; i < 5; i++) { int n = nivel[i]; while (n < 3 && val[i] >= PASA[n] + 3) n++; while (n > 0 && val[i] < PASA[n - 1] - 3) n--; c |= n != nivel[i]; nivel[i] = n; } if (c) cambio(); return c; }
    /** El primer dia parte de lo que se ve, no de la mitad. */ public void parte() { for (int i = 0; i < 4; i++) { val[i] = Math.max(6, Math.min(90, meta[i] + (i < 3 ? Tipo.de(tipo).lugar[i] : 0))); nivel[i] = val[i] < PASA[0] ? 0 : val[i] < PASA[1] ? 1 : val[i] < PASA[2] ? 2 : 3; } int s = 0; for (Alguien a : gente.values()) s += a.animo; val[4] = Math.max(8, Math.min(90, 46 + (gente.isEmpty() ? 0 : s / gente.size()))); nivel[4] = val[4] < PASA[0] ? 0 : val[4] < PASA[1] ? 1 : val[4] < PASA[2] ? 2 : 3; cambio(); }
    /** Se ponen al dia. @return lo que cambio en cada persona */
    public List<Cambio> pasa(int hoy) { List<Cambio> son = new ArrayList<>(); if (dia < 0 || dia > hoy) dia = hoy; int faltan = hoy - dia; if (faltan > DE_UNA) { int n = Math.min(120, faltan - DE_UNA); for (Alguien a : gente.values()) { for (int i = 0; i < n; i++) { a.pena -= a.pena / 11 + (i % 3 == 0 && a.pena > 0 ? 1 : 0); for (Trato t : a.hacia.values()) t.dia(a); } if (a.pena < 0) a.pena = 0; a.enferma = 0; } dia = hoy - DE_UNA; } while (dia < hoy) son.addAll(dia()); return son; }

    private List<Cambio> dia() {
        int hoy = ++dia; List<Cambio> son = new ArrayList<>(); Random r = new Random((long) clave.hashCode() << 20 ^ hoy * 7919L); Tipo t = Tipo.de(tipo); cambio(); int suma = 0; for (Alguien a : gente.values()) suma += a.animo; int medio = gente.isEmpty() ? 0 : suma / gente.size(); meta[4] = Math.max(8, Math.min(92, 42 + medio + (nivel[1] - 1) * 5 + (nivel[3] - 1) * 4 + (nivel[0] == 0 ? -10 : 0)));
        for (int i = 0; i < 5; i++) {
            boolean alguien = false; for (Alguien a : gente.values()) alguien |= a.rol.sostiene() == i && a.enferma == 0; double ola = 11 * Math.sin((hoy + fase() * (i + 1)) * 2 * Math.PI / (11 + i * 2)); int va = meta[i] + (i < 3 ? t.lugar[i] : 0) + (alguien ? 4 : -9) + (int) ola; if (i == 3) va -= ataques * 9;
            // Cuando algo se acaba, se organizan; cuando sobra, se gasta. Por eso nada queda clavado.
            racha[i] = nivel[i] == 0 || nivel[i] == 3 ? Math.min(30, racha[i] + 1) : Math.max(0, racha[i] - 3); if (nivel[i] == 0) va += 8 + racha[i] * 4; else if (nivel[i] == 3) va -= racha[i] * 3; va = Math.max(8, Math.min(92, va)); val[i] = Math.max(4, Math.min(96, val[i] + Math.round((va - val[i]) * .32F) + r.nextInt(9) - 4));
        }
        ataques = Math.max(0, ataques - 1); int[] era = nivel.clone(); if (niveles()) for (int i = 0; i < 5; i++) { if (nivel[i] == 0 && era[i] > 0) anota("falta", "" + i, hoy, 6); if (nivel[i] == 3 && era[i] < 3) anota("sobra", "" + i, hoy, 4); }
        List<Alguien> l = new ArrayList<>(gente.values()); for (Alguien a : l) {
            int va = a.base() - a.pena + (a.pareja != null ? 5 : -3) + (amigo(a) != null ? 5 : -8) - (evita(a) != null ? 9 : 0) - 9 + (nivel[0] == 0 ? -9 : 0) + (nivel[1] == 0 ? -9 : nivel[1] == 3 ? 5 : 0) + (nivel[2] == 0 ? -5 : 0) + (nivel[3] == 0 ? a.es(Rasgo.MIEDOSA) ? -16 : -7 : 0) + (fiesta(hoy) ? 14 : 0) - (a.enferma > 0 ? 15 : 0) + (int) (17 * Math.sin((hoy + a.suyo(29, 23)) * .55)); int fue = a.animo; a.animo = Math.max(-100, Math.min(100, a.animo + Math.round((va - a.animo) * .3F) + r.nextInt(19) - 9)); if (Math.floorDiv(fue + 35, 70) != Math.floorDiv(a.animo + 35, 70)) son.add(new Cambio(a.id, "animo"));
            if (a.chico() && a.edad < 17 && Math.floorMod(hoy + a.suyo(41, 3), 3) == 0) a.edad++;
            if (a.pena > 0) a.pena = Math.max(0, a.pena - a.pena / 11 - (hoy % 3 == 0 ? 1 : 0)); if (a.enferma > 0) { if (--a.enferma == 0) { anota("sana", a.nombre, hoy, 3); a.vive("estuvo_enfermo", "", hoy, 3); son.add(new Cambio(a.id, "animo")); } } else if (r.nextInt(1000) < (a.mayor() ? 14 : a.chico() ? 10 : 6) + (nivel[0] == 0 ? 12 : 0) + (nivel[2] == 0 ? 10 : 0)) { a.enferma = 2 + r.nextInt(3) - (conRol(Rol.CURA).isEmpty() ? -2 : 0); anota("enferma", a.nombre, hoy, 4); son.add(new Cambio(a.id, "animo")); }
            // Al volver a casa se cuenta: los suyos cambian con ese jugador aunque no lo conozcan.
            for (var e : List.copyOf(a.hacia.entrySet())) if (e.getValue().fresco) { e.getValue().fresco = false; for (Alguien b : l) if (b != a) { Trato w = b.trato(e.getKey()); if (w != null && w.agravio > 0 && !w.porque.equals("oidas")) continue; if (familia(b, a.id) || lazo(a.id, b.id) > 24) { supo(b.id, a.id, e.getKey(), false, hoy); if (familia(b, a.id)) son.add(new Cambio(b.id, "golpe")); } } }
            for (Trato q : a.hacia.values()) if (q.dia(a)) { a.vive("perdono_jugador", "", hoy, 5); son.add(new Cambio(a.id, "ayuda")); } a.hacia.values().removeIf(Trato::vacio); a.pide = r.nextInt(100) < 9 && a.enferma == 0 ? pide(a, r) : "";
        }
        entreEllos(l, r, hoy, son); for (Aprecio a : aprecio.values()) if (hoy % 3 == 0) { if (a.valor > 45) a.valor--; else if (a.valor < 0) a.valor++; }
        if (l.size() < 6 && l.size() > 0 && r.nextInt(100) < 12) llegara = true; if (nacera == null && hoy - nacio > 6 && l.size() < 18 && nivel[1] >= 1 && r.nextInt(100) < 16) for (Alguien a : l) if (a.mujer && a.pareja != null && a.edad < 45 && a.familia.stream().filter(u -> de(u) != null && de(u).chico()).count() < 3 && r.nextInt(3) == 0) { nacera = a.id; break; }
        son.addAll(reparte(hoy)); return son;
    }
    /** Lo que le falta a alguien hoy sale de como es y de como anda su aldea. */
    private String pide(Alguien a, Random r) { if (a.animo < -30) return "compania"; if (a.chico()) return r.nextBoolean() ? "dulce" : "flor"; if (a.es(Rasgo.GOLOSA) && r.nextBoolean()) return "dulce"; if (a.es(Rasgo.SONADORA) || a.es(Rasgo.TIERNA) && r.nextBoolean()) return "flor"; if (nivel[1] < 2) return "comida"; if (nivel[2] < 2) return "lena"; if (a.es(Rasgo.CURIOSA)) return "libro"; if (nivel[3] < 2 || a.es(Rasgo.MIEDOSA)) return "luz"; return r.nextBoolean() ? "compania" : "comida"; }

    /** Amistades, peleas, reconciliaciones, parejas y aprendices. Se cruzan mas los que trabajan cerca o viven juntos. */
    private void entreEllos(List<Alguien> l, Random r, int hoy, List<Cambio> son) {
        if (l.size() < 2) return; for (int i = 0; i < Math.max(2, l.size() / 2); i++) {
            Alguien a = l.get(r.nextInt(l.size())), b = l.get(r.nextInt(l.size())); if (a == b) continue; int era = lazo(a.id, b.id), d = juntos(a, b) / 2 + r.nextInt(19) - 9 + (a.rol.sostiene() == b.rol.sostiene() ? 2 : 0) + (nivel[4] - 1) * 2 - (nivel[1] == 0 || nivel[0] == 0 ? 3 : 0) - era / 9; if (r.nextInt(100) < 9) d -= 30; if (familia(a, b.id)) d = Math.max(-14, d) + 3; int va = Math.max(-100, Math.min(100, era + d)); lazo(a.id, b.id, va); String dos = a.nombre + "|" + b.nombre;
            if (era < 42 && va >= 42 && !familia(a, b.id)) { anota("amistad", dos, hoy, 4); a.siente(8); b.siente(8); a.vive("amigo_de", b.nombre, hoy, 3); b.vive("amigo_de", a.nombre, hoy, 3); } if (era > -34 && va <= -34) { anota("pelea", dos, hoy, 5); a.siente(-10); b.siente(-10); a.vive("peleo_con", b.nombre, hoy, 4); b.vive("peleo_con", a.nombre, hoy, 4); son.add(new Cambio(a.id, "animo")); son.add(new Cambio(b.id, "animo")); }
            if (va > 40 && a.pareja == null && b.pareja == null && !a.chico() && !b.chico() && !familia(a, b.id) && Math.abs(a.edad - b.edad) < 15 && a.pena < 25 && b.pena < 25 && r.nextInt(100) < 50) { une(a, b); anota("boda", dos, hoy, 8); fiesta = hoy + 1; for (Alguien q : List.of(a, b)) { q.siente(35); q.vive("se_caso", (q == a ? b : a).nombre, hoy, 7); son.add(new Cambio(q.id, "familia")); } }
            Alguien chico = a.edad < b.edad ? a : b, gran = chico == a ? b : a; if (chico.maestro == null && chico.edad >= 11 && chico.edad < 26 && gran.edad >= 38 && va > 30 && r.nextInt(100) < 25) { chico.maestro = gran.id; anota("aprende", chico.nombre + "|" + gran.nombre, hoy, 4); chico.vive("aprendiz_de", gran.nombre, hoy, 4); chico.siente(8); }
        }
        // Los peleados se reconcilian: mas luego si alguno es de los que sueltan.
        for (Par p : List.copyOf(lazos.keySet())) { Alguien a = de(p.a), b = de(p.b); int v = lazos.get(p); if (a == null || b == null) { lazos.remove(p); continue; } if (v <= -30 && r.nextInt(1000) < 25 + (a.uno.perdona + a.otro.perdona + b.uno.perdona + b.otro.perdona)) { lazo(p.a, p.b, 12); anota("reconcilia", a.nombre + "|" + b.nombre, hoy, 4); a.siente(9); b.siente(9); a.pasado.removeIf(s -> s.clave().equals("peleo_con") && s.dato().equals(b.nombre)); b.pasado.removeIf(s -> s.clave().equals("peleo_con") && s.dato().equals(a.nombre)); son.add(new Cambio(a.id, "animo")); son.add(new Cambio(b.id, "animo")); } else if (hoy % 4 == 0 && !familia(a, p.b)) lazo(p.a, p.b, v > 0 ? v - 1 : v + 1); }
    }

    // ------------------------------------------------------------------ guardar

    private interface Lee { void haz(DataInputStream i) throws IOException; }
    private static void u(DataOutputStream o, UUID x) throws IOException { o.writeBoolean(x != null); if (x != null) { o.writeLong(x.getMostSignificantBits()); o.writeLong(x.getLeastSignificantBits()); } } private static UUID u(DataInputStream i) throws IOException { return i.readBoolean() ? new UUID(i.readLong(), i.readLong()) : null; }
    private static void s(DataOutputStream o, Suceso s) throws IOException { o.writeUTF(s.clave()); o.writeUTF(s.dato()); o.writeInt(s.dia()); o.writeByte(s.peso()); } private static Suceso s(DataInputStream i) throws IOException { return new Suceso(i.readUTF(), i.readUTF(), i.readInt(), i.readByte()); }
    public byte[] guarda() {
        try { var b = new ByteArrayOutputStream(); var o = new DataOutputStream(b); o.writeByte(VERSION); for (int i = 0; i < 5; i++) { o.writeByte(val[i]); o.writeByte(meta[i]); o.writeByte(nivel[i]); o.writeByte(racha[i]); } for (int x : new int[] {dia, diaAlcalde, fiesta, ataques, paso, ultimaObra, nacio, nacida}) o.writeInt(x); u(o, alcalde); u(o, nacera); o.writeBoolean(llegara); o.writeUTF(obra); o.writeLong(lugar); o.writeUTF(deOtra); o.writeByte(adornos.size()); for (long x : adornos) o.writeLong(x); o.writeByte(noticias.size()); for (Suceso x : noticias) s(o, x);
            o.writeByte(aprecio.size()); for (var e : aprecio.entrySet()) { u(o, e.getKey()); o.writeByte(e.getValue().valor); o.writeInt(e.getValue().dia); o.writeFloat(e.getValue().hoy); }
            o.writeByte(gente.size()); for (Alguien a : gente.values()) { u(o, a.id); o.writeUTF(a.nombre); o.writeUTF(a.oficio); o.writeByte(a.rol == null ? -1 : a.rol.ordinal()); o.writeByte(a.edad); o.writeByte(a.animo); o.writeByte(a.pena); o.writeByte(a.enferma); o.writeLong(a.cama); o.writeInt(a.visto); o.writeBoolean(a.mujer); o.writeBoolean(a.lento); o.writeUTF(a.pide); u(o, a.pareja); u(o, a.maestro); o.writeByte(a.familia.size()); for (UUID x : a.familia) u(o, x); o.writeByte(a.pasado.size()); for (Suceso x : a.pasado) s(o, x); o.writeByte(a.hacia.size()); for (var e : a.hacia.entrySet()) { Trato t = e.getValue(); u(o, e.getKey()); o.writeByte(t.afecto); o.writeShort(t.agravio); o.writeByte(t.conoce); o.writeUTF(t.porque); o.writeInt(t.diaGesto); o.writeByte(t.gestos); o.writeByte(t.resto); o.writeInt(t.diaRegalo); o.writeBoolean(t.fresco); } }
            o.writeByte(lazos.size()); for (var e : lazos.entrySet()) { u(o, e.getKey().a); u(o, e.getKey().b); o.writeByte(e.getValue()); } return b.toByteArray();
        } catch (IOException x) { throw new UncheckedIOException(x); }
    }
    /** Lo guardado. Si viene roto a la mitad, se queda con lo que alcanzo a leer. Si es de una version mas nueva, nulo: no se toca. */
    public static Comunidad lee(String clave, String tipo, byte[] b) {
        Comunidad c = new Comunidad(clave, tipo); if (b.length == 0) return c; if (b[0] > VERSION) return null; Lee l = i -> { i.readByte(); for (int k = 0; k < 5; k++) { c.val[k] = i.readByte(); c.meta[k] = i.readByte(); c.nivel[k] = i.readByte(); c.racha[k] = i.readByte(); } c.dia = i.readInt(); c.diaAlcalde = i.readInt(); c.fiesta = i.readInt(); c.ataques = i.readInt(); c.paso = i.readInt(); c.ultimaObra = i.readInt(); c.nacio = i.readInt(); c.nacida = i.readInt(); c.alcalde = u(i); c.nacera = u(i); c.llegara = i.readBoolean(); c.obra = i.readUTF(); c.lugar = i.readLong(); c.deOtra = i.readUTF(); for (int k = i.readByte(); k > 0; k--) c.adornos.add(i.readLong()); for (int k = i.readByte(); k > 0; k--) c.noticias.add(s(i));
            for (int k = i.readByte(); k > 0; k--) { UUID x = u(i); Aprecio a = new Aprecio(); a.valor = i.readByte(); a.dia = i.readInt(); a.hoy = i.readFloat(); c.aprecio.put(x, a); }
            for (int k = i.readByte(); k > 0; k--) { Alguien a = new Alguien(u(i)); a.nombre = i.readUTF(); a.oficio = i.readUTF(); int q = i.readByte(); a.rol = q < 0 || q >= Rol.values().length ? null : Rol.values()[q]; a.edad = i.readByte(); a.animo = i.readByte(); a.pena = i.readByte(); a.enferma = i.readByte(); a.cama = i.readLong(); a.visto = i.readInt(); a.mujer = i.readBoolean(); a.lento = i.readBoolean(); a.pide = i.readUTF(); a.pareja = u(i); a.maestro = u(i); for (int j = i.readByte(); j > 0; j--) a.familia.add(u(i)); for (int j = i.readByte(); j > 0; j--) a.pasado.add(s(i)); for (int j = i.readByte(); j > 0; j--) { UUID x = u(i); Trato t = new Trato(); t.afecto = i.readByte(); t.agravio = i.readShort(); t.conoce = i.readByte(); t.porque = i.readUTF(); t.diaGesto = i.readInt(); t.gestos = i.readByte(); t.resto = i.readByte(); t.diaRegalo = i.readInt(); t.fresco = i.readBoolean(); a.hacia.put(x, t); } c.gente.put(a.id, a); }
            for (int k = i.readByte(); k > 0; k--) c.lazos.put(new Par(u(i), u(i)), (int) i.readByte()); };
        try { l.haz(new DataInputStream(new ByteArrayInputStream(b))); } catch (IOException | RuntimeException x) { /* lo que se alcanzo a leer vale */ } for (Alguien a : c.gente.values()) if (a.rol == null) a.rol = a.chico() ? Rol.NINO : Rol.TALLER; return c;
    }
}
