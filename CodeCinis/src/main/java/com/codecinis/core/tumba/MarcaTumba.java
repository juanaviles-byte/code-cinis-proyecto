package com.codecinis.core.tumba;

/**
 * Lo que se anota en la tumba al morir. Queda fijo: si después cambia la clase, la tumba no cambia.
 * Cabe en un solo número. Guarda números de clase, nunca nombres.
 */
public record MarcaTumba(int clase, int origen, int pilares) {
    public static final int NINGUNA = -1;
    /** Con qué nombre se guarda en los datos de la tumba. */
    public static final String CLAVE = "codecinis_tumba";
    private static final long VERSION = 1;

    public MarcaTumba {
        if (clase < NINGUNA || clase > 127) clase = NINGUNA;
        if (origen < NINGUNA || origen > 127) origen = NINGUNA;
        pilares &= 0x7F;
    }

    public long empaca() {
        return VERSION << 56 | (long) (clase + 1) << 16 | (long) (origen + 1) << 8 | pilares;
    }

    /** {@code null} si no hay marca o la escribió una versión más nueva: entonces se dibuja la lápida de siempre. */
    public static MarcaTumba lee(long n) {
        return n >>> 56 != VERSION ? null
                : new MarcaTumba((int) (n >> 16 & 0xFF) - 1, (int) (n >> 8 & 0xFF) - 1, (int) (n & 0x7F));
    }
}
