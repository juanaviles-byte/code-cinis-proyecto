package com.codecinis.core.soberano;

/** Lo que la materia viva hace lejos del brazo: sale del suelo o se pega a alguien. El orden viaja por la red. */
public enum Brote {
    /** Mano de abajo: sale bajo un enemigo, lo aprieta y lo sujeta. */
    MANO,
    /** La Mano sin nadie a quien sujetar. */
    TANTEA,
    /** Costra sobre un enemigo: lo frena. */
    COSTRA,
    /** Costra sobre un corrupto: lo blinda. */
    BLINDA,
    /** Costra sobre un bloque: la placa. */
    PLACA,
    /** Costra sobre un animal. */
    CORONA,
    /** Una pieza que se hunde en la materia, o que sale de ella. El dato es su silueta. */
    HUNDE,
    /** Puerta: el lugar que se deja y el lugar a donde se llega. El dato: el giro en dieciseisavos y, en el 16, si es la llegada. */
    PUERTA,
    /** Plomada: el peso que cae y junta a los de cerca. */
    PLOMADA;

    private static final Brote[] TODOS = values();

    public static Brote de(int numero) { return TODOS[Math.floorMod(numero, TODOS.length)]; }
}
