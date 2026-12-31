package com.codecinis.core.hogar;

import java.util.*;

/**
 * El espacio de una casa, celda por celda, sin nada del juego. Se llena mirando el mundo y sobre eso trabaja el {@link Amoblador}. Lo que
 * no es aire no se toca nunca.
 */
public final class Casa {
    public static final byte AIRE = 0, LLENO = 1, PUERTA = 2, VENTANA = 3, ESTORBO = 4, PASO = 5, SUAVE = 6, CAMA = 7;
    /** Una caja de aire con su uso. Los numeros van incluidos. */
    public record Cuarto(int x1, int y1, int z1, int x2, int y2, int z2, String uso) { public boolean tiene(int x, int y, int z) { return x >= x1 && x <= x2 && y >= y1 && y <= y2 && z >= z1 && z <= z2; } public int suelo() { return (x2 - x1 + 1) * (z2 - z1 + 1); } }
    /** Una cama que ya estaba: donde va la cabeza y hacia donde mira (0 norte, 1 este, 2 sur, 3 oeste). */
    public record Cama(int x, int y, int z, int mira) { }
    public final int X, Y, Z; private final byte[] que;
    public final List<Cuarto> cuartos = new ArrayList<>(); public final List<Cama> camas = new ArrayList<>();
    /** Luces que ya estaban: x, y, z, fuerza. Y lugares a los que siempre se tiene que poder llegar. */
    public final List<int[]> luces = new ArrayList<>(), puntos = new ArrayList<>();

    public Casa(int x, int y, int z) { X = x; Y = y; Z = z; que = new byte[x * y * z]; }
    public boolean dentro(int x, int y, int z) { return x >= 0 && y >= 0 && z >= 0 && x < X && y < Y && z < Z; }
    public int i(int x, int y, int z) { return (y * Z + z) * X + x; }
    public int celdas() { return que.length; }
    /** Afuera de la caja es muro: nadie camina por ahi. */ public byte que(int x, int y, int z) { return dentro(x, y, z) ? que[i(x, y, z)] : LLENO; }
    public void pon(int x, int y, int z, byte q) { que[i(x, y, z)] = q; }
    public Cuarto cuarto(int x, int y, int z) { for (Cuarto c : cuartos) if (c.tiene(x, y, z)) return c; return null; }
}
