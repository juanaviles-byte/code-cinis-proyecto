package nexo.micelio;

import java.util.ArrayList;
import java.util.List;

/** Construir con materia de hongo: se marcan dos puntos y la obra crece entre ellos. Gasta una materia por bloque. */
public final class Tejido {
    public static final int HILO = 0, PARED = 1, PISO = 2, ARCO = 3, CUPULA = 4, TOPE = 49, LARGO = 9;
    public static final String[] FORMA = {"hilo", "pared", "piso", "arco", "cupula"};

    private Tejido() {
    }

    /** Los bloques, desde el primer punto y en el orden en que brotan. Vacío si no cabe en el tope. Se calcula al marcar, no por paso. */
    public static List<int[]> teje(int forma, int ax, int ay, int az, int bx, int by, int bz) {
        List<int[]> r = new ArrayList<>();
        int dx = Math.abs(bx - ax), dy = Math.abs(by - ay), dz = Math.abs(bz - az);
        if (dx >= LARGO || dy >= LARGO || dz >= LARGO) return r;
        int x0 = Math.min(ax, bx), y0 = Math.min(ay, by), z0 = Math.min(az, bz);
        switch (forma) {
            case HILO: {
                int n = Math.max(dx, Math.max(dy, dz));
                for (int i = 0; i <= n; i++) pon(r, ax + redondo((bx - ax) * i, n), ay + redondo((by - ay) * i, n), az + redondo((bz - az) * i, n));
                break;
            }
            case PARED: {
                boolean x = dx >= dz;
                for (int y = 0; y <= dy; y++) for (int i = 0; i <= (x ? dx : dz); i++) pon(r, x ? x0 + i : ax, y0 + y, x ? az : z0 + i);
                break;
            }
            case PISO:
                for (int x = 0; x <= dx; x++) for (int z = 0; z <= dz; z++) pon(r, x0 + x, ay, z0 + z);
                break;
            case ARCO: {
                boolean x = dx >= dz;
                int n = x ? dx : dz, alto = Math.max(1, (n + 1) / 2), antes = 0;
                for (int i = 0; i <= n; i++) {
                    double u = n == 0 ? 0 : 2.0 * i / n - 1;
                    int h = (int) Math.round(alto * Math.sqrt(Math.max(0, 1 - u * u))), desde = Math.min(h, antes), hasta = Math.max(h, antes);
                    if (i == 0) desde = 0;
                    for (int y = desde; y <= hasta; y++) pon(r, x ? x0 + i : ax, ay + y, x ? az : z0 + i);
                    if (i == n) for (int y = 0; y < desde; y++) pon(r, x ? x0 + i : ax, ay + y, x ? az : z0 + i);
                    antes = h;
                }
                break;
            }
            case CUPULA: {
                int q = Math.min(3, Math.max(dx, dz) / 2), cx = (ax + bx) / 2, cz = (az + bz) / 2;
                for (int y = 0; y <= q; y++) for (int x = -q; x <= q; x++) for (int z = -q; z <= q; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    if (d <= q + .5 && d > q - .5) pon(r, cx + x, ay + y, cz + z);
                }
                break;
            }
            default:
                return r;
        }
        if (r.size() > TOPE) r.clear();
        return r;
    }

    private static int redondo(int a, int n) {
        return n == 0 ? 0 : (int) Math.round(a / (double) n);
    }

    private static void pon(List<int[]> r, int x, int y, int z) {
        for (int[] p : r) if (p[0] == x && p[1] == y && p[2] == z) return;
        r.add(new int[] {x, y, z});
    }
}
