package com.codecinis.core.piel;

/**
 * El calor del arma. Cada acierto calienta, el metal se enfría solo y cerrar la piel lo suelta en vapor.
 * No necesita que lo llamen por tick: guarda la hora del último cambio y calcula al consultarlo. No se guarda en la partida.
 */
public final class Calor {
    public static final float AL_ROJO = 4, SE_PASA = 7;
    public static final float FUERZA_AL_ROJO = 1.35f, CEDE_AL_ROJO = 1.3f;
    /** Ticks con el arma recogida cuando se pasa, y partes de piel que pierde. */
    public static final int RECOGIDA = 50, PIEL_QUE_PIERDE = 25;
    /** Vapor lleno: daño alrededor, ticks que detiene a los de cerca y partes de piel que devuelve por grado. */
    public static final float VAPOR = 4, PIEL_POR_GRADO = 5;
    public static final int EMPUJE = 28;
    private static final float ENFRIA_PELEANDO = .1f / 20, ENFRIA_QUIETO = .3f / 20;

    /** Lo que ocurre al cerrar. Los tres valores son cero si no estaba al rojo. */
    public record Vapor(float dano, float piel, int empuje) {
        static final Vapor NADA = new Vapor(0, 0, 0);
    }

    private float grados;
    private long hora, descansa, recogidaHasta = Long.MIN_VALUE;

    public float grados(long ahora) {
        if (ahora > hora) {
            long peleando = Math.max(0, Math.min(ahora, descansa) - hora);
            grados = Math.max(0, grados - peleando * ENFRIA_PELEANDO - (ahora - hora - peleando) * ENFRIA_QUIETO);
            hora = ahora;
        }
        return grados;
    }

    public boolean alRojo(long ahora) {
        return grados(ahora) >= AL_ROJO;
    }

    public boolean recogida(long ahora) {
        return ahora < recogidaHasta;
    }

    public float fuerza(long ahora) {
        return alRojo(ahora) ? FUERZA_AL_ROJO : 1;
    }

    /** Un golpe que acertó. Devuelve verdadero si se pasó: el arma se recoge y la piel pierde {@link #PIEL_QUE_PIERDE}. */
    public boolean golpea(long ahora, Arma arma) {
        return golpea(ahora, arma.cada, arma.calienta);
    }

    /** Lo mismo, para un golpe con su propio ritmo y su propio calor. */
    public boolean golpea(long ahora, int cada, float calienta) {
        grados(ahora);
        descansa = ahora + cada;
        grados += calienta;
        if (grados < SE_PASA) return false;
        grados = 0;
        recogidaHasta = ahora + RECOGIDA;
        return true;
    }

    /** Agua y nieve restan; Nether y Chispa suman. Nunca hace que se pase por sí solo. */
    public void ambiente(long ahora, float cambio) {
        grados = Math.max(0, Math.min(SE_PASA - .5f, grados(ahora) + cambio));
    }

    public Vapor cierra(long ahora) {
        float g = grados(ahora);
        grados = 0;
        return g < AL_ROJO ? Vapor.NADA : new Vapor(VAPOR * g / SE_PASA, PIEL_POR_GRADO * g, EMPUJE);
    }
}
