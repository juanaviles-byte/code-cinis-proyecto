package com.codecinis.core.terreno;

import java.util.ArrayList;
import java.util.List;

/**
 * Lo que un golpe le hace al suelo, de 1 a 5: tizna, raspa, abre un hoyo chico, uno de tres bloques o un crater. El mismo numero
 * decide hasta donde corre su onda, asi que lo que se ve en el suelo y lo que se ve en la onda siempre calzan.
 */
public final class Cuenco {
    public static final int TIZNA = 1, RASPA = 2, HOYO = 3, HONDO = 4, CRATER = 5;
    private static final int[] ONDA = {0, 3, 4, 6, 9, 12};
    private static final double[] ANCHO = {0, 0, 0, .5, 1.2, 2.6};
    private Cuenco() { }
    public static int fuerza(int f) { return Math.max(TIZNA, Math.min(CRATER, f)); }
    /** Bloques que alcanza la onda. */
    public static int onda(int f) { return ONDA[fuerza(f)]; }
    /** Cuantos bloques baja esa columna. Cero es que no se abre. */
    public static int baja(int f, int x, int z) { f = fuerza(f); double d = Math.sqrt(x * x + z * z); if (ANCHO[f] == 0 || d > ANCHO[f]) return 0; return f >= CRATER && d < 1.6 || f == HONDO && d < .5 ? 2 : 1; }
    /** Si esa columna, sin abrirse, queda raspada: el borde del hoyo, o el centro cuando solo raspa. */
    public static boolean raspa(int f, int x, int z) { f = fuerza(f); if (f == TIZNA || baja(f, x, z) > 0) return false; return Math.sqrt(x * x + z * z) <= (f == RASPA ? 1 : ANCHO[f] + 1); }
    /** Las columnas que toca, desde el centro hacia afuera. */
    public static List<int[]> columnas(int f) {
        List<int[]> l = new ArrayList<>(); for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) if (baja(f, x, z) > 0 || raspa(f, x, z)) l.add(new int[] {x, z});
        l.sort((a, b) -> Integer.compare(a[0] * a[0] + a[1] * a[1], b[0] * b[0] + b[1] * b[1])); return l;
    }
}
