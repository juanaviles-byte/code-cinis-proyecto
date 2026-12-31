package nexo.micelio;

/** Un esbirro sale a hacer algo y vuelve con lo hecho. Mientras tanto no existe en el mundo: se resuelve al volver, con una sola cuenta. */
public final class Encargo {
    public static final int JUNTAR = 0, COSECHAR = 1, HONGOS = 2, LLEVAR = 3, EXPLORAR = 4, TEJER = 5;
    public static final String[] TIPO = {"juntar", "cosechar", "hongos", "llevar", "explorar", "tejer"};
    /** Minutos de juego abierto, para un Joven sin ayuda. */
    public static final int[] MINUTOS = {10, 8, 15, 5, 20, 12};
    /** La costumbre de «Crianza» que ayuda, y el camino de «Ramas» que ayuda. */
    private static final int[] COSTUMBRE = {6, 7, 11, 5, 11, 9}, CAMINO = {2, 1, 0, 0, 0, 2};
    /** Cosas que trae: de cuántas a cuántas. */
    private static final int[][] TRAE = {{6, 12}, {8, 16}, {1, 3}, {1, 1}, {1, 1}, {12, 20}};
    public static final int AFUERA = 2;

    private Encargo() {
    }

    /** Afuera hay dos como máximo: uno siempre se queda. El Brote todavía no sale. */
    public static boolean puede(int etapa, int yaAfuera, int familia) {
        return etapa > Ramas.BROTE && yaAfuera < Math.min(AFUERA, familia - (familia > 1 ? 1 : 0));
    }

    /** Minutos. Cada ayuda quita un quinto; crecer también. Nunca menos de la mitad. */
    public static int minutos(int tipo, int etapa, int camino, boolean costumbre, boolean herramienta) {
        float m = MINUTOS[tipo] * (1 - .1f * (etapa - 1));
        if (camino == CAMINO[tipo]) m *= .8f;
        if (costumbre) m *= .8f;
        if (herramienta) m *= .8f;
        return Math.max((MINUTOS[tipo] + 1) / 2, Math.round(m));
    }

    public static int costumbre(int tipo) {
        return COSTUMBRE[tipo];
    }

    /**
     * Lo que pasó: cuántas cosas trae, si vuelve cansado (1) o herido (2), y un extra: 0 nada, 1 un hallazgo, 2 un amigo que
     * lo siguió, 3 se quedó con una. Con la misma semilla da lo mismo: se decide al salir y no se puede repetir para mejorar.
     */
    public static int[] vuelve(int tipo, int etapa, int corazon, boolean bienCuidado, boolean peligroso, int semilla) {
        long z = semilla * 0x9E3779B97F4A7C15L + tipo * 101L + 13;
        z ^= z >>> 31;
        z *= 0xBF58476D1CE4E5B9L;
        z ^= z >>> 27;
        int a = (int) (z >>> 8 & 1023), b = (int) (z >>> 22 & 1023), c = (int) (z >>> 36 & 1023);
        int[] t = TRAE[tipo];
        int n = t[0] + (t[1] - t[0] + 1) * a / 1024;
        if (etapa >= Ramas.ANCIANO && t[1] > 1) n += t[0] / 2;
        int riesgo = (peligroso ? 220 : 60) - (etapa - 1) * 20 - (bienCuidado ? 30 : 0), como = b < riesgo ? 2 : b < 420 ? 1 : 0;
        if (como == 2 && t[1] > 1) n = Math.max(1, n / 2);
        int extra = c < 80 ? 1 : c < 110 && corazon != Crianza.TURBIA ? 2 : c < 230 && corazon == Crianza.TURBIA ? 3 : 0;
        if (extra == 3) n = Math.max(1, n - 1);
        return new int[] {n, como, extra};
    }
}
