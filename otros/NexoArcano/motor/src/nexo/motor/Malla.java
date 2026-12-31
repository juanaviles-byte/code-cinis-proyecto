package nexo.motor;

/**
 * Forma 3D: posición, orientación de la superficie, coordenada de textura y color de cada punto.
 * El último byte del color dice cuánta luz propia da ese punto (0 = nada, 255 = brasa viva).
 */
public final class Malla {
    public static final int NUMEROS = 9; // x y z · giro (4) · u v; el color va aparte
    public float[] v = new float[NUMEROS * 64];
    public int[] color = new int[64];
    public int[] tri = new int[192];
    public int nv, nt;
    /** Sube en cada cambio: el motor vuelve a enviar la forma solo si cambió. */
    public int version = 1;
    private float[] marco = Mate.identidad();

    public static int rgb(int hex) { return rgb(hex, 0); }
    /** Color #RRGGBB con luz propia de 0 a 1, guardado como lo leen los motores (R en el primer byte). */
    public static int rgb(int hex, float luz) { return ((hex >> 16) & 255) | (hex & 0xff00) | ((hex & 255) << 16) | (Math.round(Mate.topar(luz, 0, 1) * 255) << 24); }

    private boolean mismosTriangulos;
    public void vaciar() { nv = nt = 0; mismosTriangulos = false; }
    /** Rehace los puntos y conserva los triángulos: para formas que se mueven en cada cuadro. */
    public void mover() { nv = 0; mismosTriangulos = nt > 0; }
    public void listo() { version++; }
    public Malla en(float[]... m) { marco = m.length == 0 ? Mate.identidad() : Mate.cadena(m); return this; }

    public int punto(float x, float y, float z, float nx, float ny, float nz, float tx, float ty, float tz, float u, float w, int c) {
        if ((nv + 1) * NUMEROS > v.length) { v = java.util.Arrays.copyOf(v, v.length * 2); color = java.util.Arrays.copyOf(color, color.length * 2); }
        float[] m = marco; int i = nv * NUMEROS;
        v[i] = m[0] * x + m[4] * y + m[8] * z + m[12]; v[i + 1] = m[1] * x + m[5] * y + m[9] * z + m[13]; v[i + 2] = m[2] * x + m[6] * y + m[10] * z + m[14];
        giro(m[0] * nx + m[4] * ny + m[8] * nz, m[1] * nx + m[5] * ny + m[9] * nz, m[2] * nx + m[6] * ny + m[10] * nz,
             m[0] * tx + m[4] * ty + m[8] * tz, m[1] * tx + m[5] * ty + m[9] * tz, m[2] * tx + m[6] * ty + m[10] * tz, v, i + 3);
        v[i + 7] = u; v[i + 8] = w; color[nv] = c;
        return nv++;
    }

    /** Convierte normal y tangente en un cuaternión, con w positivo. */
    static void giro(float nx, float ny, float nz, float tx, float ty, float tz, float[] r, int i) {
        float l = (float) (1 / Math.sqrt(nx * nx + ny * ny + nz * nz + 1e-20)); nx *= l; ny *= l; nz *= l;
        float d = nx * tx + ny * ty + nz * tz; tx -= nx * d; ty -= ny * d; tz -= nz * d;
        l = tx * tx + ty * ty + tz * tz;
        if (l < 1e-8f) { if (Math.abs(nx) < .9f) { tx = 1 - nx * nx; ty = -nx * ny; tz = -nx * nz; } else { tx = -ny * nx; ty = 1 - ny * ny; tz = -ny * nz; } l = tx * tx + ty * ty + tz * tz; }
        l = (float) (1 / Math.sqrt(l)); tx *= l; ty *= l; tz *= l;
        float bx = ny * tz - nz * ty, by = nz * tx - nx * tz, bz = nx * ty - ny * tx;
        float tr = tx + by + nz, x, y, z, w;
        if (tr > 0) { float s = (float) Math.sqrt(tr + 1) * 2; w = s / 4; x = (bz - ny) / s; y = (nx - tz) / s; z = (ty - bx) / s; }
        else if (tx > by && tx > nz) { float s = (float) Math.sqrt(1 + tx - by - nz) * 2; w = (bz - ny) / s; x = s / 4; y = (bx + ty) / s; z = (nx + tz) / s; }
        else if (by > nz) { float s = (float) Math.sqrt(1 + by - tx - nz) * 2; w = (nx - tz) / s; x = (bx + ty) / s; y = s / 4; z = (ny + bz) / s; }
        else { float s = (float) Math.sqrt(1 + nz - tx - by) * 2; w = (ty - bx) / s; x = (nx + tz) / s; y = (ny + bz) / s; z = s / 4; }
        if (w < 0) { x = -x; y = -y; z = -z; w = -w; }
        if (w < 1e-4f) w = 1e-4f; // el signo de w tiene significado: nunca debe quedar en cero
        r[i] = x; r[i + 1] = y; r[i + 2] = z; r[i + 3] = w;
    }

    public void triangulo(int a, int b, int c) {
        if (mismosTriangulos) return;
        if ((nt + 1) * 3 > tri.length) tri = java.util.Arrays.copyOf(tri, tri.length * 2);
        // se orienta solo, comparando con la normal del primer punto: así ninguna cara queda al revés
        int i = a * NUMEROS, j = b * NUMEROS, k = c * NUMEROS;
        float ax = v[j] - v[i], ay = v[j + 1] - v[i + 1], az = v[j + 2] - v[i + 2], bx = v[k] - v[i], by = v[k + 1] - v[i + 1], bz = v[k + 2] - v[i + 2];
        float gx = ay * bz - az * by, gy = az * bx - ax * bz, gz = ax * by - ay * bx, s = 0;
        for (int g = 0; g < 3; g++) { int p = g == 0 ? i : g == 1 ? j : k; float x = v[p + 3], y = v[p + 4], z = v[p + 5], w = v[p + 6]; s += gx * 2 * (x * z + w * y) + gy * 2 * (y * z - w * x) + gz * (1 - 2 * (x * x + y * y)); }
        tri[nt * 3] = a; tri[nt * 3 + 1] = s >= 0 ? b : c; tri[nt * 3 + 2] = s >= 0 ? c : b; nt++;
    }
    public void cuadro(int a, int b, int c, int d) { triangulo(a, b, c); triangulo(a, c, d); }

    /** Caja con los cantos redondeados: el canto recoge la luz y deja de verse «de computador». */
    public Malla caja(float cx, float cy, float cz, float ax, float ay, float az, float canto, float porUnidad, int c) {
        float[] m = {ax / 2, ay / 2, az / 2}, o = {cx, cy, cz}; canto = Math.min(canto, Math.min(m[0], Math.min(m[1], m[2])) * .98f);
        int[][] id = new int[8][3];
        for (int e = 0; e < 8; e++) for (int k = 0; k < 3; k++) {
            float[] p = new float[3], n = new float[3], t = new float[3];
            for (int i = 0; i < 3; i++) p[i] = o[i] + ((e >> i & 1) * 2 - 1) * (m[i] - (i == k ? 0 : canto));
            n[k] = (e >> k & 1) * 2 - 1; int a = k == 0 ? 2 : 0, b = k == 1 ? 2 : 1; t[a] = 1;
            id[e][k] = punto(p[0], p[1], p[2], n[0], n[1], n[2], t[0], t[1], t[2], p[a] * porUnidad, p[b] * porUnidad, c);
        }
        for (int k = 0; k < 3; k++) {
            int i = 1 << (k + 1) % 3, j = 1 << (k + 2) % 3, q = 1 << k, a = (k + 1) % 3, b = (k + 2) % 3;
            for (int s = 0; s < 2; s++) cuadro(id[s * q][k], id[s * q + i][k], id[s * q + i + j][k], id[s * q + j][k]);
            for (int s = 0; s < 4; s++) { int e = (s & 1) * i + (s >> 1) * j; cuadro(id[e][a], id[e][b], id[e + q][b], id[e + q][a]); }
        }
        for (int e = 0; e < 8; e++) triangulo(id[e][0], id[e][1], id[e][2]);
        return this;
    }

    /** Pieza torneada, como una botella: pares radio-altura. Un punto repetido marca un filo. */
    public Malla torno(float[] perfil, int lados, float porUnidad, int c) {
        int n = perfil.length / 2, base = nv; float largo = 0;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
            if (i > 0 && igual(perfil, i, i - 1)) a = i; if (i < n - 1 && igual(perfil, i, i + 1)) b = i;
            float dr = perfil[b * 2] - perfil[a * 2], dy = perfil[b * 2 + 1] - perfil[a * 2 + 1];
            if (i > 0) largo += Math.hypot(perfil[i * 2] - perfil[i * 2 - 2], perfil[i * 2 + 1] - perfil[i * 2 - 1]);
            for (int j = 0; j <= lados; j++) {
                double g = Math.PI * 2 * j / lados; float co = (float) Math.cos(g), se = (float) Math.sin(g), r = perfil[i * 2];
                punto(r * co, perfil[i * 2 + 1], r * se, dy * co, -dr, dy * se, -se, 0, co, (float) j / lados * 4 * Math.max(1, Math.round(r * porUnidad * 1.5f)) / 4, largo * porUnidad, c);
            }
        }
        for (int i = 0; i + 1 < n; i++) if (!igual(perfil, i, i + 1)) for (int j = 0; j < lados; j++) { int p = base + i * (lados + 1) + j; cuadro(p, p + 1, p + lados + 2, p + lados + 1); }
        return this;
    }
    private static boolean igual(float[] p, int i, int j) { return p[i * 2] == p[j * 2] && p[i * 2 + 1] == p[j * 2 + 1]; }

    /** Tubo que sigue una línea de puntos: argollas, asas, mangos y correas (con «aplaste» menor que 1). */
    public Malla tubo(float[] pts, float radio, float aplaste, int lados, boolean cerrado, float porUnidad, int c) {
        int n = pts.length / 3, base = nv; float largo = 0;
        for (int i = 0; i < n; i++) {
            int a = cerrado ? (i + n - 2) % (n - 1) : Math.max(0, i - 1), b = cerrado ? (i % (n - 1)) + 1 : Math.min(n - 1, i + 1);
            float[] d = Mate.unitario(pts[b * 3] - pts[a * 3], pts[b * 3 + 1] - pts[a * 3 + 1], pts[b * 3 + 2] - pts[a * 3 + 2]);
            float[] arr = Math.abs(d[1]) > .95f ? new float[] {0, 0, 1} : new float[] {0, 1, 0};
            float[] l = Mate.unitario(d[1] * arr[2] - d[2] * arr[1], d[2] * arr[0] - d[0] * arr[2], d[0] * arr[1] - d[1] * arr[0]);
            float[] u = {l[1] * d[2] - l[2] * d[1], l[2] * d[0] - l[0] * d[2], l[0] * d[1] - l[1] * d[0]};
            if (i > 0) largo += Math.sqrt(q(pts[i * 3] - pts[i * 3 - 3]) + q(pts[i * 3 + 1] - pts[i * 3 - 2]) + q(pts[i * 3 + 2] - pts[i * 3 - 1]));
            for (int j = 0; j <= lados; j++) {
                double g = Math.PI * 2 * j / lados; float co = (float) Math.cos(g), se = (float) Math.sin(g);
                punto(pts[i * 3] + radio * (l[0] * co + u[0] * se * aplaste), pts[i * 3 + 1] + radio * (l[1] * co + u[1] * se * aplaste), pts[i * 3 + 2] + radio * (l[2] * co + u[2] * se * aplaste),
                    l[0] * co * aplaste + u[0] * se, l[1] * co * aplaste + u[1] * se, l[2] * co * aplaste + u[2] * se, d[0], d[1], d[2], largo * porUnidad, (float) j / lados, c);
            }
        }
        for (int i = 0; i + 1 < n; i++) for (int j = 0; j < lados; j++) { int p = base + i * (lados + 1) + j; cuadro(p, p + 1, p + lados + 2, p + lados + 1); }
        return this;
    }
    private static float q(float x) { return x * x; }

    public interface Tela { void punto(float u, float w, float[] xyz); }
    /** Superficie flexible (hojas, cintas, pluma). «doble» dibuja también el dorso. */
    public Malla tela(int nu, int nw, Tela f, float su, float sw, boolean doble, int c) {
        int ancho = nu + 1, n = ancho * (nw + 1) * 3; if (red.length < n) red = new float[n * 2]; float[] g = red, p = uno;
        for (int j = 0, k = 0; j <= nw; j++) for (int i = 0; i <= nu; i++, k += 3) { f.punto((float) i / nu, (float) j / nw, p); g[k] = p[0]; g[k + 1] = p[1]; g[k + 2] = p[2]; }
        for (int cara = 0; cara < (doble ? 2 : 1); cara++) { // la orientación sale de los puntos vecinos: cada punto se calcula una sola vez
            int base = nv, s = cara == 0 ? 1 : -1;
            for (int j = 0; j <= nw; j++) for (int i = 0; i <= nu; i++) {
                int k = (j * ancho + i) * 3, a = i > 0 ? k - 3 : k, b = i < nu ? k + 3 : k, d = j > 0 ? k - ancho * 3 : k, e = j < nw ? k + ancho * 3 : k;
                float tx = g[b] - g[a], ty = g[b + 1] - g[a + 1], tz = g[b + 2] - g[a + 2], bx = g[e] - g[d], by = g[e + 1] - g[d + 1], bz = g[e + 2] - g[d + 2];
                punto(g[k], g[k + 1], g[k + 2], s * (by * tz - bz * ty), s * (bz * tx - bx * tz), s * (bx * ty - by * tx), tx, ty, tz, (float) i / nu * su, (float) j / nw * sw, c);
            }
            if (!mismosTriangulos) for (int j = 0; j < nw; j++) for (int i = 0; i < nu; i++) { int q = base + j * ancho + i; cuadro(q, q + 1, q + nu + 2, q + nu + 1); }
        }
        return this;
    }
    private float[] red = new float[96]; private final float[] uno = new float[3];
}
