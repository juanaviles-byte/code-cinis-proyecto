package com.codecinis.core.viva;

/**
 * Lo que puede pasarle a quien lleva la clase. Una sola lista para todas. Se avisa solo si la clase lo pidió en sus
 * {@link Reglas}. El orden se guarda en el mundo: lo nuevo va siempre al final.
 */
public enum Hecho {
    /** Hirió a un enemigo. Cuánto: daño. Con: a quién. */
    GOLPEA,
    /** Lo hirieron. Cuánto: daño. Con: quién, o nada si fue el mundo. */
    RECIBE,
    /** Paró un golpe con el escudo. Cuánto: lo parado. Con: quién pegaba. */
    BLOQUEA,
    /** Venció a un enemigo. Con: a quién. */
    VENCE,
    MUERE,
    /** Cayó más de tres bloques. Cuánto: bloques. */
    CAE,
    /** Rompió, puso o tocó con L2 un bloque. Con: su BlockState. */
    ROMPE, PONE, TOCA,
    /** Recuperó vida, o la clase curó a otro. Cuánto: puntos. Con: a quién. */
    CURA,
    /** Durmió hasta la mañana. */
    DUERME,
    /** Con: el ItemStack. */
    COME,
    /** Llegó a otro bioma. Con: su ResourceLocation. */
    BIOMA,
    /** Cambió de dimensión. */
    MUNDO,
    ANOCHECE, AMANECE, LLUEVE, ESCAMPA,
    /** Una vez por segundo mientras corre. Cuánto: segundos seguidos. */
    CORRE,
    /** Desde el tercer segundo sin moverse, una vez por segundo. Cuánto: segundos seguidos. */
    QUIETO,
    /** Un ruido a menos de 16 bloques, como mucho dos por segundo. Con: quién lo hizo; puede ser él mismo o nada. */
    RUIDO,
    /** Terminó algo de su oficio. Cuánto: calidad, de 0 a 2. */
    HACE,
    /** Lanzó uno de sus dos conjuros. Cuánto: 0 o 1. */
    LANZA,
    /** Completó el estado que dejó un compañero. Con: el enemigo. */
    COMPLETA,
    /** Libre para la clase: algo que solo ella sabe contar. */
    PROPIO_A, PROPIO_B,
    /** Se le rompió en la mano, de tanto usarla. Con: la cosa, como era. */
    QUIEBRA;

    public final int bit = 1 << ordinal();
    private static final Hecho[] TODOS = values();

    public static Hecho de(int n) { return n >= 0 && n < TODOS.length ? TODOS[n] : null; }
}
