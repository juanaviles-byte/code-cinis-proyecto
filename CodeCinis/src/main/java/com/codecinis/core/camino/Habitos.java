package com.codecinis.core.camino;

/**
 * Cuánto hace el jugador cada cosa, de 0 a 100. Cada hábito suma hasta {@link #TOPE} por día, así que repetir lo mismo toda
 * la tarde no apura nada, y lo que se deja de hacer se va olvidando de a poco. Son 62 bytes por jugador.
 */
public final class Habitos {
    public static final int TOPE = 12;
    private static final int N = Habito.values().length;
    private final byte[] vale = new byte[N], hoy = new byte[N];

    public void suma(Habito h, int puntos) {
        if (puntos > 0) hoy[h.ordinal()] = (byte) Math.min(TOPE, hoy[h.ordinal()] + puntos);
    }

    /** Una vez por día de juego, al amanecer. */
    public void amanece() {
        for (int i = 0; i < N; i++) { vale[i] = (byte) Math.min(100, Math.round(vale[i] * .9f) + hoy[i]); hoy[i] = 0; }
    }

    public int vale(Habito h) { return vale[h.ordinal()]; }

    public byte[] guarda() { byte[] b = new byte[N * 2]; System.arraycopy(vale, 0, b, 0, N); System.arraycopy(hoy, 0, b, N, N); return b; }

    /** Lee también lo guardado por una versión con menos hábitos. */
    public static Habitos lee(byte[] b) {
        Habitos h = new Habitos(); int n = b.length / 2;
        for (int i = 0; i < Math.min(n, N); i++) { h.vale[i] = (byte) Math.max(0, Math.min(100, b[i])); h.hoy[i] = (byte) Math.max(0, Math.min(TOPE, b[n + i])); }
        return h;
    }
}
