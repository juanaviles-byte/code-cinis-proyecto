package com.codecinis.core.monstruos;

/** Los gestos sueltos. Cada uno se junta con algo de alrededor, con un cierre, con un lado y con una fuerza. El orden viaja por la red. */
public enum Verbo {
    NADA("sigue en lo suyo"), MIRA("se queda mirando"), HUELE("acerca la cara y huele"), TOCA("toca con cuidado"), CALIENTA("acerca las manos"),
    TAPA("se tapa"), SACUDE("se sacude"), ENCOGE("se achica"), ESCUCHA("ladea la cabeza y escucha"), RASCA("se rasca"),
    ACOMODA("acomoda lo que lleva"), IMITA("copia el gesto"), INCLINA("se agacha a ver el suelo"), ESCONDE("da la espalda y esconde"), EMPINA("se empina"),
    BALANCEA("se mece"), PISOTEA("pisotea"), GOLPETEA("da golpecitos"), CUENTA("cuenta uno por uno"), QUIETO("se hace el tronco"),
    MUESTRA("muestra lo que lleva"), TIRITA("tirita"),
    // los propios de cada historia
    AMASA("amasa el aire"), JALA("tira de una cuerda que no está"), COSE("cose algo que nadie ve"), TALA("hace el gesto de cortar"), APUNTA("apunta con el dedo"),
    ABRAZA("mide con los brazos"), SONDEA("mide lo hondo con un dedo"), ENCUADRA("encuadra con las manos");

    public final String dice;
    Verbo(String dice) { this.dice = dice; }
    private static final Verbo[] TODOS = values();
    /** Caben 32 en el viaje. */
    public static final int CUANTOS = TODOS.length;
    public static Verbo de(int n) { return TODOS[n < 0 || n >= TODOS.length ? 0 : n]; }
}
