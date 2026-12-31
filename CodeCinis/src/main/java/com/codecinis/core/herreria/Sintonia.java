package com.codecinis.core.herreria;

/**
 * Cuánto se entienden una clase y un mineral. Sale de una cuenta y no de una lista: su magia, su lado y su gusto. Nunca cambia
 * la fuerza de la pieza: cambia la maña, cuánto cuesta el trato propio y, si no se entienden, abre una reacción.
 */
public final class Sintonia {
    public static final int CONTRARIA = -1, NEUTRA = 0, AFIN = 1;
    /** Por número de clase, de 0 a 24, y al final 41, 42 y 43: magia, segunda magia o -1, lado y gusto. */
    private static final int[][] CLASE = {
        {4, -1, 1, 0}, {3, -1, -1, 0}, {0, -1, 0, 0}, {1, -1, 1, 1}, {0, -1, 0, 0}, {7, -1, 0, 3}, {1, -1, 1, 3}, {6, 5, 0, 1}, {2, -1, -1, 3}, {7, -1, 0, 3},
        {1, 2, 0, 0}, {6, 0, 1, 2}, {1, 2, 0, 0}, {7, 0, 0, 3}, {6, 2, 0, 2}, {7, 4, 1, 3}, {7, 3, -1, 3}, {0, 6, 0, 2}, {7, 1, 1, 3}, {0, 5, 0, 1},
        {3, 6, -1, 1}, {5, 0, 0, 1}, {4, 0, 1, 2}, {2, 3, -1, 0}, {2, 0, -1, 0}, {6, 3, 0, 2}, {3, 2, -1, 1}, {5, 0, 0, 1}, {5, 7, 0, 1}};
    /** La magia que le lleva la contraria a cada una. */
    private static final int[] OPUESTA = {7, 2, 1, 4, 3, 6, 5, 0};
    /** El verbo con que asoma cada magia cuando reacciona, y a cuál se junta. */
    private static final Verbo[] ASOMA = {Verbo.QUEMA, Verbo.REVELA, Verbo.SILENCIA, Verbo.GUARDA, Verbo.PROTEGE, Verbo.AFINA, Verbo.CURA, Verbo.AFIRMA};

    private Sintonia() { }

    private static int[] clase(int n) { n = com.codecinis.viva.Lista.hermana(n); return n >= 41 && n <= 44 ? CLASE[n - 16] : n >= 0 && n < 25 ? CLASE[n] : null; }

    /** La magia que le lleva la contraria. Si esa también es suya, la que queda al otro lado de la rueda. */
    private static int contraria(int[] k) { return OPUESTA[k[0]] == k[1] ? (k[0] + 4) % 8 : OPUESTA[k[0]]; }

    /** De -5 a 5. La magia pesa más que el lado y el gusto. */
    public static int cuenta(int clase, int mineral) {
        int[] k = clase(clase);
        if (k == null) return 0;
        Mineral.Dato d = Mineral.de(mineral);
        int m = Aleacion.magia(mineral), s = 0;
        // Sin magia propia, manda el gusto.
        if (m < 0) return d.gusto() == k[3] ? 2 : d.lado() * k[2];
        s += m == k[0] || m == k[1] ? 2 : m == contraria(k) ? -2 : 0;
        s += d.lado() * k[2];
        s += d.gusto() == k[3] ? 1 : (d.gusto() ^ k[3]) == 1 ? 0 : -1;
        return s;
    }

    public static int de(int clase, int mineral) {
        int s = cuenta(clase, mineral);
        return s >= 2 ? AFIN : s <= -2 ? CONTRARIA : NEUTRA;
    }

    /** Lo que se nota la maña: al revés si son afines, el doble si son contrarios. */
    public static float mana(int sintonia) { return sintonia == AFIN ? -1 : sintonia == CONTRARIA ? 2 : 1; }

    /**
     * La reacción que solo aparece con quien le lleva la contraria al mineral: 0 a 35, o -1. Se lee con {@link #asoma}.
     */
    public static int reaccion(int clase, int mineral) {
        if (de(clase, mineral) != CONTRARIA) return -1;
        return Aleacion.reaccion(clase(clase)[0], Aleacion.magia(mineral));
    }

    /** Los dos verbos de una reacción. Son 36 y salen de ocho: cada magia pone el suyo. Con la misma magia, se repite. */
    public static Verbo[] asoma(int reaccion) {
        for (int x = 0; x < 8; x++) for (int y = x; y < 8; y++) if (Aleacion.reaccion(x, y) == reaccion) return new Verbo[] {ASOMA[x], ASOMA[y]};
        return null;
    }
}
