package com.codecinis.core.terreno;

import java.util.Collection;
import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Si una herida del suelo esta unida al hongo central: tiene que haber un camino de bloques que lleven la red, uno pegado a otro,
 * desde la orilla del hoyo hasta el. No basta con estar cerca: una franja de piedra, arena o agua la corta.
 */
public final class Raices {
    private Raices() { }
    @FunctionalInterface public interface Suelo { boolean lleva(int x, int y, int z); }
    /** Lo mas que se busca. Un camino a cielo abierto gasta unos cientos. */ public static final int TOPE = 6000;
    private static final int[][] LADO = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}};
    private record Paso(int x, int y, int z, int va, int falta) { }

    /** @param desde los bloques de la orilla que llevan la red  @param radio cuanto ha crecido la red desde el centro */
    public static boolean llega(Collection<int[]> desde, int cx, int cy, int cz, int radio, Suelo s) {
        PriorityQueue<Paso> q = new PriorityQueue<>((a, b) -> a.va + a.falta != b.va + b.falta ? Integer.compare(a.va + a.falta, b.va + b.falta) : Integer.compare(a.falta, b.falta)); Set<Long> vistos = new HashSet<>();
        for (int[] d : desde) if (dentro(d[0], d[1], d[2], cx, cy, cz, radio) && s.lleva(d[0], d[1], d[2]) && vistos.add(clave(d[0], d[1], d[2]))) q.add(new Paso(d[0], d[1], d[2], 0, falta(d[0], d[1], d[2], cx, cy, cz)));
        for (int n = 0; n < TOPE && !q.isEmpty(); n++) {
            Paso p = q.poll(); if (p.falta <= 1) return true;
            for (int[] l : LADO) { int x = p.x + l[0], y = p.y + l[1], z = p.z + l[2]; if (!dentro(x, y, z, cx, cy, cz, radio) || !vistos.add(clave(x, y, z)) || falta(x, y, z, cx, cy, cz) > 0 && !s.lleva(x, y, z)) continue; q.add(new Paso(x, y, z, p.va + 1, falta(x, y, z, cx, cy, cz))); }
        }
        return false;
    }
    private static int falta(int x, int y, int z, int cx, int cy, int cz) { return Math.abs(x - cx) + Math.abs(y - cy) + Math.abs(z - cz); }
    private static boolean dentro(int x, int y, int z, int cx, int cy, int cz, int r) { long a = x - cx, b = z - cz; return a * a + b * b <= (long) r * r && Math.abs(y - cy) <= r; }
    private static long clave(int x, int y, int z) { return (long) (x & 0x3FFFFFF) << 38 | (long) (z & 0x3FFFFFF) << 12 | y & 0xFFF; }
}
