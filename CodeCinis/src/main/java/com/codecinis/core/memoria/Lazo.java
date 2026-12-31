package com.codecinis.core.memoria;

/** Lo que uno siente por otro. Va en un solo sentido, y cada faceta guarda por que cambio la ultima vez. */
public final class Lazo {
    public static final int FACETAS = 5, CONFIANZA = 0, TEMOR = 1, RESPETO = 2, DEUDA = 3, AUTONOMIA = 4, TOPE = 100;
    public final int[] valor = new int[FACETAS], dia = new int[FACETAS]; public final long[] causa = new long[FACETAS]; public final String[] porque = {"", "", "", "", ""};
    int peso() { int s = 0; for (int v : valor) s += Math.abs(v); return s; }
    int ultimo() { int s = 0; for (int v : dia) s = Math.max(s, v); return s; }
}
