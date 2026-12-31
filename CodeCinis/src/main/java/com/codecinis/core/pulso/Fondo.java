package com.codecinis.core.pulso;

/**
 * Los corazones que se prestan. Todo va en medios corazones, que es un punto de vida del juego. Los hechizos, el Cuenco y el cuerpo
 * cosido sacan del mismo fondo, y el fondo termina en seis corazones: de ahi no se baja.
 */
public final class Fondo {
    public static final int MINIMO = 12, HECHIZO = 2, EN_EL_LATIDO = 1, LAZO = 2, CALMA = 200;
    private Fondo() { }

    public static int cuesta(boolean acerto) { return acerto ? EN_EL_LATIDO : HECHIZO; }
    /** @param tope la vida entera ahora, ya sin lo que esta apartado */
    public static int libres(float tope) { return Math.max(0, (int) Math.floor(tope + .01F) - MINIMO); }
    public static boolean alcanza(float tope, int cuesta) { return libres(tope) >= cuesta; }
    /** Lo que de verdad se puede apartar si la vida entera cambio por otra causa. Lo anotado no se toca. */
    public static int aplica(float sinApartar, int apartado) { return Math.max(0, Math.min(apartado, (int) Math.floor(sinApartar + .01F) - MINIMO)); }
}
