package com.codecinis.core.tumba;

/** Gira una cara ya horneada en cuartos de vuelta, vista desde arriba y hacia la derecha: norte, este, sur, oeste. */
public final class Giro {
    /** Enteros por esquina en una cara de bloque: posición (3), color, textura (2), luz y normal. */
    public static final int PASO = 8;
    private static final int NORMAL = 7;

    private Giro() {
    }

    public static int[] gira(int[] cara, int cuartos) {
        int[] r = cara.clone();
        for (int k = 0; k < (cuartos & 3); k++) {
            for (int i = 0; i + PASO <= r.length; i += PASO) {
                float x = Float.intBitsToFloat(r[i]), z = Float.intBitsToFloat(r[i + 2]);
                r[i] = Float.floatToRawIntBits(1 - z);
                r[i + 2] = Float.floatToRawIntBits(x);
                int n = r[i + NORMAL];
                int nx = (byte) n, nz = (byte) (n >> 16);
                r[i + NORMAL] = n & 0xFF00FF00 | -nz & 0xFF | (nx & 0xFF) << 16;
            }
        }
        return r;
    }
}
