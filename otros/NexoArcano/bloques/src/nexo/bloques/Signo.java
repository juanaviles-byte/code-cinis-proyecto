package nexo.bloques;

import nexo.motor.Mate;

/** Un dibujo hecho con el dedo, de 32×32, con la misma cuenta del libro: así un trazo hecho aquí sirve allá. */
final class Signo {
    static final int L = 32, UMBRAL = 90; interface Celda { void nueva(int i, int j); } final float[] v = new float[L * L]; private float ux, uy; private boolean sigue; int puestas;
    void vaciar() { java.util.Arrays.fill(v, 0); puestas = 0; sigue = false; } void levantar() { sigue = false; }
    private void punto(float sx, float sy, Celda c) { for (int j = (int) Math.floor(sy - 1); j <= sy + 1; j++) for (int k = (int) Math.floor(sx - 1); k <= sx + 1; k++) if (k >= 0 && j >= 0 && k < L && j < L) { float f = Mate.topar(1.35f - (float) Math.hypot(k + .5f - sx, j + .5f - sy), 0, 1); int i = j * L + k; if (f <= v[i]) continue; boolean antes = hay(i); v[i] = f; if (!antes && hay(i)) { puestas++; c.nueva(k, j); } } }
    private boolean hay(int i) { return Math.round(v[i] * 255) > UMBRAL; }
    /** El dedo pasó por aquí, medido en celdas. */
    void traza(float x, float y, Celda c) { if (!sigue) { sigue = true; ux = x; uy = y; } int n = 1 + (int) (Math.hypot(x - ux, y - uy) * 2); for (int i = 1; i <= n; i++) punto(ux + (x - ux) * i / n, uy + (y - uy) * i / n, c); ux = x; uy = y; }
    byte[] datos() { byte[] b = new byte[L * L]; for (int i = 0; i < b.length; i++) b[i] = (byte) Math.round(v[i] * 255); return b; }
    static boolean hay(byte[] d, int i, int j) { return i >= 0 && j >= 0 && i < L && j < L && (d[j * L + i] & 255) > UMBRAL; }
    /** Del centro a la orilla: blanco, amarillo, naranjo, rojo. */
    static int fuego(int i, int j) { float d = (float) Math.hypot(i - 15.5f, j - 15.5f) / 20 + (Pintor.az(i, j, 61) - .5f) * .25f; return d < .2f ? 0xfffff6c8 : d < .42f ? 0xffffd050 : d < .68f ? 0xffff9a24 : d < .88f ? 0xffe85a14 : 0xffb83a0c; }
    /** Versión de 16×16 para una casilla. */
    static void chico(Lienzo l, int x, int y, byte[] d) { for (int j = 0; j < 16; j++) for (int i = 0; i < 16; i++) if (hay(d, i * 2, j * 2) || hay(d, i * 2 + 1, j * 2) || hay(d, i * 2, j * 2 + 1) || hay(d, i * 2 + 1, j * 2 + 1)) l.punto(x + i, y + j, fuego(i * 2, j * 2)); }
    /** El dibujo en cubos, listo para flotar. */
    static Forma cubos(byte[] d, Pintor p) {
        Forma f = new Forma(); Pintor.Tela t = p.de("blanco"); for (int j = 0; j < L; j++) for (int i = 0; i < L; i++) { if (!hay(d, i, j)) continue; int m = 1 << Forma.NORTE | 1 << Forma.SUR; if (!hay(d, i, j + 1)) m |= 1 << Forma.ABAJO; if (!hay(d, i, j - 1)) m |= 1 << Forma.ARRIBA; if (!hay(d, i - 1, j)) m |= 1 << Forma.OESTE; if (!hay(d, i + 1, j)) m |= 1 << Forma.ESTE; int c = fuego(i, j), a = f.nv; f.caja(i - 16, 15 - j, -1, i - 15, 16 - j, 1, t, c, true, m); for (int k = a; k < f.nv; k++) if (Math.abs(f.v[k * 9 + 2]) < 1 || (k - a) / 4 >= 0 && f.v[k * 9 + 2] == -1) f.color[k] = Forma.rgba(Lienzo.tono(c, .72f)); } f.listo(); return f;
    }
}
