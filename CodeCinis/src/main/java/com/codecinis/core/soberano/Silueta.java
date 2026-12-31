package com.codecinis.core.soberano;

/**
 * La silueta simple de cada clase de pieza de {@link Sima}, para que la materia viva la tome por un momento. La fila 0 es la
 * punta. Viaja en un número: la clase, su color y una marca que la distingue de lo que la materia trae pegado.
 */
public final class Silueta {
    public static final int FILAS = 14, COLUMNAS = 7;
    private static final int MARCA = 1 << 28, SALE = 1 << 29;
    private static final String[] DIBUJO = {
        // espada
        "...#... ..##... ..###.. ..###.. ..###.. ..###.. ..###.. ..###.. ..###.. ####### ...#... ...#... ...#... ..###..",
        // mazo
        ".#####. ####### ####### ####### .#####. ...#... ...#... ...#... ...#... ...#... ...#... ...#... ...#... ..###..",
        // hacha
        "...#... ..####. ..##### ..##### ..##### ..####. ...#... ...#... ...#... ...#... ...#... ...#... ...#... ...#...",
        // lanza
        "...#... ..###.. ..###.. .#####. ..###.. ...#... ...#... ...#... ...#... ...#... ...#... ...#... ...#... ...#...",
        // hoz
        "..####. .###.## ..#...# ...#... ...#... ...#... ...#... ...#... ...#... ...#... ...#... ...#... ...#... ...#...",
        // pico
        "..###.. .#####. ##.#.## #..#..# ...#... ...#... ...#... ...#... ...#... ...#... ...#... ...#... ...#... ...#...",
        // pala
        "..###.. .#####. .#####. .#####. ..###.. ...#... ...#... ...#... ...#... ...#... ...#... ...#... ...#... ..###..",
        // escudo
        "####### ####### ####### ####### ####### ####### ####### .#####. .#####. ..###.. ...#... ....... ....... .......",
        // arco
        "..#.... ..##... ...##.. ....##. .....#. .....## .....## .....## .....#. ....##. ...##.. ..##... ..#.... ......."};
    /** Por clase, sus celdas: fila por ocho más columna. */
    private static final byte[][] CELDAS = new byte[Sima.PIEZAS][];

    static {
        for (int k = 0; k < CELDAS.length; k++) {
            byte[] c = new byte[FILAS * COLUMNAS];
            int n = 0;
            for (int i = 0; i < DIBUJO[k].length(); i++) if (DIBUJO[k].charAt(i) == '#') c[n++] = (byte) (i / (COLUMNAS + 1) * 8 + i % (COLUMNAS + 1));
            CELDAS[k] = java.util.Arrays.copyOf(c, n);
        }
    }

    private Silueta() { }

    public static int junta(int clase, int color) { return MARCA | clase << 24 | color & 0xFFFFFF; }
    /** La misma, pero saliendo de donde estaba hundida. */
    public static int saliendo(int n) { return n | SALE; }
    public static boolean es(int n) { return (n >>> 28 & 1) != 0 && n > 0 && clase(n) < Sima.PIEZAS; }
    public static boolean sale(int n) { return (n & SALE) != 0; }
    public static int clase(int n) { return n >>> 24 & 15; }
    public static int color(int n) { return n & 0xFFFFFF; }

    public static int celdas(int clase) { return CELDAS[clase].length; }
    /** De 0, el mango, a 1, la punta. */
    public static float alto(int clase, int celda) { return 1 - (CELDAS[clase][celda % CELDAS[clase].length] >> 3) / (FILAS - 1F); }
    /** De −3 a 3, en celdas desde el medio. */
    public static int lado(int clase, int celda) { return (CELDAS[clase][celda % CELDAS[clase].length] & 7) - COLUMNAS / 2; }
}
