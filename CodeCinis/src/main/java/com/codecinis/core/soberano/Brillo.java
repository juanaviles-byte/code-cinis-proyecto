package com.codecinis.core.soberano;

/**
 * La luz que lleva adentro la materia viva: dice qué hace la acción. La base es siempre negra. El orden viaja por la red.
 * Los colores son los de la dirección artística, iguales en el juego y en la aplicación.
 */
public enum Brillo {
    ATACA("ataca", 0xE8323C), AYUDA("ayuda", 0x46E16E), PROTEGE("protege", 0xFFC850), SUJETA("sujeta", 0x78D2FF), REVELA("revela", 0xF2F6FF),
    TRANSFORMA("transforma", 0xFF9632),
    /** Esconder: sin luz. */
    ESCONDE("esconde", 0),
    /** Llamar, mandar o tocar: el de la clase, que aquí es el violeta de la grieta. */
    PROPIO("propio", 0xC06CFF);

    private final String id;
    private final int color;

    Brillo(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String id() { return id; }
    /** RGB. Cero es sin luz. */
    public int color() { return color; }

    private static final Brillo[] TODOS = values();

    public static Brillo de(int numero) { return TODOS[Math.floorMod(numero, TODOS.length)]; }
}
