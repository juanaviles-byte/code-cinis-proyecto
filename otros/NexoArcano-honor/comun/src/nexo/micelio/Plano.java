package nexo.micelio;

/** El vivero visto desde arriba, para ordenarlo desde el teléfono. La Cama está al centro y no se mueve. Dos bytes por pieza: cuál es y su casilla. */
public final class Plano {
    public static final int MACETA = 0, COMPOSTADOR = 1, REGADERA = 2, INJERTADOR = 3, LUZ = 4, DESPENSA = 5;
    public static final String[] PIEZA = {"maceta", "compostador", "regadera", "injertador", "luz", "despensa"};
    /** Lado del cuadro en cada etapa, y piezas de cada tipo como máximo. Las macetas llegan hasta las que pide la etapa siguiente. */
    public static final int[] LADO = {5, 7, 9, 11};
    private static final int[][] MAXIMO = {{2, 1, 0, 0, 2, 1}, {5, 1, 1, 0, 2, 1}, {9, 1, 1, 1, 4, 1}, {9, 1, 1, 1, 4, 1}};
    /** Las casillas se numeran siempre sobre el cuadro más grande, para que crecer no corra nada de lugar. */
    public static final int ANCHO = 11, CENTRO = ANCHO * ANCHO / 2;
    public static final int BIEN = 0, MAL_HECHO = 1, FUERA = 2, ENCIMA = 3, SOBRAN = 4, ENCERRADA = 5;

    private Plano() {
    }

    public static boolean dentro(int etapa, int casilla) {
        if (casilla < 0 || casilla >= ANCHO * ANCHO) return false;
        int m = LADO[etapa] / 2, c = ANCHO / 2;
        return Math.abs(casilla % ANCHO - c) <= m && Math.abs(casilla / ANCHO - c) <= m;
    }

    /** BIEN, o la razón. Lo revisan igual el teléfono, para avisar al arrastrar, y el juego, que decide. */
    public static int revisa(int etapa, byte[] p) {
        if (p == null || p.length % 2 != 0 || p.length > 2 * ANCHO * ANCHO) return MAL_HECHO;
        boolean[] hay = new boolean[ANCHO * ANCHO];
        int[] n = new int[PIEZA.length];
        hay[CENTRO] = true;
        for (int i = 0; i < p.length; i += 2) {
            if (p[i] < 0 || p[i] >= PIEZA.length) return MAL_HECHO;
            if (!dentro(etapa, p[i + 1])) return FUERA;
            if (hay[p[i + 1]]) return ENCIMA;
            hay[p[i + 1]] = true;
            if (++n[p[i]] > MAXIMO[etapa][p[i]]) return SOBRAN;
        }
        for (int i = 0; i < p.length; i += 2) if (!abierta(hay, p[i + 1])) return ENCERRADA;
        return abierta(hay, CENTRO) ? BIEN : ENCERRADA;
    }

    /** Un lado libre como mínimo, para poder llegar. */
    private static boolean abierta(boolean[] hay, int c) {
        int x = c % ANCHO, y = c / ANCHO;
        return x == 0 || !hay[c - 1] || x == ANCHO - 1 || !hay[c + 1] || y == 0 || !hay[c - ANCHO] || y == ANCHO - 1 || !hay[c + ANCHO];
    }

    /** Lo que falta traer para pasar de un plano a otro: una cuenta por pieza. Negativo: sobran y vuelven a la despensa. Mover no cuesta. */
    public static int[] falta(byte[] antes, byte[] despues) {
        int[] n = new int[PIEZA.length];
        for (int i = 0; i < despues.length; i += 2) n[despues[i]]++;
        for (int i = 0; i < antes.length; i += 2) n[antes[i]]--;
        return n;
    }

    /** Segundos que tardan en ordenarlo: dos por pieza que cambia de casilla o de tipo. */
    public static int segundos(byte[] antes, byte[] despues) {
        int[] v = new int[ANCHO * ANCHO];
        for (int i = 0; i < antes.length; i += 2) v[antes[i + 1]] = antes[i] + 1;
        int k = 0;
        for (int i = 0; i < despues.length; i += 2) {
            if (v[despues[i + 1]] != despues[i] + 1) k++;
            v[despues[i + 1]] = 0;
        }
        int quedan = 0;
        for (int x : v) if (x > 0) quedan++;
        return 2 * Math.max(k, quedan);
    }
}
