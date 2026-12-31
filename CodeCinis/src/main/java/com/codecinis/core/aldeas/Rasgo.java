package com.codecinis.core.aldeas;

import java.util.Locale;

/**
 * Como es alguien. {@code base}: su animo de siempre. {@code perdona}: cuanto suelta de un agravio por dia, en decimas de diez. {@code duele}:
 * cuanto le llega un golpe, en centesimos. {@code cuenta}: cuantas ganas tiene de contarlo. {@code madruga}: ticks antes o despues que los demas.
 */
public enum Rasgo {
    ORDENADA(4, 9, 100, 10, 500), COLECCIONISTA(5, 10, 95, 12, 0), AUSTERA(0, 10, 90, 6, 700), SONADORA(8, 12, 100, 10, -900), GOLOSA(7, 14, 95, 13, 0), MIEDOSA(-6, 7, 135, 14, 200),
    ORGULLOSA(2, 5, 130, 12, 0), BROMISTA(12, 16, 80, 16, -500), CALLADA(-3, 9, 105, 3, 300), CURIOSA(9, 13, 95, 15, 300), TERCA(-1, 4, 110, 9, 100), TIERNA(6, 18, 85, 11, 0);
    public final int base, perdona, duele, cuenta, madruga; public final String clave = name().toLowerCase(Locale.ROOT);
    Rasgo(int base, int perdona, int duele, int cuenta, int madruga) { this.base = base; this.perdona = perdona; this.duele = duele; this.cuenta = cuenta; this.madruga = madruga; }
    private static final int[][] CHOCAN = {{COLECCIONISTA.ordinal(), AUSTERA.ordinal()}, {CALLADA.ordinal(), BROMISTA.ordinal()}, {GOLOSA.ordinal(), AUSTERA.ordinal()}, {TERCA.ordinal(), TIERNA.ordinal()}, {MIEDOSA.ordinal(), CURIOSA.ordinal()}};
    /** Los dos no caben en una misma persona. */
    static boolean choca(Rasgo a, Rasgo b) { if (a == b) return true; for (int[] p : CHOCAN) if (p[0] == a.ordinal() && p[1] == b.ordinal() || p[1] == a.ordinal() && p[0] == b.ordinal()) return true; return false; }
    /** Que tan bien se llevan dos maneras de ser. */
    static int juntos(Rasgo a, Rasgo b) {
        if (a == b) return a == TERCA || a == ORGULLOSA ? -5 : 3; if (choca(a, b)) return a == BROMISTA || b == BROMISTA ? -2 : -4; if (a == TIERNA || b == TIERNA) return 3; if (a == BROMISTA && b == ORGULLOSA || b == BROMISTA && a == ORGULLOSA) return -4; if (a == CURIOSA && b == SONADORA || b == CURIOSA && a == SONADORA) return 4; return 1;
    }
}
