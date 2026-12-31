package nexo.bloques;

import java.util.Arrays;

/** Malla de caras planas con textura de píxeles. Usa el mismo acomodo de memoria que ya sabe dibujar «Gl»: 36 bytes por punto y el color aparte. */
final class Forma {
    static final int ABAJO = 0, ARRIBA = 1, NORTE = 2, SUR = 3, OESTE = 4, ESTE = 5;
    /** Cuánta luz recibe cada cara, igual que en el juego. */
    static final float[] CARA = {.5f, 1, .8f, .8f, .6f, .6f};
    float[] v = new float[9 * 256]; int[] color = new int[256], tri = new int[384]; int nv, nt, version = 1; boolean viva; /** Lleva alguna textura que se mueve sola. */ boolean animada;
    void vaciar() { nv = nt = 0; animada = false; } void listo() { version++; }

    static int rgba(int argb) { return argb >>> 16 & 255 | argb & 0xff00 | (argb & 255) << 16 | argb & 0xff000000; }
    int punto(float x, float y, float z, Pintor.Tela t, float lb, float ls, float u, float w, int c) {
        if (nv == color.length) { v = Arrays.copyOf(v, v.length * 2); color = Arrays.copyOf(color, nv * 2); } int i = nv * 9; if (t.cuadros > 1) animada = true;
        v[i] = x; v[i + 1] = y; v[i + 2] = z; v[i + 3] = t.capa; v[i + 4] = t.cuadros + 64 * t.pasos + (t.suave ? 4096 : 0); v[i + 5] = lb; v[i + 6] = ls; v[i + 7] = u / 16; v[i + 8] = w / 16; color[nv] = c; return nv++;
    }
    void cuadro(int a, int b, int c, int d) { if ((nt + 2) * 3 > tri.length) tri = Arrays.copyOf(tri, tri.length * 2); int i = nt * 3; tri[i] = a; tri[i + 1] = b; tri[i + 2] = c; tri[i + 3] = a; tri[i + 4] = c; tri[i + 5] = d; nt += 2; }

    /** Las cuatro esquinas de una cara, vistas desde afuera: arriba izquierda, abajo izquierda, abajo derecha, arriba derecha. Cada una: x y z u v. */
    static void esquinas(int cara, float x0, float y0, float z0, float x1, float y1, float z1, float[] r) {
        switch (cara) {
            case SUR: pon(r, x0, y1, z1, x0, 16 - y1, x0, y0, z1, x0, 16 - y0, x1, y0, z1, x1, 16 - y0, x1, y1, z1, x1, 16 - y1); break;
            case NORTE: pon(r, x1, y1, z0, 16 - x1, 16 - y1, x1, y0, z0, 16 - x1, 16 - y0, x0, y0, z0, 16 - x0, 16 - y0, x0, y1, z0, 16 - x0, 16 - y1); break;
            case ESTE: pon(r, x1, y1, z1, 16 - z1, 16 - y1, x1, y0, z1, 16 - z1, 16 - y0, x1, y0, z0, 16 - z0, 16 - y0, x1, y1, z0, 16 - z0, 16 - y1); break;
            case OESTE: pon(r, x0, y1, z0, z0, 16 - y1, x0, y0, z0, z0, 16 - y0, x0, y0, z1, z1, 16 - y0, x0, y1, z1, z1, 16 - y1); break;
            case ARRIBA: pon(r, x0, y1, z0, x0, z0, x0, y1, z1, x0, z1, x1, y1, z1, x1, z1, x1, y1, z0, x1, z0); break;
            default: pon(r, x0, y0, z1, x0, 16 - z1, x0, y0, z0, x0, 16 - z0, x1, y0, z0, x1, 16 - z0, x1, y0, z1, x1, 16 - z1);
        }
    }
    private static void pon(float[] r, float... q) { System.arraycopy(q, 0, r, 0, 20); }

    private final float[] e = new float[20];
    /** Caja medida en píxeles de bloque, para objetos sueltos. «brillo» mayor que 15 significa que alumbra sola. */
    Forma caja(float x0, float y0, float z0, float x1, float y1, float z1, Pintor.Tela t, int argb, boolean brilla) { return caja(x0, y0, z0, x1, y1, z1, t, argb, brilla, 63); }
    Forma caja(float x0, float y0, float z0, float x1, float y1, float z1, Pintor.Tela t, int argb, boolean brilla, int caras) {
        int c = rgba(argb); float l = brilla ? 16 : -1; for (int k = 0; k < 6; k++) if ((caras >> k & 1) != 0) { esquinas(k, x0, y0, z0, x1, y1, z1, e); int b = nv; for (int i = 0; i < 20; i += 5) punto(e[i], e[i + 1], e[i + 2], t, l, l, e[i + 3], e[i + 4], c); cuadro(b, b + 1, b + 2, b + 3); } return this;
    }
    /** Un dibujo de 16×16 convertido en objeto con relieve: un cuadrito de grosor, como al tomarlo en la mano. */
    static Forma relieve(int[] q, Pintor.Tela t) {
        Forma f = new Forma(); f.caja(0, 0, 7.5f, 16, 16, 8.5f, t, -1, false, 1 << SUR | 1 << NORTE);
        // la cara de atrás se ve al revés, igual que en el juego
        for (int i = 0; i < 4; i++) f.v[i * 9 + 7] = 1 - f.v[i * 9 + 7];
        // el borde queda un pelo adentro, para que no se cuele el lado contrario del dibujo
        for (int i = 0; i < 8; i++) for (int k = 7; k < 9; k++) f.v[i * 9 + k] = f.v[i * 9 + k] < .5f ? .0008f : .9992f;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) { if (q[y * 16 + x] >>> 24 < 128) continue; int m = (vacio(q, x, y + 1) ? 1 : 0) | (vacio(q, x, y - 1) ? 2 : 0) | (vacio(q, x - 1, y) ? 1 << OESTE : 0) | (vacio(q, x + 1, y) ? 1 << ESTE : 0); if (m == 0) continue; int a = f.nv; f.caja(x, 15 - y, 7.5f, x + 1, 16 - y, 8.5f, t, -1, false, m); for (int i = a; i < f.nv; i++) { f.v[i * 9 + 7] = (x + .5f) / 16; f.v[i * 9 + 8] = (y + .5f) / 16; } }
        return f;
    }
    private static boolean vacio(int[] q, int x, int y) { return x < 0 || y < 0 || x > 15 || y > 15 || q[y * 16 + x] >>> 24 < 128; }
}
