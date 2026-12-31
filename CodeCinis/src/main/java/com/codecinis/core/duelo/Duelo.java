package com.codecinis.core.duelo;

import com.codecinis.core.duelo.Naipes.Naipe;
import com.codecinis.core.duelo.Naipes.Tipo;
import java.util.*;

/**
 * Las reglas del duelo, pasadas una por una desde las que ya se probaron en el navegador. Con la misma semilla da el mismo final.
 * Sin Minecraft: la mesa, la pantalla y las pruebas usan esto mismo.
 */
public final class Duelo {
    public static final int VIDA = 20, TURNOS = 10, MANO = 4, TOPE = 6;
    private static final String[] TINTAS = {"virtud", "vigilia", "alquimia", "naturaleza", "temple", "sombras", "corrupcion", "oficio"};

    public static final class Carta {
        public final Naipe n; public final List<String> t; public final int id;
        Carta(Naipe n, List<String> t, int id) { this.n = n; this.t = t; this.id = id; }
        boolean es(Tipo q) { return n.tipo() == q; }
        String f() { return n.id(); }
    }
    public static final class Ser {
        public String f; public List<String> t; public int g, a, m, borde, vivo, marca; public boolean manto, quieta, salta, doble, fiera; final List<Carta> cartas = new ArrayList<>();
        Ser(Carta k) { f = k.f(); t = new ArrayList<>(k.t); g = k.n.golpe(); a = m = k.n.aguante(); manto = t.contains("virtud"); cartas.add(k); }
        private Ser() { }
        Ser copia() { Ser s = new Ser(); s.f = f; s.t = new ArrayList<>(t); s.g = g; s.a = a; s.m = m; s.borde = borde; s.vivo = vivo; s.marca = marca; s.manto = manto; s.quieta = quieta; s.salta = salta; s.doble = doble; s.fiera = fiera; s.cartas.addAll(cartas); return s; }
    }
    public static final class Lado {
        public List<Carta> mazo = new ArrayList<>(), mano = new ArrayList<>(), ceniza = new ArrayList<>(), pactos = new ArrayList<>(); public Ser[] fila = new Ser[3]; public int vida = VIDA, brasa; public String sello;
        Lado copia() { Lado l = new Lado(); l.mazo.addAll(mazo); l.mano.addAll(mano); l.ceniza.addAll(ceniza); l.pactos.addAll(pactos); for (int i = 0; i < 3; i++) l.fila[i] = fila[i] == null ? null : fila[i].copia(); l.vida = vida; l.brasa = brasa; l.sello = sello; return l; }
    }
    /** Una jugada del plan. {@code ofrenda}: entregar la criatura de esa fila por 2 de Brasa. */
    public record Jugada(Carta k, int fila, int lado, boolean fus, boolean ofrenda) { }
    /** Lo que va pasando, para que la pantalla lo cuente: que, de quien, en que fila, cuanto y con que carta. */
    public record Suceso(String que, int p, int fila, int n, String carta) { }

    long s; public int turno; public Integer fin; public String[] suelo = {"tierra", "tierra", "tierra"}; public Lado[] j = new Lado[2];
    private List<Suceso> cuenta;

    private Duelo() { }

    double azar() { s = s * 48271 % 2147483647L; return s / 2147483647.0; }
    private int al(int n) { return (int) Math.floor(azar() * n); }

    public static Duelo nuevo(List<String> a, List<String> b, long semilla) {
        Duelo e = new Duelo(); e.s = (semilla == 0 ? 1 : semilla) % 2147483646L + 1; int id = 0;
        for (int p = 0; p < 2; p++) {
            Lado l = new Lado(); e.j[p] = l;
            for (String c : p == 0 ? a : b) { String[] q = c.split(":"); Naipe n = Naipes.TODAS.get(q[0]); if (n == null) continue; List<String> t = q.length < 2 ? (n.mundo() && !n.tinta().isEmpty() && c.endsWith(":") ? List.of(n.tinta()) : List.of()) : List.of(q[1].split("\\+")); l.mazo.add(new Carta(n, t, ++id)); }
            for (int i = l.mazo.size() - 1; i > 0; i--) Collections.swap(l.mazo, i, e.al(i + 1));
        }
        for (Lado l : e.j) { int n = MANO + (mezcla(l.mazo) ? 1 : 0); for (int i = 0; i < n && !l.mazo.isEmpty(); i++) l.mano.add(l.mazo.remove(0)); }
        e.abre(); return e;
    }

    /** Que tan puro: 0 puro, 1 en camino, 2 mezcla. */
    public static int pureza(List<String> cartas) {
        Map<String, Integer> n = new HashMap<>(); for (String c : cartas) { String[] q = c.split(":"); if (q.length > 1) for (String t : q[1].split("\\+")) n.merge(t, 1, Integer::sum); }
        List<Integer> o = new ArrayList<>(n.values()); o.sort(Comparator.reverseOrder()); float r = o.size() < 2 ? 0 : o.get(1) / (float) (o.get(0) + o.get(1)); return r < .15F ? 0 : r < .34F ? 1 : 2;
    }
    private static boolean mezcla(List<Carta> l) {
        Map<String, Integer> n = new LinkedHashMap<>(); for (Carta k : l) if (k.es(Tipo.CRIATURA)) for (String t : k.t) n.merge(t, 1, Integer::sum);
        List<Integer> o = new ArrayList<>(n.values()); o.sort(Comparator.reverseOrder()); double r = o.size() < 2 ? 0 : o.get(1) / (double) (o.get(0) + o.get(1)); return r >= .34;
    }

    private void abre() { turno++; for (Lado q : j) { q.brasa = Math.min(TOPE, turno + 1); if (turno > 1 && !q.mazo.isEmpty() && q.mano.size() < 8) q.mano.add(q.mazo.remove(0)); } }
    public int costo(int p, Carta k) { int b = k.n.cuesta(); if (!k.f().equals("comodin")) return b; int c = 0; for (Carta x : j[p].ceniza) if (x.es(Tipo.CRIATURA)) c++; return b - Math.min(3, c); }
    private static boolean tiene(Ser x, String t) { return x != null && x.t.contains(t); }
    public int golpeDe(int p, int i) {
        Ser x = j[p].fila[i]; if (x == null) return 0; int g = x.g; String u = suelo[i];
        if (u.equals("pradera") && (tiene(x, "naturaleza") || tiene(x, "virtud"))) g++; if (u.equals("cueva") && (tiene(x, "sombras") || tiene(x, "vigilia"))) g++; if (u.equals("nieve")) g--; if (x.fiera) g *= 2; return Math.max(0, g);
    }

    /** Donde se puede poner una carta, con lo que ya va en el plan. */
    public List<Jugada> sitios(int p, Carta k, List<Jugada> plan) {
        Lado q = j[p], o = j[1 - p]; List<Jugada> r = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            final int f = i; boolean sale = plan.stream().anyMatch(x -> x.ofrenda && x.fila == f), mio = q.fila[i] != null && !sale, puesta = plan.stream().anyMatch(x -> !x.ofrenda && x.k.es(Tipo.CRIATURA) && x.fila == f);
            switch (k.n.tipo()) {
                case CRIATURA -> { if (!mio && !puesta) r.add(new Jugada(k, i, p, false, false)); else if (mio && !puesta && q.fila[i].t.size() < 2 && plan.stream().noneMatch(Jugada::fus)) r.add(new Jugada(k, i, p, true, false)); }
                case SUELO -> { if (!suelo[i].equals(k.f()) && plan.stream().noneMatch(x -> !x.ofrenda && x.k.es(Tipo.SUELO) && x.fila == f)) r.add(new Jugada(k, i, p, false, false)); }
                case COSA -> { if (mio || puesta) r.add(new Jugada(k, i, p, false, false)); }
                case CONJURO -> { if (mio || puesta || k.n.libre()) r.add(new Jugada(k, i, p, false, false)); if (o.fila[i] != null) r.add(new Jugada(k, i, 1 - p, false, false)); }
                default -> { }
            }
        }
        if (k.es(Tipo.PACTO) && q.pactos.size() + plan.stream().filter(x -> !x.ofrenda && x.k.es(Tipo.PACTO)).count() < 2) r.add(new Jugada(k, 1, p, false, false));
        return r;
    }
    public int gasta(int p, List<Jugada> plan) { int n = 0; for (Jugada x : plan) n += x.ofrenda ? -2 : costo(p, x.k); return n; }

    // ------------------------------------------------------------------ el turno

    private void di(String que, int p, int fila, int n, String c) { if (cuenta != null) cuenta.add(new Suceso(que, p, fila, n, c)); }
    private void cura(int p, int n, int fila) { if (fila >= 0 && suelo[fila].equals("desierto")) return; int v = Math.min(VIDA, j[p].vida + n); if (v > j[p].vida) { di("cura", p, fila, v - j[p].vida, null); j[p].vida = v; } }
    private void roba(int p) { if (!j[p].mazo.isEmpty() && j[p].mano.size() < 8) { j[p].mano.add(j[p].mazo.remove(0)); di("roba", p, -1, 1, null); } }
    private int pacto(int p, String f) { for (int i = 0; i < j[p].pactos.size(); i++) if (j[p].pactos.get(i).f().equals(f)) return i; return -1; }
    private void cae(int p, int i, boolean sin) {
        Ser x = j[p].fila[i]; if (x == null) return; int w = sin ? -1 : pacto(p, "juramento");
        if (w >= 0) { Carta k = j[p].pactos.remove(w); j[p].ceniza.add(k); x.a = 1; di("pacto", p, i, 0, k.f()); return; }
        j[p].fila[i] = null; j[p].ceniza.addAll(x.cartas); di("cae", p, i, 0, x.f);
        if (tiene(x, "alquimia") && !sin) { di("estalla", p, i, 0, null); if (j[1 - p].fila[i] != null) dano(1 - p, i, 2); else directo(1 - p, 2, -1, i); }
    }
    private void dano(int p, int i, int n) {
        Ser x = j[p].fila[i]; if (x == null || n <= 0) return; if (x.manto) { x.manto = false; di("manto", p, i, 0, null); return; }
        if (tiene(x, "temple")) n = Math.max(1, n - 1); if (tiene(j[1 - p].fila[i], "vigilia")) n++; n += x.marca; x.a -= n; di("dano", p, i, n, null);
    }
    private void directo(int p, int n, int de, int fila) {
        if (n <= 0) return; j[p].vida = Math.max(0, j[p].vida - n); di("directo", p, fila, n, null);
        if (de >= 0) { int w = pacto(p, "deuda"); if (w >= 0) { Carta k = j[p].pactos.remove(w); j[p].ceniza.add(k); di("pacto", p, fila, 0, k.f()); dano(1 - p, de, 3); } }
    }
    private void caidos(int[] ord) { boolean mas = true; while (mas) { mas = false; for (int p : ord) for (int i = 0; i < 3; i++) { Ser x = j[p].fila[i]; if (x != null && x.a <= 0) { mas = true; cae(p, i, false); } } } }
    private int cuantas(int p) { int n = 0; for (Ser x : j[p].fila) if (x != null) n++; return n; }
    private int mueve(int q, int i) { Ser[] l = j[q].fila; List<Integer> d = new ArrayList<>(); for (int n = 0; n < 3; n++) if (l[n] == null) d.add(n); if (d.isEmpty() || l[i] == null) return -1; int n = d.get(al(d.size())); l[n] = l[i]; l[i] = null; di("mueve", q, i, n, null); return n; }

    /** Resuelve el turno con los dos planes a la vez. {@code bien[p]}: cuantos gestos le salieron a cada uno; cada conjuro toma uno. */
    public List<Suceso> resuelve(List<Jugada> plan0, List<Jugada> plan1, int bien0) {
        List<Suceso> r = cuenta = new ArrayList<>(); corre(List.of(plan0, plan1), new int[] {bien0, 0}); cuenta = null; return r;
    }

    private void corre(List<List<Jugada>> planes, int[] bien) {
        int[] ord = {turno % 2, 1 - turno % 2};
        for (int p = 0; p < 2; p++) { Lado q = j[p]; q.brasa -= gasta(p, planes.get(p)); for (Jugada x : planes.get(p)) if (!x.ofrenda) q.mano.removeIf(k -> k.id == x.k.id); for (Ser x : q.fila) if (x != null) x.quieta = x.salta = x.doble = x.fiera = false; }
        for (int p : ord) for (Jugada x : planes.get(p)) if (x.ofrenda && j[p].fila[x.fila] != null) { di("ofrenda", p, x.fila, 0, null); cae(p, x.fila, true); }
        for (int p : ord) for (Jugada x : planes.get(p)) if (!x.ofrenda && x.k.es(Tipo.SUELO)) { suelo[x.fila] = x.k.f(); j[p].ceniza.add(x.k); di("suelo", p, x.fila, 0, x.k.f()); }
        List<int[]> nuevas = new ArrayList<>(); List<String> de = new ArrayList<>();
        for (int p : ord) for (Jugada x : planes.get(p)) if (!x.ofrenda && x.k.es(Tipo.CRIATURA)) {
            Ser y = new Ser(x.k), z = j[p].fila[x.fila];
            if (x.fus && z != null) { z.g = Math.max(z.g, y.g) + 1; z.a += y.a - 1; z.m += y.a - 1; LinkedHashSet<String> t = new LinkedHashSet<>(z.t); t.addAll(y.t); z.t = new ArrayList<>(new ArrayList<>(t).subList(0, Math.min(2, t.size()))); z.manto |= y.manto; z.cartas.add(x.k); z.vivo = 0; di("fusion", p, x.fila, 0, x.k.f()); }
            else if (z == null) { j[p].fila[x.fila] = y; di("entra", p, x.fila, 0, x.k.f()); } else { j[p].mano.add(x.k); continue; }
            nuevas.add(new int[] {p, x.fila}); de.add(y.f);
        }
        for (int q = 0; q < nuevas.size(); q++) {
            int p = nuevas.get(q)[0], i = nuevas.get(q)[1]; Lado o = j[1 - p];
            switch (de.get(q)) {
                case "sobre" -> roba(p); case "grabadora" -> cura(p, 2, i); case "ciervo" -> cura(p, 3, i); case "zorro" -> { if (j[p].mano.size() < o.mano.size()) roba(p); }
                case "serpiente" -> { if (o.fila[i] != null) o.fila[i].g = Math.max(0, o.fila[i].g - 1); }
                case "buho" -> { if (!o.pactos.isEmpty()) { Carta k = o.pactos.remove(0); o.ceniza.add(k); di("rompe", 1 - p, i, 0, k.f()); } }
                case "arana" -> { if (o.fila[i] != null) { o.fila[i].quieta = true; di("quieta", 1 - p, i, 0, null); } } default -> { }
            }
        }
        for (int p : ord) for (Jugada x : planes.get(p)) if (!x.ofrenda && x.k.es(Tipo.COSA)) { Ser y = j[p].fila[x.fila]; j[p].ceniza.add(x.k); if (y == null) continue; if (x.k.f().equals("espada")) y.g += 2; else { y.a += 3; y.m += 3; } di("cosa", p, x.fila, 0, x.k.f()); }
        for (int p : ord) for (Jugada x : planes.get(p)) if (!x.ofrenda && x.k.es(Tipo.PACTO)) { j[p].pactos.add(x.k); di("pone", p, -1, 0, p == 0 ? x.k.f() : null); }
        for (int p : ord) for (Jugada x : planes.get(p)) if (!x.ofrenda && x.k.es(Tipo.CONJURO)) conjuro(p, x, bien);
        caidos(ord); sellos(ord); pelea(ord);
        for (int p : ord) for (int i = 0; i < 3; i++) { Ser y = j[p].fila[i]; if (y == null) continue; if (suelo[i].equals("lava")) { y.a--; di("quema", p, i, 1, null); } else if (tiene(y, "naturaleza") && y.a < y.m && !suelo[i].equals("desierto")) { y.a = Math.min(y.m, y.a + 2); di("brota", p, i, 0, null); } if (suelo[i].equals("aldea")) cura(p, 1, i); }
        caidos(ord);
        for (int p : ord) for (int i = 0; i < 3; i++) { Ser y = j[p].fila[i]; if (y == null) continue; y.vivo++; if (y.vivo % 2 == 0 && y.borde < 3) { y.borde++; y.g++; y.a++; y.m++; di("crece", p, i, 0, null); } }
        int a = j[0].vida, b = j[1].vida; if (a <= 0 || b <= 0 || turno >= TURNOS) fin = a == b ? (cuantas(0) == cuantas(1) ? -1 : cuantas(0) > cuantas(1) ? 0 : 1) : a > b ? 0 : 1;
        if (fin == null) abre();
    }

    private void sellos(int[] ord) {
        for (int p : ord) {
            Ser[] l = j[p].fila, o = j[1 - p].fila; if (j[p].sello != null || cuantas(p) < 3) continue; String t = null; for (String q : TINTAS) if (tiene(l[0], q) && tiene(l[1], q) && tiene(l[2], q)) { t = q; break; } if (t == null) continue;
            j[p].sello = t; di("sello", p, -1, 0, t);
            switch (t) { case "virtud" -> cura(p, 2, -1); case "vigilia" -> { roba(p); roba(p); } case "corrupcion" -> { directo(1 - p, 3, -1, 1); cura(p, 3, -1); } case "sombras" -> directo(1 - p, 3, -1, 1); default -> { } }
            for (int i = 0; i < 3; i++) { if (t.equals("alquimia") && o[i] != null) dano(1 - p, i, 2); if (l[i] == null) continue; if (t.equals("naturaleza")) { l[i].a = l[i].m + 1; l[i].m++; l[i].g++; } if (t.equals("temple")) { l[i].a += 2; l[i].m += 2; } if (t.equals("oficio")) l[i].g++; }
            caidos(ord);
        }
    }

    private void pelea(int[] ord) {
        for (int i = 0; i < 3; i++) {
            int[] g = {golpeDe(0, i), golpeDe(1, i)}; Ser[] x = {j[0].fila[i], j[1].fila[i]}; if (x[0] == null && x[1] == null) continue;
            for (int p : ord) {
                Ser y = x[p]; if (y == null || y.quieta || g[p] <= 0) continue; List<Integer> golpes = new ArrayList<>(); golpes.add(g[p]); if (tiene(y, "oficio")) golpes.add(2); if (y.doble) golpes.add(g[p]);
                for (int n : golpes) { boolean al = x[1 - p] == null || tiene(y, "sombras") || y.salta; di("ataca", p, i, al ? 1 : 0, null); if (al) directo(1 - p, n, i, i); else dano(1 - p, i, n); if (tiene(y, "corrupcion")) { y.g++; cura(p, 1, i); } }
            }
            caidos(ord); if (j[0].vida <= 0 || j[1].vida <= 0) break;
        }
    }

    private void conjuro(int p, Jugada x, int[] bien) {
        int i = x.fila, r = 1 - p, ot = x.lado; boolean mio = x.lado == p; Ser y = j[x.lado].fila[i]; j[p].ceniza.add(x.k); int w = pacto(r, "silencio"), b = bien[p] > 0 ? 1 : 0; if (b > 0) bien[p]--;
        if (w >= 0) { Carta k = j[r].pactos.remove(w); j[r].ceniza.add(k); di("anula", r, i, 0, x.k.f()); return; }
        di("conjuro", p, i, x.lado, x.k.f()); Ser[] m2 = j[p].fila, o2 = j[r].fila; if (y == null && !(mio && x.k.n.libre())) return;
        switch (x.k.f()) {
            case "molino" -> {
                if (mio) { for (int q = 0; q < 2 + b; q++) roba(p); return; } j[r].fila[i] = null; di("vuelve", r, i, 0, y.f); Lado q = j[r];
                if (q.mano.size() < 8) { q.mano.add(y.cartas.get(0)); q.ceniza.addAll(y.cartas.subList(1, y.cartas.size())); } else q.ceniza.addAll(y.cartas); if (b > 0) directo(r, 1, -1, i);
            }
            case "caminante" -> { if (mio) { roba(p); if (b > 0) cura(p, 1, -1); } else { int n = mueve(r, i); if (b > 0 && n >= 0) dano(r, n, 1); } }
            case "carreta" -> { if (b > 0) y.g += mio ? 1 : -1; y.g = Math.max(0, y.g); mueve(ot, i); if (mio) y.g++; }
            case "torre" -> { if (mio) { y.a += 3 + b; y.m += 3 + b; } else dano(r, i, 3 + b); }
            case "estrella" -> { if (mio) { if (!suelo[i].equals("desierto")) y.a = y.m; cura(p, 3 + b, i); } else y.g = Math.max(0, y.g - 2 - b); }
            case "sol" -> { if (mio) y.g += 2 + b; else { y.t = new ArrayList<>(); y.manto = false; y.g = Math.max(0, y.g - b); } }
            case "luna" -> { if (mio) { y.salta = true; y.g += b; } else { y.quieta = true; di("quieta", r, i, 0, null); if (b > 0) dano(r, i, 1); } }
            case "mano" -> { if (mio) { y.doble = true; y.g += b; } else { int n = Math.min(y.g, 1 + b); y.g -= n; if (m2[i] != null) m2[i].g += n; } }
            case "guardiana" -> { if (mio) { y.manto = true; y.a += b; y.m += b; } else { y.g = Math.max(0, y.g - 1); dano(r, i, 1 + b); } }
            case "huerta" -> { if (mio) { y.a += 2 + b; y.m += 2 + b; cura(p, 2, i); } else y.g = Math.max(0, y.g - b - cuantas(p)); }
            case "baluarte", "arbol" -> { boolean ar = x.k.f().equals("arbol"); int g = ar ? 2 : 0, n = (ar ? mio ? 2 : 3 : 1) + b; for (int q = 0; q < 3; q++) if (mio) { Ser z = m2[q]; if (z != null) { z.g += g; z.a += n; z.m += n; } } else if (o2[q] != null) dano(r, q, n); }
            case "maestro" -> { if (mio) { y.borde = Math.min(3, y.borde + 1); y.g += 1 + b; y.a++; y.m++; di("crece", p, i, 0, null); } else if (y.borde > 0) { y.borde--; y.g = Math.max(0, y.g - 1 - b); dano(r, i, 1); } else dano(r, i, 2 + b); }
            case "compadres" -> { int n = cuantas(p); if (mio) { y.g += n - 1 + b; y.a += n - 1; y.m += n - 1; } else dano(r, i, (n >= 2 ? 4 : 2) + b); }
            case "bestia" -> { if (mio) { y.fiera = true; y.g += b; } else if (m2[i] != null) { di("ataca", p, i, 0, null); dano(r, i, golpeDe(p, i) + b); } else dano(r, i, 1 + b); }
            case "farol" -> { if (mio) { roba(p); if (!j[r].pactos.isEmpty()) { Carta k = j[r].pactos.remove(0); j[r].ceniza.add(k); di("rompe", r, i, 0, k.f()); } if (b > 0) cura(p, 1, -1); } else { y.marca++; if (b > 0) dano(r, i, 1); } }
            case "balanza" -> { if (mio) cura(p, Math.min(4 + b, Math.max(1, (int) Math.ceil((j[r].vida - j[p].vida) / 2.0))), -1); else { int n = Math.min(y.g, y.a); y.g = n; y.a = Math.max(1, n); if (b > 0) dano(r, i, 1); } }
            case "volteado" -> { int g = y.g; y.g = y.a; y.a = Math.max(1, g); y.m = Math.max(y.a, 1); if (b > 0) { if (mio) y.g++; else dano(r, i, 1); } }
            case "cosecha" -> { if (mio) { cae(p, i, true); for (int q = 0; q < 2 + b; q++) roba(p); cura(p, 3, -1); } else if (y.a <= 3 + b) cae(r, i, true); else dano(r, i, 1); }
            case "aguas" -> { if (mio) { for (int q = 0; q < 3; q++) { Ser z = m2[q]; if (z != null && !suelo[q].equals("desierto")) z.a = Math.min(z.m + b, z.a + 2 + b); } } else { dano(r, i, 2 + b); if (m2[i] != null) { m2[i].a += 2; m2[i].m += 2; } } }
            case "trato" -> { directo(p, 3 - b, -1, i); if (mio) { y.g += 2; y.a += 3; y.m += 3; } else dano(r, i, 5); }
            case "campana" -> {
                if (mio) { if (m2[i] != null) return; List<Carta> l = j[p].ceniza; int q = -1; for (int n = 0; n < l.size(); n++) if (l.get(n).es(Tipo.CRIATURA)) q = n; if (q < 0) return; Carta z = l.remove(q); m2[i] = new Ser(z); m2[i].g += b; di("entra", p, i, 0, z.f()); }
                else { dano(r, i, 2 + b); List<Carta> q = j[r].mano; if (!q.isEmpty()) { j[r].ceniza.add(q.remove(al(q.size()))); di("pierde", r, -1, 1, null); } }
            }
            default -> { }
        }
    }

    // ------------------------------------------------------------------ el rival

    private Duelo copia() { Duelo e = new Duelo(); e.s = s; e.turno = turno; e.fin = fin; e.suelo = suelo.clone(); e.j[0] = j[0].copia(); e.j[1] = j[1].copia(); return e; }
    private static int hay(Ser l, String... t) { if (l != null) for (String x : t) if (l.t.contains(x)) return 1; return 0; }

    private double vale(int p, Carta k, Jugada z, List<Jugada> plan) {
        Lado q = j[p], o = j[1 - p]; int i = z.fila; Ser mia = q.fila[i], su = o.fila[i]; Jugada pu = null; for (Jugada x : plan) if (x.k != null && x.k.es(Tipo.CRIATURA) && x.fila == i) { pu = x; break; } Ser F = pu != null ? new Ser(pu.k) : mia; double sg;
        switch (k.n.tipo()) {
            case CRIATURA -> {
                int g = k.n.golpe(), a = k.n.aguante(); double v = g * 1.1 + a * .75 + 1.2; if (z.fus) return v * .55 + (mia.a <= 2 ? 1.4 : 0) - .3;
                if (su != null) { sg = golpeDe(1 - p, i); if (g >= su.a) v += 2; if (a > sg) v += 1.2; v += sg * (q.vida < 9 ? .9 : .35); if (k.t.contains("sombras")) v += 1; } else v += g * .7;
                if (suelo[i].equals("lava")) v -= 1.5; if (suelo[i].equals("pradera") && (k.t.contains("naturaleza") || k.t.contains("virtud"))) v += .8; if (suelo[i].equals("cueva") && (k.t.contains("sombras") || k.t.contains("vigilia"))) v += .8; return v;
            }
            case SUELO -> {
                return switch (k.f()) {
                    case "pradera" -> 2.2 * hay(F, "naturaleza", "virtud") - 2 * hay(su, "naturaleza", "virtud"); case "cueva" -> 2.2 * hay(F, "sombras", "vigilia") - 2 * hay(su, "sombras", "vigilia"); case "lava" -> (su != null ? 2.2 : 0) - (F != null ? 2 : 0);
                    case "nieve" -> (su != null ? golpeDe(1 - p, i) * .8 : 0) - (F != null ? F.g * .6 : 0); case "aldea" -> (F != null ? 2 : 0) - (su != null ? 1.6 : 0); default -> hay(su, "naturaleza", "corrupcion") * 2.2 - hay(F, "naturaleza", "corrupcion") * 2;
                };
            }
            case COSA -> { return F == null ? -9 : k.f().equals("espada") ? (su != null ? 2.2 : 3) : 2.4 + (su != null ? 1 : 0); }
            case PACTO -> { return 2.3; }
            default -> {
                boolean mio = z.lado == p; sg = su != null ? golpeDe(1 - p, i) : 0;
                return switch (k.f()) {
                    case "torre" -> mio ? (F != null && su != null && sg >= F.a ? 4 : 1) : su.a <= 3 ? su.g * 1.1 + su.a * .6 + 1.5 : 2.2; case "estrella" -> mio ? Math.min(3, VIDA - q.vida) * .9 + (F != null ? F.m - F.a : 0) * .7 : Math.min(2, sg) * 1.5;
                    case "sol" -> mio ? (su != null ? 2.2 : 3.3) : su.t.size() * 1.3 + (su.manto ? 1 : 0); case "luna" -> mio ? (F != null && su != null ? F.g * 1.1 : 0) : sg * (F != null ? .7 : 1.1); case "molino" -> mio ? (q.mano.size() < 5 ? 3.2 : 1.5) : su != null ? su.cartas.size() * 1.5 + su.borde + su.g * .7 + su.a * .3 : 0;
                    default -> mio ? (F != null ? 2.5 : k.n.libre() ? 1.8 : 0) : 2.6;
                };
            }
        }
    }

    private List<Jugada> rapido(int p, int niv) {
        Lado q = j[p]; List<Jugada> plan = new ArrayList<>(); double ruido = niv == 0 ? 3.4 : niv == 1 ? 1.2 : .25;
        for (int v = 0; v < 7; v++) {
            Jugada m = null; double mw = 0;
            for (Carta k : q.mano) { if (plan.stream().anyMatch(x -> x.k != null && x.k.id == k.id) || costo(p, k) > q.brasa - gasta(p, plan)) continue; for (Jugada z : sitios(p, k, plan)) { double w = vale(p, k, z, plan) + (azar() - .5) * ruido; if (w > (niv == 0 ? .2 : 1) && (m == null || w > mw)) { m = z; mw = w; } } }
            if (m == null) break; plan.add(m);
        }
        return plan;
    }
    private static double h(double v) { return v > 8 ? v * .8 : v * 1.35 - 4.4; }
    private double nota(int p) {
        Lado m = j[p], o = j[1 - p]; if (fin != null) return fin == p ? 99 : fin < 0 ? 0 : -99; double v = h(m.vida) - h(o.vida) + (m.mano.size() - o.mano.size()) * .7 + m.pactos.size() * 1.3;
        for (int i = 0; i < 3; i++) v += peso(m.fila[i], o.fila[i], p, i) - peso(o.fila[i], m.fila[i], 1 - p, i); return v;
    }
    private double peso(Ser x, Ser y, int q, int i) { return x == null ? 0 : golpeDe(q, i) * (y != null && !tiene(x, "sombras") ? 1.25 : 1.9) + Math.max(0, x.a) * .7 + x.t.size() * .5 + .6 - (suelo[i].equals("lava") ? 1.1 : 0); }

    /** El plan del rival. No mira la mano ni el plan del otro. Nivel 0, 1 o 2. */
    public List<Jugada> piensa(int p, int niv) {
        if (niv < 1) return rapido(p, 0); int n = niv > 1 ? 46 : 12; Duelo ciega = copia(); ciega.j[1 - p].mano.clear(); ciega.j[1 - p].pactos.clear(); List<Jugada> mejor = null; double mv = 0;
        for (int k = 0; k < n; k++) {
            Duelo b = copia(); b.s = (s + k * 7919L) % 2147483646L + 1; List<Jugada> pl = k == n - 1 ? new ArrayList<>() : b.rapido(p, k % 3 == 0 ? 1 : 0), todo = new ArrayList<>();
            if (k % 6 == 5) for (int i = 0; i < 3; i++) if (j[p].fila[i] != null && j[p].fila[i].a <= 1) { final int f = i; if (pl.stream().noneMatch(x -> x.fila == f && x.lado == p)) todo.add(new Jugada(null, i, p, false, true)); break; }
            todo.addAll(pl); Duelo w = ciega.copia(); w.s = b.s; w.corre(p == 1 ? List.of(List.of(), todo) : List.of(todo, List.of()), new int[2]); double v = w.nota(p); if (mejor == null || v > mv) { mejor = todo; mv = v; }
        }
        azar(); return mejor;
    }

    /** Mil partidas dan lo mismo que las del navegador: se compara renglon por renglon. */
    public static void main(String[] a) throws Exception {
        int bien = 0, mal = 0;
        for (String l : java.nio.file.Files.readAllLines(java.nio.file.Path.of(a[0]))) {
            String[] q = l.split(" "); long sem = Long.parseLong(q[2]); int i = (int) ((sem - 7) / 31); Duelo e = nuevo(Naipes.MAZOS.get(q[0]).cartas(), Naipes.MAZOS.get(q[1]).cartas(), sem); int n = 0;
            while (e.fin == null && n++ < 20) { List<Jugada> p0 = e.piensa(0, i % 2 == 1 ? 1 : 0), p1 = e.piensa(1, 0); e.corre(List.of(p0, p1), new int[2]); }
            String r = q[0] + " " + q[1] + " " + sem + " " + e.fin + " " + e.j[0].vida + " " + e.j[1].vida + " " + e.turno; if (r.equals(l)) bien++; else if (mal++ < 5) System.out.println("esperaba " + l + "\n     dio " + r);
        }
        System.out.println("iguales " + bien + ", distintas " + mal);
    }
}
