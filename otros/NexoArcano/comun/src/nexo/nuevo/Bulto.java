package nexo.nuevo;

import java.util.*;

/** Un cuerpo listo para que lo dibuje el motor de cualquiera de las dos vistas: solo caras, cada una con su lugar, su color y su turno para llegar. No cambia después de hecho. */
public final class Bulto {
    /** Doce números por cara: sus cuatro esquinas. */ public final float[] p; /** Tres por cara: hacia dónde mira. */ public final float[] n; public final int[] color; public final boolean[] luz; /** Cuándo llega, de 0 a 1. */ public final float[] orden; public final int cuantas;
    /** Desde dónde y hasta dónde de alto, y cuánto barre al girar. */ public final float abajo, arriba, radio; /** Con cuánta inclinación se mira de entrada. */ public final float alza; /** Es casi el mismo de antes: lo que sigue en su lugar no se mueve. */ public final boolean sigue;
    private final Set<Long> lugares = new HashSet<>();
    private static final int[][] D = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    /** «antes» es el cuerpo que se veía: lo que sigue en su lugar no vuelve a llegar. */
    public Bulto(Granos.Molde m, float lado, float alza, Bulto antes) {
        this.alza = alza; Map<Long, float[]> celdas = new HashMap<>(m.n * 2); float[] c = new float[m.n * 3]; for (int i = 0; i < m.n; i++) { float s = m.s[i] * lado; for (int k = 0; k < 3; k++) c[i * 3 + k] = m.p[i * 6 + k] - m.p[i * 6 + 3 + k] * s / 2; celdas.put(celda(c, i, s, 0, 0, 0), new float[] {c[i * 3], c[i * 3 + 1], c[i * 3 + 2], i}); }
        float[] p = new float[Math.max(1, m.n * 3 + m.nq) * 12], n = new float[p.length / 4], o = new float[p.length / 12]; int[] col = new int[o.length]; boolean[] l = new boolean[o.length]; int q = 0;
        for (int i = 0; i < m.n; i++) { float s = m.s[i] * lado, x = c[i * 3], y = c[i * 3 + 1], z = c[i * 3 + 2]; float[] w = celdas.get(celda(c, i, s, 0, 0, 0)); if (w[3] != i && Math.abs(w[0] - x) + Math.abs(w[1] - y) + Math.abs(w[2] - z) < .3f * s) continue; // dos en el mismo lugar: queda uno
            for (int[] d : D) { if (d[0] * m.p[i * 6 + 3] + d[1] * m.p[i * 6 + 4] + d[2] * m.p[i * 6 + 5] < -.5f) continue; float[] v = celdas.get(celda(c, i, s, d[0], d[1], d[2])); if (v != null && m.s[(int) v[3]] == m.s[i] && Math.abs(v[0] - x - d[0] * s) + Math.abs(v[1] - y - d[1] * s) + Math.abs(v[2] - z - d[2] * s) < .45f * s) continue; // tapada por el de al lado
                if (q == o.length) { p = Arrays.copyOf(p, p.length * 2); n = Arrays.copyOf(n, n.length * 2); o = Arrays.copyOf(o, q * 2); col = Arrays.copyOf(col, q * 2); l = Arrays.copyOf(l, q * 2); } cara(p, q * 12, x, y, z, s / 2, d); for (int k = 0; k < 3; k++) n[q * 3 + k] = d[k]; col[q] = m.c[i]; l[q] = m.l[i]; o[q++] = m.o[i]; } }
        if (q + m.nq > o.length) { int t = q + m.nq; p = Arrays.copyOf(p, t * 12); n = Arrays.copyOf(n, t * 3); o = Arrays.copyOf(o, t); col = Arrays.copyOf(col, t); l = Arrays.copyOf(l, t); }
        for (int i = 0; i < m.nq; i++, q++) { System.arraycopy(m.q, i * 15, p, q * 12, 12); System.arraycopy(m.q, i * 15 + 12, n, q * 3, 3); col[q] = m.qc[i]; l[q] = m.ql[i]; o[q] = m.qo[i]; }
        float y0 = 1e9f, y1 = -1e9f, r = 1; for (int i = 0; i < q * 12; i += 3) { y0 = Math.min(y0, p[i + 1]); y1 = Math.max(y1, p[i + 1]); r = Math.max(r, (float) Math.hypot(p[i], p[i + 2])); } abajo = q == 0 ? 0 : y0; arriba = q == 0 ? 1 : y1; radio = r;
        // el turno: de abajo hacia arriba y desde el centro, salvo que la página diga otro
        float alto = Math.max(1, arriba - abajo); int igual = 0; long[] k = new long[q]; for (int i = 0; i < q; i++) { float x = medio(p, i, 0), y = medio(p, i, 1), z = medio(p, i, 2); k[i] = llave(x, y, z, n, i); if (antes != null && antes.lugares.contains(k[i])) igual++; if (o[i] < 0) o[i] = Math.min(1, .72f * (y - abajo) / alto + .12f * (float) Math.hypot(x, z) / radio + .16f * ((Granos.tono(0x808080, Math.round(x * 3) + 31 * Math.round(y * 3), Math.round(z * 3), .9f) & 255) / 255f)); lugares.add(k[i]); }
        sigue = igual * 2 > q; if (sigue) for (int i = 0; i < q; i++) if (antes.lugares.contains(k[i])) o[i] = -1; this.p = p; this.n = n; color = col; luz = l; orden = o; cuantas = q;
    }
    private static float medio(float[] p, int i, int k) { return (p[i * 12 + k] + p[i * 12 + 3 + k] + p[i * 12 + 6 + k] + p[i * 12 + 9 + k]) / 4; }
    private static long celda(float[] c, int i, float s, int dx, int dy, int dz) { return junta(Math.round(c[i * 3] / s + dx + .23f), Math.round(c[i * 3 + 1] / s + dy + .23f), Math.round(c[i * 3 + 2] / s + dz + .23f), 0); } /* casi todo cae en enteros o en medios: corrido un poco, ninguno queda justo en la raya */
    private static long llave(float x, float y, float z, float[] n, int i) { return junta(Math.round(x * 4), Math.round(y * 4), Math.round(z * 4), Math.round(n[i * 3] + 1) * 9 + Math.round(n[i * 3 + 1] + 1) * 3 + Math.round(n[i * 3 + 2] + 1)); }
    private static long junta(int x, int y, int z, int m) { return (long) (x & 0xffff) << 48 | (long) (y & 0xffff) << 32 | (long) (z & 0xffff) << 16 | m; }
    /** Las cuatro esquinas de un lado del cubo, vistas desde afuera al revés del reloj. */
    static void cara(float[] p, int i, float x, float y, float z, float h, int[] d) {
        float ax = d[2] != 0 ? d[2] : d[1] != 0 ? 1 : 0, az = d[0] != 0 ? -d[0] : 0, bx = 0, by = d[1] == 0 ? 1 : 0, bz = d[1] != 0 ? -d[1] : 0; for (int e = 0; e < 4; e++, i += 3) { float s = e == 0 || e == 3 ? -h : h, t = e < 2 ? -h : h; p[i] = x + d[0] * h + ax * s + bx * t; p[i + 1] = y + d[1] * h + by * t; p[i + 2] = z + d[2] * h + az * s + bz * t; }
    }
}
