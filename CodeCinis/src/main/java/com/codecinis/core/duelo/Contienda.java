package com.codecinis.core.duelo;

import com.codecinis.core.duelo.Naipes.*;
import java.util.*;

/**
 * El duelo de invocadores. Por turnos: robar, preparar, combatir y cerrar. Se invoca mientras alcancen la Brasa y el lugar; unir dos
 * criaturas es siempre una eleccion, una vez por turno. Al pelear, cada una le quita a la otra su golpe en aguante: cae la que llega a
 * cero, y lo que sobra de quien ataca lo recibe el rival. Un escenario para los dos, y
 * quien recibe una jugada puede contestar una vez con un pacto o un conjuro rapido. Con la misma semilla y las mismas jugadas da
 * siempre el mismo final. Sin Minecraft: contra el libro corre aqui, y entre dos personas puede correr en el servidor sin cambiar nada.
 */
public final class Contienda {
    public static final int VIDA = 20, MANO = 4, TOPE = 6, ZONAS = 3, PACTOS = 2, CABEN = 8, ULTIMO = 40;
    /** Los que se pueden lanzar tambien en el turno del rival. */
    public static final Set<String> RAPIDOS = Set.of("farol", "guardiana", "torre", "luna");
    private static final String[] TINTAS = {"virtud", "vigilia", "alquimia", "naturaleza", "temple", "sombras", "corrupcion", "oficio"};
    /** id, lo que hace en lo propio, lo que hace en lo ajeno. */
    public static final Map<String, String[]> DICE = new HashMap<>();
    static { for (String[] p : Naipes.lee("invocadores.txt", 3)) DICE.put(p[0], p); }

    public enum Que { INVOCA, FUNDE, CONJURA, ESCENARIO, COSA, PACTO, POSTURA, OFRENDA, COMBATE, ATACA, TERMINA, USA, PASA }
    /** @param de zona propia que actua; @param lado de quien es el blanco; @param a zona del blanco, o -1 el jugador */
    public record Accion(Que que, int carta, int de, int lado, int a, boolean guardia) {
        static Accion s(Que q) { return new Accion(q, 0, -1, 0, -1, false); }
    }
    public static final class Carta {
        public final Naipe n; public final List<String> t; public final int id;
        Carta(Naipe n, List<String> t, int id) { this.n = n; this.t = t; this.id = id; }
        public boolean es(Tipo q) { return n.tipo() == q; }
        public boolean rapida() { return n.tipo() == Tipo.CONJURO && RAPIDOS.contains(n.id()); }
    }
    public static final class Ser {
        public int uid; public String f; public List<String> t; public int g, a, m, crece, turnos, marca, ataques, funde; public boolean manto, guardia, movio, quieta, salta, doble, fiera, mayor; public final List<Carta> cartas = new ArrayList<>();
        Ser copia() { Ser s = new Ser(); s.uid = uid; s.f = f; s.t = t; s.g = g; s.a = a; s.m = m; s.crece = crece; s.turnos = turnos; s.marca = marca; s.ataques = ataques; s.funde = funde; s.manto = manto; s.guardia = guardia; s.movio = movio; s.quieta = quieta; s.salta = salta; s.doble = doble; s.fiera = fiera; s.mayor = mayor; s.cartas.addAll(cartas); return s; }
    }
    public static final class Lado {
        public final List<Carta> mazo = new ArrayList<>(), mano = new ArrayList<>(), ceniza = new ArrayList<>(), pactos = new ArrayList<>(); public final Ser[] zona = new Ser[ZONAS];
        public int vida = VIDA, brasa, turnos, nuevos; public String sello; public boolean invoco, fundio, ofrecio, contesto;
        Lado copia() { Lado l = new Lado(); l.mazo.addAll(mazo); l.mano.addAll(mano); l.ceniza.addAll(ceniza); l.pactos.addAll(pactos); for (int i = 0; i < ZONAS; i++) l.zona[i] = zona[i] == null ? null : zona[i].copia(); l.vida = vida; l.brasa = brasa; l.turnos = turnos; l.nuevos = nuevos; l.sello = sello; l.invoco = invoco; l.fundio = fundio; l.ofrecio = ofrecio; l.contesto = contesto; return l; }
    }
    /** Lo que paso, en orden, con una foto de como quedo todo: la pantalla solo tiene que contarlo. {@code p} es de quien es. */
    public record Suceso(String que, int p, int zona, int lado, int a, int n, String carta, Contienda foto) { }
    /** Alguien puede contestar. {@code pacto}: lo que se contesta es un pacto recien dado vuelta. */
    public static final class Espera { public int quien; public Accion por; public boolean pacto; public Carta usado; Espera copia() { Espera e = new Espera(); e.quien = quien; e.por = por; e.pacto = pacto; e.usado = usado; return e; } }

    private long s; private int uid; public int turno, toca, primero; public boolean combate; public Integer fin; public String suelo = ""; public final Lado[] j = new Lado[2]; public Espera espera; private List<Suceso> cuenta; private boolean muda;
    private Contienda() { }

    private double azar() { s = s * 48271 % 2147483647L; return s / 2147483647.0; }
    private int al(int n) { return (int) (azar() * n); }

    /** Una carta escrita {@code id:tinta+tinta}. Las que se atrapan traen su tinta. */
    public static Contienda nueva(List<String> a, List<String> b, long semilla) {
        Contienda e = new Contienda(); e.s = Math.floorMod(semilla, 2147483645L) + 1; int id = 0;
        for (int p = 0; p < 2; p++) {
            Lado l = e.j[p] = new Lado();
            for (String c : p == 0 ? a : b) { String[] q = c.split(":"); Naipe n = Naipes.TODAS.get(q[0]); if (n == null) continue; List<String> t = q.length > 1 ? List.of(q[1].split("\\+")) : n.mundo() && !n.tinta().isEmpty() ? List.of(n.tinta()) : List.of(); l.mazo.add(new Carta(n, t, ++id)); }
            Collections.shuffle(l.mazo, new Random(e.al(1 << 30)));
            // Nadie parte sin una criatura que pueda pagar.
            for (int i = 0; i < l.mazo.size(); i++) if (l.mazo.get(i).es(Tipo.CRIATURA) && l.mazo.get(i).n.cuesta() <= 2) { l.mazo.add(0, l.mazo.remove(i)); break; }
            // Y el lugar cambia pronto: el primer escenario del mazo sale entre las siete de arriba.
            for (int i = 0; i < l.mazo.size(); i++) if (l.mazo.get(i).es(Tipo.SUELO)) { if (i > 6) l.mazo.add(1 + e.al(6), l.mazo.remove(i)); break; }
        }
        e.toca = e.primero = e.al(2);
        for (int p = 0; p < 2; p++) for (int i = 0; i < MANO && !e.j[p].mazo.isEmpty(); i++) e.j[p].mano.add(e.j[p].mazo.remove(0));
        return e;
    }
    /** Empieza la partida: abre el primer turno. */
    public List<Suceso> empieza() { cuenta = new ArrayList<>(); abre(); return suelta(); }
    /** El ultimo suceso, «listo», trae siempre como quedo todo. */
    private List<Suceso> suelta() { di("listo", toca, -1, toca, -1, 0, null); List<Suceso> r = cuenta == null ? List.of() : cuenta; cuenta = null; return r; }
    public Contienda copia() { Contienda e = new Contienda(); e.s = s; e.uid = uid; e.turno = turno; e.toca = toca; e.primero = primero; e.combate = combate; e.fin = fin; e.suelo = suelo; e.j[0] = j[0].copia(); e.j[1] = j[1].copia(); e.espera = espera == null ? null : espera.copia(); e.fuera = fuera; return e; }
    private void di(String que, int p, int zona, int lado, int a, int n, String c) { if (cuenta != null && !muda) cuenta.add(new Suceso(que, p, zona, lado, a, n, c, copia())); }

    // ------------------------------------------------------------------ mirar

    private static boolean tiene(Ser x, String t) { return x != null && x.t.contains(t); }
    public static List<String> tintasDe(String suelo) { String[] d = DICE.get("@" + suelo); return d == null ? List.of() : List.of(d[2].split(",")); }
    /** Ese escenario le conviene. */
    public static boolean conviene(String suelo, List<String> t) { for (String q : tintasDe(suelo)) if (t.contains(q)) return true; return false; }
    public int golpeDe(int p, int z) {
        Ser x = j[p].zona[z]; if (x == null) return 0; int g = x.g;
        if ((suelo.equals("pradera") || suelo.equals("cueva")) && conviene(suelo, x.t)) g++; if (suelo.equals("desierto") && tiene(x, "oficio")) g++; if (suelo.equals("nieve") && !tiene(x, "temple")) g--; if (x.fiera) g *= 2; return Math.max(0, g);
    }
    public int costo(int p, Carta k) { int b = k.n.cuesta(); if (!k.n.id().equals("comodin")) return b; int c = 0; for (Carta x : j[p].ceniza) if (x.es(Tipo.CRIATURA)) c++; return b - Math.min(3, c); }
    public int cuantas(int p) { int n = 0; for (Ser x : j[p].zona) if (x != null) n++; return n; }
    private int fuerte(int p) { int r = -1; for (int i = 0; i < ZONAS; i++) if (j[p].zona[i] != null && (r < 0 || golpeDe(p, i) > golpeDe(p, r))) r = i; return r; }
    public Carta enMano(int p, int id) { for (Carta k : j[p].mano) if (k.id == id) return k; return null; }
    /** Las dos comparten magia con el escenario: la union sale mayor. */
    public boolean mayor(Carta k, Ser z) { return !suelo.isEmpty() && conviene(suelo, k.t) && conviene(suelo, z.t); }
    public boolean ataca(int p, int z) { Ser x = j[p].zona[z]; return x != null && !x.guardia && !x.quieta && x.ataques < (x.doble ? 2 : 1) && golpeDe(p, z) > 0; }
    public boolean directo(int p, int z) { Ser x = j[p].zona[z]; return cuantas(1 - p) == 0 || x.salta || tiene(x, "sombras"); }
    public int golpeDirecto(int p, int z) { Ser x = j[p].zona[z]; int g = golpeDe(p, z); return cuantas(1 - p) == 0 || x.salta ? g : (g + 1) / 2; }

    /** Todo lo que ese jugador puede hacer ahora. */
    public List<Accion> puede(int p) {
        List<Accion> r = new ArrayList<>(); if (fin != null) return r;
        if (espera != null) { if (espera.quien != p) return r; for (Carta k : contesta(p, espera.por, espera.pacto)) r.add(new Accion(Que.USA, k.id, -1, 0, -1, false)); r.add(Accion.s(Que.PASA)); return r; }
        if (toca != p) return r; Lado q = j[p], o = j[1 - p];
        if (combate) { for (int i = 0; i < ZONAS; i++) if (ataca(p, i)) { for (int z = 0; z < ZONAS; z++) if (o.zona[z] != null) r.add(new Accion(Que.ATACA, 0, i, 1 - p, z, false)); if (directo(p, i)) r.add(new Accion(Que.ATACA, 0, i, 1 - p, -1, false)); } r.add(Accion.s(Que.TERMINA)); return r; }
        for (Carta k : q.mano) if (costo(p, k) <= q.brasa) deCarta(p, k, r);
        for (int i = 0; i < ZONAS; i++) if (q.zona[i] != null) { Ser x = q.zona[i]; if (!x.movio && x.turnos > 0) r.add(new Accion(Que.POSTURA, 0, i, p, i, !x.guardia)); if (!q.ofrecio) r.add(new Accion(Que.OFRENDA, 0, i, p, i, false)); }
        if (turno > 1) for (int i = 0; i < ZONAS; i++) if (ataca(p, i)) { r.add(Accion.s(Que.COMBATE)); break; }
        r.add(Accion.s(Que.TERMINA)); return r;
    }
    private void deCarta(int p, Carta k, List<Accion> r) {
        Lado q = j[p], o = j[1 - p];
        switch (k.n.tipo()) {
            case CRIATURA -> { for (int i = 0; i < ZONAS; i++) if (q.zona[i] == null) { r.add(new Accion(Que.INVOCA, k.id, i, p, i, false)); r.add(new Accion(Que.INVOCA, k.id, i, p, i, true)); } else if (!q.fundio && q.zona[i].funde < 2) r.add(new Accion(Que.FUNDE, k.id, i, p, i, false)); }
            case SUELO -> { if (!suelo.equals(k.n.id())) r.add(new Accion(Que.ESCENARIO, k.id, -1, p, -1, false)); }
            case COSA -> { for (int i = 0; i < ZONAS; i++) if (q.zona[i] != null) r.add(new Accion(Que.COSA, k.id, i, p, i, false)); }
            case PACTO -> { if (q.pactos.size() < PACTOS) r.add(new Accion(Que.PACTO, k.id, -1, p, -1, false)); }
            case CONJURO -> {
                if (k.n.id().equals("campana")) { if (hueco(p) >= 0 && q.ceniza.stream().anyMatch(c -> c.es(Tipo.CRIATURA))) r.add(new Accion(Que.CONJURA, k.id, -1, p, -1, false)); }
                else if (suelto(k)) r.add(new Accion(Que.CONJURA, k.id, -1, p, -1, false)); else for (int i = 0; i < ZONAS; i++) if (q.zona[i] != null) r.add(new Accion(Que.CONJURA, k.id, -1, p, i, false));
                for (int i = 0; i < ZONAS; i++) if (o.zona[i] != null) r.add(new Accion(Que.CONJURA, k.id, -1, 1 - p, i, false));
            }
        }
    }
    /** Los que en lo propio no eligen criatura. */
    private static boolean suelto(Carta k) { return switch (k.n.id()) { case "caminante", "baluarte", "farol", "molino", "balanza", "aguas", "campana", "arbol" -> true; default -> false; }; }
    private int hueco(int p) { for (int i = 0; i < ZONAS; i++) if (j[p].zona[i] == null) return i; return -1; }

    /** Con que puede contestar ese jugador a esa jugada. */
    private List<Carta> contesta(int p, Accion por, boolean pacto) {
        List<Carta> r = new ArrayList<>(); Lado q = j[p]; if (q.contesto || fin != null) return r;
        if (pacto) { for (Carta k : q.mano) if (k.n.id().equals("farol") && costo(p, k) <= q.brasa) r.add(k); return r; }
        for (int i = 0; i < q.pactos.size() - q.nuevos; i++) { Carta k = q.pactos.get(i); if (k.n.id().equals("silencio") && (por.que == Que.CONJURA || por.que == Que.ESCENARIO) || k.n.id().equals("deuda") && por.que == Que.ATACA && por.a < 0) r.add(k); }
        boolean mia = por.lado == p && por.a >= 0 && j[p].zona[por.a] != null; for (Carta k : q.mano) if (k.rapida() && costo(p, k) <= q.brasa) switch (k.n.id()) { case "guardiana" -> { if (mia && (por.que == Que.ATACA || por.que == Que.CONJURA)) r.add(k); } case "torre", "luna" -> { if (por.que == Que.ATACA) r.add(k); } default -> { } }
        return r;
    }

    // ------------------------------------------------------------------ hacer

    /** Hace una jugada permitida. Si alguien puede contestar, queda esperando; si no, se resuelve al tiro. */
    public List<Suceso> haz(int p, Accion a) {
        if (!puede(p).contains(a)) return List.of(); cuenta = muda ? null : new ArrayList<>();
        if (a.que == Que.USA || a.que == Que.PASA) { responde(p, a); return suelta(); }
        Lado q = j[p]; Carta k = a.carta > 0 ? enMano(p, a.carta) : null; if (k != null) { q.brasa -= costo(p, k); q.mano.remove(k); }
        switch (a.que) {
            case INVOCA -> { q.invoco = true; entra(p, a.de, k, a.guardia); }
            case FUNDE -> { q.fundio = true; funde(p, a.de, k); }
            case COSA -> { Ser x = q.zona[a.de]; q.ceniza.add(k); if (k.n.id().equals("espada")) x.g += 2; else mas(x, 0, 3); di("cosa", p, a.de, p, a.de, 0, k.n.id()); }
            case PACTO -> { q.pactos.add(k); q.nuevos++; di("pone", p, q.pactos.size() - 1, p, -1, 0, k.n.id()); }
            case POSTURA -> { Ser x = q.zona[a.de]; x.guardia = a.guardia; x.movio = true; di("postura", p, a.de, p, a.de, 0, null); }
            case OFRENDA -> { q.ofrecio = true; di("ofrenda", p, a.de, p, a.de, 0, null); cae(p, a.de, true, -1, -1); q.brasa += 2; }
            case COMBATE -> { combate = true; di("combate", p, -1, p, -1, 0, null); }
            case TERMINA -> cierra();
            case CONJURA, ESCENARIO -> { di("lanza", p, -1, a.lado, a.a, 0, k.n.id()); fuera = k; pide(p, a); }
            case ATACA -> { q.zona[a.de].ataques++; q.zona[a.de].movio = true; di("declara", p, a.de, a.lado, a.a, 0, null); pide(p, a); }
            default -> { }
        }
        juzga(); return suelta();
    }
    /** La carta que esta en el aire mientras se decide si alguien contesta. */
    public Carta fuera;
    private void pide(int p, Accion a) { if (!contesta(1 - p, a, false).isEmpty()) { espera = new Espera(); espera.quien = 1 - p; espera.por = a; if (cuenta != null) di("espera", 1 - p, -1, 0, -1, 0, null); return; } resuelve(p, a, null); }
    private void responde(int p, Accion a) {
        Espera e = espera; espera = null; int otro = 1 - p; Carta k = null; if (a.que == Que.USA) { for (Carta c : j[p].pactos) if (c.id == a.carta) k = c; if (k == null) k = enMano(p, a.carta); }
        if (e.pacto) { // quien jugo salva lo suyo rompiendo el pacto
            if (k != null) { j[p].contesto = true; j[p].brasa -= costo(p, k); j[p].mano.remove(k); j[p].ceniza.add(k); di("contesta", p, -1, otro, -1, 0, k.n.id()); di("rompe", otro, -1, otro, -1, 0, e.usado.n.id()); resuelve(p, e.por, null); } else resuelve(p, e.por, e.usado); return;
        }
        if (k == null) { resuelve(otro, e.por, null); return; } j[p].contesto = true; boolean pacto = k.es(Tipo.PACTO); if (pacto) j[p].pactos.remove(k); else { j[p].mano.remove(k); j[p].brasa -= costo(p, k); } j[p].ceniza.add(k); di("contesta", p, -1, otro, -1, 0, k.n.id());
        if (pacto && !contesta(otro, e.por, true).isEmpty()) { espera = new Espera(); espera.quien = otro; espera.por = e.por; espera.pacto = true; espera.usado = k; di("espera", otro, -1, 0, -1, 0, null); return; }
        resuelve(otro, e.por, k);
    }
    private void resuelve(int p, Accion a, Carta contra) {
        Carta k = fuera; fuera = null; String c = contra == null ? "" : contra.n.id(); int r = 1 - p;
        if (a.que == Que.ESCENARIO) { j[p].ceniza.add(k); if (c.equals("silencio")) di("anula", r, -1, p, -1, 0, k.n.id()); else { suelo = k.n.id(); di("escenario", p, -1, p, -1, 0, suelo); } }
        else if (a.que == Que.CONJURA) { j[p].ceniza.add(k); if (c.equals("silencio")) di("anula", r, -1, p, -1, 0, k.n.id()); else if (c.equals("guardiana") && a.lado == r) { di("protege", r, a.a, r, a.a, 0, "guardiana"); } else conjuro(p, k.n.id(), a.lado, a.a); }
        else if (a.que == Que.ATACA) {
            Ser x = j[p].zona[a.de]; if (x == null) { juzga(); return; }
            switch (c) { case "luna" -> { x.quieta = true; di("quieta", p, a.de, p, a.de, 0, null); } case "guardiana" -> { if (a.a >= 0 && j[r].zona[a.a] != null) j[r].zona[a.a].manto = true; } case "torre" -> quita(p, a.de, 3, -1, -1); case "deuda" -> quita(p, a.de, 3, -1, -1); default -> { } }
            if (j[p].zona[a.de] == x && !c.equals("luna")) golpea(p, a.de, a.a); else if (j[p].zona[a.de] == x) di("detiene", p, a.de, r, a.a, 0, null);
        }
        sellos(p); juzga();
    }

    // ------------------------------------------------------------------ el combate

    private void golpea(int p, int i, int z) {
        int r = 1 - p; Ser x = j[p].zona[i], y = z < 0 ? null : j[r].zona[z]; if (z >= 0 && y == null) { if (directo(p, i)) z = -1; else { di("detiene", p, i, r, z, 0, null); return; } }
        if (z < 0) { int g = golpeDirecto(p, i); di("ataca", p, i, r, -1, g, x.f); vida(r, -g); }
        else {
            int g = golpeDe(p, i) + (tiene(x, "vigilia") ? 1 : 0) + y.marca, h = golpeDe(r, z); di("ataca", p, i, r, z, g, x.f);
            if (y.guardia) { quita(r, z, Math.max(1, g - (tiene(y, "temple") ? 1 : 0)), p, i); if (j[r].zona[z] == y && tiene(y, "temple") && j[p].zona[i] == x) quita(p, i, 1, r, z); }
            else { // Las dos se pegan a la vez: a cada una le baja el aguante lo que golpea la otra.
                int queda = y.a; boolean cubre = y.manto; quita(r, z, g, p, i); if (h > 0 && !tiene(x, "sombras") && j[p].zona[i] == x) quita(p, i, h, r, z);
                if (!cubre && j[r].zona[z] != y && g > queda) vida(r, queda - g);
            }
        }
        if (j[p].zona[i] == x) { if (tiene(x, "oficio")) vida(r, -1); }
    }
    /** Baja su aguante; si llega a cero, cae. */
    private void quita(int p, int z, int n, int por, int de) { Ser x = j[p].zona[z]; if (x == null || n <= 0) return; if (x.manto) { x.manto = false; di("manto", p, z, p, z, 0, null); return; } x.a -= n; di("dano", p, z, p, z, n, null); if (x.a <= 0) cae(p, z, false, por, de); }
    /** Verdadero si de verdad cayo. */
    private boolean cae(int p, int z, boolean entrega, int por, int de) {
        Ser x = j[p].zona[z]; if (x == null) return false; Lado q = j[p];
        if (!entrega) for (int i = 0; i < q.pactos.size() - q.nuevos; i++) if (q.pactos.get(i).n.id().equals("juramento")) { q.ceniza.add(q.pactos.remove(i)); x.a = 1; di("juramento", p, z, p, z, 0, "juramento"); return false; }
        q.zona[z] = null; q.ceniza.addAll(x.cartas); di(entrega ? "entrega" : "cae", p, z, por, de, 0, x.f);
        if (!entrega) { Ser y = por >= 0 && de >= 0 ? j[por].zona[de] : null; if (tiene(x, "alquimia")) { di("estalla", p, z, por, de, 0, null); if (y != null) quita(por, de, 1, p, -1); } y = por >= 0 && de >= 0 && por != p ? j[por].zona[de] : null; if (tiene(y, "corrupcion")) y.g++; }
        return true;
    }
    private void vida(int p, int n) { if (n == 0 || n > 0 && suelo.equals("desierto")) return; int v = Math.max(0, Math.min(VIDA, j[p].vida + n)); if (v == j[p].vida) return; n = v - j[p].vida; j[p].vida = v; di("vida", p, -1, p, -1, n, null); }
    private void mas(Ser x, int g, int a) { x.g = Math.max(0, x.g + g); if (a >= 0) { x.a += a; x.m += a; } }
    private void roba(int p, int n) { for (int i = 0; i < n; i++) if (!j[p].mazo.isEmpty() && j[p].mano.size() < CABEN) { j[p].mano.add(j[p].mazo.remove(0)); di("roba", p, -1, p, -1, 1, null); } }
    private void juzga() { if (fin != null) return; int a = j[0].vida, b = j[1].vida; if (a <= 0 || b <= 0) fin = a == b ? -1 : a > b ? 0 : 1; else if (turno > ULTIMO) fin = a == b ? -1 : a > b ? 0 : 1; if (fin != null) { espera = null; di("fin", fin, -1, fin, -1, 0, null); } }

    // ------------------------------------------------------------------ entrar y unir

    private Ser nuevo(Carta k) { Ser x = new Ser(); x.uid = ++uid; x.f = k.n.id(); x.t = List.copyOf(k.t); x.g = k.n.golpe(); x.a = x.m = k.n.aguante(); x.manto = x.t.contains("virtud"); x.cartas.add(k); return x; }
    private void entra(int p, int z, Carta k, boolean guardia) {
        Ser x = j[p].zona[z] = nuevo(k); x.guardia = guardia; di("entra", p, z, p, z, 0, x.f); int r = 1 - p, f = fuerte(r);
        switch (k.n.id()) {
            case "sobre" -> roba(p, 1); case "grabadora", "ciervo" -> vida(p, 1); case "zorro" -> { if (j[p].mano.size() < j[r].mano.size()) roba(p, 1); }
            case "serpiente" -> { if (f >= 0) { mas(j[r].zona[f], -1, 0); di("debil", r, f, r, f, 1, null); } } case "arana" -> { if (f >= 0) { j[r].zona[f].quieta = true; di("quieta", r, f, r, f, 0, null); } }
            case "buho" -> rompe(p); default -> { }
        }
        sellos(p);
    }
    private void rompe(int p) { Lado o = j[1 - p]; if (o.pactos.isEmpty()) return; Carta k = o.pactos.remove(0); o.nuevos = Math.min(o.nuevos, o.pactos.size()); o.ceniza.add(k); di("rompe", 1 - p, 0, 1 - p, -1, 0, k.n.id()); }
    private void funde(int p, int z, Carta k) {
        Ser x = j[p].zona[z]; boolean gr = mayor(k, x); int e = gr ? 1 : 0; x.g = Math.max(x.g, k.n.golpe()) + 1 + e; int a = k.n.aguante() - 1 + 2 * e; x.a += a; x.m += a; LinkedHashSet<String> t = new LinkedHashSet<>(x.t); t.addAll(k.t); x.t = new ArrayList<>(t).subList(0, Math.min(2, t.size())).stream().toList(); x.manto |= k.t.contains("virtud"); x.mayor |= gr; x.funde++; x.cartas.add(k); if (k.n.cuesta() > x.cartas.get(0).n.cuesta()) x.f = k.n.id(); di("funde", p, z, p, z, e, k.n.id()); sellos(p);
    }
    private void sellos(int p) {
        Lado q = j[p]; if (q.sello != null || cuantas(p) < 3) return; String t = null; for (String c : TINTAS) if (tiene(q.zona[0], c) && tiene(q.zona[1], c) && tiene(q.zona[2], c)) { t = c; break; } if (t == null) return; int r = 1 - p; q.sello = t; di("sello", p, -1, p, -1, 0, t);
        switch (t) { case "virtud" -> vida(p, 1); case "vigilia" -> roba(p, 2); case "corrupcion" -> { vida(r, -2); vida(p, 2); } case "sombras" -> vida(r, -3); case "alquimia" -> { for (int i = 0; i < ZONAS; i++) quita(r, i, 1, -1, -1); } case "naturaleza" -> { for (Ser x : q.zona) if (x != null) mas(x, 1, 1); } case "temple" -> { for (Ser x : q.zona) if (x != null) mas(x, 1, 2); } case "oficio" -> { for (Ser x : q.zona) if (x != null) mas(x, 1, 0); } default -> { } }
    }

    // ------------------------------------------------------------------ el turno

    private void abre() {
        turno++; combate = false; Lado q = j[toca]; q.turnos++; q.brasa = Math.min(TOPE, q.turnos + 1 + (turno == 2 ? 1 : 0)); /* quien va segundo parte con una mas */ q.nuevos = 0; q.invoco = q.fundio = q.ofrecio = false; j[0].contesto = j[1].contesto = false; di("turno", toca, -1, toca, -1, turno, null);
        if (turno > ULTIMO) { juzga(); return; } if (turno > 1) roba(toca, 1);
        for (int i = 0; i < ZONAS; i++) { Ser x = q.zona[i]; if (x == null) continue; x.ataques = 0; x.movio = false; x.turnos++; if (tiene(x, "naturaleza") && x.a < x.m && !suelo.equals("desierto")) { x.a = Math.min(x.m, x.a + 2); di("brota", toca, i, toca, i, 2, null); } if (x.turnos % 2 == 0 && x.crece < 3) { x.crece++; mas(x, 1, 1); di("crece", toca, i, toca, i, x.crece, null); } }
        if (suelo.equals("lava")) for (int i = 0; i < ZONAS; i++) if (q.zona[i] != null && !conviene("lava", q.zona[i].t)) quita(toca, i, 1, -1, -1); if (suelo.equals("aldea") && q.vida < j[1 - toca].vida) vida(toca, 1); juzga();
    }
    private void cierra() { for (Ser x : j[toca].zona) if (x != null) x.quieta = x.salta = x.doble = x.fiera = false; toca = 1 - toca; abre(); }

    // ------------------------------------------------------------------ los conjuros

    private void conjuro(int p, String c, int lado, int z) {
        int r = 1 - p; boolean mio = lado == p; Ser y = z < 0 ? null : j[lado].zona[z]; di("conjuro", p, -1, lado, z, 0, c); if (!mio && y == null) return; Lado q = j[p], o = j[r]; int f = fuerte(p);
        switch (c) {
            case "caminante" -> { if (mio) roba(p, 1); else gira(r, z); } case "carreta" -> { mas(y, mio ? 1 : -1, 0); gira(lado, z); }
            case "molino" -> { if (mio) { roba(p, 2); break; } o.zona[z] = null; di("vuelve", r, z, r, z, 0, y.f); for (Carta k : y.cartas) if (o.mano.size() < CABEN) o.mano.add(k); else o.ceniza.add(k); }
            case "torre" -> { if (mio) sube(p, z, 0, 3); else quita(r, z, 3, -1, -1); } case "estrella" -> { if (mio) { if (!suelo.equals("desierto")) y.a = Math.max(y.a, y.m); di("sube", p, z, p, z, 0, null); vida(p, 3); } else sube(r, z, -2, 0); }
            case "sol" -> { if (mio) sube(p, z, 2, 0); else { y.t = List.of(); y.manto = false; di("debil", r, z, r, z, 0, null); } } case "luna" -> { if (mio) { y.salta = true; di("sube", p, z, p, z, 0, null); } else { y.quieta = true; di("quieta", r, z, r, z, 0, null); } }
            case "mano" -> { if (mio) { y.doble = true; di("sube", p, z, p, z, 0, null); } else { int n = Math.min(1, y.g); sube(r, z, -n, 0); if (f >= 0) sube(p, f, n, 0); } } case "guardiana" -> { if (mio) { y.manto = true; di("sube", p, z, p, z, 0, null); } else { sube(r, z, -1, 0); quita(r, z, 1, -1, -1); } }
            case "huerta" -> { if (mio) { sube(p, z, 0, 2); vida(p, 2); } else sube(r, z, -cuantas(p), 0); } case "maestro" -> { if (mio) { y.crece = Math.min(3, y.crece + 1); mas(y, 1, 1); di("crece", p, z, p, z, y.crece, null); } else if (y.crece > 0) { y.crece--; sube(r, z, -1, 0); quita(r, z, 1, -1, -1); } else quita(r, z, 2, -1, -1); }
            case "baluarte", "arbol" -> { boolean ar = c.equals("arbol"); for (int i = 0; i < ZONAS; i++) if (mio) { if (q.zona[i] != null) sube(p, i, ar ? 2 : 0, ar ? 2 : 1); } else quita(r, i, ar ? 3 : 1, -1, -1); }
            case "compadres" -> { int n = cuantas(p); if (mio) sube(p, z, n - 1, n - 1); else quita(r, z, n >= 2 ? 4 : 2, -1, -1); } case "bestia" -> { if (mio) { y.fiera = true; di("sube", p, z, p, z, 0, null); } else if (f >= 0) { di("ataca", p, f, r, z, golpeDe(p, f), q.zona[f].f); quita(r, z, golpeDe(p, f), p, f); } else quita(r, z, 1, -1, -1); }
            case "farol" -> { if (mio) { roba(p, 1); rompe(p); } else { y.marca++; di("debil", r, z, r, z, 0, null); } } case "balanza" -> { if (mio) vida(p, Math.min(4, Math.max(1, (o.vida - q.vida + 1) / 2))); else { int n = Math.max(1, Math.min(y.g, y.a)); y.g = n; y.a = n; di("debil", r, z, r, z, 0, null); } }
            case "volteado" -> { int g = y.g; y.g = y.a; y.a = Math.max(1, g); y.m = y.a; di("sube", lado, z, lado, z, 0, null); } case "cosecha" -> { if (mio) { cae(p, z, true, -1, -1); roba(p, 2); vida(p, 3); } else if (y.a <= 3) cae(r, z, false, -1, -1); else quita(r, z, 1, -1, -1); }
            case "aguas" -> { if (mio) { for (int i = 0; i < ZONAS; i++) if (q.zona[i] != null && !suelo.equals("desierto")) { q.zona[i].a = Math.min(q.zona[i].m, q.zona[i].a + 2); di("sube", p, i, p, i, 0, null); } } else { quita(r, z, 2, -1, -1); if (f >= 0) sube(p, f, 0, 2); } }
            case "trato" -> { vida(p, -3); if (fin == null && q.vida > 0) if (mio) sube(p, z, 2, 3); else quita(r, z, 5, -1, -1); }
            case "campana" -> { if (mio) { int h = hueco(p), n = -1; for (int i = 0; i < q.ceniza.size(); i++) if (q.ceniza.get(i).es(Tipo.CRIATURA)) n = i; if (h >= 0 && n >= 0) { Carta k = q.ceniza.remove(n); q.zona[h] = nuevo(k); di("entra", p, h, p, h, 1, k.n.id()); } } else { quita(r, z, 2, -1, -1); if (!o.mano.isEmpty()) { Carta k = o.mano.remove(al(o.mano.size())); o.ceniza.add(k); di("pierde", r, -1, r, -1, 1, null); } } }
            default -> { }
        }
    }
    private void sube(int p, int z, int g, int a) { Ser x = j[p].zona[z]; if (x == null) return; mas(x, g, a); di(g < 0 ? "debil" : "sube", p, z, p, z, 0, null); }
    private void gira(int p, int z) { Ser x = j[p].zona[z]; x.guardia = !x.guardia; di("postura", p, z, p, z, 0, null); }

    // ------------------------------------------------------------------ el rival

    private double nota(int p) {
        Lado m = j[p], o = j[1 - p]; if (fin != null) return fin == p ? 999 : fin < 0 ? 0 : -999; double v = vale(m.vida) - vale(o.vida) + (m.mano.size() - o.mano.size()) * .9 + (m.pactos.size() - o.pactos.size()) * 1.1 + m.brasa * .02;
        for (int i = 0; i < ZONAS; i++) v += peso(p, i) - peso(1 - p, i); int gs = 0, fr = 0; for (int i = 0; i < ZONAS; i++) if (o.zona[i] != null) gs += golpeDe(1 - p, i); if (cuantas(p) == 0) fr = gs; return v - (fr >= m.vida ? 30 : fr * .5);
    }
    private static double vale(int v) { return v > 8 ? v * .55 : v * 1.1 - 4.4; }
    private double peso(int p, int i) { Ser x = j[p].zona[i]; if (x == null) return 0; int g = golpeDe(p, i), mx = 0; for (int z = 0; z < ZONAS; z++) if (j[1 - p].zona[z] != null) mx = Math.max(mx, golpeDe(1 - p, z)); double v = 1.2 + g * 1.05 + Math.min(x.a, 9) * .55 + x.t.size() * .35 + (x.manto ? 1 : 0) - x.marca * .6 - (x.quieta ? 1 : 0) + (x.mayor ? .5 : 0); if (!x.guardia && mx >= x.a) v -= 1.3 + g * .35; if (x.guardia) v -= g * .35; if (suelo.equals("lava") && !conviene("lava", x.t)) v -= .8; return v; }
    /** La proxima jugada del libro. No mira la mano, el mazo ni los pactos del otro. Nivel 0, 1 o 2. */
    public Accion piensa(int p, int nivel) {
        List<Accion> l = puede(p); if (l.isEmpty()) return null; if (l.size() == 1) return l.get(0); double ruido = nivel == 0 ? 2.6 : nivel == 1 ? .9 : .1; Contienda ve = copia(); ve.fuera = fuera; ve.j[1 - p].mano.clear(); ve.j[1 - p].pactos.clear(); ve.muda = true; Random q = new Random(s ^ turno * 31L ^ j[p].mano.size() * 7L ^ l.size());
        double base = ve.nota(p); Accion mejor = null; double mv = -1e9;
        for (Accion a : l) {
            double v; if (a.que == Que.TERMINA) v = base + (combate ? 0 : .02); else if (a.que == Que.COMBATE) v = base + .05 + (nivel == 0 ? 0 : ve.tras(p, a, 1) - base) * .9;
            else { v = ve.tras(p, a, nivel == 2 && (a.que == Que.OFRENDA || a.que == Que.ATACA || a.que == Que.ESCENARIO) ? 1 : 0); if (a.que == Que.PACTO) v += 1.2; if (a.que == Que.ESCENARIO) { v += .5; for (Ser x : j[p].zona) if (x != null && conviene(enMano(p, a.carta).n.id(), x.t)) v += .7; for (Carta k : j[p].mano) if (k.es(Tipo.CRIATURA) && conviene(enMano(p, a.carta).n.id(), k.t)) v += .4; } if (a.que == Que.OFRENDA) v -= .6; if (a.que == Que.CONJURA) v -= .1 + (RAPIDOS.contains(enMano(p, a.carta).n.id()) ? .4 : 0); if (a.que == Que.ATACA && j[1 - p].pactos.size() > 0) v -= a.a < 0 ? .5 : .15; }
            v += (q.nextDouble() - .5) * ruido; if (v > mv) { mv = v; mejor = a; }
        }
        return mejor;
    }
    /** Como queda despues de esa jugada, y si sigue, despues de la mejor siguiente. */
    private double tras(int p, Accion a, int mas) {
        Contienda e = copia(); e.fuera = fuera; e.muda = true; e.j[1 - p].mano.clear(); e.haz(p, a); int n = 0; while (e.espera != null && n++ < 3) e.haz(e.espera.quien, Accion.s(Que.PASA)); double v = e.nota(p); if (mas <= 0 || e.fin != null || e.toca != p) return v;
        for (Accion b : e.puede(p)) if (b.que != Que.TERMINA && b.que != Que.COMBATE) v = Math.max(v, e.tras(p, b, 0)); return v;
    }
    // ------------------------------------------------------------------ para mandarla

    /** Una carta que el otro no puede ver. */
    public static final Naipe TAPADA = new Naipe("", Tipo.PACTO, "", 0, 0, 0, "", "", "", "", false, false);
    private static void van(java.io.DataOutput o, List<Carta> l, boolean ve) throws java.io.IOException { o.writeByte(l.size()); for (Carta k : l) { o.writeShort(k.id); o.writeUTF(ve ? k.n.id() : ""); if (ve) o.writeUTF(String.join("+", k.t)); } }
    private static void vienen(java.io.DataInput i, List<Carta> l) throws java.io.IOException { for (int n = i.readByte(); n-- > 0; ) { int id = i.readShort(); String f = i.readUTF(); if (f.isEmpty()) { l.add(new Carta(TAPADA, List.of(), id)); continue; } String t = i.readUTF(); l.add(new Carta(Naipes.TODAS.getOrDefault(f, TAPADA), t.isEmpty() ? List.of() : List.of(t.split("\\+")), id)); } }
    /** Lo que puede ver ese jugador: del otro, ni la mano, ni el mazo, ni los pactos. */
    public void manda(java.io.DataOutput o, int ve) throws java.io.IOException {
        o.writeByte(turno); o.writeByte(toca); o.writeByte(primero); o.writeBoolean(combate); o.writeByte(fin == null ? -9 : fin); o.writeUTF(suelo); o.writeBoolean(fuera != null); if (fuera != null) van(o, List.of(fuera), true);
        o.writeBoolean(espera != null); if (espera != null) { o.writeByte(espera.quien); accion(o, espera.por); o.writeBoolean(espera.pacto); o.writeUTF(espera.usado == null ? "" : espera.usado.n.id()); }
        for (int p = 0; p < 2; p++) { Lado l = j[p]; van(o, l.mazo, false); van(o, l.mano, p == ve); van(o, l.pactos, p == ve); van(o, l.ceniza, true); o.writeByte(l.vida); o.writeByte(l.brasa); o.writeByte(l.turnos); o.writeByte(l.nuevos); o.writeUTF(l.sello == null ? "" : l.sello); o.writeByte((l.invoco ? 1 : 0) | (l.fundio ? 2 : 0) | (l.ofrecio ? 4 : 0) | (l.contesto ? 8 : 0));
            for (Ser x : l.zona) { o.writeBoolean(x != null); if (x == null) continue; o.writeShort(x.uid); o.writeUTF(x.f); o.writeUTF(String.join("+", x.t)); for (int v : new int[] {x.g, x.a, x.m, x.crece, x.turnos, x.marca, x.ataques, x.funde}) o.writeByte(v); o.writeByte((x.manto ? 1 : 0) | (x.guardia ? 2 : 0) | (x.movio ? 4 : 0) | (x.quieta ? 8 : 0) | (x.salta ? 16 : 0) | (x.doble ? 32 : 0) | (x.fiera ? 64 : 0)); o.writeBoolean(x.mayor); van(o, x.cartas, true); } }
    }
    public static Contienda recibe(java.io.DataInput i) throws java.io.IOException {
        Contienda e = new Contienda(); e.turno = i.readByte(); e.toca = i.readByte(); e.primero = i.readByte(); e.combate = i.readBoolean(); int f = i.readByte(); e.fin = f == -9 ? null : (Integer) f; e.suelo = i.readUTF(); if (i.readBoolean()) { List<Carta> l = new ArrayList<>(); vienen(i, l); e.fuera = l.get(0); }
        if (i.readBoolean()) { e.espera = new Espera(); e.espera.quien = i.readByte(); e.espera.por = accion(i); e.espera.pacto = i.readBoolean(); String u = i.readUTF(); e.espera.usado = u.isEmpty() ? null : new Carta(Naipes.TODAS.get(u), List.of(), 0); }
        for (int p = 0; p < 2; p++) { Lado l = e.j[p] = new Lado(); vienen(i, l.mazo); vienen(i, l.mano); vienen(i, l.pactos); vienen(i, l.ceniza); l.vida = i.readByte(); l.brasa = i.readByte(); l.turnos = i.readByte(); l.nuevos = i.readByte(); String s = i.readUTF(); l.sello = s.isEmpty() ? null : s; int b = i.readByte(); l.invoco = (b & 1) > 0; l.fundio = (b & 2) > 0; l.ofrecio = (b & 4) > 0; l.contesto = (b & 8) > 0;
            for (int z = 0; z < ZONAS; z++) if (i.readBoolean()) { Ser x = l.zona[z] = new Ser(); x.uid = i.readShort(); x.f = i.readUTF(); String t = i.readUTF(); x.t = t.isEmpty() ? List.of() : List.of(t.split("\\+")); x.g = i.readByte(); x.a = i.readByte(); x.m = i.readByte(); x.crece = i.readByte(); x.turnos = i.readByte(); x.marca = i.readByte(); x.ataques = i.readByte(); x.funde = i.readByte(); b = i.readByte(); x.manto = (b & 1) > 0; x.guardia = (b & 2) > 0; x.movio = (b & 4) > 0; x.quieta = (b & 8) > 0; x.salta = (b & 16) > 0; x.doble = (b & 32) > 0; x.fiera = (b & 64) > 0; x.mayor = i.readBoolean(); vienen(i, x.cartas); } }
        return e;
    }
    public static void accion(java.io.DataOutput o, Accion a) throws java.io.IOException { o.writeByte(a.que.ordinal()); o.writeShort(a.carta); o.writeByte(a.de); o.writeByte(a.lado); o.writeByte(a.a); o.writeBoolean(a.guardia); }
    public static Accion accion(java.io.DataInput i) throws java.io.IOException { return new Accion(Que.values()[Math.floorMod(i.readByte(), Que.values().length)], i.readShort(), i.readByte(), i.readByte(), i.readByte(), i.readBoolean()); }
    /** Lo que paso, contado para uno de los dos: un pacto del otro se ve boca abajo. */
    public static byte[] cuenta(List<Suceso> l, int ve) {
        try { var b = new java.io.ByteArrayOutputStream(); var o = new java.io.DataOutputStream(b); o.writeShort(l.size()); for (Suceso x : l) { o.writeUTF(x.que); o.writeByte(x.p); o.writeByte(x.zona); o.writeByte(x.lado); o.writeByte(x.a); o.writeByte(x.n); o.writeUTF(x.carta == null || x.que.equals("pone") && x.p != ve ? "" : x.carta); x.foto.manda(o, ve); } return b.toByteArray(); } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
    public static List<Suceso> escucha(byte[] q) { List<Suceso> l = new ArrayList<>(); try { var i = new java.io.DataInputStream(new java.io.ByteArrayInputStream(q)); for (int n = i.readShort(); n-- > 0; ) { String que = i.readUTF(); int p = i.readByte(), z = i.readByte(), la = i.readByte(), a = i.readByte(), v = i.readByte(); String c = i.readUTF(); l.add(new Suceso(que, p, z, la, a, v, c.isEmpty() ? null : c, recibe(i))); } } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); } return l; }
    /** Alguien se fue o se rindio. */
    public List<Suceso> rinde(int p) { if (fin != null) return List.of(); cuenta = new ArrayList<>(); espera = null; fin = 1 - p; di("fin", fin, -1, fin, -1, 1, null); return suelta(); }

    /** Cuantas cartas hay en total: nunca cambia. */
    public int cartas() { int n = fuera == null ? 0 : 1; for (Lado l : j) { n += l.mazo.size() + l.mano.size() + l.ceniza.size() + l.pactos.size(); for (Ser x : l.zona) if (x != null) n += x.cartas.size(); } return n; }
}
