package nexo.nuevo;

import java.util.*;

/** Con qué se arma un cuerpo y cómo se tiñe cada bloquecillo. */
public final class Granos {
    private Granos() { }
    /** La lista de lo que lleva un cuerpo: bloquecillos sueltos y caras enteras de una figura de cajas. */
    public static final class Molde {
        float[] p = new float[6 * 512], s = new float[512], o = new float[512]; int[] c = new int[512]; boolean[] l = new boolean[512]; int n; float[] q = new float[15 * 512], qo = new float[512]; int[] qc = new int[512]; boolean[] ql = new boolean[512]; int nq;
        /** Cuánto mide el lado de lo que se ponga desde ahora. */ public float grande = 1; /** Cuándo llega lo que se ponga desde ahora, de 0 a 1. Menos de cero: de abajo hacia arriba. */ public float orden = -1;
        /** Un bloquecillo que asoma en ese punto, mirando hacia «n». Sin mirada, es un cubo suelto con su centro ahí. */
        public void punto(float x, float y, float z, float nx, float ny, float nz, int color, float luz) { if (n == c.length) { p = Arrays.copyOf(p, p.length * 2); c = Arrays.copyOf(c, n * 2); l = Arrays.copyOf(l, n * 2); s = Arrays.copyOf(s, n * 2); o = Arrays.copyOf(o, n * 2); } int i = n * 6; p[i] = x; p[i + 1] = y; p[i + 2] = z; p[i + 3] = nx; p[i + 4] = ny; p[i + 5] = nz; c[n] = color & 0xffffff; s[n] = grande; o[n] = orden; l[n++] = luz > 0; }
        /** Una cara con sus cuatro esquinas, vistas desde afuera al revés del reloj. */
        public void cara(float[] e, float nx, float ny, float nz, int color, boolean luz) { if (nq == qc.length) { q = Arrays.copyOf(q, q.length * 2); qc = Arrays.copyOf(qc, nq * 2); ql = Arrays.copyOf(ql, nq * 2); qo = Arrays.copyOf(qo, nq * 2); } int i = nq * 15; System.arraycopy(e, 0, q, i, 12); q[i + 12] = nx; q[i + 13] = ny; q[i + 14] = nz; qc[nq] = color & 0xffffff; qo[nq] = orden; ql[nq++] = luz; }
        /** Las seis caras de una caja, un bloquecillo cada «paso». */
        public void caja(float x0, float y0, float z0, float x1, float y1, float z1, float paso, int color, float luz, float grano) {
            float g = grande; grande = paso; int a = Math.max(1, Math.round((x1 - x0) / paso)), b = Math.max(1, Math.round((y1 - y0) / paso)), d = Math.max(1, Math.round((z1 - z0) / paso)); float pa = (x1 - x0) / a, pb = (y1 - y0) / b, pd = (z1 - z0) / d;
            for (int i = 0; i < a; i++) for (int j = 0; j < b; j++) for (int k = 0; k < d; k++) if (i == 0 || j == 0 || k == 0 || i == a - 1 || j == b - 1 || k == d - 1) punto(x0 + (i + .5f) * pa, y0 + (j + .5f) * pb, z0 + (k + .5f) * pd, 0, 0, 0, tono(color, i + 7 * k, j, grano), luz); grande = g;
        }
    }
    /** Un tono apenas distinto para cada bloquecillo: así se ve arena y no plástico. */
    public static int tono(int c, int i, int j, float cuanto) { int h = i * 374761393 + j * 668265263; h = (h ^ h >>> 13) * 1274126177; return luz(c, 1 + cuanto * (((h ^ h >>> 16) & 255) / 127.5f - 1)); }
    public static int luz(int c, float k) { int a = c & 0xff000000; for (int s = 0; s < 24; s += 8) a |= Math.max(0, Math.min(255, Math.round((c >>> s & 255) * k))) << s; return a; }
    public static int mezcla(int a, int b, float t) { int q = 0; for (int s = 0; s < 32; s += 8) q |= Math.max(0, Math.min(255, Math.round((a >>> s & 255) + ((b >>> s & 255) - (a >>> s & 255)) * t))) << s; return q; }
}
