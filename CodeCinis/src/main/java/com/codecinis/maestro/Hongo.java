package com.codecinis.maestro;

/** Los hongos de esta prueba. Viajan y se guardan por número: lo nuevo va al final. */
public final class Hongo {
    public static final int RISUENO = 0, MANSO = 1, CUANTOS = 2;
    /** Para las claves de los textos y los dibujos. */
    public static final String[] CLAVE = {"risueno", "manso"};
    /** Su color, y el de la clase para cuando no hay ninguno. */
    public static final int[] COLOR = {0xC9A227, 0x5C8F3A};
    public static final int TURQUESA = 0x2CB9B2;
    /** Los caracteres de esta prueba: Curioso, Miedoso y Mandón. Todavía solo se guardan. */
    public static final int CARACTERES = 3;

    /** Uno solo o dos juntos: manda el primero y el otro acompaña. Así viaja en un número chico; −1 es sin compañía. */
    public static int junta(int manda, int otro) { return manda | (otro < 0 || otro >= CUANTOS || otro == manda ? 0 : otro + 1) << 3; }
    public static int manda(int n) { int h = n & 7; return h < CUANTOS ? h : 0; }
    public static int otro(int n) { int o = (n >> 3 & 7) - 1; return o < CUANTOS && o != manda(n) ? o : -1; }
    /** El color de su sombrero, ya mezclado como pigmento. */
    public static int color(int n) { int[] p = {com.codecinis.core.micelio.Paleta.RISUENO, com.codecinis.core.micelio.Paleta.MANSO}; return otro(n) < 0 ? COLOR[manda(n)] : com.codecinis.core.micelio.Paleta.deHongos(p[manda(n)], p[otro(n)]); }

    private Hongo() {
    }
}
