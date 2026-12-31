package com.codecinis.core.guerra;

import static com.codecinis.core.guerra.Batalla.*;

import java.util.*;

/**
 * Quien manda al otro bando. Sin Minecraft. Ordena con lo mismo que tendria un jugador: lo que sus piezas ven y donde vio a los demas
 * por ultima vez. Tiene una manera de pelear, y se equivoca tanto como diga {@code torpe}.
 */
public final class Estratega {
    /** De frente; por los dos costados; esperando que se acerquen; o mostrandose debil para que lo persigan. */
    public enum Manera { DIRECTA, PINZA, CAUTA, FINTA; public String clave() { return name().toLowerCase(Locale.ROOT); } }
    private Estratega() { }

    public static void ordena(Batalla b, int lado, Manera m, double torpe, Random r) {
        List<Pieza> mias = new ArrayList<>(); for (Pieza p : b.son) if (p.lado == lado && p.vive()) mias.add(p); mias.sort(Comparator.comparingDouble(p -> -p.es.vale)); Set<Integer> tomadas = new HashSet<>(); boolean ataca = b.defiende != lado; double yo = b.fuerza(lado) / Math.max(1, b.parte[lado]), el = b.fuerza(1 - lado) / Math.max(1, b.parte[1 - lado]);
        for (Pieza p : mias) { int[] mejor = {p.x, p.y}; double de = -1e9; for (int[] c : b.puede(p)) { if (tomadas.contains(c[1] * N + c[0])) continue; double v = vale(b, p, c[0], c[1], m, ataca) + r.nextGaussian() * (.06 + torpe); if (v > de) { de = v; mejor = c; } } tomadas.add(mejor[1] * N + mejor[0]); p.ax = mejor[0]; p.ay = mejor[1]; p.postura = postura(b, p, m, ataca, yo - el, r); }
    }
    private static int[] donde(Batalla b, int lado, Pieza q) { return b.ve(lado, q) ? new int[] {q.x, q.y, 0} : q.hace >= 0 && q.hace < 4 ? new int[] {q.vx, q.vy, q.hace} : null; }
    private static double vale(Batalla b, Pieza p, int x, int y, Manera m, boolean ataca) {
        int ox = p.x, oy = p.y, meta = p.lado == MIO ? N - 1 : 0; p.x = x; p.y = y; double pega = 0, riesgo = 0, cerca = 99; int px = 4, py = meta; Pieza k = b.rey(1 - p.lado), mio = b.rey(p.lado); boolean rey = p.es == Cual.REY;
        for (Pieza q : b.son) { if (q.lado == p.lado || !q.vive()) continue; int[] d = donde(b, p.lado, q); if (d == null) continue; double duda = 1 - .22 * d[2]; int l = lejos(x, y, d[0], d[1]); if (l <= p.es.alcanza() && d[2] == 0) pega = Math.max(pega, b.probable(p, q) * q.es.vale * (1.6 - .2 * q.vida)); if (l <= q.es.alcanza() + q.es.paso) riesgo += b.probable(q, p) * (l <= q.es.alcanza() ? 1 : .55) * duda; if (l < cerca) cerca = l; if (q == k) { px = d[0]; py = d[1]; } }
        int am = 0; for (Pieza o : b.son) if (o != p && o.lado == p.lado && o.vive() && lejos(o.ax, o.ay, x, y) <= 2) am++; p.x = ox; p.y = oy;
        double s = pega * (ataca ? 2.6 : 2.2) - riesgo * p.es.vale * (rey ? 2 : ataca ? .5 : .6) * (1.35 - .12 * p.vida) + .18 * Math.min(3, am) + (b.suelo[y][x].cubre() || b.suelo[y][x] == Suelo.ALTO ? .22 : 0) - (b.suelo[y][x] == Suelo.PUENTE ? .15 : 0); if (rey) return s - .25 * Math.abs(y - (p.lado == MIO ? 0 : N - 1)) - .1 * lejos(x, y, ox, oy);
        double prisa = (ataca ? .16 + .012 * b.jornada : .03) * (m == Manera.CAUTA && b.jornada < 7 ? .3 : 1); boolean costado = m == Manera.PINZA && (p.es == Cual.CABALLO || p.es == Cual.DAMA || p.id % 3 == 0);
        if (costado && Math.abs(y - meta) > 2) { int cx = p.id % 2 == 0 ? 0 : 8; s -= .13 * Math.abs(x - cx) + prisa * Math.abs(y - meta) * .7; } else s -= prisa * lejos(x, y, px, py); if (m == Manera.FINTA && b.jornada % 5 >= 3 && b.jornada < 14) s += .2 * Math.abs(y - meta); if (!ataca && mio != null) s -= .1 * Math.max(0, lejos(x, y, mio.x, mio.y) - 3); if (cerca < 99 && ataca) s -= .05 * cerca;
        // Los puestos: parado encima de uno que no es suyo, suma ya; en camino al mas cercano que falta, un poco.
        Puesto q0 = b.puesto(x, y); if (q0 != null) s += q0.dueno != p.lado ? 1.5 : .35; int falta = 99; for (Puesto q : b.puestos) if (q.dueno != p.lado) { int l = lejos(x, y, q.x, q.y), otros = 0; for (Pieza o : b.son) if (o != p && o.lado == p.lado && o.vive() && lejos(o.ax, o.ay, q.x, q.y) < l) otros++; falta = Math.min(falta, l + otros); } if (falta < 99) s -= .17 * falta * (m == Manera.CAUTA ? .8 : 1); return s;
    }
    private static Postura postura(Batalla b, Pieza p, Manera m, boolean ataca, double ventaja, Random r) {
        double peligro = 0; int ox = p.x, oy = p.y; p.x = p.ax; p.y = p.ay; int al = 0; for (Pieza q : b.son) if (q.lado != p.lado && q.vive() && b.ve(p.lado, q) && lejos(q.x, q.y, p.x, p.y) <= q.es.alcanza() + 1) { peligro += b.probable(q, p); al++; } p.x = ox; p.y = oy;
        if (al == 0) return ataca ? Postura.ATACA : Postura.SOSTIENE; if (p.vida == 1 && peligro > .5 || m == Manera.FINTA && p.es != Cual.TORRE && r.nextInt(3) == 0) return Postura.CEDE; if (p.es == Cual.TORRE || p.es == Cual.REY || !ataca && ventaja > .1 || al >= 2 && peligro > .8) return Postura.SOSTIENE; return Postura.ATACA;
    }

    // ---------------------------------------------------------------- con quien se cuenta

    /** En que orden se suma gente. */ private static final Cual[] LEVA = {Cual.PEON, Cual.TORRE, Cual.PEON, Cual.ALFIL, Cual.CABALLO, Cual.PEON, Cual.DAMA, Cual.PEON, Cual.TORRE};
    /**
     * Quienes salen por una aldea. Siempre alcanza para defenderse.
     * @param rango de 0 a 4, cuanta gente sabe llevar @param grado de 0 a 4, cuanto lo respaldan @param cuidada de 0 a 3, como esta la seguridad @param heridos los que todavia no vuelven
     */
    public static List<Cual> leva(int rango, int grado, int cuidada, Collection<Cual> heridos) {
        int n = Math.max(4, Math.min(LEVA.length, 4 + (rango + 1) / 2 + grado / 2 + (cuidada >= 2 ? 1 : 0))); List<Cual> l = new ArrayList<>(Arrays.asList(LEVA).subList(0, n)); for (Cual h : heridos) if (l.size() > 3) l.remove(h); return l;
    }
    /** Los que vienen: distintos cada vez, y con una fuerza parecida a la que los espera. @param cuanto 1 es parejo */
    public static List<Cual> vienen(List<Cual> contra, double cuanto, Random r) {
        double b = 0; for (Cual c : contra) b += c.vale; b *= cuanto; List<Cual> l = new ArrayList<>(List.of(Cual.PEON, Cual.PEON)); b -= 2; Cual[] hay = {Cual.PEON, Cual.PEON, Cual.PEON, Cual.ALFIL, Cual.ALFIL, Cual.CABALLO, Cual.CABALLO, Cual.TORRE, Cual.TORRE, Cual.DAMA}; boolean dama = false;
        for (int i = 0; i < 40 && b >= .8 && l.size() < 9; i++) { Cual c = hay[r.nextInt(hay.length)]; if (c.vale > b + .4 || c == Cual.DAMA && (dama || !contra.contains(Cual.DAMA) && contra.size() < 6)) continue; dama |= c == Cual.DAMA; l.add(c); b -= c.vale; } return l;
    }
}
