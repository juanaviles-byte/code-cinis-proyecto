package com.codecinis.core.hogar;

import java.util.*;

/**
 * Encuentra los cuartos de una construccion que no trae los suyos anotados, como las de Minecraft: pedazos de suelo con techo, cerrados
 * por muros y puertas. Lo que se abre al cielo o al borde es afuera, y ahi no se pone nada.
 */
public final class Cuartos {
    private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
    private Cuartos() { }
    /** Deja los cuartos en la casa, y como muro el aire que cae en la misma caja pero no es de ellos. */
    public static void busca(Casa c) {
        boolean[] ya = new boolean[c.celdas()]; List<List<int[]>> todos = new ArrayList<>(); for (int y = 1; y < c.Y - 1; y++) for (int z = 0; z < c.Z; z++) for (int x = 0; x < c.X; x++) { if (ya[c.i(x, y, z)] || !piso(c, x, y, z) || !techo(c, x, y, z)) continue;
            List<int[]> v = new ArrayList<>(); ArrayDeque<int[]> f = new ArrayDeque<>(); f.add(new int[]{x, y, z}); ya[c.i(x, y, z)] = true; boolean abierto = false, puerta = false; while (!f.isEmpty()) { int[] p = f.poll(); v.add(p); for (int d = 0; d < 4; d++) { int a = p[0] + DX[d], b = p[2] + DZ[d]; if (!c.dentro(a, y, b)) { abierto = true; continue; } byte q = c.que(a, y, b); if (q == Casa.PUERTA || q == Casa.CAMA) puerta = true; if (!piso(c, a, y, b)) { if (q == Casa.AIRE && c.que(a, y - 1, b) == Casa.AIRE) abierto = true; continue; } if (!techo(c, a, y, b)) { abierto = true; continue; } if (!ya[c.i(a, y, b)]) { ya[c.i(a, y, b)] = true; f.add(new int[]{a, y, b}); } } }
            if (!abierto && puerta && v.size() >= 5) todos.add(v); }
        for (List<int[]> v : todos) { int[] t = {99, 99, -1, -1}; int y = v.get(0)[1], alto = y + 1; Set<Integer> s = new HashSet<>(); boolean cama = false; for (int[] p : v) { t[0] = Math.min(t[0], p[0]); t[1] = Math.min(t[1], p[2]); t[2] = Math.max(t[2], p[0]); t[3] = Math.max(t[3], p[2]); s.add(p[2] * c.X + p[0]); int h = y; while (h + 1 < c.Y && h - y < 5 && c.que(p[0], h + 1, p[2]) == Casa.AIRE) h++; alto = Math.max(alto, h); for (int d = 0; d < 4; d++) if (c.que(p[0] + DX[d], y, p[2] + DZ[d]) == Casa.CAMA) cama = true; }
            for (int h = y; h <= alto; h++) for (int z = t[1]; z <= t[3]; z++) for (int x = t[0]; x <= t[2]; x++) if (!s.contains(z * c.X + x) && c.que(x, h, z) == Casa.AIRE && c.que(x, y, z) != Casa.CAMA && c.que(x, y, z) != Casa.ESTORBO) c.pon(x, h, z, Casa.LLENO); c.cuartos.add(new Casa.Cuarto(t[0], y, t[1], t[2], alto, t[3], cama && todos.size() > 1 ? "dormir" : "estar")); }
    }
    private static boolean piso(Casa c, int x, int y, int z) { byte q = c.que(x, y, z), a = c.que(x, y + 1, z); return (q == Casa.AIRE || q == Casa.SUAVE) && (a == Casa.AIRE || a == Casa.SUAVE) && c.que(x, y - 1, z) == Casa.LLENO; }
    private static boolean techo(Casa c, int x, int y, int z) { for (int h = y + 2; h < Math.min(c.Y, y + 10); h++) { byte q = c.que(x, h, z); if (q == Casa.LLENO || q == Casa.PASO || q == Casa.ESTORBO) return true; } return false; }
}
