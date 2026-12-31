package com.codecinis.core.canciller;

import java.util.*;

/**
 * Las jugadas del Canciller. Cada bloque del mundo es una casilla: la forma en que se une un punto con el siguiente dice que pieza se
 * movio, y encerrar a alguien se mide como en el tablero, por las casillas a las que todavia puede ir. Sin nada de Minecraft.
 */
public final class Ajedrez {
    public enum Pieza { PEON, TORRE, ALFIL, CABALLO, DAMA; public String clave() { return name().toLowerCase(Locale.ROOT); } }
    /** Peones seguidos para que el ultimo se corone. */ public static final int CORONA = 6;
    private Ajedrez() { }
    /** La pieza que hace ese movimiento, en casillas. Lo largo es de la dama; un paso, del peon. */
    public static Pieza de(int dx, int dz) {
        int a = Math.max(Math.abs(dx), Math.abs(dz)), b = Math.min(Math.abs(dx), Math.abs(dz)); if (a <= 1) return Pieza.PEON; if (a >= 7) return Pieza.DAMA; if (a == 2 && b == 1) return Pieza.CABALLO;
        double k = b / (double) a; /* con pasos largos nadie apunta justo: se perdona una casilla */ return b == 0 || a >= 4 && b == 1 ? Pieza.TORRE : a == b || a >= 3 && a - b == 1 ? Pieza.ALFIL : k >= .35 && k <= .7 ? Pieza.CABALLO : k < .35 ? Pieza.TORRE : Pieza.ALFIL;
    }
    /** Las ocho casillas vecinas, en orden. */ public static final int[][] VECINAS = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
    /** Que hay en una casilla vecina: libre, tapada por el terreno, o cuidada por alguien o por una linea. */ public interface Mira { boolean libre(int dx, int dz); }
    public enum Estado { LIBRE, JAQUE, MATE }
    /** Las casillas a las que todavia puede ir. */
    public static int salidas(Mira m) { int n = 0; for (int[] v : VECINAS) if (m.libre(v[0], v[1])) n++; return n; }
    public static Estado estado(int salidas) { return salidas == 0 ? Estado.MATE : salidas <= 2 ? Estado.JAQUE : Estado.LIBRE; }
    /** Si el paso de a a b cruza la linea de c a d. */
    public static boolean cruza(double ax, double az, double bx, double bz, double cx, double cz, double dx, double dz) { double p = lado(cx, cz, dx, dz, ax, az), q = lado(cx, cz, dx, dz, bx, bz), r = lado(ax, az, bx, bz, cx, cz), s = lado(ax, az, bx, bz, dx, dz); return p * q <= 0 && r * s <= 0 && !(p == 0 && q == 0); }
    private static double lado(double ax, double az, double bx, double bz, double px, double pz) { return (bx - ax) * (pz - az) - (bz - az) * (px - ax); }
}
