package com.codecinis.client.soberano;

/** Cuánto tarda en dibujarse lo de la clase nueva: máscara, arma, corruptos, pernos y marea. Solo lo usan las medidas. */
public final class Reloj {
    public static long nanos;

    private Reloj() {
    }

    public static long empieza() {
        return System.nanoTime();
    }

    public static void termina(long desde) {
        nanos += System.nanoTime() - desde;
    }
}
