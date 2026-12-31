package com.codecinis.core.lugares;

/** El camino de la red: lo que falta para el paso siguiente y hacia donde se inclina. Nada queda cerrado: manda lo que mas se repite. */
public final class Rumbo {
    public static final int VERGEL = 0, TRUEQUE = 1, PLAGA = 2, SIN = -1; public static final String[] NOMBRE = {"vergel", "trueque", "plaga"};
    /** Los pasos de la historia. */
    public static final int NADA = 0, MIRA = 1, OYE = 2, APRENDE = 3, RAIZ = 4, PRUEBA = 5, DECIDE = 6, UNIDO = 7, ENVIOS = 2;
    /** Lo que se puede pedir de un lugar a otro. */
    public static final int CUIDAR = 0, CAMBIAR = 1, EXIGIR = 2; public static final String[] MODO = {"cuidar", "cambiar", "exigir"};
    private Rumbo() { }
    /** El que va adelante por dos, o ninguno. */
    public static int manda(int[] v) { int m = 0; for (int i = 1; i < 3; i++) if (v[i] > v[m]) m = i; int s = -1; for (int i = 0; i < 3; i++) if (i != m) s = Math.max(s, v[i]); return v[m] - s >= 2 ? m : SIN; }
    /** Suma sin que nada quede fijo para siempre: lo viejo se gasta. */
    public static void suma(int[] v, int cual, int n) { v[cual] = Math.min(6, v[cual] + n); int t = v[0] + v[1] + v[2]; if (t > 9) for (int i = 0; i < 3; i++) if (i != cual && v[i] > 0) { v[i]--; break; } }
    /** Dias que tarda en llegar. */ public static int tarda(int modo) { return modo == CAMBIAR ? 2 : 1; }
}
