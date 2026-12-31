package com.codecinis.core.herreria;

/** Una pieza sobre la hoja: qué granos hay y de qué parte es cada uno (0 principal, 1 secundaria, 2 la tercera). */
public final class Hoja {
    /** Filas de abajo que son del mango. */
    public static final int MANGO = 6;
    private final boolean[] hay;
    private final byte[] parte;

    Hoja(boolean[] hay, byte[] parte) {
        this.hay = hay;
        this.parte = parte;
    }

    public boolean hay(int x, int y) {
        return x >= 0 && y >= 0 && x < Moldes.ANCHO && y < Moldes.ALTO && hay[y * Moldes.ANCHO + x];
    }

    public int parte(int x, int y) {
        return parte[y * Moldes.ANCHO + x];
    }

    public int granos() {
        int n = 0;
        for (boolean b : hay) if (b) n++;
        return n;
    }

    /** Todo está unido por los lados: no quedó cortada. */
    public boolean entera() {
        int n = Moldes.N, total = granos(), fin = 0;
        int[] cola = new int[Math.max(1, total)];
        boolean[] visto = new boolean[n];
        for (int i = n - 1; i >= 0 && fin == 0; i--) if (hay[i]) {
            cola[fin++] = i;
            visto[i] = true;
        }
        for (int k = 0; k < fin; k++) {
            int i = cola[k], x = i % Moldes.ANCHO;
            for (int d = 0; d < 4; d++) {
                int j = d == 0 ? x > 0 ? i - 1 : -1 : d == 1 ? x < Moldes.ANCHO - 1 ? i + 1 : -1 : d == 2 ? i - Moldes.ANCHO : i + Moldes.ANCHO;
                if (j < 0 || j >= n || !hay[j] || visto[j]) continue;
                visto[j] = true;
                cola[fin++] = j;
            }
        }
        return total > 0 && fin == total;
    }

    /** Alcance, fuerza y rapidez, que siempre suman 1. La misma cuenta que «Moldeado.medidas». */
    public float[] medidas() {
        int arriba = Moldes.ALTO, ancho = 0, n = 0;
        long peso = 0;
        for (int y = 0; y < Moldes.ALTO; y++) {
            int fila = 0;
            for (int x = 0; x < Moldes.ANCHO; x++) if (hay(x, y)) fila++;
            if (fila == 0) continue;
            arriba = Math.min(arriba, y);
            if (y < Moldes.ALTO - MANGO) ancho = Math.max(ancho, fila);
            n += fila;
            peso += (long) fila * (Moldes.ALTO - 1 - y);
        }
        if (n == 0) return new float[3];
        float a = (Moldes.ALTO - arriba) / (float) Moldes.ALTO, f = ancho / (float) Moldes.ANCHO, r = 1 - peso / (float) n / (Moldes.ALTO - 1), s = a + f + r;
        return new float[] {a / s, f / s, r / s};
    }
}
