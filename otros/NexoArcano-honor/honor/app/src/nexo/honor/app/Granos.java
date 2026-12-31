package nexo.honor.app;

import java.util.Random;

/** Granos que caen hacia cualquier ángulo, no solo hacia los cuatro lados. No conoce Android: se prueba en el PC. */
final class Granos {
    final int ancho, alto; private final byte[] celda, vuelo; private final boolean[] movido; private final Random z = new Random(7); boolean cambio = true;
    Granos(int ancho, int alto) { this.ancho = ancho; this.alto = alto; celda = new byte[ancho * alto]; vuelo = new byte[ancho * alto]; movido = new boolean[ancho * alto]; }
    boolean dentro(int x, int y) { return x >= 0 && y >= 0 && x < ancho && y < alto; }
    byte que(int x, int y) { return celda[y * ancho + x]; }
    boolean echar(int x, int y, int q) { if (!dentro(x, y) || que(x, y) != 0) return false; celda[y * ancho + x] = (byte) q; vuelo[y * ancho + x] = 0; cambio = true; return true; }
    int cuantos() { int n = 0; for (byte c : celda) if (c != 0) n++; return n; }

    /** Los que venían cayendo y se posaron desde la última vez que se miró, y la suma de sus columnas: para oírlos en su lado. */ int posados, sumaX;
    /** Quita granos quietos, uno que otro por paso. */
    void disuelve(Random r, float parte) { for (int i = 0; i < celda.length; i++) if (celda[i] != 0 && vuelo[i] == 0 && r.nextFloat() < parte) { celda[i] = 0; cambio = true; } }

    /** Un paso. «fx, fy» es hacia dónde tira el suelo en la pantalla, en m/s². Con el teléfono acostado no se mueve nada. */
    void paso(float fx, float fy) {
        double g = Math.hypot(fx, fy); if (g < 1.2) return; double ux = fx / g, uy = fy / g, fuerza = Math.min(1, g / 9.8); java.util.Arrays.fill(movido, false);
        // primero los que están más cerca del suelo, así dejan lugar a los de atrás
        boolean porY = Math.abs(uy) >= Math.abs(ux); int A = porY ? alto : ancho, B = porY ? ancho : alto; boolean a1 = (porY ? uy : ux) > 0, b1 = (porY ? ux : uy) > 0;
        for (int i = 0; i < A; i++) for (int j = 0; j < B; j++) { int a = a1 ? A - 1 - i : i, b = b1 ? B - 1 - j : j; mira(porY ? b : a, porY ? a : b, ux, uy, fuerza); }
    }
    private void mira(int x, int y, double ux, double uy, double fuerza) {
        int i = y * ancho + x; if (celda[i] == 0 || movido[i]) return; double v = fuerza * (1 + vuelo[i] / 3);
        // el resto de cada cuenta se decide al azar: en promedio la caída sigue el ángulo exacto
        int dx = (int) Math.floor(v * ux + z.nextDouble()), dy = (int) Math.floor(v * uy + z.nextDouble()); if (dx == 0 && dy == 0) return; if (lleva(x, y, dx, dy, ux, uy, true)) return; if (vuelo[i] > 3) { posados++; sumaX += x; } vuelo[i] = 0;
        // topó: si tiene un hueco al lado, sale un paso y desde ahí busca más abajo. Así el montón queda parejo con el suelo de verdad
        for (int salto = 0, falla = 0; salto < SALTOS && falla < FALLAS; salto++) {
            int d = z.nextInt(8), hx = VX[d], hy = VY[d]; if (hx * ux + hy * uy < -.8 || !dentro(x + hx, y + hy) || celda[(y + hy) * ancho + x + hx] != 0) { falla++; continue; }
            double t = (z.nextDouble() * 2 - 1) * 1.55, c = Math.cos(t), s = Math.sin(t), rx = ux * c - uy * s, ry = ux * s + uy * c; if (recorre(x, y, x + hx, y + hy, cerca(rx * LARGO), cerca(ry * LARGO), ux, uy, .3, false)) { x = finX; y = finY; falla = 0; } else falla++;
        }
    }
    private static final int SALTOS = 60, FALLAS = 6, LARGO = 60; private int finX, finY;
    private static final int[] VX = {1, 1, 0, -1, -1, -1, 0, 1}, VY = {0, 1, 1, 1, 0, -1, -1, -1};
    /** Redondeo parejo hacia los dos lados. */
    private static int cerca(double v) { return (int) (v < 0 ? v - .5 : v + .5); }
    private boolean lleva(int x, int y, int dx, int dy, double ux, double uy, boolean cae) { return recorre(x, y, x, y, dx, dy, ux, uy, .05, cae); }
    /** Avanza en línea recta desde «sx, sy» hasta topar. Solo se queda con el cambio si terminó más abajo que al empezar. */
    private boolean recorre(int x, int y, int sx, int sy, int dx, int dy, double ux, double uy, double baja, boolean cae) {
        int n = Math.max(Math.abs(dx), Math.abs(dy)), px = sx, py = sy; for (int k = 1; k <= n; k++) { int nx = sx + cerca(dx * k / (double) n), ny = sy + cerca(dy * k / (double) n); if (!dentro(nx, ny) || celda[ny * ancho + nx] != 0) break; px = nx; py = ny; }
        if ((px - x) * ux + (py - y) * uy < baja) return false; int i = y * ancho + x, j = py * ancho + px; celda[j] = celda[i]; vuelo[j] = (byte) (cae ? Math.min(9, vuelo[i] + 1) : 0); celda[i] = 0; vuelo[i] = 0; movido[j] = true; finX = px; finY = py; return cambio = true;
    }
}
