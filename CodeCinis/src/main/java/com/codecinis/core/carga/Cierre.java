package com.codecinis.core.carga;

/** Cuándo se puede abrir. Vale igual para todas las clases: la carga nunca es una ventaja en la pelea. */
public final class Cierre {
    /** Pasos sin golpes, y lo que dura cerrada después de caer si el jugador no hace lo de su clase ni recupera su tumba: un día. */
    public static final int CALMA = 100, UN_DIA = 24000;
    public static final int ABIERTA = 0, EN_PELEA = 1, TRAS_CAER = 2, SIN_LUGAR = 3;

    private Cierre() {
    }

    /** {@code caida} es el momento de la última caída, o -1. {@code reabrio}, si tocó su tumba o hizo lo que su clase pide. */
    public static int puede(long ahora, long ultimoGolpe, long caida, boolean reabrio, boolean lugarVale) {
        if (caida >= 0 && !reabrio && ahora - caida < UN_DIA) return TRAS_CAER;
        if (ahora - ultimoGolpe < CALMA) return EN_PELEA;
        return lugarVale ? ABIERTA : SIN_LUGAR;
    }

    /** Su costo, cada tres días. Atrasado no recibe cosas nuevas, pero siempre devuelve lo guardado. */
    public static boolean recibe(int diasSinPagar) {
        return diasSinPagar <= 3;
    }
}
