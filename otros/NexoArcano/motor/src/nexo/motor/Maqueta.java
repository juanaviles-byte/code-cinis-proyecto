package nexo.motor;

/** Una construcción de bloques: se arma de a uno, conoce sus rincones oscuros y después no cuesta nada moverla. */
public final class Maqueta {
    public final int ancho, alto, fondo; private final int[] color; private final float[] orden;
    public final Malla malla = new Malla(); private float hecho = -1;
    /** Cuánto se ha armado: 0 nada, 1 completa. */
    public float avance = 1;
    private static final float[][] GIRO = new float[6][4]; private static final int[][] D = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}}, A = {{0, 0, -1}, {0, 0, 1}, {1, 0, 0}, {1, 0, 0}, {1, 0, 0}, {-1, 0, 0}}, B = {{0, -1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}, {0, -1, 0}};
    static { for (int i = 0; i < 6; i++) Malla.giro(D[i][0], D[i][1], D[i][2], A[i][0], A[i][1], A[i][2], GIRO[i], 0); }

    public Maqueta(int x, int y, int z) { ancho = x; alto = y; fondo = z; color = new int[x * y * z]; orden = new float[x * y * z]; inicio = new int[x * y * z]; }
    private int i(int x, int y, int z) { return (y * fondo + z) * ancho + x; }
    public boolean hay(int x, int y, int z) { return x >= 0 && y >= 0 && z >= 0 && x < ancho && y < alto && z < fondo && color[i(x, y, z)] != 0; }
    public Maqueta pon(int x, int y, int z, int rgb) { return pon(x, y, z, rgb, 0); }
    public Maqueta pon(int x, int y, int z, int rgb, float luz) { if (x >= 0 && y >= 0 && z >= 0 && x < ancho && y < alto && z < fondo) { color[i(x, y, z)] = tono(x, y, z, rgb, luz); cambio = true; } return this; }
    public Maqueta quita(int x, int y, int z) { if (hay(x, y, z)) { color[i(x, y, z)] = 0; cambio = true; } return this; }
    public Maqueta caja(int x0, int y0, int z0, int x1, int y1, int z1, int rgb) { for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++) for (int x = x0; x <= x1; x++) pon(x, y, z, rgb); return this; }
    /** Copia los bloques de otra del mismo tamaño. */
    void tomar(Maqueta o) { System.arraycopy(o.color, 0, color, 0, color.length); System.arraycopy(o.orden, 0, orden, 0, orden.length); cambio = true; }
    public void vaciar() { java.util.Arrays.fill(color, 0); cambio = true; }
    /** Los bloques llegan de abajo hacia arriba y desde el centro. */
    public Maqueta ordenar() {
        float cx = (ancho - 1) / 2f, cz = (fondo - 1) / 2f, m = 1e-3f; for (int y = 0; y < alto; y++) for (int z = 0; z < fondo; z++) for (int x = 0; x < ancho; x++) { int k = i(x, y, z); orden[k] = y * 3.2f + (float) Math.hypot(x - cx, z - cz) * .55f + Mate.azar(x + 31 * y, z, 41) * 2.6f; if (color[k] != 0) m = Math.max(m, orden[k]); }
        for (int k = 0; k < orden.length; k++) orden[k] /= m; cambio = true; return this;
    }
    public void ordenDe(int x, int y, int z, float t) { if (hay(x, y, z)) orden[i(x, y, z)] = t; cambio = true; }
    /** Color del bloque con su luz en el byte alto, o 0 si está vacío. */
    public int en(int x, int y, int z) { return hay(x, y, z) ? color[i(x, y, z)] : 0; }

    // Lo ya puesto vive en «malla» y solo crece; lo que cae y las caras aún destapadas viven en «viva», que es chica.
    public final Malla viva = new Malla(); private boolean cambio = true; private long[] lista = {}; private int n, puestos, np, cuadro; private int[] pend = new int[256]; private final int[] inicio; private static final float CAE = .16f;
    private void listar() {
        n = 0; for (int c : color) if (c != 0) n++; lista = new long[n]; n = 0; lim[0] = ancho; lim[2] = fondo; lim[1] = lim[3] = lim[4] = 0;
        for (int y = 0, k = 0; y < alto; y++) for (int z = 0; z < fondo; z++) for (int x = 0; x < ancho; x++, k++) if (color[k] != 0) { lista[n++] = (long) Float.floatToIntBits(orden[k] + 1e-6f) << 32 | k; lim[0] = Math.min(lim[0], x); lim[1] = Math.max(lim[1], x + 1); lim[2] = Math.min(lim[2], z); lim[3] = Math.max(lim[3], z + 1); lim[4] = y + 1; }
        java.util.Arrays.sort(lista); cambio = false; hecho = 9;
    }
    /** Lo que ocupa de verdad: x desde y hasta, z desde y hasta, alto. */
    int[] limites() { if (cambio) listar(); return lim; } private final int[] lim = new int[5];
    /** Pone al día la forma con lo justo: solo los bloques que llegaron desde la última vez. */
    public void actualizar() {
        if (cambio) listar(); float a = Mate.topar(avance, 0, 1); if (a == hecho) { if (repinta) { repinta = false; malla.listo(); } return; }
        if (a < hecho) { malla.vaciar(); malla.listo(); puestos = np = 0; } hecho = a; repinta = false; float t = a >= 1 ? 9 : a * (1 + CAE); int listos = puestos, caen; while (listos < n && turno(listos) <= t - CAE) listos++;
        if (listos > puestos && (a >= 1 || ++cuadro % 6 == 0)) { for (; puestos < listos; puestos++) { int k = (int) lista[puestos], x = k % ancho, z = k / ancho % fondo, y = k / ancho / fondo; inicio[k] = malla.nv; for (int d = 0; d < 6; d++) { if (!hay(x + D[d][0], y + D[d][1], z + D[d][2])) cara(malla, d, x, y, z, .5f, 0, color[k], true); else if (a < 1) { if (np == pend.length) pend = java.util.Arrays.copyOf(pend, np * 2); pend[np++] = k * 6 + d; } } } malla.listo(); }
        viva.vaciar(); if (a >= 1) { np = 0; viva.listo(); return; } int q = 0;
        for (int i = 0; i < np; i++) { int k = pend[i] / 6, d = pend[i] % 6, x = k % ancho, z = k / ancho % fondo, y = k / ancho / fondo; if (llego(x + D[d][0], y + D[d][1], z + D[d][2], t)) continue; pend[q++] = pend[i]; cara(viva, d, x, y, z, .5f, 0, color[k], true); } np = q;
        for (caen = puestos; caen < n; caen++) { float e = (t - turno(caen)) / CAE; if (e <= 0) break; e = Math.min(1, e); boolean firme = e >= 1; float s = .5f * (.35f + .65f * e), sube = firme ? 0 : (1 - e) * (1 - e) * 5; int k = (int) lista[caen], x = k % ancho, z = k / ancho % fondo, y = k / ancho / fondo;
            for (int d = 0; d < 6; d++) if (!firme || !llego(x + D[d][0], y + D[d][1], z + D[d][2], t)) cara(viva, d, x, y, z, s, sube, color[k], firme); }
        viva.listo();
    }
    private boolean repinta; private float turno(int i) { return Float.intBitsToFloat((int) (lista[i] >> 32)); }
    private boolean llego(int x, int y, int z, float t) { return hay(x, y, z) && orden[i(x, y, z)] + 1e-6f <= t - CAE; }
    /** Cambia el color de un bloque ya puesto sin rehacer nada. */
    public void pintar(int x, int y, int z, int rgb) { pintar(x, y, z, rgb, 0); }
    public void pintar(int x, int y, int z, int rgb, float luz) { if (!hay(x, y, z)) return; int k = i(x, y, z); color[k] = tono(x, y, z, rgb, luz); if (cambio || hecho < 1) { cambio = true; return; } int c = color[k], v = inicio[k]; for (int d = 0; d < 6; d++) if (!hay(x + D[d][0], y + D[d][1], z + D[d][2])) { for (int e = 0; e < 4; e++, v++) malla.color[v] = c >> 16 & 255 | c & 0xff00 | (c & 255) << 16 | Math.round(luz * 255) << 24; } repinta = true; }
    private static int tono(int x, int y, int z, int rgb, float luz) { float t = .90f + .18f * Mate.azar(x * 7 + y, z * 5 + y, 40); int c = 0; for (int s = 16; s >= 0; s -= 8) c |= Math.min(255, Math.round((rgb >> s & 255) * t)) << s; return c | 1 + Math.round(luz * 254) << 24; }
    private void cara(Malla m, int d, int x, int y, int z, float s, float sube, int c, boolean firme) {
        int p = m.nv; while ((p + 4) * Malla.NUMEROS > m.v.length) { m.v = java.util.Arrays.copyOf(m.v, m.v.length * 2); m.color = java.util.Arrays.copyOf(m.color, m.color.length * 2); } while ((m.nt + 2) * 3 > m.tri.length) m.tri = java.util.Arrays.copyOf(m.tri, m.tri.length * 2);
        int[] n = D[d], a = A[d], b = B[d]; float u = Mate.azar(x + 17 * y, z + d, 42), w = Mate.azar(x, z + 13 * y, 43); u = (int) (u * 8) / 8f; w = (int) (w * 8) / 8f; float luz = ((c >>> 24) - 1) / 254f;
        for (int e = 0; e < 4; e++) {
            int sa = e == 1 || e == 2 ? 1 : -1, sb = e >= 2 ? 1 : -1, i = m.nv * Malla.NUMEROS; float[] v = m.v; int q = 0;
            if (firme && luz < .3f) { int X = x + n[0], Y = y + n[1], Z = z + n[2]; if (hay(X + sa * a[0], Y + sa * a[1], Z + sa * a[2])) q++; if (hay(X + sb * b[0], Y + sb * b[1], Z + sb * b[2])) q++; if (q < 2 && hay(X + sa * a[0] + sb * b[0], Y + sa * a[1] + sb * b[1], Z + sa * a[2] + sb * b[2])) q++; }
            float som = 1 - .17f * q; v[i] = x + .5f + s * (n[0] + sa * a[0] + sb * b[0]); v[i + 1] = y + .5f + sube + s * (n[1] + sa * a[1] + sb * b[1]); v[i + 2] = z + .5f + s * (n[2] + sa * a[2] + sb * b[2]); System.arraycopy(GIRO[d], 0, v, i + 3, 4);
            v[i + 7] = u + (sa > 0 ? .125f : 0); v[i + 8] = w + (sb > 0 ? .125f : 0); m.color[m.nv++] = Math.round((c >> 16 & 255) * som) | Math.round((c >> 8 & 255) * som) << 8 | Math.round((c & 255) * som) << 16 | Math.round(luz * 255) << 24;
        }
        // los ejes de cada cara cumplen a × b = −n: se recorre al revés para que mire hacia afuera
        int t = m.nt * 3; m.tri[t] = p; m.tri[t + 1] = p + 3; m.tri[t + 2] = p + 2; m.tri[t + 3] = p; m.tri[t + 4] = p + 2; m.tri[t + 5] = p + 1; m.nt += 2;
    }
}
