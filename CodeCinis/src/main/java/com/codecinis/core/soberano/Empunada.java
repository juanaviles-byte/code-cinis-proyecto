package com.codecinis.core.soberano;

/**
 * Lo que cambia en la materia viva cuando toma una pieza hundida: cuánto pega, cada cuánto y cuándo la deja descansar. Los
 * números están aquí y en ningún otro lugar.
 */
public final class Empunada {
    /** Parte del daño de la pieza que se suma a la garra. Al látigo y a la lanza se les suma menos: alcanzan a tres, o lejos. */
    public static final float CERCA = 1, VARIOS = .5F, LEJOS = .5F;
    /** Con tan pocos usos por delante la materia ya no la toma: así nunca se rompe adentro. Un golpe de hacha gasta dos. */
    public static final int GUARDA = 2;
    /** Ticks que tiene que pasar suelto el botón para que valga otra vez. Mantenido, Minecraft lo repite cada cuatro. */
    public static final int SUELTA = 6;

    private Empunada() { }

    /** Lo que hay enfrente según la forma que se eligió, en los números de {@link Sima}. Menos uno: nada que herir. */
    public static int enfrente(Forma f) {
        return switch (f) {
            case GARRA -> Sima.CERCA;
            case LANZA -> Sima.LEJOS;
            case LATIGO -> Sima.VARIOS;
            case TOQUE -> -1;
        };
    }

    /** @param arma lo que la pieza suma a la mano, con sus encantamientos */
    public static float dano(Forma f, float arma) {
        return f.dano() + Math.max(0, arma) * (f == Forma.GARRA ? CERCA : f == Forma.LATIGO ? VARIOS : f == Forma.LANZA ? LEJOS : 0);
    }

    /** Una pieza lenta también hace lenta a la materia. Una rápida no la apura. */
    public static int cada(Forma f, float rapidez) {
        return rapidez <= 0 ? f.cada() : Math.max(f.cada(), Math.min(60, (int) Math.ceil(20 / rapidez)));
    }

    /** {@code completa} cero es que esa pieza no se gasta. */
    public static boolean gastada(int completa, int gastado) { return completa > 0 && completa - gastado <= GUARDA; }

    /** Es el mismo apretón de antes, todavía sin soltar. */
    public static boolean sigue(long antes, long ahora) { return ahora >= antes && ahora - antes <= SUELTA; }
}
