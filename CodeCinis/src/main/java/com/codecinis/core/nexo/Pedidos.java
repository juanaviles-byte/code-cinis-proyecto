package com.codecinis.core.nexo;

import com.codecinis.core.herreria.Forjada;

/**
 * Las reglas de la entrada para los pedidos de las apps, sin Minecraft: se pueden probar aparte. Hay uno de estos por
 * jugador, en la memoria del servidor; nada de esto se guarda.
 *
 * <p>Un pedido trae un número, una clave y unos bytes. Lo que pasa de 1.100 bytes o de cuatro por segundo se descarta sin
 * respuesta. Un número repetido recibe la misma respuesta y no se hace dos veces. Una clave que no se conoce se contesta
 * {@link #LUGAR}, sin decir más. La app nunca manda resultados: solo lo que el jugador quiere hacer, y el juego decide.
 *
 * <p>Hoy hay una sola clave, {@link #FORJAR}: los bytes de {@link Forjada}, de 10 a 34.
 */
public final class Pedidos {
    /** Bytes que puede traer un pedido, y letras de su clave. */
    public static final int TOPE = 1100, CLAVE = 32;
    public static final int POR_SEGUNDO = 4, RECUERDA = 32;
    /** En milisegundos: el segundo del límite, y cuánto puede tardar el juego en atender antes de no gastar nada. */
    public static final long SEGUNDO = 1000, TARDE = 2500;
    /** Las respuestas, de un byte. */
    public static final byte ACEPTADO = 0, MATERIALES = 1, LUGAR = 2, MALA = 3;
    /** No es una respuesta: el pedido se descartó y no se contesta. */
    public static final byte DESCARTA = -1;
    public static final String FORJAR = "forjar";
    private static final String[] NOMBRE = {"aceptado", "materiales", "lugar", "mala"};
    private static final long NUNCA = Long.MIN_VALUE;

    /** Lo único que las reglas le piden al juego. Solo se llama con un pedido que ya pasó todas las revisiones de aquí. */
    public interface Juego {
        /**
         * Revisa el lugar y los materiales y, si todo vale, cobra y entrega.
         *
         * @return {@link #ACEPTADO} si lo hizo; {@link #MATERIALES}, {@link #LUGAR} o {@link #MALA} si no, sin gastar nada; o
         *         {@link #DESCARTA} si no hizo nada y no hay que contestar ni recordar el número
         */
        byte forja(Forjada pieza);

        /** Las demas claves: viajar, marcar, olvidar, arcano, dorso. {@link #LUGAR} si no se conoce. */
        default byte otro(String clave, byte[] datos) { return LUGAR; }
    }

    private final long[] llegadas = nuevas();
    private final int[] numeros = new int[RECUERDA];
    private final byte[] respuestas = new byte[RECUERDA];
    private int cuantos, donde;

    /** Una lista vacía de llegadas, para {@link #cabe}. */
    public static long[] nuevas() {
        long[] l = new long[POR_SEGUNDO];
        java.util.Arrays.fill(l, NUNCA);
        return l;
    }

    /** Anota una llegada si cabe en el segundo. Falso si ya hubo cuatro en los últimos mil milisegundos: esa no se anota. */
    public static boolean cabe(long[] ultimas, long ahora) {
        int vieja = 0;
        for (int i = 0; i < ultimas.length; i++) {
            // Si el reloj retrocedió, las que quedaron en el futuro ya no cuentan.
            if (ultimas[i] > ahora) ultimas[i] = NUNCA;
            if (ultimas[i] < ultimas[vieja]) vieja = i;
        }
        long pasaron = ahora - ultimas[vieja];
        if (ultimas[vieja] != NUNCA && pasaron >= 0 && pasaron < SEGUNDO) return false;
        ultimas[vieja] = ahora;
        return true;
    }

    /** El nombre de una respuesta, como lo lee la app. Nulo si no es una respuesta. */
    public static String nombre(int respuesta) {
        return respuesta < 0 || respuesta >= NOMBRE.length ? null : NOMBRE[respuesta];
    }

    /**
     * Atiende un pedido. Nunca lanza una excepción: si el juego falla, contesta {@link #MALA}.
     *
     * @param datos nulo si llegaron más de {@link #TOPE} bytes o no se pudieron leer
     * @param llego cuándo llegó, en milisegundos de un reloj que no retrocede
     * @param ahora cuándo se atiende, en el mismo reloj
     * @return la respuesta, o {@link #DESCARTA} si no hay que contestar
     */
    public byte atiende(int numero, String clave, byte[] datos, long llego, long ahora, Juego juego) {
        try {
            // Tarde: no se gasta nada, y el número queda libre por si la app insiste.
            long tardo = ahora - llego;
            if (tardo < 0 || tardo > TARDE) return DESCARTA;
            if (!cabe(llegadas, llego) || datos == null || datos.length > TOPE) return DESCARTA;
            for (int i = 0; i < cuantos; i++) if (numeros[i] == numero) return respuestas[i];
            byte respuesta = decide(clave, datos, juego);
            if (respuesta < ACEPTADO || respuesta > MALA) return DESCARTA;
            numeros[donde] = numero;
            respuestas[donde] = respuesta;
            donde = (donde + 1) % RECUERDA;
            if (cuantos < RECUERDA) cuantos++;
            return respuesta;
        } catch (Throwable e) {
            return DESCARTA;
        }
    }

    private static byte decide(String clave, byte[] datos, Juego juego) {
        // Una clave que no se conoce, o de una clase que ese jugador no tiene: «lugar», sin decir más.
        if (!FORJAR.equals(clave)) return juego == null ? LUGAR : juego.otro(clave, datos);
        try {
            Forjada pieza = datos.length < 10 || datos.length > 34 ? null : Forjada.lee(datos);
            return pieza == null || juego == null ? MALA : juego.forja(pieza);
        } catch (Throwable e) {
            return MALA;
        }
    }
}
