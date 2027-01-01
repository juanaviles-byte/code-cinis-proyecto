package com.codecinis.core.guerra;

import java.io.*;
import java.util.*;

/**
 * Una batalla en el tablero. Sin Minecraft. Nueve por nueve, dos bandos, y los dos ordenan a la vez: nadie ve la orden del otro antes
 * de dar la suya. Cada pieza es un grupo de gente con tres fuerzas, sabe solo lo que alcanza a ver y necesita que le lleguen las provisiones.
 * Quien cae se retira herido: aqui no muere nadie.
 * Se pelea por tres puestos: quien tiene mas va sumando, y por eso quedarse quieto no alcanza.
 */
public final class Batalla {
    public static final int N = 9, TOPE = 16, META = 10, MIO = 0, SUYO = 1, VIDA = 3;
    public enum Suelo { LLANO, BOSQUE, RIO, PUENTE, ALTO, CASA; public boolean pasa() { return this != RIO; } /** Donde cuesta que lo saquen. */ public boolean cubre() { return this == BOSQUE || this == CASA; } }
    /** Va a buscar, aguanta donde quedo, o retrocede un paso para que el otro se pase de largo. */
    public enum Postura { ATACA, SOSTIENE, CEDE }
    /** El orden se guarda. @param paso cuanto avanza @param golpe cuanto pega @param firme cuanto aguanta @param vale para medir quien va ganando */
    public enum Cual {
        PEON(1, 2.1, 1.3, 1), TORRE(2, 3, 2.9, 3), ALFIL(2, 1.3, .6, 2), CABALLO(2, 3.3, 1.7, 2.6), DAMA(3, 4.6, 2.6, 5), REY(1, 1.6, 1.4, 4);
        public final int paso; final double golpe, firme; public final double vale; Cual(int p, double g, double f, double v) { paso = p; golpe = g; firme = f; vale = v; }
        public String clave() { return name().toLowerCase(Locale.ROOT); } public int alcanza() { return this == ALFIL ? 2 : 1; }
    }
    public enum Que { MUEVE, HIERE, RESISTE, CEDE, CAE, CORTADA, LLEGA, TOMA, FIN }
    /** Algo que paso en la jornada, en orden. @param a quien lo hizo @param b a quien, o −1 @param x donde quedo */
    public record Suceso(Que que, int a, int b, int x, int y) { }
    /** Lo que se puede suponer mirando, nunca lo que el otro ordeno. {@code a}: quien lo hace pensar; {@code b}: por quien iria. */
    public record Sospecha(String que, int a, int b, boolean clara) { }

    public static final class Pieza {
        public final int id, lado; public final Cual es; public int x, y, vida = VIDA; public Postura postura = Postura.ATACA; /** Donde se le ordeno ir. */ public int ax, ay; /** Donde estaba antes de la ultima jornada. */ public int dx, dy;
        /** Jornadas sin que le llegue nada. */ public int sin; /** Donde lo vio por ultima vez el otro bando y hace cuanto; −1 si nunca. */ public int vx = -1, vy = -1, hace = -1; /** Se paso de largo persiguiendo. */ boolean pasado;
        Pieza(int id, int lado, Cual es, int x, int y) { this.id = id; this.lado = lado; this.es = es; this.x = ax = dx = x; this.y = ay = dy = y; }
        public boolean vive() { return vida > 0; } public boolean cortada() { return sin >= 2; }
    }

    public final Suelo[][] suelo = new Suelo[N][N]; public final List<Pieza> son = new ArrayList<>(); public int jornada; /** −1 mientras sigue; el que gano. */ public int gano = -1; public String por = "";
    /** Un lugar por el que vale la pena moverse. {@code dueno} −1: todavia de nadie. */ public static final class Puesto { public final int x, y; public int dueno = -1; Puesto(int x, int y) { this.x = x; this.y = y; } }
    public final List<Puesto> puestos = new ArrayList<>(); /** Lo que lleva sumado cada uno. */ public final int[] lleva = new int[2];
    /** De quien es el lugar: si llegan iguales al final, es suyo. */ public int defiende = MIO; /** De que manera pelea el otro. */ public Estratega.Manera manera = Estratega.Manera.DIRECTA; public double torpe; public final double[] parte = new double[2];

    public Batalla() { for (Suelo[] f : suelo) Arrays.fill(f, Suelo.LLANO); }

    // ---------------------------------------------------------------- armar

    /** {@code MIO} abajo, en las filas 0 y 1; {@code SUYO} arriba. El rey al medio y atras, los peones adelante. */
    public void pon(int lado, List<Cual> l, Random r) {
        int atras = lado == MIO ? 0 : N - 1, ade = lado == MIO ? 1 : N - 2; coloca(lado, Cual.REY, atras, r, 4); List<Cual> q = new ArrayList<>(l); q.sort(Comparator.comparingDouble(c -> -c.vale)); int[] cerca = {4, 3, 5, 2, 6, 1, 7, 0, 8}, lados = {2, 6, 1, 7, 0, 8, 3, 5, 4};
        for (Cual c : q) coloca(lado, c, c == Cual.PEON ? ade : atras, r, c == Cual.CABALLO || c == Cual.TORRE ? lados : cerca); parte[lado] = fuerza(lado);
    }
    private void coloca(int lado, Cual c, int fila, Random r, int... orden) {
        int[] f = {fila, lado == MIO ? 1 : N - 2, lado == MIO ? 0 : N - 1, lado == MIO ? 2 : N - 3}; for (int y : f) { int[] o = orden.length == 1 ? new int[] {4, 3, 5, 2, 6, 1, 7, 0, 8} : orden; for (int x : o) if (suelo[y][x].pasa() && en(x, y) == null) { son.add(new Pieza(son.size(), lado, c, x, y)); return; } }
    }
    /** Tres, a lo ancho del medio, donde se pueda estar de pie. */
    public void plantaPuestos(Random r) { puestos.clear(); int[][] zona = {{0, 2}, {3, 5}, {6, 8}}; for (int[] z : zona) { List<int[]> l = new ArrayList<>(); for (int y = 3; y <= 5; y++) for (int x = z[0]; x <= z[1]; x++) if (suelo[y][x] != Suelo.RIO && suelo[y][x] != Suelo.PUENTE) l.add(new int[] {x, y}); int[] c = l.isEmpty() ? new int[] {(z[0] + z[1]) / 2, 4} : l.get(r.nextInt(l.size())); if (!suelo[c[1]][c[0]].pasa()) suelo[c[1]][c[0]] = Suelo.PUENTE; puestos.add(new Puesto(c[0], c[1])); } }
    public Puesto puesto(int x, int y) { for (Puesto q : puestos) if (q.x == x && q.y == y) return q; return null; }
    public int tiene(int lado) { int n = 0; for (Puesto q : puestos) if (q.dueno == lado) n++; return n; }
    /** Lo que vale lo que queda en pie, sin contar al rey. */
    /** Con menos de esto de lo que trajeron, se van. */ public static final double RETIRA = .42;
    public double fuerza(int lado) { double s = 0; for (Pieza p : son) if (p.lado == lado && p.vive() && p.es != Cual.REY) s += p.es.vale * (.4 + .2 * p.vida); return s; }
    public Pieza en(int x, int y) { for (Pieza p : son) if (p.vive() && p.x == x && p.y == y) return p; return null; }
    public Pieza rey(int lado) { for (Pieza p : son) if (p.lado == lado && p.es == Cual.REY) return p; return null; }
    public Pieza de(int id) { return id >= 0 && id < son.size() ? son.get(id) : null; }
    /** Si un rio parte el tablero entero, siempre queda por donde pasar. */
    public void abrePaso(Random r) { while (!llega()) { List<int[]> l = new ArrayList<>(); for (int y = 1; y < N - 1; y++) for (int x = 0; x < N; x++) if (suelo[y][x] == Suelo.RIO) l.add(new int[] {x, y}); if (l.isEmpty()) return; int c = l.get(r.nextInt(l.size()))[0]; for (int y = 0; y < N; y++) if (suelo[y][c] == Suelo.RIO) suelo[y][c] = Suelo.PUENTE; } }
    private boolean llega() { boolean[][] v = new boolean[N][N]; Deque<int[]> q = new ArrayDeque<>(); for (int x = 0; x < N; x++) if (suelo[1][x].pasa()) { v[1][x] = true; q.add(new int[] {x, 1}); } while (!q.isEmpty()) { int[] c = q.poll(); if (c[1] == N - 2) return true; for (int[] d : REC) { int x = c[0] + d[0], y = c[1] + d[1]; if (cabe(x, y) && !v[y][x] && suelo[y][x].pasa()) { v[y][x] = true; q.add(new int[] {x, y}); } } } return false; }

    // ---------------------------------------------------------------- mover

    static final int[][] REC = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}, DIA = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}, L = {{1, 2}, {2, 1}, {-1, 2}, {-2, 1}, {1, -2}, {2, -1}, {-1, -2}, {-2, -1}};
    public static boolean cabe(int x, int y) { return x >= 0 && y >= 0 && x < N && y < N; }
    public static int lejos(int x, int y, int a, int b) { return Math.max(Math.abs(x - a), Math.abs(y - b)); }
    private static boolean va(Cual c, int[] d) { boolean dia = d[0] != 0 && d[1] != 0; return switch (c) { case TORRE -> !dia; case ALFIL -> dia; default -> true; }; }
    /**
     * Donde puede ir, segun lo que sabe su bando: a quien no ve, no lo cuenta. Los propios no estorban si ya tienen orden de irse.
     * El caballo salta por encima de todos y cruza el rio; el bosque detiene a cualquiera.
     */
    public List<int[]> puede(Pieza p) {
        List<int[]> l = new ArrayList<>(); l.add(new int[] {p.x, p.y}); if (p.es == Cual.CABALLO) { for (int[] d : L) if (libre(p, p.x + d[0], p.y + d[1])) l.add(new int[] {p.x + d[0], p.y + d[1]}); for (int[] d : REC) if (libre(p, p.x + d[0], p.y + d[1])) l.add(new int[] {p.x + d[0], p.y + d[1]}); return l; }
        for (int[] d : todas()) { if (!va(p.es, d)) continue; for (int k = 1; k <= p.es.paso; k++) { int x = p.x + d[0] * k, y = p.y + d[1] * k; if (!libre(p, x, y)) break; l.add(new int[] {x, y}); if (suelo[y][x] == Suelo.BOSQUE) break; } }
        // Torre y alfil dan un paso corto para donde quieran: nadie queda atrapado por su forma.
        if (p.es == Cual.TORRE || p.es == Cual.ALFIL) for (int[] d : todas()) if (!va(p.es, d) && libre(p, p.x + d[0], p.y + d[1])) l.add(new int[] {p.x + d[0], p.y + d[1]}); return l;
    }
    private static final int[][] TODAS = {REC[0], REC[1], REC[2], REC[3], DIA[0], DIA[1], DIA[2], DIA[3]}; static int[][] todas() { return TODAS; }
    private boolean libre(Pieza p, int x, int y) { if (!cabe(x, y) || !suelo[y][x].pasa()) return false; Pieza q = en(x, y); return q == null || q == p || (q.lado == p.lado ? q.ax != q.x || q.ay != q.y : !ve(p.lado, q)); }
    /** Lo ordena. Falso si no puede ir ahi. */
    public boolean ordena(Pieza p, int x, int y, Postura q) { if (!p.vive() || gano >= 0) return false; for (Pieza o : son) if (o != p && o.vive() && o.lado == p.lado && o.ax == x && o.ay == y) return false; for (int[] c : puede(p)) if (c[0] == x && c[1] == y) { p.ax = x; p.ay = y; p.postura = q; return true; } return false; }

    // ---------------------------------------------------------------- ver

    /** Desde un alto se ve mas; a quien esta en el bosque, solo de cerca. */
    private int ojo(Pieza p) { return (suelo[p.y][p.x] == Suelo.ALTO ? 4 : 3) + (p.es == Cual.CABALLO ? 1 : 0); }
    public boolean ve(int lado, Pieza q) { if (q.lado == lado) return true; for (Pieza p : son) if (p.lado == lado && p.vive() && lejos(p.x, p.y, q.x, q.y) <= (suelo[q.y][q.x].cubre() ? 2 : ojo(p))) return true; return false; }
    public boolean ve(int lado, int x, int y) { for (Pieza p : son) if (p.lado == lado && p.vive() && lejos(p.x, p.y, x, y) <= (suelo[y][x].cubre() ? 2 : ojo(p))) return true; return false; }
    private void mira() { for (Pieza q : son) { if (!q.vive()) continue; if (ve(1 - q.lado, q)) { q.vx = q.x; q.vy = q.y; q.hace = 0; } else if (q.hace >= 0) q.hace++; } }
    public void empieza() { mira(); }

    // ---------------------------------------------------------------- pelear

    /** Cuanto se le nota a {@code p} contra {@code q}: de 0 a 1, que tan probable es que le quite una fuerza en esta jornada. */
    public double probable(Pieza p, Pieza q) {
        double f = p.es.golpe * (.64 + .12 * p.vida); if (p.cortada()) f *= .7; if (p.postura == Postura.SOSTIENE) f -= .5; int am = 0; boolean flanco = false;
        for (Pieza o : son) if (o != p && o.lado == p.lado && o.vive() && lejos(o.x, o.y, q.x, q.y) <= o.es.alcanza()) { am++; if ((o.x - q.x) * (p.x - q.x) + (o.y - q.y) * (p.y - q.y) < 0) flanco = true; } f += Math.min(1.6, .8 * am) + (flanco ? 1.6 : 0);
        double d = q.es.firme * (q.cortada() ? .7 : 1) + (q.postura == Postura.SOSTIENE && !q.pasado ? 1.1 : 0) + (suelo[q.y][q.x].cubre() ? .9 : suelo[q.y][q.x] == Suelo.ALTO && suelo[p.y][p.x] != Suelo.ALTO ? 1.1 : suelo[q.y][q.x] == Suelo.PUENTE ? -.6 : 0) - (q.pasado ? 1.6 : 0); int ap = 0; for (Pieza o : son) if (o != q && o.lado == q.lado && o.vive() && lejos(o.x, o.y, q.x, q.y) <= 1) ap++; d += Math.min(1, .4 * ap);
        // Cada una tiene a quien le gana: el caballo al arquero, el arquero a la torre, el peon y la torre al caballo.
        if (p.es == Cual.CABALLO && q.es == Cual.ALFIL) f += 2; if (p.es == Cual.ALFIL && q.es == Cual.TORRE) f += 1.4; if (q.es == Cual.CABALLO && (p.es == Cual.PEON || p.es == Cual.TORRE)) f += 1.3; if (p.es == Cual.ALFIL && lejos(p.x, p.y, q.x, q.y) == 1) f -= .8;
        return Math.max(.05, Math.min(.9, .15 + .13 * (f - d)));
    }
    /** A quien le conviene pegarle desde donde esta, o nulo. */
    public Pieza blanco(Pieza p) { Pieza m = null; double de = 0; for (Pieza q : son) if (q.vive() && q.lado != p.lado && lejos(p.x, p.y, q.x, q.y) <= p.es.alcanza()) { double v = probable(p, q) * q.es.vale * (1.6 - .2 * q.vida); if (v > de) { de = v; m = q; } } return m; }

    /** Pasa una jornada: todos se mueven a la vez, se encuentran, y se ve que quedo. */
    public List<Suceso> pasa(Random r) {
        List<Suceso> l = new ArrayList<>(); if (gano >= 0) return l; jornada++; List<Pieza> v = new ArrayList<>(); for (Pieza p : son) { p.pasado = false; p.dx = p.x; p.dy = p.y; if (p.vive()) v.add(p); }
        // Se mueven de a pasos, los mas rapidos primero. Si dos quieren la misma casilla, llega uno; el otro queda al lado.
        Collections.shuffle(v, r); v.sort(Comparator.comparingInt(p -> -p.es.paso)); for (int vuelta = 0; vuelta < 2; vuelta++) for (Pieza p : v) if (p.x != p.ax || p.y != p.ay) camina(p);
        for (Pieza p : v) if (p.x != p.dx || p.y != p.dy) l.add(new Suceso(Que.MUEVE, p.id, -1, p.x, p.y));
        // Quien cede no espera el golpe: se va un paso hacia los suyos, y el que venia queda estirado.
        for (Pieza p : v) if (p.postura == Postura.CEDE) { Pieza q = encima(p); if (q == null) continue; int[] a = atras(p); if (a == null) continue; p.x = a[0]; p.y = a[1]; for (Pieza o : v) if (o.lado != p.lado && o.postura == Postura.ATACA && lejos(o.x, o.y, p.x, p.y) <= 2) o.pasado = true; l.add(new Suceso(Que.CEDE, p.id, q.id, p.x, p.y)); }
        // Los golpes tambien son a la vez: caer no salva a nadie del suyo.
        Map<Pieza, Integer> quita = new LinkedHashMap<>(); for (Pieza p : v) { Pieza q = blanco(p); if (q == null || p.postura == Postura.CEDE && r.nextInt(3) != 0) continue; boolean da = r.nextDouble() < probable(p, q); if (da) quita.merge(q, 1, Integer::sum); l.add(new Suceso(da ? Que.HIERE : Que.RESISTE, p.id, q.id, q.x, q.y)); }
        quita.forEach((q, n) -> { q.vida = Math.max(0, q.vida - Math.min(2, n)); if (q.vida == 0) l.add(new Suceso(Que.CAE, q.id, -1, q.x, q.y)); });
        abastece(l); for (Pieza p : son) { p.ax = p.x; p.ay = p.y; } toma(l); mira(); fin(l); return l;
    }
    /** Se toma parandose encima, y sigue siendo suyo aunque se vaya, hasta que lo pise el otro. */
    private void toma(List<Suceso> l) { for (Puesto q : puestos) { Pieza p = en(q.x, q.y); if (p != null && p.es != Cual.REY && q.dueno != p.lado) { q.dueno = p.lado; l.add(new Suceso(Que.TOMA, p.id, puestos.indexOf(q), q.x, q.y)); } } int d = tiene(MIO) - tiene(SUYO); if (d != 0) lleva[d > 0 ? MIO : SUYO] += Math.abs(d); }
    private void camina(Pieza p) {
        if (p.es == Cual.CABALLO) { if (en(p.ax, p.ay) == null) { p.x = p.ax; p.y = p.ay; } return; } int sx = Integer.signum(p.ax - p.x), sy = Integer.signum(p.ay - p.y); for (int k = 0; k < p.es.paso && (p.x != p.ax || p.y != p.ay); k++) { int x = p.x + sx, y = p.y + sy; if (!cabe(x, y) || !suelo[y][x].pasa() || en(x, y) != null) return; p.x = x; p.y = y; }
    }
    private Pieza encima(Pieza p) { for (Pieza q : son) if (q.vive() && q.lado != p.lado && lejos(p.x, p.y, q.x, q.y) == 1) return q; return null; }
    private int[] atras(Pieza p) { Pieza k = rey(p.lado); int[] m = null; double de = -1e9; for (int[] d : todas()) { int x = p.x + d[0], y = p.y + d[1]; if (!cabe(x, y) || !suelo[y][x].pasa() || en(x, y) != null) continue; double s = 0; for (Pieza q : son) if (q.vive() && q.lado != p.lado) s += Math.min(3, lejos(x, y, q.x, q.y)); s = s * 2 - (k == null ? 0 : lejos(x, y, k.x, k.y)); if (s > de) { de = s; m = new int[] {x, y}; } } return m; }

    /** Desde el rey salen las provisiones, por donde no haya un enemigo encima. A quien no le llegan dos jornadas seguidas pelea peor. */
    private void abastece(List<Suceso> l) {
        for (int lado = 0; lado < 2; lado++) { boolean[][] v = ruta(lado); for (Pieza p : son) if (p.lado == lado && p.vive()) { boolean antes = p.cortada(); p.sin = v[p.y][p.x] ? 0 : p.sin + 1; if (!antes && p.cortada()) l.add(new Suceso(Que.CORTADA, p.id, -1, p.x, p.y)); else if (antes && !p.cortada()) l.add(new Suceso(Que.LLEGA, p.id, -1, p.x, p.y)); } }
    }
    /** Hasta donde llegan las de ese bando. */
    public boolean[][] ruta(int lado) {
        boolean[][] v = new boolean[N][N], no = new boolean[N][N]; Pieza k = rey(lado); if (k == null || !k.vive()) return v; for (Pieza q : son) if (q.vive() && q.lado != lado && q.es != Cual.REY) for (int[] d : REC) if (cabe(q.x + d[0], q.y + d[1])) no[q.y + d[1]][q.x + d[0]] = true; for (Pieza p : son) if (p.vive() && p.lado == lado) no[p.y][p.x] = false; for (Pieza q : son) if (q.vive() && q.lado != lado) no[q.y][q.x] = true;
        Deque<int[]> c = new ArrayDeque<>(); c.add(new int[] {k.x, k.y}); v[k.y][k.x] = true; while (!c.isEmpty()) { int[] a = c.poll(); for (int[] d : todas()) { int x = a[0] + d[0], y = a[1] + d[1]; if (!cabe(x, y) || v[y][x] || no[y][x] || !suelo[y][x].pasa()) continue; v[y][x] = true; c.add(new int[] {x, y}); } } return v;
    }
    /** Nadie pelea hasta el ultimo: con menos de la mitad, o sin su rey, se retiran. */
    private void fin(List<Suceso> l) {
        boolean[] cae = new boolean[2]; String[] como = {"", ""}; for (int i = 0; i < 2; i++) { Pieza k = rey(i); if (k != null && !k.vive()) { cae[i] = true; como[i] = "rey"; } else if (fuerza(i) < parte[i] * RETIRA) { cae[i] = true; como[i] = "retira"; } }
        if (cae[0] && cae[1]) { gano = fuerza(MIO) >= fuerza(SUYO) ? MIO : SUYO; por = "apenas"; } else if (cae[0] || cae[1]) { gano = cae[0] ? SUYO : MIO; por = como[1 - gano]; } else if (lleva[0] >= META || lleva[1] >= META) { gano = lleva[0] >= META ? MIO : SUYO; por = "puestos"; } else if (jornada >= TOPE) { gano = lleva[0] == lleva[1] ? defiende : lleva[0] > lleva[1] ? MIO : SUYO; por = "tiempo"; } if (gano >= 0) l.add(new Suceso(Que.FIN, -1, -1, gano, 0));
    }

    /** Un golpe de alguien que no esta en el tablero: un jugador que se metio a pelear a pie. */
    public boolean desdeAfuera(Pieza q) { if (gano >= 0 || !q.vive() || q.es == Cual.REY && q.vida == 1) return false; q.vida--; List<Suceso> l = new ArrayList<>(); fin(l); return true; }

    // ---------------------------------------------------------------- suponer

    /** Hasta dos cosas que se pueden pensar con lo que se vio moverse. Ninguna es segura. */
    public List<Sospecha> sospecha(int lado) {
        List<Sospecha> l = new ArrayList<>(); List<Pieza> v = new ArrayList<>(); for (Pieza q : son) if (q.lado != lado && q.vive() && q.hace == 0) v.add(q); if (v.isEmpty()) return l; int izq = 0, der = 0, va = 0, sale = 0; Pieza ei = null, ed = null; for (Pieza q : v) { if (q.x <= 2) { izq++; ei = q; } if (q.x >= 6) { der++; ed = q; } int de = cerca(lado, q.dx, q.dy), a = cerca(lado, q.x, q.y); if (a < de) va++; else if (a > de) sale++; }
        if (sale >= 2 && sale > va) l.add(new Sospecha("finta", v.get(0).id, -1, false)); else if (izq > 0 && der > 0 && v.size() - izq - der <= 1 && ei != null) l.add(new Sospecha("pinza", ei.id, ed.id, izq > 1 && der > 1)); else for (Pieza q : v) { int n = 0; for (Pieza o : v) if (o != q && lejos(o.x, o.y, q.x, q.y) <= 1) n++; if (n >= 2) { l.add(new Sospecha("junta", q.id, -1, n > 2)); break; } }
        Pieza mq = null, mp = null; double de = 0; for (Pieza q : v) { if (q.x == q.dx && q.y == q.dy) continue; for (Pieza p : son) if (p.lado == lado && p.vive()) { int antes = lejos(q.dx, q.dy, p.x, p.y), ya = lejos(q.x, q.y, p.x, p.y); double s = (antes - ya) * (p.es.vale + 1) / (ya + .5); if (s > de) { de = s; mq = q; mp = p; } } } if (mq != null) l.add(new Sospecha("busca", mq.id, mp.id, lejos(mq.x, mq.y, mp.x, mp.y) <= 2)); return l.size() > 2 ? l.subList(0, 2) : l;
    }
    private int cerca(int lado, int x, int y) { int m = 99; for (Pieza p : son) if (p.lado == lado && p.vive()) m = Math.min(m, lejos(p.x, p.y, x, y)); return m; }

    /** Lo que ve un bando, y nada mas: a quien no ve lo deja donde lo vio por ultima vez, y a quien nunca vio no lo cuenta. */
    public Batalla paraVer(int lado) {
        Batalla q = lee(escribe()); q.manera = Estratega.Manera.DIRECTA; q.torpe = 0; q.parte[1 - lado] = 0;
        for (int i = 0; i < son.size(); i++) { Pieza p = son.get(i); if (p.lado == lado || p.vive() && ve(lado, p)) continue; Pieza v = q.son.get(i); boolean sombra = p.vive() && p.hace > 0 && p.hace < 5 && !ve(lado, p.vx, p.vy); if (sombra) { v.x = v.ax = v.dx = p.vx; v.y = v.ay = v.dy = p.vy; v.postura = Postura.ATACA; v.sin = 0; } else { Pieza n = new Pieza(i, p.lado, Cual.PEON, 0, 0); n.vida = 0; q.son.set(i, n); } }
        for (Pieza p : q.son) if (p.lado != lado) { p.ax = p.x; p.ay = p.y; p.postura = Postura.ATACA; } return q;
    }
    /** De lo que paso, lo que ese bando pudo ver. */
    public List<Suceso> paraVer(int lado, List<Suceso> l) { List<Suceso> r = new ArrayList<>(); for (Suceso s : l) { Pieza a = de(s.a), b = s.que == Que.TOMA ? null : de(s.b); if (a == null || a.lado == lado || b != null && b.lado == lado || ve(lado, a) || s.que == Que.TOMA) r.add(s); } return r; }

    // ---------------------------------------------------------------- guardar

    private static final int VERSION = 1;
    public byte[] escribe() {
        try { var b = new ByteArrayOutputStream(); var o = new DataOutputStream(b); o.writeByte(VERSION); for (Suelo[] f : suelo) for (Suelo s : f) o.writeByte(s.ordinal()); o.writeByte(jornada); o.writeByte(gano); o.writeUTF(por); o.writeByte(defiende); o.writeByte(manera.ordinal()); o.writeDouble(torpe); o.writeDouble(parte[0]); o.writeDouble(parte[1]); o.writeByte(lleva[0]); o.writeByte(lleva[1]); o.writeByte(puestos.size()); for (Puesto q : puestos) { o.writeByte(q.x); o.writeByte(q.y); o.writeByte(q.dueno); } o.writeByte(son.size());
            for (Pieza p : son) { for (int n : new int[] {p.lado, p.es.ordinal(), p.x, p.y, p.vida, p.postura.ordinal(), p.ax, p.ay, p.dx, p.dy, p.sin, p.vx, p.vy, p.hace}) o.writeByte(n); } return b.toByteArray(); } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    /** Roto o de una version mas nueva: nulo, y se guarda tal como estaba. */
    public static Batalla lee(byte[] b) {
        try { var i = new DataInputStream(new ByteArrayInputStream(b)); if (i.readByte() != VERSION) return null; Batalla q = new Batalla(); for (Suelo[] f : q.suelo) for (int k = 0; k < N; k++) f[k] = Suelo.values()[i.readByte()]; q.jornada = i.readByte(); q.gano = i.readByte(); q.por = i.readUTF(); q.defiende = i.readByte(); q.manera = Estratega.Manera.values()[i.readByte()]; q.torpe = i.readDouble(); q.parte[0] = i.readDouble(); q.parte[1] = i.readDouble(); q.lleva[0] = i.readByte(); q.lleva[1] = i.readByte(); for (int k = i.readByte(); k > 0; k--) { Puesto u = new Puesto(i.readByte(), i.readByte()); u.dueno = i.readByte(); q.puestos.add(u); } int n = i.readByte();
            for (int k = 0; k < n; k++) { int lado = i.readByte(); Cual c = Cual.values()[i.readByte()]; Pieza p = new Pieza(k, lado, c, i.readByte(), i.readByte()); p.vida = i.readByte(); p.postura = Postura.values()[i.readByte()]; p.ax = i.readByte(); p.ay = i.readByte(); p.dx = i.readByte(); p.dy = i.readByte(); p.sin = i.readByte(); p.vx = i.readByte(); p.vy = i.readByte(); p.hace = i.readByte(); q.son.add(p); } return q; } catch (IOException | RuntimeException e) { return null; }
    }
}
