package com.codecinis.core.pulso;

/** Los cinco gestos y sus numeros. Los que se pelean salieron de la simulacion. */
public enum Gesto {
    HILO, NUDO, CORO, TRUEQUE, ECO;
    public static final int CUANTOS = 5, ENTRE = 10;
    /** Hilo: lo que siente el otro, cuanto dura y cuanto alcanza. Al tirar, los dos quedan sujetos un instante. */
    public static final float SIENTE = .4F; public static final int DURA = 160, LEJOS = 16, SEPARA = 8;
    /** Todo hechizo que toca a un enemigo lo sujeta un segundo y medio. */
    public static final int SUJETA = 30;
    /** Fuera de una pelea: hasta donde guia el hilo, cuanto se ve y cuanto se sostiene un bloque que cae. */
    public static final int GUIA = 64, GUIA_DURA = 300, PIEDRA = 24, SOSTIENE = 200;
    /** Coro: cada latido devuelve medio corazon a los que estan cerca. */
    public static final int LATIDOS = 6, CERCA = 8, CALMA = 12; public static final float CURA = 1;
    public static final int CAMBIA = 24;
    /** El eco va a la mitad. */
    public static final float ECO_VALE = .5F;
    public final String id = name().toLowerCase(java.util.Locale.ROOT);
    public static Gesto de(int i) { return values()[Math.floorMod(i, CUANTOS)]; }
}
