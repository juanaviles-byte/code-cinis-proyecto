package com.codecinis.core.piel;

/**
 * Lo que hace cada arma con R2 mantenido, en números. El golpe corriente está en {@link Arma}. Los números salen de la
 * pelea simulada de {@code EspecialTest}: ninguna arma debe ganar siempre.
 */
public enum Especial {
    /** Se estira hasta cinco bloques. */
    ESPADA(Arma.ESPADA, 1, 16, 1, 0, 1, 5),
    /** Levanta el suelo en línea: menos daño que un golpe, pero a varios, y los deja un momento sin pegar. */
    MAZO(Arma.MAZO, .6f, 32, 2.5f, 8, 3, 5),
    /** Tres virotes en abanico: pedazos de la piel, que tarda en volver. */
    BALLESTA(Arma.BALLESTA, .85f, 26, 1.5f, 6, 3, 16),
    /** Golpes seguidos y cortos que abren la guardia. */
    TALADRO(Arma.TALADRO, .45f, 5, .5f, 0, 1, 3);

    /**
     * Para apagar uno solo si falla. En {@code false}, mantener R2 con esa arma repite el golpe corriente; la ballesta vuelve
     * además a pegar sin virotes, y el taladro deja de romper como un pico.
     */
    public static final boolean CON_MAZO = true, CON_BALLESTA = true, CON_TALADRO = true;

    /** Ticks que un enemigo levantado por el mazo pasa sin moverse ni pegar, y con qué rapidez sube. */
    public static final int ATURDE = 20;
    public static final double LEVANTA = .42;
    /** Grados entre un virote y el del lado. */
    public static final float ABANICO = 12;
    /** Cada golpe del taladro abre la guardia un poco más, hasta un tope, y se cierra sola. */
    public static final float ABRE_GUARDIA = .05f;
    public static final int GUARDIA_MAXIMA = 5, GUARDIA_DURA = 60;
    /** El taladro sobre piedra: lo mismo que un pico de hierro. */
    public static final float RAPIDEZ = 6;

    public final Arma arma;
    /** Parte del daño del arma que hace cada golpe o cada virote. */
    public final float fuerza;
    /** Ticks hasta el próximo golpe. */
    public final int cada;
    /** Grados que calienta si acierta, una vez aunque alcance a varios. */
    public final float calienta;
    /** Partes de piel que se abren y después vuelven solas. */
    public final int abre;
    /** A cuántos alcanza como mucho. */
    public final int varios;
    /** Hasta dónde llega, en bloques. */
    public final int alcance;

    Especial(Arma arma, float fuerza, int cada, float calienta, int abre, int varios, int alcance) {
        this.arma = arma;
        this.fuerza = fuerza;
        this.cada = cada;
        this.calienta = calienta;
        this.abre = abre;
        this.varios = varios;
        this.alcance = alcance;
    }

    /** El especial de esa arma, o nulo si todavía no se construye. */
    public static Especial de(Arma a) {
        for (Especial e : values()) if (e.arma == a) return e;
        return null;
    }

    /** Si el de esa arma está encendido. */
    public static boolean encendido(Arma a) {
        return switch (a) {
            case MAZO -> CON_MAZO;
            case BALLESTA -> CON_BALLESTA;
            case TALADRO -> CON_TALADRO;
            default -> true;
        };
    }

    /** Por cuánto se multiplica el daño que recibe alguien con la guardia abierta por esos golpes. */
    public static float guardia(int golpes) {
        return 1 + ABRE_GUARDIA * Math.max(0, Math.min(GUARDIA_MAXIMA, golpes));
    }
}
