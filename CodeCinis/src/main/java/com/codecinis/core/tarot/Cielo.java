package com.codecinis.core.tarot;

import java.util.*;

/**
 * El cielo manda la baraja. Nueve cartas, tres por casa; la luna, la hora y el clima dicen cuales pesan mas. Las tres que vienen se ven
 * siempre antes de tirarlas: el azar esta en que salga, no en que haga.
 */
public final class Cielo {
    public enum Casa { LUNA, SOL, ESTRELLAS }
    public enum Carta {
        MAREA(Casa.LUNA), VELO(Casa.LUNA), POZO(Casa.LUNA), ASCUA(Casa.SOL), MEDIODIA(Casa.SOL), ESPEJO(Casa.SOL), RUEDA(Casa.ESTRELLAS), PUENTE(Casa.ESTRELLAS), SEMILLA(Casa.ESTRELLAS);
        public final Casa casa; Carta(Casa c) { casa = c; } public String clave() { return name().toLowerCase(Locale.ROOT); }
        public static Carta de(int n) { return values()[Math.floorMod(n, values().length)]; }
    }
    /** Lo que forman las estrellas al unirse, segun cuantas son. */
    public enum Figura { LANZA, CASA, CORONA; public static Figura de(int estrellas) { return estrellas < 3 ? null : values()[Math.min(5, estrellas) - 3]; } public String clave() { return name().toLowerCase(Locale.ROOT); } }
    private Cielo() { }

    /**
     * Cuanto pesa hoy una casa: de 0,7 a 1,5.
     * @param hora del dia, de 0 a 24000 @param luna 0 llena, 4 nueva, como en el juego @param clima 0 despejado, 1 lluvia, 2 tormenta
     */
    public static float fuerza(Casa c, long hora, int luna, int clima) {
        double sol = Math.cos((hora - 6000) / 24000.0 * Math.PI * 2), noche = Math.max(0, Math.min(1, -sol * 1.6 + .35)), dia = Math.max(0, Math.min(1, sol * 1.6 + .35)), llena = Math.abs(4 - Math.floorMod(luna, 8)) / 4.0, abierto = clima == 0 ? 1 : clima == 1 ? .45 : .2;
        double v = switch (c) { case LUNA -> .7 + .3 * noche + .5 * noche * llena * (.5 + .5 * abierto); case SOL -> .7 + .8 * dia * abierto; case ESTRELLAS -> .7 + .3 * noche * abierto + .5 * noche * abierto * (1 - llena) + (clima == 2 ? .45 : 0); }; return (float) Math.min(1.5, v);
    }
    /** La que mas pesa ahora. */
    public static Casa manda(long hora, int luna, int clima) { Casa r = Casa.LUNA; for (Casa c : Casa.values()) if (fuerza(c, hora, luna, clima) > fuerza(r, hora, luna, clima)) r = c; return r; }
    /** La carta que sigue: pesa la casa elegida y pesa el cielo. No repite las que ya estan a la vista. */
    public static Carta saca(Casa elegida, long hora, int luna, int clima, Collection<Carta> aLaVista, Random r) {
        double todo = 0; double[] w = new double[Carta.values().length]; for (Carta c : Carta.values()) if (!aLaVista.contains(c)) todo += w[c.ordinal()] = Math.pow(fuerza(c.casa, hora, luna, clima), 2) * (c.casa == elegida ? 3 : 1); double en = r.nextDouble() * todo; for (Carta c : Carta.values()) if (w[c.ordinal()] > 0 && (en -= w[c.ordinal()]) <= 0) return c; return Carta.RUEDA;
    }
    /** La casa que mas estrellas puso. Si empatan, la ultima que cayo. */
    public static Casa domina(List<Carta> son) { int[] n = new int[3]; for (Carta c : son) n[c.casa.ordinal()]++; Casa r = son.get(son.size() - 1).casa; for (Casa c : Casa.values()) if (n[c.ordinal()] > n[r.ordinal()]) r = c; return r; }

    /** El orden en que se unen para que las lineas no se crucen: alrededor de su centro. Con tres o menos, como cayeron. Cada una es {x, z}. */
    public static int[] une(double[][] p) {
        double x = 0, z = 0; for (double[] q : p) { x += q[0] / p.length; z += q[1] / p.length; } double cx = x, cz = z; return java.util.stream.IntStream.range(0, p.length).boxed().sorted(p.length < 4 ? Comparator.naturalOrder() : Comparator.comparingDouble(i -> Math.atan2(p[i][1] - cz, p[i][0] - cx))).mapToInt(i -> i).toArray();
    }
    /** Si ese punto quedo adentro, con las estrellas ya en orden. */
    public static boolean dentro(double[][] p, double x, double z) { boolean si = false; for (int i = 0, j = p.length - 1; i < p.length; j = i++) if (p[i][1] > z != p[j][1] > z && x < (p[j][0] - p[i][0]) * (z - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0]) si = !si; return si; }
    /** A cuanto esta de una linea entre dos estrellas. */
    public static double lejos(double[] a, double[] b, double x, double z) { double dx = b[0] - a[0], dz = b[1] - a[1], l = dx * dx + dz * dz, t = l < 1e-6 ? 0 : Math.max(0, Math.min(1, ((x - a[0]) * dx + (z - a[1]) * dz) / l)); return Math.hypot(x - a[0] - t * dx, z - a[1] - t * dz); }
}
