package com.codecinis.core.soberano;

/**
 * Los números de los cuatro conjuros propios de la clase. Los nombres son provisorios. Las páginas llevan números altos para
 * no chocar con las que vengan de la historia.
 */
public final class Propios {
    public static final int PAGINA_MANO = 880, PAGINA_COSTRA = 881, PAGINA_PUERTA = 882, PAGINA_PLOMADA = 883;

    /** Mano de abajo: 3 de daño y sujeta 2,6 segundos. Descansa 7. */
    public static final float MANO_DANO = 3;
    public static final int MANO_SUJETA = 52, MANO_DESCANSA = 140, MANO_ALCANCE = 20;

    /** Costra: descansa 8 segundos y todo lo que deja dura 5. */
    public static final int COSTRA_DESCANSA = 160, COSTRA_DURA = 100, COSTRA_ALCANCE = 20;
    /** A un enemigo: un 35 % más lento y pega un 20 % menos. */
    public static final double COSTRA_FRENA = -.35;
    public static final float COSTRA_PEGA = .8F;
    /** A un corrupto: 9 de vida, 25 % más de daño y 5 segundos más. */
    public static final float COSTRA_VIDA = 9, COSTRA_FUERZA = 1.25F;
    /** A un bloque: una placa de 2 por 2. */
    public static final int COSTRA_PLACA = 2;

    /**
     * Puerta: cambia de lugar con un corrupto propio. A los que quedan alrededor de él, hasta cuatro, les hace 2 y los para un
     * segundo. Descansa 9. Son los números con que se simuló junto a los otros dos.
     */
    public static final float PUERTA_DANO = 2, PUERTA_CERCA = 3.5F;
    public static final int PUERTA_VARIOS = 4, PUERTA_PARA = 20, PUERTA_DESCANSA = 180, PUERTA_ALCANCE = 24;

    /** Plomada: 3 al que se mira y tres tirones, cada medio segundo, a los que estén a cinco bloques, hasta cinco. Descansa 9. */
    public static final float PLOMADA_DANO = 3, PLOMADA_CERCA = 5;
    public static final int PLOMADA_VARIOS = 5, PLOMADA_TIRONES = 3, PLOMADA_CADA = 10, PLOMADA_DESCANSA = 180, PLOMADA_ALCANCE = 20;

    private Propios() { }

    /** Lo que de verdad pega un enemigo con costra. */
    public static float pega(float golpe, boolean conCostra) { return conCostra ? golpe * COSTRA_PEGA : golpe; }

    /**
     * La rapidez con que un tirón de la Plomada mueve a alguien, en bloques por tick: más mientras más lejos, nunca tanta que
     * se pase de largo, y menos si aguanta los empujones.
     */
    public static double tiron(double lejos, double aguanta) {
        return lejos < .8 ? 0 : Math.min(.75, lejos * .2) * Math.max(0, 1 - aguanta);
    }
}
