package com.codecinis.core.herreria;

/**
 * Lo que pasa y lo que hay alrededor cuando pasa. Lo llena el juego, o la simulación, una vez por suceso. Un solo objeto se usa
 * siempre: no se crea ninguno por golpe.
 */
public final class Contexto {
    /** Sucesos que no son momento de ningún mineral, pero que algún trato escucha. */
    public static final int CONJURO = 5, AGACHA = 6, PLANTA = 7, FUEGO = 8, REPARADA = 9;
    public static final int TIERRA = 0, AGUA = 1, BRASA = 2, AIRE = 3;
    public static final int DESPEJADO = 0, LLUVIA = 1, NIEVE = 2, TORMENTA = 3, SECO = 4;

    public int suceso, ahora;
    public boolean proyectil, espalda, cargado, agachado, notado, noche, mojado, oscuro, sol, ritmo, voto, rompe, amigo, amigoASalvo, enTrazo;
    /** Hora del día, luna (0 llena, 4 nueva), días que la lleva y golpes seguidos. */
    public int hora, luna, dias, racha;
    public int suelo, clima, cerca, pelea, enPelea, sinPelea, tipo, forma, nivel, afin, deuda;
    /** Lo último que le hicieron, como número de {@link Verbo}, o -1. */
    public int efecto = -1;
    /** Bloques: del último golpe hasta el blanco; y andados y corridos desde el último suceso. */
    public float tramo, anduvo, corrio;
    /** De 0, nueva, a 1, por romperse. Y la vida que le queda a quien la lleva, de 0 a 1. */
    public float desgaste, vida = 1;
}
